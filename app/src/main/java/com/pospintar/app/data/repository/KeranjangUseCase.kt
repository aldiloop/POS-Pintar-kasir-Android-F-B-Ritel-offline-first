package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Product
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.util.BarisHarga
import com.pospintar.app.util.HargaGrosir
import com.pospintar.app.util.PilihModifier
import com.pospintar.app.util.Jam
import com.pospintar.app.util.PriceCalculator
import com.pospintar.app.util.idBaru

/** Hasil aksi keranjang/hold (T8). Pesan untuk pengguna dipetakan di ViewModel. */
sealed interface HasilKeranjang {
    data class Berhasil(val orderId: String) : HasilKeranjang
    /** Stok tidak cukup dan "Izinkan stok minus" mati (R7-AC4). [sisa] = stok tersedia. */
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilKeranjang
    data object ProdukTidakTersedia : HasilKeranjang
    data object TidakDitemukan : HasilKeranjang
    data object KeranjangKosong : HasilKeranjang
    data object QtyTidakValid : HasilKeranjang
    /** Nama/harga item cepat tidak valid (R46-AC2). */
    data object IsianTidakValid : HasilKeranjang
    /** "Lanjutkan" saat keranjang aktif berisi: tawarkan tahan keranjang aktif dulu (R8-AC3). */
    data object PerluTahanKeranjangAktif : HasilKeranjang
    /**
     * Item ronde meja sudah dikirim ke dapur: pengurangan/hapus wajib lewat
     * [BillMejaUseCase.ubahQtyItemTerkirim] (persetujuan Manager + AuditLog, R12-AC3).
     */
    data object ItemSudahTerkirim : HasilKeranjang
    /**
     * Transaksi ditahan sudah punya pembayaran masuk (contoh bagian tunai bayar terpisah), QRIS
     * yang masih menunggu, atau sedang ditinjau (perluTinjauBayar). Menghapusnya akan membuat
     * uang itu yatim; selesaikan transaksinya atau kembalikan pembayarannya dulu.
     */
    data object SudahAdaPembayaran : HasilKeranjang
}

/**
 * Logika keranjang berbasis Order `OPEN` di Room (T8.1–T8.3, T8.5; R7, R8). Murni terhadap
 * [PortKasir] sehingga dapat diuji di JVM.
 *
 * - Keranjang aktif = Order OPEN tanpa meja milik kasir; dibuat saat item pertama ditambahkan.
 * - Total dihitung ulang setiap perubahan lewat [PriceCalculator] (R7-AC5).
 * - Stok TIDAK diubah di sini: hold/resume tidak menyentuh stok (R8-AC5); stok berkurang di
 *   checkout (T9.2).
 * - Keranjang OPEN adalah draf transien: perubahan item/qty TIDAK diantrekan ke SyncQueue
 *   (T10.1); yang diantrekan adalah perubahan status order (tahan/lanjutkan/void) dan
 *   checkout (T9.2). Sinkronisasi real-time tagihan terbuka memang di luar cakupan v1.0
 *   (spec §5.2), sehingga antrean tidak dibanjiri status draf yang berubah tiap ketukan.
 */
class KeranjangUseCase(
    private val port: PortKasir,
    private val jam: Jam = Jam.SISTEM,
    private val kalkulator: PriceCalculator = PriceCalculator.DASAR,
    /** Pembangun kalkulator dengan promo aktif (T19–T20); null = subtotal saja. */
    private val pembangunKalkulator: (suspend (Order) -> KonteksPromo)? = null,
) {
    /**
     * Tambah [jumlah] unit produk ke keranjang aktif (R5-AC5, R6-AC3). [satuanBesar] true = jual
     * per satuan besar (contoh dus isi 24, R47-AC2); stok diperiksa dalam satuan dasar.
     */
    suspend fun tambahProduk(
        outletId: String,
        kasirId: String,
        productId: String,
        izinkanStokMinus: Boolean,
        jumlah: Int = 1,
        satuanBesar: Boolean = false,
        /** Modifier/topping terpilih (R48-AC1); baris dengan modifier berbeda tidak digabung. */
        modifier: PilihModifier.Hasil? = null,
    ): HasilKeranjang = port.transaksi {
        if (jumlah <= 0) return@transaksi HasilKeranjang.QtyTidakValid
        val p = port.ambilProduk(productId)
        if (p == null || !p.aktif || p.deletedAt != null || p.outletId != outletId) {
            return@transaksi HasilKeranjang.ProdukTidakTersedia
        }
        if (satuanBesar && p.isiSatuanBesar <= 1) return@transaksi HasilKeranjang.ProdukTidakTersedia
        val faktor = if (satuanBesar) p.isiSatuanBesar else 1
        val t = jam.sekarang()
        val order = port.keranjangAktif(outletId, kasirId) ?: Order(
            id = idBaru(), outletId = outletId, kasirId = kasirId, status = StatusOrder.OPEN,
            createdAt = t, updatedAt = t,
        ).also { port.simpanOrder(it) }
        val items = port.ambilItem(order.id)
        val qtyDiKeranjang = items.filter { it.productId == p.id }.sumOf { it.qtyDasar }
        cekStok(p, qtyDiKeranjang + jumlah * faktor, izinkanStokMinus)?.let { return@transaksi it }

        // Satu baris per produk per satuan; produk yang sama menambah qty baris yang ada.
        val ada = items.firstOrNull {
            it.productId == p.id && !it.rondeTerkirim && it.faktorSatuan == faktor && it.modifierKunci == modifier?.kunci
        }
        if (ada != null) {
            val qtyBaru = ada.qty + jumlah
            val harga = if (modifier != null) ada.hargaSnapshot else hargaUnit(p, faktor, qtyBaru, ada.hargaSnapshot)
            port.simpanItem(ada.copy(qty = qtyBaru, hargaSnapshot = harga, updatedAt = t, syncStatus = SyncStatus.PENDING))
        } else {
            port.simpanItem(
                OrderItem(
                    id = idBaru(), outletId = outletId, orderId = order.id, productId = p.id,
                    namaSnapshot = p.nama,
                    hargaSnapshot = hargaUnit(p, faktor, jumlah, p.hargaJual) + (modifier?.tambahan ?: 0),
                    hppSnapshot = p.hpp * faktor,
                    qty = jumlah, faktorSatuan = faktor, satuanSnapshot = if (faktor > 1) p.satuanBesar else p.satuan,
                    modifierTeks = modifier?.teks, modifierKunci = modifier?.kunci,
                    createdAt = t, updatedAt = t,
                )
            )
        }
        hitungUlang(order.id)
        HasilKeranjang.Berhasil(order.id)
    }

    /**
     * Item cepat / non-SKU (R46-AC2): baris dengan nama + harga ketik manual, tanpa baris di
     * tabel `products`. productId diberi awalan [PREFIKS_ITEM_CEPAT] + id unik sehingga setiap
     * item cepat jadi baris sendiri; stok tidak dilacak (checkout, void, dan retur melewati
     * productId yang tidak ada di `products`). HPP 0 karena modal tidak diketahui.
     */
    suspend fun tambahItemCepat(outletId: String, kasirId: String, nama: String, harga: Long, qty: Int): HasilKeranjang =
        port.transaksi {
            val bersih = nama.trim().take(BATAS_NAMA_CEPAT)
            if (bersih.isEmpty() || harga <= 0 || harga > HARGA_CEPAT_MAKS) return@transaksi HasilKeranjang.IsianTidakValid
            if (qty !in 1..QTY_CEPAT_MAKS) return@transaksi HasilKeranjang.QtyTidakValid
            val t = jam.sekarang()
            val order = port.keranjangAktif(outletId, kasirId) ?: Order(
                id = idBaru(), outletId = outletId, kasirId = kasirId, status = StatusOrder.OPEN,
                createdAt = t, updatedAt = t,
            ).also { port.simpanOrder(it) }
            port.simpanItem(
                OrderItem(
                    id = idBaru(), outletId = outletId, orderId = order.id, productId = PREFIKS_ITEM_CEPAT + idBaru(),
                    namaSnapshot = bersih, hargaSnapshot = harga, hppSnapshot = 0, qty = qty,
                    createdAt = t, updatedAt = t,
                )
            )
            hitungUlang(order.id)
            HasilKeranjang.Berhasil(order.id)
        }

    /**
     * Ubah qty baris (tambah/kurang/ketik, R7-AC2). Qty ≤ 0 ditolak di sini: UI wajib meminta
     * konfirmasi lalu memanggil [hapusItem]. Mengurangi item ronde meja yang sudah terkirim
     * ditolak ([HasilKeranjang.ItemSudahTerkirim], R12-AC3).
     */
    suspend fun ubahQty(itemId: String, orderId: String, qtyBaru: Int, izinkanStokMinus: Boolean): HasilKeranjang =
        port.transaksi {
            if (qtyBaru <= 0) return@transaksi HasilKeranjang.QtyTidakValid
            val order = orderTerbuka(orderId) ?: return@transaksi HasilKeranjang.TidakDitemukan
            val items = port.ambilItem(order.id)
            val item = items.firstOrNull { it.id == itemId } ?: return@transaksi HasilKeranjang.TidakDitemukan
            if (item.rondeTerkirim && qtyBaru < item.qty) return@transaksi HasilKeranjang.ItemSudahTerkirim
            if (qtyBaru > item.qty && !apakahItemCepat(item.productId)) {
                val p = port.ambilProduk(item.productId) ?: return@transaksi HasilKeranjang.ProdukTidakTersedia
                val lain = items.filter { it.productId == p.id && it.id != item.id }.sumOf { it.qtyDasar }
                cekStok(p, lain + qtyBaru * item.faktorSatuan, izinkanStokMinus)?.let { return@transaksi it }
            }
            // Harga grosir bertingkat (R47-AC2) mengikuti qty baru, naik maupun turun.
            val harga = if (apakahItemCepat(item.productId) || item.rondeTerkirim || item.modifierKunci != null) {
                item.hargaSnapshot
            } else {
                port.ambilProduk(item.productId)?.let { hargaUnit(it, item.faktorSatuan, qtyBaru, item.hargaSnapshot) } ?: item.hargaSnapshot
            }
            port.simpanItem(item.copy(qty = qtyBaru, hargaSnapshot = harga, updatedAt = jam.sekarang(), syncStatus = SyncStatus.PENDING))
            hitungUlang(order.id)
            HasilKeranjang.Berhasil(order.id)
        }

    /**
     * Harga per unit jual (R47-AC2). Satuan besar: harga satuan besar. Satuan dasar: tier grosir
     * bila produk punya tier; tanpa tier, [hargaLama] (snapshot) dipertahankan.
     */
    private suspend fun hargaUnit(p: Product, faktor: Int, qty: Int, hargaLama: Long): Long {
        if (faktor > 1) return HargaGrosir.hargaSatuanBesar(p.hargaJual, faktor, p.hargaSatuanBesar)
        val tier = port.ambilTier(p.id)
        if (tier.isEmpty()) return hargaLama
        return HargaGrosir.hargaSatuanDasar(p.hargaJual, tier.map { HargaGrosir.Tier(it.minQty, it.hargaGrosir) }, qty)
    }

    /**
     * Hapus baris (hapus lunak) setelah konfirmasi di UI (R7-AC2). Item ronde meja yang sudah
     * terkirim ditolak ([HasilKeranjang.ItemSudahTerkirim], R12-AC3).
     */
    suspend fun hapusItem(itemId: String, orderId: String): HasilKeranjang = port.transaksi {
        val order = orderTerbuka(orderId) ?: return@transaksi HasilKeranjang.TidakDitemukan
        val item = port.ambilItem(order.id).firstOrNull { it.id == itemId } ?: return@transaksi HasilKeranjang.TidakDitemukan
        if (item.rondeTerkirim) return@transaksi HasilKeranjang.ItemSudahTerkirim
        val t = jam.sekarang()
        port.simpanItem(item.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING))
        hitungUlang(order.id)
        HasilKeranjang.Berhasil(order.id)
    }

    /** Catatan per item, contoh "tanpa es" (R7-AC3). Kosong = hapus catatan. */
    suspend fun ubahCatatan(itemId: String, orderId: String, catatan: String): HasilKeranjang = port.transaksi {
        val order = orderTerbuka(orderId) ?: return@transaksi HasilKeranjang.TidakDitemukan
        val item = port.ambilItem(order.id).firstOrNull { it.id == itemId } ?: return@transaksi HasilKeranjang.TidakDitemukan
        val bersih = catatan.trim().take(BATAS_CATATAN).ifEmpty { null }
        port.simpanItem(item.copy(catatan = bersih, updatedAt = jam.sekarang(), syncStatus = SyncStatus.PENDING))
        HasilKeranjang.Berhasil(order.id)
    }

    /** "Tahan": Order OPEN → HELD dengan label opsional; keranjang aktif jadi kosong (R8-AC1). */
    suspend fun tahan(orderId: String, label: String?): HasilKeranjang = port.transaksi {
        val order = orderTerbuka(orderId) ?: return@transaksi HasilKeranjang.TidakDitemukan
        if (port.ambilItem(order.id).isEmpty()) return@transaksi HasilKeranjang.KeranjangKosong
        val t = jam.sekarang()
        val ditahan = order.copy(
            status = StatusOrder.HELD, label = label?.trim()?.take(BATAS_LABEL)?.ifEmpty { null },
            updatedAt = t, syncStatus = SyncStatus.PENDING,
        )
        port.simpanOrder(ditahan)
        port.antrekanSync(PayloadSync.order(ditahan, t))
        HasilKeranjang.Berhasil(order.id)
    }

    /**
     * "Lanjutkan" transaksi ditahan (R8-AC3). Bila keranjang aktif berisi dan
     * [tahanKeranjangAktif] false, mengembalikan [HasilKeranjang.PerluTahanKeranjangAktif] agar UI
     * menawarkan menahan keranjang aktif dulu. Keranjang aktif yang kosong dibuang (hapus lunak).
     */
    suspend fun lanjutkan(
        heldId: String,
        outletId: String,
        kasirId: String,
        tahanKeranjangAktif: Boolean,
        labelKeranjangAktif: String? = null,
    ): HasilKeranjang = port.transaksi {
        val held = port.ambilOrder(heldId)
        if (held == null || held.status != StatusOrder.HELD || held.deletedAt != null || held.outletId != outletId) {
            return@transaksi HasilKeranjang.TidakDitemukan
        }
        val t = jam.sekarang()
        val aktif = port.keranjangAktif(outletId, kasirId)
        if (aktif != null) {
            val berisi = port.ambilItem(aktif.id).isNotEmpty()
            when {
                berisi && !tahanKeranjangAktif -> return@transaksi HasilKeranjang.PerluTahanKeranjangAktif
                berisi -> tahan(aktif.id, labelKeranjangAktif)
                else -> {
                    val dibuang = aktif.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
                    port.simpanOrder(dibuang)
                    port.antrekanSync(PayloadSync.order(dibuang, t))
                }
            }
        }
        val dilanjutkan = held.copy(status = StatusOrder.OPEN, kasirId = kasirId, updatedAt = t, syncStatus = SyncStatus.PENDING)
        port.simpanOrder(dilanjutkan)
        port.antrekanSync(PayloadSync.order(dilanjutkan, t))
        HasilKeranjang.Berhasil(held.id)
    }

    /**
     * Hapus transaksi ditahan → VOID, tercatat di log audit dengan nama pengguna (R8-AC4).
     * Ditolak ([HasilKeranjang.SudahAdaPembayaran]) bila sudah ada pembayaran efektif, QRIS
     * menunggu, atau perluTinjauBayar; aturan sama dengan [CheckoutUseCase.batalkanBillTerbuka].
     */
    suspend fun hapusDitahan(heldId: String, userId: String): HasilKeranjang = port.transaksi {
        val held = port.ambilOrder(heldId)
        if (held == null || held.status != StatusOrder.HELD) return@transaksi HasilKeranjang.TidakDitemukan
        if (sudahAdaPembayaran(held)) return@transaksi HasilKeranjang.SudahAdaPembayaran
        val t = jam.sekarang()
        val dibatalkan = held.copy(status = StatusOrder.VOID, updatedAt = t, syncStatus = SyncStatus.PENDING)
        port.simpanOrder(dibatalkan)
        port.antrekanSync(PayloadSync.order(dibatalkan, t))
        val nama = port.ambilUser(userId)?.nama
        val log = AuditLog(
            id = idBaru(), outletId = held.outletId, userId = userId, aksi = AksiAudit.HAPUS_HOLD,
            refId = held.id, detail = listOfNotNull(nama?.let { "oleh=$it" }, held.label?.let { "label=$it" })
                .joinToString("; ").ifEmpty { null },
            waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
        HasilKeranjang.Berhasil(held.id)
    }

    /**
     * Pemeriksaan baca-saja sebelum layar menawarkan "Urungkan" (C3): null bila transaksi ditahan
     * boleh dihapus, selain itu alasan penolakannya. [hapusDitahan] tetap memeriksa ulang.
     */
    suspend fun cekHapusDitahan(heldId: String): HasilKeranjang? {
        val held = port.ambilOrder(heldId)
        if (held == null || held.status != StatusOrder.HELD) return HasilKeranjang.TidakDitemukan
        return if (sudahAdaPembayaran(held)) HasilKeranjang.SudahAdaPembayaran else null
    }

    private suspend fun sudahAdaPembayaran(held: Order): Boolean =
        held.perluTinjauBayar || port.ambilPayment(held.id).any {
            (it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null && it.deletedAt == null) ||
                it.status == StatusBayar.PENDING
        }

    /** Hitung ulang subtotal/diskon/total Order dari barisnya (R7-AC5). */
    suspend fun hitungUlang(orderId: String): Order? {
        val order = port.ambilOrder(orderId) ?: return null
        val (kalk, biaya) = port.kalkulatorOutlet(pembangunKalkulator?.invoke(order)?.kalkulator ?: kalkulator, order.outletId)
        val r = kalk.hitung(port.ambilItem(orderId).map { it.keBarisHarga() })
        val baru = order.denganRincian(r, biaya, jam.sekarang())
        port.simpanOrder(baru)
        return baru
    }

    private suspend fun orderTerbuka(orderId: String): Order? =
        port.ambilOrder(orderId)?.takeIf { it.status == StatusOrder.OPEN && it.deletedAt == null }

    /** Pasang/lepas pelanggan di keranjang aktif (T19.1); total dihitung ulang (diskon member). */
    suspend fun aturPelanggan(orderId: String, customerId: String?): Order? = port.transaksi {
        val order = orderTerbuka(orderId) ?: return@transaksi null
        port.simpanOrder(order.copy(customerId = customerId, updatedAt = jam.sekarang()))
        hitungUlang(orderId)
    }

    /** Pasang/lepas voucher di keranjang aktif (T20.4); total dihitung ulang. */
    suspend fun aturVoucher(orderId: String, voucherId: String?): Order? = port.transaksi {
        val order = orderTerbuka(orderId) ?: return@transaksi null
        port.simpanOrder(order.copy(voucherId = voucherId, updatedAt = jam.sekarang()))
        hitungUlang(orderId)
    }

    /** Jumlah poin yang ingin ditukar di transaksi ini (T19.3); 0 = tidak tukar poin. */
    suspend fun aturPoinDitukar(orderId: String, jumlah: Long): Order? = port.transaksi {
        val order = orderTerbuka(orderId) ?: return@transaksi null
        port.simpanOrder(order.copy(poinDitukar = jumlah.coerceAtLeast(0), updatedAt = jam.sekarang()))
        hitungUlang(orderId)
    }

    companion object {
        /** Awalan productId item cepat (R46-AC2); tidak pernah ada di tabel `products`. */
        const val PREFIKS_ITEM_CEPAT = "cepat-"
        const val BATAS_NAMA_CEPAT = 60
        const val QTY_CEPAT_MAKS = 9_999
        const val HARGA_CEPAT_MAKS = 100_000_000L

        fun apakahItemCepat(productId: String) = productId.startsWith(PREFIKS_ITEM_CEPAT)
        const val BATAS_CATATAN = 120
        const val BATAS_LABEL = 40

        /** null = stok cukup; selain itu alasan penolakan (R7-AC4, R19-AC6). */
        fun cekStok(p: Product, qtyDibutuhkan: Int, izinkanStokMinus: Boolean): HasilKeranjang? =
            if (p.lacakStok && !izinkanStokMinus && qtyDibutuhkan > p.stok) {
                HasilKeranjang.StokKurang(p.nama, p.stok.coerceAtLeast(0))
            } else {
                null
            }
    }
}

/** Qty dalam satuan dasar untuk stok (R47-AC2). */
val OrderItem.qtyDasar: Int get() = qty * faktorSatuan.coerceAtLeast(1)

internal fun OrderItem.keBarisHarga() = BarisHarga(productId, hargaSnapshot, qty, diskonItem)
