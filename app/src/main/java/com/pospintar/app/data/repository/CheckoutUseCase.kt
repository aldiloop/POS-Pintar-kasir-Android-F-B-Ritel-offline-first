package com.pospintar.app.data.repository

import com.pospintar.app.data.Peran
import com.pospintar.app.util.HitungPiutang
import com.pospintar.app.data.CicilanPiutang
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.CashMovement
import com.pospintar.app.data.JenisKas
import com.pospintar.app.data.JenisMutasiStok
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RefundManual
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.util.BiayaTambahan
import com.pospintar.app.util.Jam
import com.pospintar.app.util.NomorStrukGenerator
import com.pospintar.app.util.PriceCalculator
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.idBaru
import java.time.ZoneId

/**
 * Guard "harus ada shift terbuka" untuk checkout (T9.7, R9-AC5).
 *
 * Pemeriksaan sudah ada di [CheckoutUseCase.bayarTunai], tetapi dimatikan sampai modul shift
 * (buka/tutup shift) tersedia di T17. **T17.6 wajib mengubah nilai ini menjadi `true`.**
 * T17.6 selesai (Batch 6): guard AKTIF = true.
 */
object GuardShift {
    const val AKTIF: Boolean = true
}

sealed interface HasilCheckout {
    data class Berhasil(val orderId: String, val nomorStruk: String, val kembalian: Long) : HasilCheckout
    data object TidakDitemukan : HasilCheckout
    data object KeranjangKosong : HasilCheckout
    data class UangKurang(val total: Long) : HasilCheckout
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilCheckout
    /** Stok bahan baku resep tidak cukup untuk menu [namaMenu] (sisa dalam [satuan]). */
    data class BahanKurang(val namaBahan: String, val namaMenu: String, val sisa: Double, val satuan: String) : HasilCheckout
    /** Tidak ada shift terbuka untuk kasir (R9-AC5); UI menampilkan pintasan "Buka Shift" (T17). */
    data object TanpaShift : HasilCheckout
    /**
     * Total dihitung ulang saat lunas dan ternyata naik (mis. kuota voucher habis, promo/voucher
     * kedaluwarsa, persen pajak/service outlet berubah selama bill terbuka), sehingga pembayaran
     * yang sudah masuk belum menutupi tagihan (A1). Order tetap OPEN dengan total baru
     * [totalBaru]; [sisa] harus ditagih dulu sebelum transaksi bisa lunas.
     * [kembalianDipakai]: bagian kembalian Payment tunai pelunas yang sudah dipakai menutup
     * kenaikan (lihat parameter `tunaiPenutupId` pada [CheckoutUseCase.tandaiLunas]).
     */
    data class TotalBerubah(val totalBaru: Long, val sisa: Long, val kembalianDipakai: Long = 0) : HasilCheckout
    /**
     * Masa aktivasi APK prod sudah habis (atau jam HP mundur): penjualan baru ditolak
     * SEBELUM ada data yang berubah. Order tetap OPEN tanpa Payment.
     */
    data object MasaAktivasiHabis : HasilCheckout
}

sealed interface HasilVoidRetur {
    data object Berhasil : HasilVoidRetur
    /**
     * Retur berhasil. [tunai] bagian [uangKembali] yang keluar dari laci; sisanya
     * (uangKembali − tunai) dikembalikan lewat metode bayar non-tunai asal (QRIS/kartu/e-wallet).
     */
    data class BerhasilRetur(val uangKembali: Long, val tunai: Long = uangKembali) : HasilVoidRetur
    data object TidakDitemukan : HasilVoidRetur
    data object BukanTransaksiLunas : HasilVoidRetur
    data object AlasanWajib : HasilVoidRetur
    /** Kasir tanpa persetujuan PIN Manager/Owner yang sah (R9-AC6, R25-AC2). */
    data object ButuhPersetujuanManager : HasilVoidRetur
    data object QtyTidakValid : HasilVoidRetur
    /** Void ditolak bila sebagian item sudah diretur; sisa item diselesaikan dengan retur. */
    data object SudahAdaRetur : HasilVoidRetur
    /** Transaksi kasbon yang sudah dicicil tidak bisa di-void (R47-AC1). */
    data object PiutangSudahDicicil : HasilVoidRetur
    /** Tukar barang sejenis tercatat (R48-AC4): tanpa uang kembali. */
    data object BerhasilTukar : HasilVoidRetur
    /** Retur/tukar wajib PIN Pemilik bila pelaku bukan Pemilik (R48-AC4). */
    data object ButuhPinPemilik : HasilVoidRetur
    /** Bill terbuka sudah punya pembayaran (masuk / QRIS menunggu): tidak boleh dibatalkan (M-05). */
    data object SudahAdaPembayaran : HasilVoidRetur
    /**
     * C1: uang tunai pengembalian harus tercatat keluar dari laci, tetapi pelaku tidak punya
     * shift terbuka. Buka shift dulu, lalu ulangi void. Tidak ada data yang berubah.
     */
    data object TanpaShift : HasilVoidRetur
}

/**
 * Checkout tunai, void, dan retur (T9.2, T9.3, T9.5, T9.6, T9.7; R9, R19, R15 tunai).
 *
 * Setiap operasi berjalan di satu [PortKasir.transaksi]: bila satu langkah gagal (exception),
 * tidak ada data setengah jadi (Order tetap OPEN, stok utuh, tanpa Payment/SyncQueue).
 *
 * Catatan Payment tunai: `jumlah` = uang diterima, `kembalian` = uang diterima − total. Nilai
 * bersih masuk laci = jumlah − kembalian (dipakai perhitungan kas seharusnya shift, R26-AC3).
 */
class CheckoutUseCase(
    private val port: PortKasir,
    private val jam: Jam = Jam.SISTEM,
    private val zona: () -> ZoneId = { ZoneId.systemDefault() },
    private val kalkulator: PriceCalculator = PriceCalculator.DASAR,
    private val wajibShiftTerbuka: Boolean = GuardShift.AKTIF,
    /** Kode perangkat 2 karakter bila sync antar perangkat aktif (R9-AC3, R43-AC10); diisi di T10A. */
    private val kodePerangkat: () -> String? = { null },
    /** Pembangun kalkulator dengan promo aktif (T19–T20); null = subtotal saja. */
    private val pembangunKalkulator: (suspend (Order) -> KonteksPromo)? = null,
    /** Efek samping poin/voucher saat lunas/void (T19–T20); null = tidak ada efek CRM. */
    private val kalkulatorTransaksi: KalkulatorTransaksi? = null,
    /** "Buka shift otomatis saat transaksi pertama" (R26-AC7); default mati untuk test/worker lama. */
    private val bukaShiftOtomatis: suspend () -> Boolean = { false },
    /**
     * Masa aktivasi masih memperbolehkan penjualan baru (dipakai [bayarTunai] dan, lewat
     * [penjualanBaruDiizinkan], jalur mulai bayar di PaymentUseCase).
     * [tandaiLunas] sengaja TIDAK dijaga: konfirmasi uang gateway/QRIS yang sudah diterima
     * harus selalu tercatat. Default true untuk test dan flavor demo.
     */
    private val bolehPenjualanBaru: suspend () -> Boolean = { true },
) {
    /** Masa aktivasi masih memperbolehkan penjualan baru? (Demo dan test: selalu true.) */
    suspend fun penjualanBaruDiizinkan(): Boolean = bolehPenjualanBaru()

    /**
     * Shift terbuka kasir; bila belum ada dan [bukaShiftOtomatis] aktif, shift dibuka di transaksi
     * yang sama (R26-AC7). Modal awal = kas akhir tercatat shift terakhir outlet (0 bila belum ada);
     * kasir dapat mengubahnya di layar Shift. Hanya untuk pengguna aktif (bukan "sistem").
     */
    private suspend fun shiftAtauBukaOtomatis(outletId: String, kasirId: String): Shift? {
        port.shiftTerbuka(outletId, kasirId)?.let { return it }
        if (!wajibShiftTerbuka || !bukaShiftOtomatis()) return null
        val kasir = port.ambilUser(kasirId)?.takeIf { it.aktif && it.deletedAt == null } ?: return null
        val t = jam.sekarang()
        val modal = port.shiftTerakhirSelesai(outletId)?.kasAkhirTercatat?.coerceAtLeast(0) ?: 0L
        val shift = Shift(
            id = idBaru(), outletId = outletId, kasirId = kasir.id, mulai = t, modalAwal = modal,
            createdAt = t, updatedAt = t,
        )
        port.tambahShift(shift)
        port.antrekanSync(PayloadSync.shift(shift, t))
        val log = AuditLog(
            id = idBaru(), outletId = outletId, userId = kasir.id, aksi = AksiAudit.BUKA_SHIFT, refId = shift.id,
            detail = "otomatis; modalAwal=$modal", waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
        return shift
    }

    /**
     * Bayar tunai (R15-AC2): ditolak bila uang diterima < total. Dalam satu transaksi: Order
     * PAID + nomor struk, Payment SUCCESS/TUNAI, StockMovement SALE untuk produk ber-`lacakStok`,
     * dan entri SyncQueue untuk semua record yang berubah (R9-AC2).
     */
    suspend fun bayarTunai(
        orderId: String,
        kasirId: String,
        uangDiterima: Long,
        izinkanStokMinus: Boolean,
    ): HasilCheckout {
        // Diperiksa di luar transaksi DB dan sebelum apa pun ditulis.
        if (!bolehPenjualanBaru()) return HasilCheckout.MasaAktivasiHabis
        return bayarTunaiTerjaga(orderId, kasirId, uangDiterima, izinkanStokMinus)
    }

    private suspend fun bayarTunaiTerjaga(
        orderId: String,
        kasirId: String,
        uangDiterima: Long,
        izinkanStokMinus: Boolean,
    ): HasilCheckout = port.transaksi {
        val awal = port.ambilOrder(orderId)
        // perluTinjauBayar: uang gateway sudah diterima → jangan tagih lagi (H-03, M-08).
        if (awal == null || awal.status != StatusOrder.OPEN || awal.deletedAt != null || awal.perluTinjauBayar) {
            return@transaksi HasilCheckout.TidakDitemukan
        }
        val items = port.ambilItem(orderId)
        if (items.isEmpty()) return@transaksi HasilCheckout.KeranjangKosong

        // T9.7/T17.6: guard shift aktif — checkout ditolak bila tidak ada shift terbuka,
        // kecuali buka shift otomatis aktif (R26-AC7).
        val shift = shiftAtauBukaOtomatis(awal.outletId, kasirId)
        if (wajibShiftTerbuka && shift == null) return@transaksi HasilCheckout.TanpaShift

        val r = port.kalkulatorOutlet(pembangunKalkulator?.invoke(awal)?.kalkulator ?: kalkulator, awal.outletId).first
            .hitung(items.map { it.keBarisHarga() })
        if (uangDiterima < r.total) return@transaksi HasilCheckout.UangKurang(r.total)

        // Validasi ulang stok SEBELUM mencatat Payment, agar gagal stok tidak meninggalkan
        // Payment SUCCESS pada Order yang masih OPEN.
        periksaStok(items, izinkanStokMinus)?.let { return@transaksi it }

        val t = jam.sekarang()
        val kembalian = uangDiterima - r.total
        val bayar = Payment(
            id = idBaru(), outletId = awal.outletId, orderId = awal.id, metode = MetodeBayar.CASH,
            jumlah = uangDiterima, kembalian = kembalian, status = StatusBayar.SUCCESS,
            verifikasi = Verifikasi.TUNAI, dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(bayar)
        port.antrekanSync(PayloadSync.payment(bayar, t))

        when (val lunas = tandaiLunas(orderId, kasirId, izinkanStokMinus)) {
            is HasilCheckout.Berhasil -> HasilCheckout.Berhasil(orderId, lunas.nomorStruk, kembalian)
            else -> lunas
        }
    }

    /**
     * Tandai Order lunas (T13.2/T13A.5, dipakai pembayaran campuran): validasi shift + stok,
     * beri nomor struk, Order PAID, StockMovement SALE untuk produk ber-`lacakStok`.
     * Dipanggil SETELAH Payment pelunas dicatat; Payment yang sudah dicatat tidak ditulis
     * ulang di sini. Bila stok tidak cukup, Order tetap OPEN (Payment pelunas tetap tercatat
     * sebagai SUCCESS dan dihitung pada percobaan lunas berikutnya).
     *
     * A1 — total dihitung ulang di sini (promo/member/voucher/poin + service/pajak/pembulatan
     * outlet), jadi bisa berbeda dari total yang tersimpan saat pembayaran dicatat:
     * - Total naik dan Σ Payment SUCCESS efektif (belum dikembalikan, jumlah − kembalian) kurang:
     *   Order TIDAK ditandai PAID. Kolom uang Order disimpan dengan total baru (status tetap OPEN,
     *   tanpa nomor struk, stok tidak dipotong), AuditLog [AksiAudit.TOTAL_BERUBAH] dicatat, dan
     *   hasilnya [HasilCheckout.TotalBerubah] agar kasir menagih sisanya. Tidak melempar exception
     *   supaya simpanan ini ikut ter-commit bersama Payment pemanggil.
     * - [izinkanSisaPiutang] = true (hanya kasbon): sisa setelah hitung ulang menjadi piutang,
     *   jadi Order tetap boleh PAID.
     * - Total turun sehingga pembayaran berlebih: Order tetap PAID (barang diserahkan, Payment
     *   tidak diubah sehingga uang tetap tercatat), tetapi AuditLog [AksiAudit.LEBIH_BAYAR] dicatat
     *   agar Owner/Manager dapat melihat dan mengembalikan kelebihannya secara manual.
     * - [tunaiPenutupId] (hanya bayar tunai sebagian): id Payment tunai pelunas yang kembaliannya
     *   dihitung dari sisa lama. Bila total naik, kembalian itu dipakai dulu (maks. sebesar
     *   kenaikan) sebelum memutuskan kurang/lunas; Payment ditulis ulang dengan `updatedAt` lebih
     *   besar. Hanya satu AuditLog [AksiAudit.TOTAL_BERUBAH] dicatat (dengan `kembalianDipakai`),
     *   baik Order jadi PAID maupun tetap OPEN.
     */
    suspend fun tandaiLunas(
        orderId: String,
        kasirId: String,
        izinkanStokMinus: Boolean,
        izinkanSisaPiutang: Boolean = false,
        tunaiPenutupId: String? = null,
    ): HasilCheckout =
        port.transaksi {
            val awal = port.ambilOrder(orderId)
            if (awal == null || awal.status != StatusOrder.OPEN || awal.deletedAt != null) {
                return@transaksi HasilCheckout.TidakDitemukan
            }
            val items = port.ambilItem(orderId)
            if (items.isEmpty()) return@transaksi HasilCheckout.KeranjangKosong
            val shift = shiftAtauBukaOtomatis(awal.outletId, kasirId)
            if (wajibShiftTerbuka && shift == null) return@transaksi HasilCheckout.TanpaShift
            periksaStok(items, izinkanStokMinus)?.let { return@transaksi it }

            val outlet = port.ambilOutlet(awal.outletId) ?: return@transaksi HasilCheckout.TidakDitemukan
            val t = jam.sekarang()
            val konteks = pembangunKalkulator?.invoke(awal)
                ?: KonteksPromo(kalkulator, com.pospintar.app.util.LangkahPoin(0, 100, 50), 10_000L)
            // Service/pajak outlet (R45) dibekukan di Order saat lunas.
            val biaya = BiayaOutlet(BiayaTambahan.aman(outlet.servicePersen, outlet.pajakPersen, outlet.pembulatan), outlet.jenisPajak)
            val r = konteks.kalkulator.denganBiaya(biaya.biaya).hitung(items.map { it.keBarisHarga() })

            // A1: cek pembayaran terhadap total hasil hitung ulang SEBELUM nomor struk dipakai.
            val efektif = port.ambilPayment(orderId)
                .filter { it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null }
            val dibayarAwal = efektif.sumOf { it.jumlah - it.kembalian }
            var dibayar = dibayarAwal
            // A1 (review): total naik → kembalian Payment tunai pelunas dipakai dulu menutup kenaikan.
            var kembalianDipakai = 0L
            val penutup = efektif.firstOrNull { it.id == tunaiPenutupId && it.metode == MetodeBayar.CASH && it.kembalian > 0 }
            if (penutup != null && dibayar < r.total && !izinkanSisaPiutang) {
                kembalianDipakai = minOf(penutup.kembalian, r.total - dibayar)
                // updatedAt harus lebih besar dari versi yang sudah antre: last-write-wins
                // (ConflictResolver) mempertahankan versi lama bila updatedAt sama.
                val tp = maxOf(t, penutup.updatedAt + 1)
                val disesuaikan = penutup.copy(
                    kembalian = penutup.kembalian - kembalianDipakai, updatedAt = tp, syncStatus = SyncStatus.PENDING,
                )
                port.simpanPayment(disesuaikan)
                port.antrekanSync(PayloadSync.payment(disesuaikan, tp))
                dibayar += kembalianDipakai
            }
            val detailTotalBerubah = "totalLama=${awal.total}; totalBaru=${r.total}; dibayar=$dibayarAwal" +
                if (kembalianDipakai > 0) "; kembalianDipakai=$kembalianDipakai" else ""
            if (dibayar < r.total && !izinkanSisaPiutang) {
                val terbuka = awal.denganRincian(r, biaya, t)
                port.simpanOrder(terbuka)
                port.antrekanSync(PayloadSync.order(terbuka, t))
                catatAuditUang(terbuka, kasirId, AksiAudit.TOTAL_BERUBAH, detailTotalBerubah, t)
                return@transaksi HasilCheckout.TotalBerubah(r.total, r.total - dibayar, kembalianDipakai)
            }

            val tanggal = TanggalFormatter.keTanggalLokal(t, zona())
            val kp = kodePerangkat()
            val prefiks = NomorStrukGenerator.prefiks(outlet.kodeStruk, tanggal, kp)
            val nomor = NomorStrukGenerator.berikutnya(
                outlet.kodeStruk, tanggal, port.nomorStrukTerakhir(outlet.id, prefiks), kp,
            )
            val order = awal.denganRincian(r, biaya, t).copy(
                status = StatusOrder.PAID, nomorStruk = nomor, kasirId = kasirId, shiftId = shift?.id,
                dibayarPada = t,
            )
            port.simpanOrder(order)
            port.antrekanSync(PayloadSync.order(order, t))
            if (dibayar > r.total) {
                catatAuditUang(
                    order, kasirId, AksiAudit.LEBIH_BAYAR,
                    "lebih=${dibayar - r.total}; totalBaru=${r.total}; dibayar=$dibayar", t,
                )
            }
            // Kenaikan tertutup penuh oleh kembalian: satu jejak audit pada Order yang sudah PAID
            // (tanpa snapshot OPEN sementara), agar pengurangan kembalian tetap terlihat.
            if (kembalianDipakai > 0) catatAuditUang(order, kasirId, AksiAudit.TOTAL_BERUBAH, detailTotalBerubah, t)

            val produk = items.map { it.productId }.distinct().associateWith { port.ambilProduk(it) }
            for (item in items) {
                port.antrekanSync(PayloadSync.item(item, t))
                val p = produk[item.productId] ?: continue
                if (!p.lacakStok) continue // R19-AC6
                val m = StockMovement(
                    id = idBaru(), outletId = order.outletId, productId = p.id, jenis = JenisMutasiStok.SALE,
                    qty = -item.qtyDasar, refId = order.id, catatan = nomor, userId = kasirId, createdAt = t, updatedAt = t,
                )
                port.tambahMutasi(m)
                // Satuan besar (dus) memotong stok dalam satuan dasar (R47-AC2).
                port.ubahStok(p.id, -item.qtyDasar, t)
                port.antrekanSync(PayloadSync.mutasi(m, t))
            }
            // Poin pelanggan (R28) dan kuota voucher (R31) dalam transaksi yang sama (T19/T20).
            // Poin diperoleh dari tagihan sebelum service/pajak (R45).
            kalkulatorTransaksi?.terapkanEfekLunas(port, order, r.totalSebelumBiaya, konteks, t)
            // Stok bahan baku resep: kurangi stok bahan sesuai porsi terjual (menu saja).
            kurangiStokBahan(items, t)
            HasilCheckout.Berhasil(order.id, nomor, 0)
        }

    /** AuditLog selisih uang saat lunas (A1: TOTAL_BERUBAH / LEBIH_BAYAR) + antrean sync. */
    private suspend fun catatAuditUang(order: Order, userId: String, aksi: String, detail: String, t: Long) {
        val log = AuditLog(
            id = idBaru(), outletId = order.outletId, userId = userId, aksi = aksi, refId = order.id,
            detail = detail, waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
    }

    /**
     * Kurangi stok bahan baku resep untuk item terjual. Dipanggil sekali di [tandaiLunas]
     * (dipakai bayar tunai, QRIS, dan konfirmasi manual) sehingga semua jalur bayar sama.
     */
    private suspend fun kurangiStokBahan(items: List<OrderItem>, t: Long) {
        for ((pid, qty) in items.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.qtyDasar } }) {
            if (qty == 0) continue
            for (r in port.ambilResep(pid)) {
                port.ubahStokBahan(r.bahanId, -qty * r.qtyPerPorsi, t)
            }
        }
    }

    /** Validasi stok semua item + stok bahan baku resep; null bila cukup. */
    private suspend fun periksaStok(items: List<com.pospintar.app.data.OrderItem>, izinkanStokMinus: Boolean): HasilCheckout? {
        val produk = items.map { it.productId }.distinct().associateWith { port.ambilProduk(it) }
        for ((pid, qty) in items.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.qtyDasar } }) {
            val p = produk[pid] ?: continue
            KeranjangUseCase.cekStok(p, qty, izinkanStokMinus)?.let {
                val s = it as HasilKeranjang.StokKurang
                return HasilCheckout.StokKurang(s.namaProduk, s.sisa)
            }
        }
        // Validasi stok bahan baku resep (menu): agregasi per bahan dari semua item.
        // Mengikuti pola stok produk: bila izinkanStokMinus aktif, bahan boleh minus.
        if (!izinkanStokMinus) {
            val butuh = mutableMapOf<String, Double>()
            val menuPerBahan = mutableMapOf<String, String>()
            for ((pid, qty) in items.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.qtyDasar } }) {
                val p = produk[pid] ?: continue
                if (p.tipe != TipeProduk.MENU) continue
                for (r in port.ambilResep(pid)) {
                    butuh[r.bahanId] = (butuh[r.bahanId] ?: 0.0) + qty * r.qtyPerPorsi
                    menuPerBahan.putIfAbsent(r.bahanId, p.nama)
                }
            }
            for ((bahanId, perlu) in butuh) {
                val b = port.ambilBahan(bahanId) ?: continue
                if (b.stok + 1e-9 < perlu) {
                    return HasilCheckout.BahanKurang(b.nama, menuPerBahan[bahanId].orEmpty(), b.stok, b.satuan)
                }
            }
        }
        return null
    }

    /**
     * Void transaksi PAID (R9-AC6): hanya Owner/Manager, atau kasir dengan persetujuan PIN
     * Manager/Owner ([penyetujuId] dari dialog T5.7). Stok dikembalikan (RETURN), alasan dicatat
     * di Order dan AuditLog. C1: uang tunai bersih yang sudah diterima dicatat keluar dari laci
     * shift pelaku (CashMovement OUT, refId = Order); bagian non-tunai dicatat di detail AuditLog
     * untuk dikembalikan di luar aplikasi. Ditolak [HasilVoidRetur.TanpaShift] bila ada uang tunai
     * yang harus keluar tetapi pelaku belum membuka shift.
     */
    /**
     * M-05 — batalkan bill yang BELUM dibayar (status OPEN, mis. bill meja salah input).
     * Wewenang sama dengan void (Kasir butuh PIN Manager/Owner), alasan wajib, tercatat di
     * AuditLog VOID_TRANSAKSI. Stok tidak berubah karena stok baru dipotong saat lunas.
     * Ditolak bila sudah ada pembayaran masuk atau QRIS yang masih menunggu, atau bill sedang
     * ditinjau (uang gateway sudah diterima) — selesaikan lewat tinjauan pembayaran.
     */
    suspend fun batalkanBillTerbuka(orderId: String, pelakuId: String, penyetujuId: String?, alasan: String): HasilVoidRetur =
        port.transaksi {
            val bersih = alasan.trim()
            if (bersih.isEmpty()) return@transaksi HasilVoidRetur.AlasanWajib
            val order = port.ambilOrder(orderId)
            if (order == null || order.deletedAt != null) return@transaksi HasilVoidRetur.TidakDitemukan
            if (order.status != StatusOrder.OPEN) return@transaksi HasilVoidRetur.TidakDitemukan
            val penyetuju = periksaWewenang(pelakuId, penyetujuId) ?: return@transaksi HasilVoidRetur.ButuhPersetujuanManager
            val adaBayar = order.perluTinjauBayar || port.ambilPayment(orderId).any {
                (it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null) || it.status == StatusBayar.PENDING
            }
            if (adaBayar) return@transaksi HasilVoidRetur.SudahAdaPembayaran
            val t = jam.sekarang()
            val batal = order.copy(status = StatusOrder.VOID, alasanVoid = bersih, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanOrder(batal)
            port.antrekanSync(PayloadSync.order(batal, t))
            catatAudit(batal, pelakuId, penyetuju, AksiAudit.VOID_TRANSAKSI, bersih, "bill terbuka", t)
            HasilVoidRetur.Berhasil
        }

    suspend fun void(orderId: String, pelakuId: String, penyetujuId: String?, alasan: String): HasilVoidRetur =
        port.transaksi {
            val bersih = alasan.trim()
            if (bersih.isEmpty()) return@transaksi HasilVoidRetur.AlasanWajib
            val order = port.ambilOrder(orderId) ?: return@transaksi HasilVoidRetur.TidakDitemukan
            if (order.status != StatusOrder.PAID) return@transaksi HasilVoidRetur.BukanTransaksiLunas
            val penyetuju = periksaWewenang(pelakuId, penyetujuId) ?: return@transaksi HasilVoidRetur.ButuhPersetujuanManager
            val items = port.ambilItem(order.id)
            if (items.any { it.qtyRetur > 0 }) return@transaksi HasilVoidRetur.SudahAdaRetur
            // Kasbon (R47-AC1): void membatalkan piutang; bila sudah dicicil, uang cicilan harus
            // dikembalikan manual dulu, jadi void ditolak.
            val piutang = port.piutangOrder(order.id)?.takeIf { it.dibatalkanPada == null }
            if (piutang != null && port.jumlahCicilan(piutang.id) > 0) return@transaksi HasilVoidRetur.PiutangSudahDicicil

            // C1: uang yang sudah diterima (Payment efektif) dikembalikan ke pelanggan. Bagian
            // tunai keluar dari laci shift pelaku sebagai CashMovement OUT (refId = Order), sama
            // seperti retur, sehingga ShiftDao.returShift menguranginya dari kas seharusnya.
            // Payment TIDAK ditandai dikembalikanPada (penanda itu milik alur refund gateway) agar
            // uang tidak dikurangkan dua kali dan riwayat shift penerima uang tetap utuh.
            val efektif = port.ambilPayment(order.id)
                .filter { it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null && it.deletedAt == null }
            val tunaiKembali = efektif.filter { it.metode == MetodeBayar.CASH }
                .sumOf { it.jumlah - it.kembalian }.coerceAtLeast(0)
            val nonTunaiKembali = efektif.filter { it.metode != MetodeBayar.CASH }
                .sumOf { it.jumlah - it.kembalian }.coerceAtLeast(0)
            // Shift tidak dibuka otomatis: R26-AC7 hanya berlaku saat pembayaran dilunasi.
            val shiftPelaku = if (tunaiKembali > 0) port.shiftTerbuka(order.outletId, pelakuId) else null
            if (tunaiKembali > 0 && wajibShiftTerbuka && shiftPelaku == null) return@transaksi HasilVoidRetur.TanpaShift

            val t = jam.sekarang()
            piutang?.let { port.simpanPiutang(it.copy(sisaHutang = 0, dibatalkanPada = t, updatedAt = t)) }
            for (item in items) {
                // Kembalikan stok bahan baku resep untuk porsi yang di-void.
                for (r in port.ambilResep(item.productId)) {
                    port.ubahStokBahan(r.bahanId, item.qtyDasar * r.qtyPerPorsi, t)
                }
                val p = port.ambilProduk(item.productId) ?: continue
                if (!p.lacakStok) continue
                val m = StockMovement(
                    id = idBaru(), outletId = order.outletId, productId = p.id, jenis = JenisMutasiStok.RETURN,
                    qty = item.qtyDasar, refId = order.id, catatan = "VOID ${order.nomorStruk.orEmpty()}".trim(),
                    userId = pelakuId, createdAt = t, updatedAt = t,
                )
                port.tambahMutasi(m)
                port.ubahStok(p.id, item.qtyDasar, t)
                port.antrekanSync(PayloadSync.mutasi(m, t))
            }
            val baru = order.copy(status = StatusOrder.VOID, alasanVoid = bersih, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanOrder(baru)
            port.antrekanSync(PayloadSync.order(baru, t))
            // Pembalikan poin dan kuota voucher (R28-AC5, R31-AC4) dalam transaksi yang sama.
            kalkulatorTransaksi?.batalkanEfekLunas(port, order, t)
            if (tunaiKembali > 0) {
                // Alasan berawalan "Void " (bukan "Retur "): laporan retur/omzet tidak ikut
                // menghitungnya karena Order VOID sudah tidak masuk omzet.
                val kas = CashMovement(
                    id = idBaru(), outletId = order.outletId, shiftId = shiftPelaku?.id, jenis = JenisKas.OUT,
                    jumlah = tunaiKembali, alasan = "Void ${order.nomorStruk.orEmpty()}: $bersih".take(160),
                    refId = order.id, userId = pelakuId, createdAt = t, updatedAt = t,
                )
                port.tambahKas(kas)
                port.antrekanSync(PayloadSync.kas(kas, t))
            }
            catatAudit(
                order, pelakuId, penyetuju, AksiAudit.VOID_TRANSAKSI, bersih,
                "uangKembaliTunai=$tunaiKembali; uangKembaliNonTunai=$nonTunaiKembali", t,
            )
            HasilVoidRetur.Berhasil
        }

    /**
     * Retur sebagian item dari transaksi PAID (R9-AC7, R19-AC1). [qtyPerItem]: id OrderItem →
     * qty yang diretur (≤ qty − qtyRetur). Stok bertambah (RETURN) untuk produk ber-`lacakStok`,
     * uang kembali dicatat sebagai kas keluar (CashMovement OUT, refId = Order). Uang kembali
     * dihitung proporsional terhadap total transaksi agar diskon ikut diperhitungkan, lalu dibagi
     * sesuai metode bayar asal ([bagiUangKembali]): bagian tunai masuk shift terbuka pelaku
     * (ditolak [HasilVoidRetur.TanpaShift] bila tidak ada), bagian non-tunai tanpa shift.
     */
    suspend fun retur(
        orderId: String,
        pelakuId: String,
        penyetujuId: String?,
        qtyPerItem: Map<String, Int>,
        alasan: String,
    ): HasilVoidRetur = port.transaksi {
        val bersih = alasan.trim()
        if (bersih.isEmpty()) return@transaksi HasilVoidRetur.AlasanWajib
        val order = port.ambilOrder(orderId) ?: return@transaksi HasilVoidRetur.TidakDitemukan
        if (order.status != StatusOrder.PAID) return@transaksi HasilVoidRetur.BukanTransaksiLunas
        val penyetuju = periksaPemilik(pelakuId, penyetujuId) ?: return@transaksi HasilVoidRetur.ButuhPinPemilik

        val items = port.ambilItem(order.id).associateBy { it.id }
        val dipilih = qtyPerItem.filterValues { it != 0 }
        if (dipilih.isEmpty()) return@transaksi HasilVoidRetur.QtyTidakValid
        for ((id, q) in dipilih) {
            val item = items[id] ?: return@transaksi HasilVoidRetur.QtyTidakValid
            if (q < 0 || q > item.qty - item.qtyRetur) return@transaksi HasilVoidRetur.QtyTidakValid
        }

        // C2: hitung semua nominal dulu tanpa menulis apa pun, agar penolakan TanpaShift tidak
        // meninggalkan perubahan item/stok/piutang setengah jalan.
        var nilaiRetur = 0L
        for ((id, q) in dipilih) {
            val item = items.getValue(id)
            nilaiRetur += item.hargaSnapshot * q - item.diskonItem * q / item.qty
        }
        val nilaiKembali = PriceCalculator.proporsi(nilaiRetur, order.total, order.subtotal)
        // Kasbon (R47-AC1): nilai retur memotong sisa piutang dulu; hanya kelebihannya yang
        // dikembalikan (barang yang belum dibayar tidak boleh menghasilkan uang kembali).
        val piutangOrder = port.piutangOrder(order.id)?.takeIf { it.dibatalkanPada == null }
        val piutang = piutangOrder?.takeIf { it.sisaHutang > 0 }
        val (potongPiutang, uangKembali) = if (piutang == null) 0L to nilaiKembali else HitungPiutang.potongRetur(piutang.sisaHutang, nilaiKembali)
        // C2: uang kembali dibagi sesuai metode bayar asal. Hanya bagian tunai yang keluar dari
        // laci shift pelaku; bagian non-tunai dikembalikan lewat QRIS/kartu/e-wallet. Cicilan
        // kasbon (juga yang sudah lunas) ikut dihitung karena uangnya masuk lewat CicilanPiutang.
        val cicilan = piutangOrder?.let { port.ambilCicilan(it.id) }.orEmpty()
        val (tunai, nonTunai) = bagiUangKembali(uangKembali, port.ambilPayment(order.id), cicilan)
        // Shift tidak dibuka otomatis: R26-AC7 hanya berlaku saat pembayaran dilunasi.
        val shiftPelaku = if (tunai > 0) port.shiftTerbuka(order.outletId, pelakuId) else null
        if (tunai > 0 && wajibShiftTerbuka && shiftPelaku == null) return@transaksi HasilVoidRetur.TanpaShift

        val t = jam.sekarang()
        for ((id, q) in dipilih) {
            val item = items.getValue(id)
            val baru = item.copy(qtyRetur = item.qtyRetur + q, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanItem(baru)
            port.antrekanSync(PayloadSync.item(baru, t))
            // Kembalikan stok bahan baku resep untuk porsi yang diretur.
            val qDasar = q * item.faktorSatuan.coerceAtLeast(1)
            for (r in port.ambilResep(item.productId)) {
                port.ubahStokBahan(r.bahanId, qDasar * r.qtyPerPorsi, t)
            }
            val p = port.ambilProduk(item.productId) ?: continue
            if (!p.lacakStok) continue
            val m = StockMovement(
                id = idBaru(), outletId = order.outletId, productId = p.id, jenis = JenisMutasiStok.RETURN,
                qty = qDasar, refId = order.id, catatan = bersih, userId = pelakuId, createdAt = t, updatedAt = t,
            )
            port.tambahMutasi(m)
            port.ubahStok(p.id, qDasar, t)
            port.antrekanSync(PayloadSync.mutasi(m, t))
        }
        if (piutang != null && potongPiutang > 0) {
            val sisa = piutang.sisaHutang - potongPiutang
            port.simpanPiutang(piutang.copy(sisaHutang = sisa, lunasPada = if (sisa == 0L) t else null, updatedAt = t))
            port.tambahCicilan(
                CicilanPiutang(
                    id = idBaru(), outletId = order.outletId, piutangId = piutang.id, jumlah = potongPiutang,
                    tunai = false, catatan = "$CATATAN_POTONG_RETUR$bersih".take(80), userId = pelakuId, createdAt = t,
                )
            )
        }
        if (tunai > 0) {
            // Uang tunai keluar dari laci shift pelaku (ShiftDao.returShift menguranginya).
            val kas = CashMovement(
                id = idBaru(), outletId = order.outletId, shiftId = shiftPelaku?.id, jenis = JenisKas.OUT,
                jumlah = tunai, alasan = "Retur ${order.nomorStruk.orEmpty()}: $bersih".take(160),
                refId = order.id, userId = pelakuId, createdAt = t, updatedAt = t,
            )
            port.tambahKas(kas)
            port.antrekanSync(PayloadSync.kas(kas, t))
        }
        if (nonTunai > 0) {
            // Tanpa shift: tidak mengurangi kas laci, tetapi alasan berawalan "Retur " agar laporan
            // retur/omzet (R22) dan arus kas (R23) tetap menghitung seluruh uang kembali.
            val kas = CashMovement(
                id = idBaru(), outletId = order.outletId, shiftId = null, jenis = JenisKas.OUT,
                jumlah = nonTunai, alasan = "Retur ${order.nomorStruk.orEmpty()} non-tunai: $bersih".take(160),
                refId = order.id, userId = pelakuId, createdAt = t, updatedAt = t,
            )
            port.tambahKas(kas)
            port.antrekanSync(PayloadSync.kas(kas, t))
        }
        val o2 = order.copy(updatedAt = t, syncStatus = SyncStatus.PENDING)
        port.simpanOrder(o2)
        port.antrekanSync(PayloadSync.order(o2, t))
        catatAudit(
            order, pelakuId, penyetuju, AksiAudit.RETUR, bersih,
            "uangKembali=$uangKembali; tunai=$tunai; nonTunai=$nonTunai; potongPiutang=$potongPiutang", t,
        )
        HasilVoidRetur.BerhasilRetur(uangKembali, tunai)
    }

    /**
     * Mengembalikan id penyetuju (string kosong bila pelaku sendiri berwenang), atau null bila
     * tidak berwenang. Persetujuan hanya sah dari Owner/Manager aktif, bukan dari pelaku kasir.
     */
    /**
     * Retur/tukar (R48-AC4): Pemilik sendiri, atau persetujuan PIN Pemilik aktif. Mengembalikan
     * id penyetuju ("" bila pelaku Pemilik) atau null bila tidak sah.
     */
    private suspend fun periksaPemilik(pelakuId: String, penyetujuId: String?): String? {
        val pelaku = port.ambilUser(pelakuId)?.takeIf { it.aktif && it.deletedAt == null } ?: return null
        if (pelaku.peran == Peran.OWNER) return ""
        val id = penyetujuId ?: return null
        val penyetuju = port.ambilUser(id)?.takeIf { it.aktif && it.deletedAt == null } ?: return null
        return if (penyetuju.peran == Peran.OWNER) penyetuju.id else null
    }

    /**
     * Tukar barang sejenis (R48-AC4): pelanggan mengembalikan barang rusak/cacat dan menerima
     * barang yang sama. Uang dan penjualan tidak berubah; barang pengganti keluar dari stok
     * (ADJUSTMENT −qty) karena barang kembalian tidak layak jual. Wajib PIN Pemilik.
     */
    suspend fun tukar(
        orderId: String,
        pelakuId: String,
        penyetujuId: String?,
        qtyPerItem: Map<String, Int>,
        alasan: String,
    ): HasilVoidRetur = port.transaksi {
        val bersih = alasan.trim()
        if (bersih.isEmpty()) return@transaksi HasilVoidRetur.AlasanWajib
        val order = port.ambilOrder(orderId) ?: return@transaksi HasilVoidRetur.TidakDitemukan
        if (order.status != StatusOrder.PAID) return@transaksi HasilVoidRetur.BukanTransaksiLunas
        val penyetuju = periksaPemilik(pelakuId, penyetujuId) ?: return@transaksi HasilVoidRetur.ButuhPinPemilik
        val items = port.ambilItem(order.id).associateBy { it.id }
        val dipilih = qtyPerItem.filterValues { it != 0 }
        if (dipilih.isEmpty()) return@transaksi HasilVoidRetur.QtyTidakValid
        for ((id, q) in dipilih) {
            val item = items[id] ?: return@transaksi HasilVoidRetur.QtyTidakValid
            if (q < 0 || q > item.qty - item.qtyRetur) return@transaksi HasilVoidRetur.QtyTidakValid
        }
        val t = jam.sekarang()
        val rincian = StringBuilder()
        for ((id, q) in dipilih) {
            val item = items.getValue(id)
            rincian.append(item.namaSnapshot).append(" x").append(q).append("; ")
            val p = port.ambilProduk(item.productId) ?: continue
            if (!p.lacakStok) continue
            val qDasar = q * item.faktorSatuan.coerceAtLeast(1)
            val m = StockMovement(
                id = idBaru(), outletId = order.outletId, productId = p.id, jenis = JenisMutasiStok.ADJUSTMENT,
                qty = -qDasar, refId = order.id, catatan = "Tukar ${order.nomorStruk.orEmpty()}: $bersih".take(120),
                userId = pelakuId, createdAt = t, updatedAt = t,
            )
            port.tambahMutasi(m)
            port.ubahStok(p.id, -qDasar, t)
            port.antrekanSync(PayloadSync.mutasi(m, t))
        }
        catatAudit(order, pelakuId, penyetuju, AksiAudit.TUKAR_BARANG, bersih, rincian.toString().trim().take(200), t)
        HasilVoidRetur.BerhasilTukar
    }

    private suspend fun periksaWewenang(pelakuId: String, penyetujuId: String?): String? {
        val pelaku = port.ambilUser(pelakuId)?.takeIf { it.aktif && it.deletedAt == null } ?: return null
        if (RoleGuard.boleh(pelaku.peran, Permission.VOID_RETUR)) return ""
        val id = penyetujuId ?: return null
        val penyetuju = port.ambilUser(id)?.takeIf { it.aktif && it.deletedAt == null } ?: return null
        return if (RoleGuard.bolehMenyetujui(penyetuju.peran)) penyetuju.id else null
    }

    /**
     * Menandai refund non-tunai (QRIS statis/kartu/e-wallet) sudah dikembalikan manual ke
     * pelanggan. Hanya Owner/Manager ([Permission.TANDAI_CEK_MUTASI]) karena POS tidak punya rel
     * refund QRIS. Audit VERIFIKASI_REFUND append-only menyimpan total non-tunai terverifikasi.
     */
    suspend fun tandaiRefundTerverifikasi(orderId: String, pelakuId: String): HasilVoidRetur = port.transaksi {
        val order = port.ambilOrder(orderId) ?: return@transaksi HasilVoidRetur.TidakDitemukan
        val pelaku = port.ambilUser(pelakuId)?.takeIf { it.aktif && it.deletedAt == null }
            ?: return@transaksi HasilVoidRetur.ButuhPersetujuanManager
        if (!RoleGuard.boleh(pelaku.peran, Permission.TANDAI_CEK_MUTASI)) {
            return@transaksi HasilVoidRetur.ButuhPersetujuanManager
        }
        val logs = port.ambilAuditRef(order.id)
        if (RefundManual.terverifikasi(logs)) return@transaksi HasilVoidRetur.Berhasil
        val total = RefundManual.totalNonTunai(logs)
        if (total <= 0) return@transaksi HasilVoidRetur.TidakDitemukan
        val t = jam.sekarang()
        catatAudit(
            order, pelakuId, "", AksiAudit.VERIFIKASI_REFUND,
            "Refund non-tunai dikembalikan manual", "nonTunaiTerverifikasi=$total", t,
        )
        HasilVoidRetur.Berhasil
    }

    private suspend fun catatAudit(
        order: Order,
        pelakuId: String,
        penyetuju: String,
        aksi: String,
        alasan: String,
        tambahan: String?,
        t: Long,
    ) {
        val detail = listOfNotNull(
            order.nomorStruk?.let { "struk=$it" },
            penyetuju.takeIf { it.isNotEmpty() }?.let { "disetujuiOleh=$it" },
            tambahan,
        ).joinToString("; ")
        val log = AuditLog(
            id = idBaru(), outletId = order.outletId, userId = pelakuId, aksi = aksi, refId = order.id,
            alasan = alasan, detail = detail.ifEmpty { null }, waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
    }

    companion object {
        /**
         * Awalan catatan [CicilanPiutang] yang ditulis [retur] saat nilai retur memotong sisa
         * piutang. Baris itu bukan uang yang diterima, jadi [bagiUangKembali] mengabaikannya.
         */
        internal const val CATATAN_POTONG_RETUR = "Retur: "

        /**
         * C2: bagi [uangKembali] retur menjadi (tunai, nonTunai) sebanding dengan uang yang
         * benar-benar diterima untuk Order: pembayaran efektif (SUCCESS, belum dikembalikan,
         * tidak dihapus) ditambah cicilan kasbon ([cicilan], menurut penanda `tunai`), tanpa
         * baris potongan retur ([CATATAN_POTONG_RETUR]). Bagian tunai dibulatkan ke bawah,
         * sehingga tunai + nonTunai selalu = uangKembali. Tanpa uang diterima sama sekali
         * seluruhnya dianggap tunai, sama seperti sebelumnya.
         */
        internal fun bagiUangKembali(
            uangKembali: Long,
            payments: List<Payment>,
            cicilan: List<CicilanPiutang> = emptyList(),
        ): Pair<Long, Long> {
            if (uangKembali <= 0) return 0L to 0L
            val efektif = payments.filter { it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null && it.deletedAt == null }
            val diterima = cicilan.filter { it.jumlah > 0 && !(!it.tunai && it.catatan.orEmpty().startsWith(CATATAN_POTONG_RETUR)) }
            val semua = efektif.sumOf { (it.jumlah - it.kembalian).coerceAtLeast(0) } + diterima.sumOf { it.jumlah }
            if (semua <= 0) return uangKembali to 0L
            val tunaiBersih = efektif.filter { it.metode == MetodeBayar.CASH }
                .sumOf { (it.jumlah - it.kembalian).coerceAtLeast(0) } + diterima.filter { it.tunai }.sumOf { it.jumlah }
            val tunai = (java.math.BigInteger.valueOf(uangKembali) * java.math.BigInteger.valueOf(tunaiBersih) /
                java.math.BigInteger.valueOf(semua)).toLong().coerceIn(0, uangKembali)
            return tunai to (uangKembali - tunai)
        }
    }
}
