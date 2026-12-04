package com.pospintar.app.payment

import com.pospintar.app.data.PenyediaGateway

/** Status pembayaran menurut gateway, setelah dipetakan (T13A.3, R17-AC6). */
enum class StatusGateway { PENDING, SUCCESS, FAILED, EXPIRED }

/** QRIS yang dibuat gateway untuk satu Order. */
data class QrisDibuat(
    val gatewayOrderId: String,
    val qrPayload: String,
    val kedaluwarsaPada: Long,
)

sealed interface HasilBuatQris {
    data class Berhasil(val qris: QrisDibuat) : HasilBuatQris
    /** Kunci gateway belum diisi / salah (401/403). */
    data object TanpaKunci : HasilBuatQris
    /** Jaringan/server bermasalah; boleh coba lagi. Pesan aman ditampilkan (tanpa kunci). */
    data class Gagal(val pesan: String) : HasilBuatQris
}

sealed interface HasilCekStatus {
    data class Status(val status: StatusGateway, val jumlah: Long?) : HasilCekStatus
    data object GalatJaringan : HasilCekStatus
    data object TidakDitemukan : HasilCekStatus
}

sealed interface HasilBatal {
    data object Berhasil : HasilBatal
    /** Penyedia tidak menyediakan endpoint batal (QR kedaluwarsa sendiri). */
    data object TidakDidukung : HasilBatal
    data object GalatJaringan : HasilBatal
}

/**
 * Antarmuka gateway pembayaran (T13.5, R16-AC5).
 *
 * Implementasi nyata ([MidtransGateway], [XenditGateway]) memakai [HttpClient] dengan
 * timeout 10 detik dan hanya URL dasar publik sebagai konstanta (R17-AC1). Implementasi
 * stub di bawah ini tanpa panggilan jaringan — untuk test dan Mode Demo (R16-AC7).
 * Kunci TIDAK PERNAH dicatat di log (R34).
 */
interface PaymentGateway {
    val penyedia: PenyediaGateway
    suspend fun buatQris(gatewayOrderId: String, jumlah: Long, kedaluwarsaMenit: Int = 15): HasilBuatQris
    suspend fun cekStatus(gatewayOrderId: String): HasilCekStatus
    suspend fun batalkan(gatewayOrderId: String): HasilBatal
}

/**
 * Pemetaan status mentah penyedia → [StatusGateway] (T13A.3).
 * Status tak dikenal tetap PENDING — tidak pernah dianggap SUCCESS (R39-AC3, V6).
 */
fun petakanStatusPenyedia(penyedia: PenyediaGateway, mentah: String?): StatusGateway {
    val s = mentah?.trim()?.lowercase() ?: return StatusGateway.PENDING
    return when (penyedia) {
        PenyediaGateway.MIDTRANS -> when (s) {
            "settlement", "capture" -> StatusGateway.SUCCESS
            "pending" -> StatusGateway.PENDING
            "deny", "cancel", "failure" -> StatusGateway.FAILED
            "expire" -> StatusGateway.EXPIRED
            else -> StatusGateway.PENDING
        }
        PenyediaGateway.XENDIT -> when (s) {
            "completed", "paid", "settled" -> StatusGateway.SUCCESS
            "active", "pending" -> StatusGateway.PENDING
            "expired" -> StatusGateway.EXPIRED
            "failed" -> StatusGateway.FAILED
            else -> StatusGateway.PENDING
        }
    }
}

/** Hasil tes koneksi gateway (T13A.2): satu panggilan baca, pesan bahasa sehari-hari. */
sealed interface HasilTesKoneksi {
    data object Ok : HasilTesKoneksi
    data object KunciSalah : HasilTesKoneksi
    data object GalatJaringan : HasilTesKoneksi
}

/** Payload QRIS demo — BUKAN QRIS merchant asli; hanya untuk Mode Demo & test. */
const val QRIS_DEMO_STATIS =
    "00020101021126620014COM.DEMO.WWW01199360091400000000010210DEMO00000000303UMI5204541453033605802ID5915POS PINTAR DEMO6007JAKARTA610510155"

private fun qrisDemo(gatewayOrderId: String, jumlah: Long, kedaluwarsaPada: Long) =
    QrisDibuat(gatewayOrderId, QrisPayloadBuilder.buatDinamis(QRIS_DEMO_STATIS, jumlah), kedaluwarsaPada)

/** Stub Midtrans tanpa jaringan (T13.5): QR demo, status selalu PENDING. */
class MidtransGatewayStub(
    private val jamSekarang: () -> Long = { System.currentTimeMillis() },
) : PaymentGateway {
    override val penyedia = PenyediaGateway.MIDTRANS
    override suspend fun buatQris(gatewayOrderId: String, jumlah: Long, kedaluwarsaMenit: Int): HasilBuatQris =
        HasilBuatQris.Berhasil(qrisDemo(gatewayOrderId, jumlah, jamSekarang() + kedaluwarsaMenit * 60_000L))

    override suspend fun cekStatus(gatewayOrderId: String): HasilCekStatus =
        HasilCekStatus.Status(StatusGateway.PENDING, null)

    override suspend fun batalkan(gatewayOrderId: String): HasilBatal = HasilBatal.Berhasil
}

/** Stub Xendit tanpa jaringan (T13.5): QR demo, status selalu PENDING. */
class XenditGatewayStub(
    private val jamSekarang: () -> Long = { System.currentTimeMillis() },
) : PaymentGateway {
    override val penyedia = PenyediaGateway.XENDIT
    override suspend fun buatQris(gatewayOrderId: String, jumlah: Long, kedaluwarsaMenit: Int): HasilBuatQris =
        HasilBuatQris.Berhasil(qrisDemo(gatewayOrderId, jumlah, jamSekarang() + kedaluwarsaMenit * 60_000L))

    override suspend fun cekStatus(gatewayOrderId: String): HasilCekStatus =
        HasilCekStatus.Status(StatusGateway.PENDING, null)

    override suspend fun batalkan(gatewayOrderId: String): HasilBatal = HasilBatal.Berhasil
}
