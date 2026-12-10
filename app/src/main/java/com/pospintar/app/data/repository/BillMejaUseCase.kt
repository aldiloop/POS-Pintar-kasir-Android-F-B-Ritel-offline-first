package com.pospintar.app.data.repository

import androidx.room.withTransaction
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.util.Jam
import com.pospintar.app.util.PriceCalculator
import com.pospintar.app.util.idBaru

/**
 * Akses meja untuk [BillMejaUseCase]. Dipisah dari [PortKasir] agar use case dapat diuji di JVM
 * dengan implementasi in-memory (T11, T22). Implementasi aplikasi adalah [RoomPortMeja].
 */
interface PortMeja {
    suspend fun <T> transaksi(blok: suspend () -> T): T
    suspend fun ambilMeja(id: String): DiningTable?
    suspend fun simpanMeja(meja: DiningTable)
    suspend fun ubahStatusMeja(mejaId: String, status: StatusMeja, billId: String?, waktu: Long)
}

class RoomPortMeja(private val db: AppDatabase) : PortMeja {
    override suspend fun <T> transaksi(blok: suspend () -> T): T = db.withTransaction { blok() }
    override suspend fun ambilMeja(id: String) = db.mejaDao().ambil(id)
    override suspend fun simpanMeja(meja: DiningTable) = db.mejaDao().upsert(meja)
    override suspend fun ubahStatusMeja(mejaId: String, status: StatusMeja, billId: String?, waktu: Long) =
        db.mejaDao().ubahStatus(mejaId, status, billId, waktu)
}

/**
 * B3 — selaraskan status meja dengan bill OPEN di meja itu (dipakai bersama oleh
 * [BillMejaUseCase] dan [MergeSplitUseCase]; panggil di dalam transaksi):
 * - tidak ada bill OPEN → meja Kosong (billAktifId null);
 * - billAktifId bukan salah satu bill OPEN (mis. induk split sudah lunas) → meja Terisi dengan
 *   billAktifId = bill OPEN terlama;
 * - selain itu tidak diubah. Tidak menulis bila status sudah sesuai (idempoten).
 */
internal suspend fun rapikanStatusMeja(port: PortKasir, meja: PortMeja, tableId: String, waktu: Long) {
    val m = meja.ambilMeja(tableId) ?: return
    val terbuka = port.orderTerbukaPerMeja(tableId)
    if (terbuka.isEmpty()) {
        if (m.status != StatusMeja.EMPTY || m.billAktifId != null) {
            meja.ubahStatusMeja(tableId, StatusMeja.EMPTY, null, waktu)
        }
    } else if (m.status != StatusMeja.OCCUPIED || terbuka.none { it.id == m.billAktifId }) {
        meja.ubahStatusMeja(tableId, StatusMeja.OCCUPIED, terbuka.first().id, waktu)
    }
}

/** Satu baris pesanan dalam satu ronde. */
data class ItemRonde(val productId: String, val qty: Int, val catatan: String? = null)

sealed interface HasilBukaBill {
    data class Berhasil(val order: Order) : HasilBukaBill
    data object MejaTidakDitemukan : HasilBukaBill
    data object BillTidakDitemukan : HasilBukaBill
}

sealed interface HasilRonde {
    data class Berhasil(val orderId: String, val ronde: Int) : HasilRonde
    data object TidakDitemukan : HasilRonde
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilRonde
    data object QtyTidakValid : HasilRonde
}

sealed interface HasilKurangiRonde {
    data object Berhasil : HasilKurangiRonde
    data object TidakDitemukan : HasilKurangiRonde
    data object BukanItemTerkirim : HasilKurangiRonde
    data object BukanManager : HasilKurangiRonde
    data object QtyTidakValid : HasilKurangiRonde
}

sealed interface HasilPindah {
    data object Berhasil : HasilPindah
    data object TidakDitemukan : HasilPindah
    data object MejaTujuanTerisi : HasilPindah
    data object BukanBillTerbuka : HasilPindah
}

/**
 * Bill per meja F&B dan ronde pesanan (T11, R11–R12).
 *
 * - Mengetuk meja kosong membuka bill baru; meja terisi membuka bill berjalan (R12-AC1).
 * - "Tambah Pesanan" menambah item sebagai ronde baru; "Simpan Ronde" menandai ronde sudah
 *   dikirim ke dapur (R12-AC2, AC3). Stok berkurang saat checkout, bukan saat ronde disimpan
 *   (R12-AC6) — pengurangan stok tetap di [CheckoutUseCase].
 * - Item ronde terkirim hanya boleh dikurangi dengan persetujuan Manager/Owner (R12-AC3):
 *   Kasir memasukkan PIN Manager di UI lewat [AuthRepository.setujui]; Owner/Manager yang
 *   login menjadi penyetuju sendiri. Use case memeriksa peran penyetuju dan mencatat AuditLog.
 *   Item yang belum terkirim diubah lewat [KeranjangUseCase] (yang menolak item terkirim).
 * - Bill bertahan di Room (Order OPEN + DiningTable.billAktifId) sehingga selamat dari
 *   restart aplikasi/perangkat (R12-AC5).
 * - Total bill dihitung dengan [pembangunKalkulator] yang sama seperti keranjang dan checkout,
 *   sehingga total tersimpan sama dengan total yang dihitung [CheckoutUseCase.tandaiLunas]
 *   (tidak ada tagihan berlebih karena promo/member/voucher/poin terlewat).
 */
class BillMejaUseCase(
    private val port: PortKasir,
    private val meja: PortMeja,
    private val jam: Jam = Jam.SISTEM,
    private val kalkulator: PriceCalculator = PriceCalculator.DASAR,
    private val izinkanStokMinus: Boolean = false,
    /**
     * Pembangun kalkulator dengan promo/member/voucher/poin aktif (T19–T20), sama dengan yang
     * dipakai keranjang dan [CheckoutUseCase]; null = subtotal saja.
     */
    private val pembangunKalkulator: (suspend (Order) -> KonteksPromo)? = null,
) {
    /**
     * Buka bill: meja kosong → bill baru; meja terisi → bill berjalan (R12-AC1).
     * B3: bila bill aktif tercatat sudah tidak OPEN (mis. induk split sudah lunas) tetapi masih
     * ada bill OPEN lain di meja itu (sub-bill), billAktifId dialihkan ke bill itu dan bill itu
     * yang dibuka. Bill baru hanya dibuat bila tidak ada satu pun bill OPEN di meja.
     */
    suspend fun bukaBill(outletId: String, tableId: String, kasirId: String): HasilBukaBill =
        meja.transaksi {
            val m = meja.ambilMeja(tableId) ?: return@transaksi HasilBukaBill.MejaTidakDitemukan
            if (m.status == StatusMeja.OCCUPIED && m.billAktifId != null) {
                val berjalan = port.ambilOrder(m.billAktifId)
                if (berjalan != null && berjalan.status == StatusOrder.OPEN && berjalan.deletedAt == null) {
                    return@transaksi HasilBukaBill.Berhasil(berjalan)
                }
            }
            val sisa = port.orderTerbukaPerMeja(tableId).firstOrNull()
            if (sisa != null) {
                meja.ubahStatusMeja(tableId, StatusMeja.OCCUPIED, sisa.id, jam.sekarang())
                return@transaksi HasilBukaBill.Berhasil(sisa)
            }
            val t = jam.sekarang()
            val order = Order(
                id = idBaru(), outletId = outletId, tableId = tableId, kasirId = kasirId,
                status = StatusOrder.OPEN, createdAt = t, updatedAt = t,
            )
            port.simpanOrder(order)
            meja.ubahStatusMeja(tableId, StatusMeja.OCCUPIED, order.id, t)
            HasilBukaBill.Berhasil(order)
        }

    /** Tambah satu ronde baru ke bill terbuka (R12-AC2). */
    suspend fun tambahRonde(orderId: String, items: List<ItemRonde>): HasilRonde = port.transaksi {
        val order = port.ambilOrder(orderId)
            ?.takeIf { it.status == StatusOrder.OPEN } ?: return@transaksi HasilRonde.TidakDitemukan
        if (items.isEmpty() || items.any { it.qty <= 0 }) return@transaksi HasilRonde.QtyTidakValid
        val t = jam.sekarang()
        val ronde = (port.ambilItem(orderId).maxOfOrNull { it.ronde } ?: 0) + 1
        for (item in items) {
            val produk = port.ambilProduk(item.productId) ?: return@transaksi HasilRonde.TidakDitemukan
            KeranjangUseCase.cekStok(produk, item.qty, izinkanStokMinus)?.let {
                val kurang = it as? HasilKeranjang.StokKurang
                return@transaksi HasilRonde.StokKurang(kurang?.namaProduk ?: produk.nama, kurang?.sisa ?: 0)
            }
            port.simpanItem(
                OrderItem(
                    id = idBaru(), outletId = order.outletId, orderId = order.id,
                    productId = produk.id, namaSnapshot = produk.nama,
                    hargaSnapshot = produk.hargaJual, hppSnapshot = produk.hpp,
                    qty = item.qty, ronde = ronde, catatan = item.catatan,
                    createdAt = t, updatedAt = t,
                )
            )
        }
        hitungUlang(order.id)
        HasilRonde.Berhasil(order.id, ronde)
    }

    /** "Simpan Ronde"/"Kirim ke Dapur": tandai semua item ronde sudah terkirim (R12-AC3). */
    suspend fun simpanRonde(orderId: String, ronde: Int): HasilRonde = port.transaksi {
        val order = port.ambilOrder(orderId)
            ?.takeIf { it.status == StatusOrder.OPEN } ?: return@transaksi HasilRonde.TidakDitemukan
        val t = jam.sekarang()
        var ada = false
        for (item in port.ambilItem(order.id)) {
            if (item.ronde == ronde && !item.rondeTerkirim) {
                port.simpanItem(item.copy(rondeTerkirim = true, updatedAt = t, syncStatus = SyncStatus.PENDING))
                ada = true
            }
        }
        if (!ada) return@transaksi HasilRonde.TidakDitemukan
        HasilRonde.Berhasil(order.id, ronde)
    }

    /**
     * Kurangi/hapus item ronde yang sudah terkirim (R12-AC3). [penyetujuId] harus Owner/Manager
     * (PIN-nya sudah diverifikasi di UI); kasir biasa ditolak. Dicatat di AuditLog.
     */
    suspend fun ubahQtyItemTerkirim(
        orderId: String,
        itemId: String,
        qtyBaru: Int,
        pelakuId: String,
        penyetujuId: String,
    ): HasilKurangiRonde = port.transaksi {
        val order = port.ambilOrder(orderId)
            ?.takeIf { it.status == StatusOrder.OPEN } ?: return@transaksi HasilKurangiRonde.TidakDitemukan
        val item = port.ambilItem(order.id).firstOrNull { it.id == itemId }
            ?: return@transaksi HasilKurangiRonde.TidakDitemukan
        if (!item.rondeTerkirim) return@transaksi HasilKurangiRonde.BukanItemTerkirim
        if (qtyBaru < 0 || qtyBaru > item.qty) return@transaksi HasilKurangiRonde.QtyTidakValid
        val penyetuju = port.ambilUser(penyetujuId)
        if (penyetuju == null || !RoleGuard.bolehMenyetujui(penyetuju.peran)) {
            return@transaksi HasilKurangiRonde.BukanManager
        }
        val t = jam.sekarang()
        if (qtyBaru == 0) {
            port.simpanItem(item.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING))
        } else {
            port.simpanItem(item.copy(qty = qtyBaru, updatedAt = t, syncStatus = SyncStatus.PENDING))
        }
        hitungUlang(order.id)
        port.catatAudit(
            AuditLog(
                id = idBaru(), outletId = order.outletId, userId = pelakuId,
                aksi = AksiAudit.KURANGI_ITEM_RONDE, refId = order.id,
                alasan = "Disetujui ${penyetuju.nama}",
                detail = "Item ${item.namaSnapshot} ronde ${item.ronde}: ${item.qty} → $qtyBaru",
                waktu = t, createdAt = t, updatedAt = t,
            )
        )
        HasilKurangiRonde.Berhasil
    }

    /**
     * Pindah bill terbuka ke meja kosong lain (R12-AC4). Atomik. B3: meja asal hanya jadi
     * Kosong bila tidak ada bill OPEN lain (sub-bill) yang tertinggal di sana.
     */
    suspend fun pindahBill(orderId: String, mejaTujuanId: String, pelakuId: String): HasilPindah =
        meja.transaksi {
            val order = port.ambilOrder(orderId)
                ?.takeIf { it.status == StatusOrder.OPEN } ?: return@transaksi HasilPindah.BukanBillTerbuka
            val tujuan = meja.ambilMeja(mejaTujuanId) ?: return@transaksi HasilPindah.TidakDitemukan
            if (tujuan.status == StatusMeja.OCCUPIED) return@transaksi HasilPindah.MejaTujuanTerisi
            val t = jam.sekarang()
            val asalId = order.tableId
            port.simpanOrder(order.copy(tableId = mejaTujuanId, updatedAt = t, syncStatus = SyncStatus.PENDING))
            meja.ubahStatusMeja(mejaTujuanId, StatusMeja.OCCUPIED, order.id, t)
            if (asalId != null && asalId != mejaTujuanId) rapikanStatusMeja(port, meja, asalId, t)
            port.catatAudit(
                AuditLog(
                    id = idBaru(), outletId = order.outletId, userId = pelakuId,
                    aksi = AksiAudit.PINDAH_MEJA, refId = order.id,
                    detail = "Bill pindah ke ${tujuan.nama}", waktu = t, createdAt = t, updatedAt = t,
                )
            )
            HasilPindah.Berhasil
        }

    /**
     * Kosongkan meja setelah bill lunas/di-void (R11-AC3, R14-AC3, T11.7, T12.4). Dipanggil
     * ViewModel setelah checkout/void berhasil. B3: meja Kosong tepat saat tidak ada lagi bill
     * OPEN di meja itu, apa pun urutan pelunasan induk/sub-bill; bila bill aktif sudah tutup
     * tetapi sub-bill masih OPEN, billAktifId dialihkan ke sub-bill itu. Idempoten.
     */
    suspend fun kosongkanMejaUntukOrder(orderId: String) {
        val order = port.ambilOrder(orderId) ?: return
        val tableId = order.tableId ?: return
        meja.transaksi { rapikanStatusMeja(port, meja, tableId, jam.sekarang()) }
    }

    /** Hitung ulang subtotal/total bill dari item (sama seperti keranjang, T8). */
    private suspend fun hitungUlang(orderId: String) {
        val order = port.ambilOrder(orderId) ?: return
        // Service/pajak outlet ikut dihitung agar total bill meja (dasar QRIS & sisa bayar) benar (R45).
        // Promo/member/voucher/poin memakai pembangun yang sama dengan checkout (B1).
        val (kalk, biaya) = port.kalkulatorOutlet(pembangunKalkulator?.invoke(order)?.kalkulator ?: kalkulator, order.outletId)
        val r = kalk.hitung(port.ambilItem(orderId).map { it.keBarisHarga() })
        port.simpanOrder(order.denganRincian(r, biaya, jam.sekarang()))
    }
}
