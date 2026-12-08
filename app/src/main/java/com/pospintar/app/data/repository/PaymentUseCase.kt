package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.util.Jam
import com.pospintar.app.util.idBaru

/** Input form konfirmasi manual (T13A.6, R39-AC7). */
data class ManualInput(
    val referensi: String,
    val empatDigit: String,
    val alasan: String,
    val alasanLain: String?,
)

sealed interface HasilBayarSebagian {
    /** Payment tercatat; [lunas] true bila Order kini PAID. */
    data class Berhasil(val lunas: Boolean, val kembalian: Long, val nomorStruk: String?) : HasilBayarSebagian
    data object TidakDitemukan : HasilBayarSebagian
    data object KeranjangKosong : HasilBayarSebagian
    data object JumlahTidakValid : HasilBayarSebagian
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilBayarSebagian
    /** Stok bahan baku resep tidak cukup untuk menu [namaMenu] (sisa dalam [satuan]). */
    data class BahanKurang(val namaBahan: String, val namaMenu: String, val sisa: Double, val satuan: String) : HasilBayarSebagian
    data object TanpaShift : HasilBayarSebagian
}

sealed interface HasilManual {
    /** Konfirmasi tercatat; [lunas] true bila Order kini PAID. */
    data class Berhasil(val lunas: Boolean) : HasilManual
    data object TidakDitemukan : HasilManual
    data object KeranjangKosong : HasilManual
    /** Referensi < 4 karakter, 4 digit tidak lengkap, alasan kosong / Lainnya tanpa teks. */
    data object InputTidakLengkap : HasilManual
    /** QRIS gateway tersedia — pakai jalur utama, manual ditolak (R39-AC6, V11). */
    data object ManualDitolakGatewayTersedia : HasilManual
    /** Di atas batas nominal dan tanpa PIN Manager/Owner yang sah (V13–V15). */
    data object ButuhPersetujuanManager : HasilManual
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilManual
    /** Stok bahan baku resep tidak cukup untuk menu [namaMenu] (sisa dalam [satuan]). */
    data class BahanKurang(val namaBahan: String, val namaMenu: String, val sisa: Double, val satuan: String) : HasilManual
    data object TanpaShift : HasilManual
}

sealed interface HasilKasbon {
    /** Order PAID; [piutang] = sisa yang dicatat sebagai kasbon (0 bila ternyata sudah lunas). */
    data class Berhasil(val piutang: Long) : HasilKasbon
    data object TanpaPelanggan : HasilKasbon
    data object TidakDitemukan : HasilKasbon
    data object KeranjangKosong : HasilKasbon
    data class StokKurang(val namaProduk: String, val sisa: Int) : HasilKasbon
    data class BahanKurang(val namaBahan: String, val namaMenu: String, val sisa: Double, val satuan: String) : HasilKasbon
    data object TanpaShift : HasilKasbon
}

/**
 * Pembayaran non-tunai-penuh (T13.2, T13A.5–T13A.7; R15, R39).
 *
 * Aturan keras:
 * - Order PAID hanya dari tunai, gateway SUCCESS, atau manual yang sah (R39-AC4).
 * - Konfirmasi manual untuk QRIS gateway DITOLAK selama jalur utama tersedia (V11).
 * - Total manual per Order di atas [batasManual] butuh PIN Manager/Owner; PIN kasir ditolak
 *   (V12–V15). Batas dihitung dari JUMLAH manual pada Order itu, bukan per pembayaran.
 * - Nomor kartu lengkap tidak pernah diminta/disimpan — hanya 4 digit terakhir (R39-AC7).
 * - Setiap konfirmasi manual masuk AuditLog; Order.perluCekMutasi = true (T13A.8).
 */
class PaymentUseCase(
    private val port: PortKasir,
    private val checkout: CheckoutUseCase,
    private val jam: Jam = Jam.SISTEM,
) {
    companion object {
        /** Alasan konfirmasi manual dari daftar (R39-AC7). */
        val ALASAN_MANUAL = listOf("Kartu EDC", "Transfer bank", "E-Wallet lain", "QRIS statis", "Lainnya")
    }

    /** Buat Payment PENDING untuk QRIS gateway (T13A.4): QR ditampilkan, status dicek polling. */
    suspend fun buatPaymentQris(
        orderId: String,
        kasirId: String,
        jumlah: Long,
        gatewayOrderId: String,
        qrPayload: String,
        kedaluwarsaPada: Long,
        penyedia: com.pospintar.app.data.PenyediaGateway,
    ): Payment? = port.transaksi {
        val order = port.ambilOrder(orderId) ?: return@transaksi null
        if (order.status != StatusOrder.OPEN) return@transaksi null
        val t = jam.sekarang()
        val payment = Payment(
            id = idBaru(), outletId = order.outletId, orderId = order.id, metode = MetodeBayar.QRIS,
            jumlah = jumlah, kembalian = 0, status = StatusBayar.PENDING,
            verifikasi = Verifikasi.GATEWAY, penyedia = penyedia,
            gatewayOrderId = gatewayOrderId, qrPayload = qrPayload, kedaluwarsaPada = kedaluwarsaPada,
            dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(payment)
        port.antrekanSync(PayloadSync.payment(payment, t))
        payment
    }

    /**
     * Kasbon / piutang (R47-AC1): sisa tagihan dicatat sebagai piutang [customerId] lalu Order
     * PAID (stok terpotong, struk terbit). Pengecualian R39-AC4: tidak ada Payment untuk sisa
     * ini; uang masuk saat cicilan dicatat. Pembayaran sebagian sebelumnya tetap dihitung.
     */
    suspend fun kasbon(
        orderId: String,
        kasirId: String,
        customerId: String?,
        jatuhTempo: Long?,
        izinkanStokMinus: Boolean,
    ): HasilKasbon = port.transaksi {
        val awal = port.ambilOrder(orderId)
        if (awal == null || awal.status != StatusOrder.OPEN || awal.deletedAt != null) return@transaksi HasilKasbon.TidakDitemukan
        val pelanggan = customerId?.let { port.ambilCustomer(it) }
            ?.takeIf { it.deletedAt == null && it.outletId == awal.outletId }
            ?: return@transaksi HasilKasbon.TanpaPelanggan
        val t = jam.sekarang()
        if (awal.customerId != pelanggan.id) {
            // Pelanggan ikut menentukan diskon member; tandaiLunas menghitung ulang total.
            port.simpanOrder(awal.copy(customerId = pelanggan.id, updatedAt = t, syncStatus = SyncStatus.PENDING))
        }
        when (val h = checkout.tandaiLunas(orderId, kasirId, izinkanStokMinus)) {
            is HasilCheckout.Berhasil -> Unit
            is HasilCheckout.StokKurang -> return@transaksi HasilKasbon.StokKurang(h.namaProduk, h.sisa)
            is HasilCheckout.BahanKurang -> return@transaksi HasilKasbon.BahanKurang(h.namaBahan, h.namaMenu, h.sisa, h.satuan)
            HasilCheckout.TanpaShift -> return@transaksi HasilKasbon.TanpaShift
            HasilCheckout.KeranjangKosong -> return@transaksi HasilKasbon.KeranjangKosong
            else -> return@transaksi HasilKasbon.TidakDitemukan
        }
        val order = port.ambilOrder(orderId) ?: return@transaksi HasilKasbon.TidakDitemukan
        val sisa = sisaBayar(orderId)
        if (sisa > 0) {
            port.simpanPiutang(
                com.pospintar.app.data.Piutang(
                    id = idBaru(), outletId = order.outletId, customerId = pelanggan.id, orderId = order.id,
                    nomorStruk = order.nomorStruk, totalTagihan = sisa, sisaHutang = sisa, jatuhTempo = jatuhTempo,
                    dibuatOleh = kasirId, createdAt = t, updatedAt = t,
                )
            )
            val log = AuditLog(
                id = idBaru(), outletId = order.outletId, userId = kasirId, aksi = AksiAudit.KASBON, refId = order.id,
                detail = "struk=${order.nomorStruk}; pelanggan=${pelanggan.id}; jumlah=$sisa", waktu = t, createdAt = t, updatedAt = t,
            )
            port.catatAudit(log)
            port.antrekanSync(PayloadSync.audit(log, t))
        }
        HasilKasbon.Berhasil(sisa)
    }

    /**
     * Split bayar (R48-AC3): catat bagian tunai [porsi] dengan uang diterima [diterima]
     * (kembalian = diterima − porsi), menyisakan bagian non-tunai untuk QRIS/kartu/transfer.
     * Ditolak bila porsi tidak menyisakan tagihan (pakai bayar tunai biasa) atau uang kurang.
     */
    suspend fun bayarTunaiPorsi(orderId: String, kasirId: String, porsi: Long, diterima: Long): HasilBayarSebagian = port.transaksi {
        val order = port.ambilOrder(orderId)
        if (order == null || order.status != StatusOrder.OPEN) return@transaksi HasilBayarSebagian.TidakDitemukan
        if (port.ambilItem(orderId).isEmpty()) return@transaksi HasilBayarSebagian.KeranjangKosong
        val sisa = sisaBayar(orderId)
        if (porsi <= 0 || porsi >= sisa || diterima < porsi) return@transaksi HasilBayarSebagian.JumlahTidakValid
        val t = jam.sekarang()
        val bayar = Payment(
            id = idBaru(), outletId = order.outletId, orderId = order.id, metode = MetodeBayar.CASH,
            jumlah = diterima, kembalian = diterima - porsi, status = StatusBayar.SUCCESS,
            verifikasi = Verifikasi.TUNAI, dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(bayar)
        port.antrekanSync(PayloadSync.payment(bayar, t))
        HasilBayarSebagian.Berhasil(lunas = false, kembalian = diterima - porsi, nomorStruk = null)
    }

    /** Sisa yang belum dibayar: total − Σ Payment SUCCESS (jumlah − kembalian). */
    suspend fun sisaBayar(orderId: String): Long {
        val order = port.ambilOrder(orderId) ?: return 0
        val dibayar = port.ambilPayment(orderId)
            .filter { it.status == StatusBayar.SUCCESS }
            .sumOf { it.jumlah - it.kembalian }
        return (order.total - dibayar).coerceAtLeast(0)
    }

    /** Total konfirmasi manual (MANUAL/DEMO) pada Order — dasar batas nominal (R39-AC8). */
    suspend fun totalManual(orderId: String): Long =
        port.ambilPayment(orderId)
            .filter { it.status == StatusBayar.SUCCESS && (it.verifikasi == Verifikasi.MANUAL || it.verifikasi == Verifikasi.DEMO) }
            .sumOf { it.jumlah - it.kembalian }

    /** T13.2 — bayar tunai sebagian (split tender). Lunas bila Σ pembayaran ≥ total. */
    suspend fun bayarTunaiSebagian(
        orderId: String,
        kasirId: String,
        jumlah: Long,
        izinkanStokMinus: Boolean,
    ): HasilBayarSebagian = port.transaksi {
        val order = port.ambilOrder(orderId)
        if (order == null || order.status != StatusOrder.OPEN || order.deletedAt != null) {
            return@transaksi HasilBayarSebagian.TidakDitemukan
        }
        if (port.ambilItem(orderId).isEmpty()) return@transaksi HasilBayarSebagian.KeranjangKosong
        if (jumlah <= 0) return@transaksi HasilBayarSebagian.JumlahTidakValid
        val sisa = sisaBayar(orderId)
        val efektif = minOf(jumlah, sisa)
        val kembalian = jumlah - efektif
        val t = jam.sekarang()
        val bayar = Payment(
            id = idBaru(), outletId = order.outletId, orderId = order.id, metode = MetodeBayar.CASH,
            jumlah = jumlah, kembalian = kembalian, status = StatusBayar.SUCCESS,
            verifikasi = Verifikasi.TUNAI, dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(bayar)
        port.antrekanSync(PayloadSync.payment(bayar, t))
        if (efektif < sisa) return@transaksi HasilBayarSebagian.Berhasil(lunas = false, kembalian, null)
        when (val lunas = checkout.tandaiLunas(orderId, kasirId, izinkanStokMinus)) {
            is HasilCheckout.Berhasil -> HasilBayarSebagian.Berhasil(true, kembalian, lunas.nomorStruk)
            is HasilCheckout.StokKurang -> HasilBayarSebagian.StokKurang(lunas.namaProduk, lunas.sisa)
            is HasilCheckout.BahanKurang -> HasilBayarSebagian.BahanKurang(lunas.namaBahan, lunas.namaMenu, lunas.sisa, lunas.satuan)
            HasilCheckout.TanpaShift -> HasilBayarSebagian.TanpaShift
            else -> HasilBayarSebagian.TidakDitemukan
        }
    }

    /**
     * T13A.6–T13A.7 — konfirmasi manual (kartu EDC / transfer / e-wallet / QRIS statis / demo).
     * [gatewayTersedia]: true bila jalur gateway utama bisa dipakai (untuk aturan V11).
     * [demo]: true bila pembayaran berasal dari Mode Demo (verifikasi=DEMO).
     */
    suspend fun konfirmasiManual(
        orderId: String,
        kasirId: String,
        metode: MetodeBayar,
        labelMetode: String?,
        jumlah: Long,
        input: ManualInput,
        penyetujuId: String?,
        gatewayTersedia: Boolean,
        batasManual: Long,
        demo: Boolean = false,
        gatewayOrderId: String? = null,
        izinkanStokMinus: Boolean = false,
    ): HasilManual = port.transaksi {
        val order = port.ambilOrder(orderId)
        if (order == null || order.status != StatusOrder.OPEN || order.deletedAt != null) {
            return@transaksi HasilManual.TidakDitemukan
        }
        if (port.ambilItem(orderId).isEmpty()) return@transaksi HasilManual.KeranjangKosong
        if (jumlah <= 0) return@transaksi HasilManual.InputTidakLengkap
        // Validasi form (V10): referensi ≥ 4 karakter, 4 digit angka, alasan dari daftar,
        // "Lainnya" wajib teks.
        val referensi = input.referensi.trim()
        val alasan = input.alasan.trim()
        val alasanLain = input.alasanLain?.trim().orEmpty()
        val lengkap = referensi.length >= 4 &&
            input.empatDigit.length == 4 && input.empatDigit.all { it.isDigit() } &&
            alasan in ALASAN_MANUAL &&
            (alasan != "Lainnya" || alasanLain.isNotEmpty())
        if (!lengkap) return@transaksi HasilManual.InputTidakLengkap
        // V11: QRIS gateway tersedia → manual ditolak.
        if (metode == MetodeBayar.QRIS && gatewayTersedia && !demo) {
            return@transaksi HasilManual.ManualDitolakGatewayTersedia
        }
        // V12–V15: batas dihitung dari total manual per Order.
        val totalManualBaru = totalManual(orderId) + jumlah
        var disetujuiOleh: String? = null
        if (totalManualBaru > batasManual) {
            val penyetuju = penyetujuId?.let { port.ambilUser(it) }
            val sah = penyetuju != null && penyetuju.aktif && penyetuju.deletedAt == null &&
                RoleGuard.boleh(penyetuju.peran, com.pospintar.app.data.Permission.KONFIRMASI_MANUAL_BESAR) &&
                (penyetuju.peran == Peran.MANAGER || penyetuju.peran == Peran.OWNER)
            if (!sah) return@transaksi HasilManual.ButuhPersetujuanManager
            disetujuiOleh = penyetujuId
        }
        val t = jam.sekarang()
        val bayar = Payment(
            id = idBaru(), outletId = order.outletId, orderId = order.id, metode = metode,
            labelMetode = labelMetode, jumlah = jumlah, kembalian = 0,
            referensi = referensi, status = StatusBayar.SUCCESS,
            verifikasi = if (demo) Verifikasi.DEMO else Verifikasi.MANUAL,
            gatewayOrderId = gatewayOrderId,
            empatDigitTerakhir = input.empatDigit,
            alasanManual = if (alasan == "Lainnya") alasanLain else alasan,
            disetujuiOleh = disetujuiOleh,
            dibuatOleh = kasirId, createdAt = t, updatedAt = t,
        )
        port.tambahPayment(bayar)
        port.antrekanSync(PayloadSync.payment(bayar, t))
        val orderBaru = order.copy(perluCekMutasi = true, updatedAt = t, syncStatus = SyncStatus.PENDING)
        port.simpanOrder(orderBaru)
        port.antrekanSync(PayloadSync.order(orderBaru, t))
        port.catatAudit(
            AuditLog(
                id = idBaru(), outletId = order.outletId, userId = kasirId,
                aksi = AksiAudit.KONFIRMASI_MANUAL, refId = order.id,
                alasan = "$metode ${referensi.take(8)}",
                waktu = t,
                createdAt = t,
                updatedAt = t,
            ),
        )
        if (sisaBayar(orderId) > 0) return@transaksi HasilManual.Berhasil(lunas = false)
        when (val lunas = checkout.tandaiLunas(orderId, kasirId, izinkanStokMinus)) {
            is HasilCheckout.Berhasil -> HasilManual.Berhasil(lunas = true)
            is HasilCheckout.StokKurang -> HasilManual.StokKurang(lunas.namaProduk, lunas.sisa)
            is HasilCheckout.BahanKurang -> HasilManual.BahanKurang(lunas.namaBahan, lunas.namaMenu, lunas.sisa, lunas.satuan)
            HasilCheckout.TanpaShift -> HasilManual.TanpaShift
            else -> HasilManual.Berhasil(lunas = false)
        }
    }

    /**
     * Tandai hasil cek mutasi (T13A.9, R39-AC11): Owner/Manager menandai pembayaran manual
     * sudah dicek di mutasi / tidak ditemukan. Payment dicatat pemeriksa + waktu + hasil,
     * flag perluCekMutasi pada Order dihapus.
     */
    suspend fun tandaiCekMutasi(orderId: String, userId: String, hasil: HasilCekMutasi): Boolean =
        port.transaksi {
            val order = port.ambilOrder(orderId) ?: return@transaksi false
            if (!order.perluCekMutasi) return@transaksi false
            val t = jam.sekarang()
            for (payment in port.ambilPayment(orderId)) {
                if (payment.status != StatusBayar.SUCCESS) continue
                if (payment.verifikasi != Verifikasi.MANUAL && payment.verifikasi != Verifikasi.DEMO) continue
                val baru = payment.copy(
                    dicekMutasiOleh = userId, dicekMutasiPada = t, hasilCekMutasi = hasil,
                    updatedAt = t, syncStatus = SyncStatus.PENDING,
                )
                port.simpanPayment(baru)
                port.antrekanSync(PayloadSync.payment(baru, t))
            }
            val orderBaru = order.copy(perluCekMutasi = false, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanOrder(orderBaru)
            port.antrekanSync(PayloadSync.order(orderBaru, t))
            port.catatAudit(
                AuditLog(
                    id = idBaru(), outletId = order.outletId, userId = userId,
                    aksi = AksiAudit.CEK_MUTASI, refId = orderId,
                    alasan = hasil.name,
                    waktu = t,
                    createdAt = t,
                    updatedAt = t,
                ),
            )
            true
        }

    /**
     * Rekonsiliasi otomatis (T13A.10, R39-AC12): pembayaran manual yang punya gatewayOrderId
     * dicek ke gateway saat kembali online. Bila gateway SUCCESS (nominal cocok), verifikasi
     * berubah MANUAL → GATEWAY dan flag perluCekMutasi pada Order dihapus.
     */
    suspend fun rekonsiliasiManual(paymentId: String, gateway: com.pospintar.app.payment.PaymentGateway): Boolean =
        port.transaksi {
            val payment = port.ambilPaymentById(paymentId) ?: return@transaksi false
            if (payment.status != StatusBayar.SUCCESS || payment.verifikasi != Verifikasi.MANUAL) return@transaksi false
            val gatewayOrderId = payment.gatewayOrderId ?: return@transaksi false
            val hasil = gateway.cekStatus(gatewayOrderId)
            if (hasil !is com.pospintar.app.payment.HasilCekStatus.Status) return@transaksi false
            if (hasil.status != com.pospintar.app.payment.StatusGateway.SUCCESS) return@transaksi false
            if (hasil.jumlah != null && hasil.jumlah != payment.jumlah) return@transaksi false
            val t = jam.sekarang()
            val baru = payment.copy(verifikasi = Verifikasi.GATEWAY, updatedAt = t, syncStatus = SyncStatus.PENDING)
            port.simpanPayment(baru)
            port.antrekanSync(PayloadSync.payment(baru, t))
            val order = port.ambilOrder(payment.orderId)
            if (order != null && order.perluCekMutasi) {
                val orderBaru = order.copy(perluCekMutasi = false, updatedAt = t, syncStatus = SyncStatus.PENDING)
                port.simpanOrder(orderBaru)
                port.antrekanSync(PayloadSync.order(orderBaru, t))
            }
            port.catatAudit(
                AuditLog(
                    id = idBaru(), outletId = payment.outletId, userId = payment.dibuatOleh ?: "sistem",
                    aksi = AksiAudit.CEK_MUTASI, refId = payment.orderId,
                    alasan = "rekonsiliasi otomatis: MANUAL → GATEWAY",
                    waktu = t,
                    createdAt = t,
                    updatedAt = t,
                ),
            )
            true
        }

    /**
     * Terapkan hasil gateway ke satu Payment PENDING (dipakai PaymentVerifier, T13A.4).
     * SUCCESS hanya bila jumlah gateway cocok persis dengan Payment (V5); bila tidak cocok,
     * Payment tetap PENDING + AuditLog NOMINAL_TIDAK_COCOK, dan Order tidak lunas.
     */
    suspend fun terapkanHasilGateway(
        paymentId: String,
        status: com.pospintar.app.payment.StatusGateway,
        jumlahGateway: Long?,
        kasirId: String,
        izinkanStokMinus: Boolean,
    ): Boolean = port.transaksi {
        val payment = port.ambilPaymentById(paymentId) ?: return@transaksi false
        if (payment.status != StatusBayar.PENDING) return@transaksi false
        val t = jam.sekarang()
        when (status) {
            com.pospintar.app.payment.StatusGateway.SUCCESS -> {
                if (jumlahGateway != null && jumlahGateway != payment.jumlah) {
                    port.catatAudit(
                        AuditLog(
                            id = idBaru(), outletId = payment.outletId, userId = kasirId,
                            aksi = AksiAudit.NOMINAL_TIDAK_COCOK, refId = payment.orderId,
                            alasan = "gateway ${jumlahGateway}, tagihan ${payment.jumlah}",
                            waktu = t,
                            createdAt = t,
                            updatedAt = t,
                        ),
                    )
                    return@transaksi false
                }
                val sukses = payment.copy(
                    status = StatusBayar.SUCCESS, verifikasi = Verifikasi.GATEWAY,
                    updatedAt = t, syncStatus = SyncStatus.PENDING,
                )
                port.simpanPayment(sukses)
                port.antrekanSync(PayloadSync.payment(sukses, t))
                if (sisaBayar(payment.orderId) > 0) return@transaksi true
                checkout.tandaiLunas(payment.orderId, kasirId, izinkanStokMinus) is HasilCheckout.Berhasil
            }
            com.pospintar.app.payment.StatusGateway.FAILED -> {
                val gagal = payment.copy(status = StatusBayar.FAILED, updatedAt = t, syncStatus = SyncStatus.PENDING)
                port.simpanPayment(gagal)
                port.antrekanSync(PayloadSync.payment(gagal, t))
                true
            }
            com.pospintar.app.payment.StatusGateway.EXPIRED -> {
                val kedaluwarsa = payment.copy(status = StatusBayar.EXPIRED, updatedAt = t, syncStatus = SyncStatus.PENDING)
                port.simpanPayment(kedaluwarsa)
                port.antrekanSync(PayloadSync.payment(kedaluwarsa, t))
                true
            }
            com.pospintar.app.payment.StatusGateway.PENDING -> false
        }
    }
}
