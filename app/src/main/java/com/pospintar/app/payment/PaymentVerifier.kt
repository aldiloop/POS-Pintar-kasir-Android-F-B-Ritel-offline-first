package com.pospintar.app.payment

import com.pospintar.app.data.repository.PaymentUseCase
import com.pospintar.app.data.repository.PortKasir
import com.pospintar.app.util.Jam
import kotlinx.coroutines.delay

/**
 * Verifikasi status pembayaran gateway dengan polling (T13A.4, R39-AC1–AC3, AC5).
 *
 * - Polling 3 detik selama 2 menit pertama, lalu 5 detik sampai SUCCESS/FAILED/EXPIRED
 *   atau QR kedaluwarsa + satu cek terakhir (V3, V4).
 * - Galat jaringan: backoff bertahap hingga 30 detik, pembayaran TIDAK PERNAH dinyatakan
 *   gagal karena jaringan (V7).
 * - SUCCESS hanya bila gateway SUCCESS + `gatewayOrderId` cocok + nominal persis;
 *   nominal tidak cocok → AuditLog NOMINAL_TIDAK_COCOK, Order tidak lunas (V5).
 * - Status tak dikenal dari gateway tetap PENDING (V6).
 * - Batal: panggil gateway.batalkan lalu cek status sekali lagi (V8).
 * - M-07: Payment hanya ditandai EXPIRED/FAILED bila GATEWAY yang menyatakannya. Jam perangkat
 *   lewat kedaluwarsa atau QR dibatalkan saat gateway masih PENDING → layar berhenti menunggu,
 *   tetapi Payment tetap PENDING sehingga [VerifikasiWorker] masih menangkap pembayaran terlambat.
 * - L-13: galat jaringan terus-menerus tetap berhenti setelah QR kedaluwarsa.
 * - H-03/M-08: uang SUCCESS yang belum bisa menjadi penjualan → [HasilVerifikasi.perluTinjau].
 *
 * [penunda] diinjeksikan agar unit test (V1–V16) berjalan tanpa menunggu waktu nyata.
 * Lanjutan saat aplikasi dibuka lagi / offline lama ditangani [VerifikasiWorker]
 * (WorkManager, hingga 24 jam, R39-AC5).
 */
class PaymentVerifier(
    private val port: PortKasir,
    private val paymentUseCase: PaymentUseCase,
    private val jam: Jam = Jam.SISTEM,
    private val penunda: suspend (Long) -> Unit = { delay(it) },
) {
    data class HasilVerifikasi(
        val statusAkhir: StatusGateway,
        /**
         * true bila pembayaran diterima sah: Order kini PAID, ATAU pembayaran sebagian sah dan Order
         * masih OPEN (mis. total dihitung ulang naik, A1). Cek status Order sebelum membuka struk.
         */
        val lunas: Boolean,
        /** true bila nominal gateway tidak cocok dengan tagihan (V5). */
        val nominalTidakCocok: Boolean = false,
        /** true bila uang sudah diterima tetapi transaksi menunggu tinjauan Owner/Manager (H-03, M-08). */
        val perluTinjau: Boolean = false,
    )

    private suspend fun perluTinjau(orderId: String): Boolean = port.ambilOrder(orderId)?.perluTinjauBayar == true

    /**
     * Verifikasi satu Payment PENDING sampai selesai atau QR kedaluwarsa.
     * [kasirId] dipakai untuk finalisasi lunas (stok berkurang atas nama kasir ini).
     */
    suspend fun verifikasi(
        paymentId: String,
        gateway: PaymentGateway,
        kasirId: String,
        izinkanStokMinus: Boolean,
    ): HasilVerifikasi {
        val payment = port.ambilPaymentById(paymentId)
            ?: return HasilVerifikasi(StatusGateway.FAILED, false)
        val gatewayOrderId = payment.gatewayOrderId
            ?: return HasilVerifikasi(StatusGateway.FAILED, false)
        val kedaluwarsa = payment.kedaluwarsaPada ?: (jam.sekarang() + 15 * 60_000L)
        var backoffMs = 3_000L
        val mulai = jam.sekarang()
        while (true) {
            when (val hasil = gateway.cekStatus(gatewayOrderId)) {
                is HasilCekStatus.Status -> {
                    backoffMs = 3_000L
                    when (hasil.status) {
                        StatusGateway.SUCCESS -> {
                            val lunas = paymentUseCase.terapkanHasilGateway(
                                paymentId, StatusGateway.SUCCESS, hasil.jumlah, kasirId, izinkanStokMinus,
                            )
                            // A3: nominal kosong dari gateway tidak dianggap cocok.
                            val cocok = hasil.jumlah != null && hasil.jumlah == payment.jumlah
                            return HasilVerifikasi(
                                StatusGateway.SUCCESS, lunas, nominalTidakCocok = !cocok,
                                perluTinjau = !lunas && perluTinjau(payment.orderId),
                            )
                        }
                        StatusGateway.FAILED -> {
                            paymentUseCase.terapkanHasilGateway(paymentId, StatusGateway.FAILED, null, kasirId, izinkanStokMinus)
                            return HasilVerifikasi(StatusGateway.FAILED, false)
                        }
                        StatusGateway.EXPIRED -> {
                            paymentUseCase.terapkanHasilGateway(paymentId, StatusGateway.EXPIRED, null, kasirId, izinkanStokMinus)
                            return HasilVerifikasi(StatusGateway.EXPIRED, false)
                        }
                        StatusGateway.PENDING -> {
                            // Lanjut polling; bila sudah lewat kedaluwarsa, satu cek terakhir sudah
                            // dilakukan di iterasi ini — keluar bila jam sudah lewat.
                            // M-07: jangan tandai EXPIRED dari jam perangkat; Payment tetap PENDING
                            // agar worker masih menangkap bila pelanggan ternyata membayar.
                            if (jam.sekarang() >= kedaluwarsa) {
                                return HasilVerifikasi(StatusGateway.EXPIRED, false)
                            }
                        }
                    }
                }
                HasilCekStatus.GalatJaringan -> {
                    // L-13: QR sudah kedaluwarsa → berhenti menunggu; Payment tetap PENDING (V7),
                    // pengecekan dilanjutkan worker saat internet kembali.
                    if (jam.sekarang() >= kedaluwarsa) return HasilVerifikasi(StatusGateway.PENDING, false)
                    // Backoff hingga 30 detik; jangan pernah gagalkan pembayaran (V7).
                    backoffMs = minOf(backoffMs * 2, 30_000L)
                    penunda(backoffMs)
                    continue
                }
                HasilCekStatus.TidakDitemukan -> {
                    return HasilVerifikasi(StatusGateway.FAILED, false)
                }
            }
            // Jeda polling: 3 detik (2 menit pertama), lalu 5 detik.
            val jeda = if (jam.sekarang() - mulai < 120_000L) 3_000L else 5_000L
            // Jangan tidur melewati kedaluwarsa; cek terakhir dilakukan tepat setelahnya.
            val sisa = kedaluwarsa - jam.sekarang()
            if (sisa <= 0) continue // iterasi berikut akan mengakhiri sebagai EXPIRED
            penunda(minOf(jeda, sisa))
        }
    }

    /** Satu kali cek status (dipakai VerifikasiWorker): tanpa loop polling. */
    suspend fun cekSekali(
        paymentId: String,
        gateway: PaymentGateway,
        kasirId: String,
        izinkanStokMinus: Boolean,
    ): StatusGateway {
        val payment = port.ambilPaymentById(paymentId) ?: return StatusGateway.FAILED
        val gatewayOrderId = payment.gatewayOrderId ?: return StatusGateway.FAILED
        return when (val hasil = gateway.cekStatus(gatewayOrderId)) {
            is HasilCekStatus.Status -> {
                when (hasil.status) {
                    StatusGateway.SUCCESS -> {
                        paymentUseCase.terapkanHasilGateway(paymentId, StatusGateway.SUCCESS, hasil.jumlah, kasirId, izinkanStokMinus)
                        StatusGateway.SUCCESS
                    }
                    StatusGateway.FAILED -> {
                        paymentUseCase.terapkanHasilGateway(paymentId, StatusGateway.FAILED, null, kasirId, izinkanStokMinus)
                        StatusGateway.FAILED
                    }
                    StatusGateway.EXPIRED -> {
                        paymentUseCase.terapkanHasilGateway(paymentId, StatusGateway.EXPIRED, null, kasirId, izinkanStokMinus)
                        StatusGateway.EXPIRED
                    }
                    StatusGateway.PENDING -> StatusGateway.PENDING
                }
            }
            else -> StatusGateway.PENDING
        }
    }

    /** Batalkan QR lalu cek status sekali lagi (V8: bila ternyata sudah dibayar → SUCCESS). */
    suspend fun batalkanDanCekUlang(
        paymentId: String,
        gateway: PaymentGateway,
        kasirId: String,
        izinkanStokMinus: Boolean,
    ): HasilVerifikasi {
        val payment = port.ambilPaymentById(paymentId)
            ?: return HasilVerifikasi(StatusGateway.FAILED, false)
        val gatewayOrderId = payment.gatewayOrderId
            ?: return HasilVerifikasi(StatusGateway.FAILED, false)
        gateway.batalkan(gatewayOrderId)
        return when (val hasil = gateway.cekStatus(gatewayOrderId)) {
            is HasilCekStatus.Status -> when (hasil.status) {
                StatusGateway.SUCCESS -> {
                    val lunas = paymentUseCase.terapkanHasilGateway(
                        paymentId, StatusGateway.SUCCESS, hasil.jumlah, kasirId, izinkanStokMinus,
                    )
                    HasilVerifikasi(StatusGateway.SUCCESS, lunas, perluTinjau = !lunas && perluTinjau(payment.orderId))
                }
                StatusGateway.FAILED -> {
                    paymentUseCase.terapkanHasilGateway(paymentId, StatusGateway.FAILED, null, kasirId, izinkanStokMinus)
                    HasilVerifikasi(StatusGateway.FAILED, false)
                }
                StatusGateway.EXPIRED -> {
                    paymentUseCase.terapkanHasilGateway(paymentId, StatusGateway.EXPIRED, null, kasirId, izinkanStokMinus)
                    HasilVerifikasi(StatusGateway.EXPIRED, false)
                }
                // M-07: gateway belum mengonfirmasi batal (mis. Xendit tanpa endpoint batal) → QR
                // masih bisa dibayar. Payment tetap PENDING; worker menangkap pembayaran terlambat.
                StatusGateway.PENDING -> HasilVerifikasi(StatusGateway.PENDING, false)
            }
            else -> HasilVerifikasi(StatusGateway.PENDING, false)
        }
    }
}
