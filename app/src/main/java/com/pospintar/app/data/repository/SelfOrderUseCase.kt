package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Order
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StatusVerifikasi
import com.pospintar.app.data.SumberPesanan
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.selforder.AturanSelfOrder
import com.pospintar.app.selforder.NomorAntrean
import com.pospintar.app.util.Jam
import com.pospintar.app.util.idBaru
import java.time.Instant
import java.time.ZoneId

sealed interface HasilBuatPesanan {
    data class Berhasil(val order: Order) : HasilBuatPesanan
    /** Tablet ini masih punya QR aktif (satu QR aktif per tablet): tampilkan pesanan itu. */
    data class MasihAdaQrAktif(val order: Order) : HasilBuatPesanan
    data object KeranjangKosong : HasilBuatPesanan
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilBuatPesanan
    data object MasaAktivasiHabis : HasilBuatPesanan
}

sealed interface HasilKonfirmasiPesanan {
    data class Berhasil(val nomorStruk: String) : HasilKonfirmasiPesanan
    data object TidakDitemukan : HasilKonfirmasiPesanan
    /** Status tidak bisa diubah ke PAID (sudah lunas / dibatalkan). */
    data object StatusTidakSah : HasilKonfirmasiPesanan
    data object TanpaWewenang : HasilKonfirmasiPesanan
    data object ButuhPersetujuanManager : HasilKonfirmasiPesanan
    data object TanpaShift : HasilKonfirmasiPesanan
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilKonfirmasiPesanan
    data class BahanKurang(val namaBahan: String, val namaMenu: String) : HasilKonfirmasiPesanan
    /** Total dihitung ulang berbeda dari nominal QR (mis. promo berubah). */
    data class TotalBerubah(val totalBaru: Long) : HasilKonfirmasiPesanan
    /**
     * Uang sudah dicatat masuk, tetapi penjualan belum bisa diselesaikan (stok/bahan kurang, total
     * naik). Order ditandai perluTinjauBayar → Cek Mutasi "Pembayaran perlu ditinjau": Owner/Manager
     * memilih lanjutkan penjualan atau uang dikembalikan (jalur yang sama dengan QRIS gateway, H-03).
     */
    data class PerluTinjau(val alasan: String) : HasilKonfirmasiPesanan
}

/** Dilempar di dalam transaksi agar konfirmasi yang gagal di tandaiLunas dibatalkan seluruhnya. */
private class KonfirmasiGagal(val hasil: HasilKonfirmasiPesanan) : Exception()

/**
 * Mode self-order tablet (bagian 4). Murni terhadap [PortKasir] sehingga dapat diuji di JVM.
 *
 * - Keranjang tablet = Order OPEN milik kasir semu [kasirKiosk] (memakai [KeranjangUseCase] yang
 *   sama dengan kasir: harga snapshot, tier, modifier, promo, cek stok).
 * - [buatPesanan]: OPEN → AWAITING_PAYMENT + nomor antrean + batas waktu. Satu QR aktif per tablet.
 * - Hanya [konfirmasiKasir] (PAID lewat [CheckoutUseCase.tandaiLunas]) yang memotong stok dan
 *   masuk omzet. EXPIRED/CANCELLED tidak menyentuh stok.
 * - Pesanan kedaluwarsa tidak dibuang: masuk daftar tinjauan (Cek Mutasi) karena pelanggan mungkin
 *   sudah membayar.
 */
class SelfOrderUseCase(
    private val port: PortKasir,
    private val checkout: CheckoutUseCase,
    private val keranjang: KeranjangUseCase,
    private val jam: Jam = Jam.SISTEM,
    private val zona: () -> ZoneId = { ZoneId.systemDefault() },
) {
    companion object {
        /** Pemilik keranjang OPEN tablet (bukan pengguna sungguhan; tidak pernah login). */
        fun kasirKiosk(perangkatId: String) = "kiosk-$perangkatId"
        const val ALASAN_MANUAL_SELF_ORDER = "Self-order QRIS"
    }

    private fun awalHari(t: Long): Long =
        Instant.ofEpochMilli(t).atZone(zona()).toLocalDate().atStartOfDay(zona()).toInstant().toEpochMilli()

    /** Pesanan yang masih memegang QR aktif di tablet ini, atau null. */
    suspend fun qrAktif(outletId: String, perangkatId: String): Order? =
        AturanSelfOrder.qrAktif(port.daftarSelfOrderMenunggu(outletId), perangkatId, jam.sekarang())

    /** Ubah keranjang tablet menjadi pesanan AWAITING_PAYMENT (QR ditampilkan setelah ini). */
    suspend fun buatPesanan(
        outletId: String,
        perangkatId: String,
        prefiks: String,
        batasMs: Long,
        izinkanStokMinus: Boolean,
    ): HasilBuatPesanan {
        if (!checkout.penjualanBaruDiizinkan()) return HasilBuatPesanan.MasaAktivasiHabis
        return port.transaksi {
            val t = jam.sekarang()
            AturanSelfOrder.qrAktif(port.daftarSelfOrderMenunggu(outletId), perangkatId, t)?.let {
                return@transaksi HasilBuatPesanan.MasihAdaQrAktif(it)
            }
            val cart = port.keranjangAktif(outletId, kasirKiosk(perangkatId)) ?: return@transaksi HasilBuatPesanan.KeranjangKosong
            val items = port.ambilItem(cart.id)
            if (items.isEmpty()) return@transaksi HasilBuatPesanan.KeranjangKosong
            for ((pid, qty) in items.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.qtyDasar } }) {
                val p = port.ambilProduk(pid) ?: continue
                (KeranjangUseCase.cekStok(p, qty, izinkanStokMinus) as? HasilKeranjang.StokKurang)?.let {
                    return@transaksi HasilBuatPesanan.StokKurang(it.namaProduk, it.sisa)
                }
            }
            val dihitung = keranjang.hitungUlang(cart.id) ?: return@transaksi HasilBuatPesanan.KeranjangKosong
            if (dihitung.total <= 0) return@transaksi HasilBuatPesanan.KeranjangKosong
            val nomor = NomorAntrean.berikutnya(prefiks, port.nomorAntreanTerakhir(outletId, "$prefiks-", awalHari(t)))
            val pesanan = dihitung.copy(
                status = StatusOrder.AWAITING_PAYMENT, sumber = SumberPesanan.SELF_ORDER, nomorAntrean = nomor,
                kedaluwarsaPada = t + batasMs, perangkatSelfOrder = perangkatId,
                createdAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING,
            )
            port.simpanOrder(pesanan)
            // Pesanan dan barisnya dikirim sync agar muncul di perangkat kasir (bila sync aktif).
            port.antrekanSync(PayloadSync.order(pesanan, t))
            for (i in items) port.antrekanSync(PayloadSync.item(i, t))
            HasilBuatPesanan.Berhasil(pesanan)
        }
    }

    /** Pelanggan menekan "Saya sudah bayar": AWAITING_PAYMENT → AWAITING_CASHIER_CONFIRM. */
    suspend fun pelangganSudahBayar(orderId: String): Boolean = ubahStatus(orderId, StatusOrder.AWAITING_CASHIER_CONFIRM)

    /** Pelanggan membatalkan pesanan yang menunggu (tidak menyentuh stok). */
    suspend fun batalkan(orderId: String): Boolean = ubahStatus(orderId, StatusOrder.CANCELLED)

    private suspend fun ubahStatus(orderId: String, ke: StatusOrder): Boolean = port.transaksi {
        val o = port.ambilOrder(orderId) ?: return@transaksi false
        val t = jam.sekarang()
        if (o.sumber != SumberPesanan.SELF_ORDER || !AturanSelfOrder.bolehTransisi(o.status, ke)) return@transaksi false
        // Lewat batas waktu: hanya boleh menjadi EXPIRED (lihat kedaluwarsakan).
        if (AturanSelfOrder.kedaluwarsa(o, t)) return@transaksi false
        val baru = o.copy(status = ke, updatedAt = t, syncStatus = SyncStatus.PENDING)
        port.simpanOrder(baru)
        port.antrekanSync(PayloadSync.order(baru, t))
        true
    }

    /**
     * Tandai EXPIRED semua pesanan menunggu yang lewat batas waktu (idempoten; boleh dijalankan
     * di perangkat mana pun). Mengembalikan id yang berubah. Stok tidak disentuh.
     */
    suspend fun kedaluwarsakan(outletId: String): List<String> = port.transaksi {
        val t = jam.sekarang()
        port.daftarSelfOrderMenunggu(outletId).filter { AturanSelfOrder.kedaluwarsa(it, t) }.map { o ->
            val baru = o.copy(status = StatusOrder.EXPIRED, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanOrder(baru)
            port.antrekanSync(PayloadSync.order(baru, t))
            o.id
        }
    }

    /**
     * Kasir menekan "Sudah masuk" (atau notifikasi cocok tepat satu pesanan, [otomatis]):
     * pesanan menunggu / kedaluwarsa → PAID atas nama [kasirId] (shift kasir), Payment QRIS
     * MANUAL tercatat, stok terpotong, waktu + kasir tercatat. Total di atas [batasManual] butuh
     * persetujuan Manager/Owner (sama dengan konfirmasi manual lain) kecuali kasirnya Owner/Manager.
     * Gagal (stok/shift/total berubah) → semua dibatalkan, pesanan tetap seperti semula.
     */
    suspend fun konfirmasiKasir(
        orderId: String,
        kasirId: String,
        izinkanStokMinus: Boolean,
        batasManual: Long,
        penyetujuId: String? = null,
        otomatis: Boolean = false,
        sumberOtomatis: String? = null,
    ): HasilKonfirmasiPesanan = try {
        port.transaksi { konfirmasiTerjaga(orderId, kasirId, izinkanStokMinus, batasManual, penyetujuId, otomatis, sumberOtomatis) }
    } catch (e: KonfirmasiGagal) {
        e.hasil
    }

    private suspend fun konfirmasiTerjaga(
        orderId: String,
        kasirId: String,
        izinkanStokMinus: Boolean,
        batasManual: Long,
        penyetujuId: String?,
        otomatis: Boolean,
        sumberOtomatis: String?,
    ): HasilKonfirmasiPesanan {
        val o = port.ambilOrder(orderId)
        if (o == null || o.deletedAt != null || o.sumber != SumberPesanan.SELF_ORDER) return HasilKonfirmasiPesanan.TidakDitemukan
        if (!AturanSelfOrder.bolehTransisi(o.status, StatusOrder.PAID)) return HasilKonfirmasiPesanan.StatusTidakSah
        // Sudah ada pembayaran tercatat (mis. dikonfirmasi di perangkat lain lalu tersinkron): jangan dobel.
        if (port.ambilPayment(orderId).any { it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null && it.deletedAt == null }) {
            return HasilKonfirmasiPesanan.StatusTidakSah
        }
        val kasir = port.ambilUser(kasirId)
        if (kasir == null || !kasir.aktif || kasir.deletedAt != null || !RoleGuard.boleh(kasir.peran, Permission.TRANSAKSI)) {
            return HasilKonfirmasiPesanan.TanpaWewenang
        }
        if (kasir.peran != Peran.OWNER && kasir.outletId != null && kasir.outletId != o.outletId) return HasilKonfirmasiPesanan.TanpaWewenang
        var disetujuiOleh: String? = null
        if (o.total > batasManual && kasir.peran == Peran.CASHIER) {
            val p = penyetujuId?.let { port.ambilUser(it) }
            val sah = p != null && p.aktif && p.deletedAt == null && (p.peran == Peran.OWNER || p.peran == Peran.MANAGER) &&
                RoleGuard.boleh(p.peran, Permission.KONFIRMASI_MANUAL_BESAR)
            if (!sah) return HasilKonfirmasiPesanan.ButuhPersetujuanManager
            disetujuiOleh = penyetujuId
        }
        val t = jam.sekarang()
        val dariKedaluwarsa = o.status == StatusOrder.EXPIRED
        // tandaiLunas hanya menerima Order OPEN; status ini sementara di dalam transaksi yang sama.
        port.simpanOrder(
            o.copy(
                status = StatusOrder.OPEN,
                statusVerifikasi = if (otomatis) StatusVerifikasi.VERIFIED_AUTO else StatusVerifikasi.VERIFIED_MANUAL,
                dikonfirmasiPada = t, dikonfirmasiOleh = kasirId,
                direkonsiliasiPada = if (dariKedaluwarsa) t else o.direkonsiliasiPada,
                updatedAt = t,
            ),
        )
        val bayar = Payment(
            id = idBaru(), outletId = o.outletId, orderId = o.id, metode = MetodeBayar.QRIS,
            jumlah = o.total, kembalian = 0, status = StatusBayar.SUCCESS, verifikasi = Verifikasi.MANUAL,
            alasanManual = ALASAN_MANUAL_SELF_ORDER, disetujuiOleh = disetujuiOleh,
            dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(bayar)
        port.antrekanSync(PayloadSync.payment(bayar, t))
        // Total turun (lebih bayar): tetap PAID + AuditLog LEBIH_BAYAR dari tandaiLunas (aturan A1).
        val nomor = when (val h = checkout.tandaiLunas(orderId, kasirId, izinkanStokMinus)) {
            is HasilCheckout.Berhasil -> h.nomorStruk
            // Kasir bisa membuka shift lalu mencoba lagi: batalkan semuanya.
            HasilCheckout.TanpaShift -> throw KonfirmasiGagal(HasilKonfirmasiPesanan.TanpaShift)
            // Uang sudah masuk tetapi penjualan tertahan: jangan dibatalkan diam-diam, tandai tinjauan.
            is HasilCheckout.StokKurang -> return tandaiPerluTinjau(orderId, kasirId, AlasanTinjauBayar.STOK_KURANG, "produk=${h.namaProduk}; sisa=${h.sisa}", t)
            is HasilCheckout.BahanKurang -> return tandaiPerluTinjau(orderId, kasirId, AlasanTinjauBayar.BAHAN_KURANG, "bahan=${h.namaBahan}; menu=${h.namaMenu}", t)
            is HasilCheckout.TotalBerubah -> return tandaiPerluTinjau(orderId, kasirId, AlasanTinjauBayar.LAINNYA, "totalBerubah=${h.totalBaru}", t)
            else -> throw KonfirmasiGagal(HasilKonfirmasiPesanan.TidakDitemukan)
        }
        val log = AuditLog(
            id = idBaru(), outletId = o.outletId, userId = kasirId,
            aksi = if (otomatis) AksiAudit.VERIFIKASI_OTOMATIS else AksiAudit.KONFIRMASI_MANUAL, refId = o.id,
            alasan = "SELF_ORDER ${o.nomorAntrean ?: ""}".trim(),
            detail = listOfNotNull(
                "jumlah=${o.total}", "dari=${o.status.name}", disetujuiOleh?.let { "disetujuiOleh=$it" },
                sumberOtomatis?.let { "sumber=${it.take(80)}" },
            ).joinToString("; "),
            waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
        return HasilKonfirmasiPesanan.Berhasil(nomor)
    }

    private suspend fun tandaiPerluTinjau(orderId: String, kasirId: String, alasan: String, detail: String, t: Long): HasilKonfirmasiPesanan {
        val o = port.ambilOrder(orderId) ?: throw KonfirmasiGagal(HasilKonfirmasiPesanan.TidakDitemukan)
        val baru = o.copy(perluTinjauBayar = true, alasanTinjauBayar = alasan, updatedAt = t, syncStatus = SyncStatus.PENDING)
        port.simpanOrder(baru)
        port.antrekanSync(PayloadSync.order(baru, t))
        val log = AuditLog(
            id = idBaru(), outletId = o.outletId, userId = kasirId, aksi = AksiAudit.BAYAR_PERLU_TINJAU, refId = o.id,
            alasan = alasan, detail = "SELF_ORDER ${o.nomorAntrean}; $detail", waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
        return HasilKonfirmasiPesanan.PerluTinjau(alasan)
    }

    /**
     * Tinjauan pesanan kedaluwarsa: uang tidak ditemukan di mutasi. Pesanan tetap EXPIRED (tidak
     * masuk omzet), ditandai sudah ditinjau dan hilang dari daftar tinjauan. Kasir/Owner.
     */
    suspend fun tandaiTidakAdaPembayaran(orderId: String, userId: String): Boolean = port.transaksi {
        val o = port.ambilOrder(orderId) ?: return@transaksi false
        if (o.sumber != SumberPesanan.SELF_ORDER || o.status != StatusOrder.EXPIRED || o.direkonsiliasiPada != null || o.deletedAt != null) {
            return@transaksi false
        }
        val u = port.ambilUser(userId)
        if (u == null || !u.aktif || u.deletedAt != null || !RoleGuard.boleh(u.peran, Permission.REKONSILIASI_QRIS)) return@transaksi false
        if (u.peran != Peran.OWNER && u.outletId != null && u.outletId != o.outletId) return@transaksi false
        val t = jam.sekarang()
        val baru = o.copy(direkonsiliasiPada = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
        port.simpanOrder(baru)
        port.antrekanSync(PayloadSync.order(baru, t))
        val log = AuditLog(
            id = idBaru(), outletId = o.outletId, userId = userId, aksi = AksiAudit.CEK_MUTASI, refId = o.id,
            alasan = "SELF_ORDER_TIDAK_ADA_PEMBAYARAN", detail = "nomor=${o.nomorAntrean}; jumlah=${o.total}",
            waktu = t, createdAt = t, updatedAt = t,
        )
        port.catatAudit(log)
        port.antrekanSync(PayloadSync.audit(log, t))
        true
    }

    /**
     * "Minta QR baru" setelah kedaluwarsa: salin baris pesanan lama (snapshot harga/modifier/catatan)
     * ke keranjang baru tablet. Pesanan lama tetap EXPIRED dan tetap di daftar tinjauan.
     */
    suspend fun salinKeKeranjang(orderIdLama: String, outletId: String, perangkatId: String): Boolean = port.transaksi {
        val lama = port.ambilOrder(orderIdLama) ?: return@transaksi false
        if (lama.sumber != SumberPesanan.SELF_ORDER || lama.perangkatSelfOrder != perangkatId) return@transaksi false
        val t = jam.sekarang()
        port.keranjangAktif(outletId, kasirKiosk(perangkatId))?.let { sisa ->
            for (i in port.ambilItem(sisa.id)) port.simpanItem(i.copy(deletedAt = t, updatedAt = t))
            port.simpanOrder(sisa.copy(deletedAt = t, updatedAt = t))
        }
        val cart = Order(id = idBaru(), outletId = outletId, kasirId = kasirKiosk(perangkatId), status = StatusOrder.OPEN, createdAt = t, updatedAt = t)
        port.simpanOrder(cart)
        for (i in port.ambilItem(lama.id)) {
            port.simpanItem(i.copy(id = idBaru(), orderId = cart.id, createdAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING))
        }
        keranjang.hitungUlang(cart.id)
        true
    }

    /** Buang keranjang tablet yang ditinggalkan (reset idle): baris dan Order OPEN dihapus lunak. */
    suspend fun buangKeranjang(outletId: String, perangkatId: String): Boolean = port.transaksi {
        val cart = port.keranjangAktif(outletId, kasirKiosk(perangkatId)) ?: return@transaksi false
        val t = jam.sekarang()
        for (i in port.ambilItem(cart.id)) port.simpanItem(i.copy(deletedAt = t, updatedAt = t))
        port.simpanOrder(cart.copy(deletedAt = t, updatedAt = t))
        true
    }
}
