package com.pospintar.app.payment

import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.util.Jam

/** Jam palsu untuk test verifikasi (V1–V16): waktu hanya maju bila test memajukannya. */
class JamPalsu(var waktu: Long) : Jam {
    override fun sekarang(): Long = waktu
    fun maju(ms: Long) { waktu += ms }
}

/**
 * Gateway palsu untuk test verifikasi (T13A.11, V1–V16).
 * [urutan] berisi status mentah berikutnya ("pending", "settlement", "deny", "expire",
 * "COMPLETED", "ACTIVE", "unknown", …) atau "GALAT" (galat jaringan) / "TIDAK_ADA" (404).
 * Status mentah dipetakan lewat [petakanStatusPenyedia] seperti gateway nyata.
 * [onCek] dipanggil setiap cekStatus — dipakai test untuk memajukan jam palsu.
 */
class FakePaymentGateway(
    var urutan: ArrayDeque<Any> = ArrayDeque(),
    override val penyedia: PenyediaGateway = PenyediaGateway.MIDTRANS,
    var jumlahBerikutnya: Long? = null,
    var onCek: (() -> Unit)? = null,
) : PaymentGateway {
    var batalkanDipanggil = 0
    val buatQrisDipanggil = mutableListOf<String>()

    override suspend fun buatQris(gatewayOrderId: String, jumlah: Long, kedaluwarsaMenit: Int): HasilBuatQris {
        buatQrisDipanggil += gatewayOrderId
        return HasilBuatQris.Berhasil(
            QrisDibuat(gatewayOrderId, "000201010212QR-PALSU", System.currentTimeMillis() + kedaluwarsaMenit * 60_000L),
        )
    }

    override suspend fun cekStatus(gatewayOrderId: String): HasilCekStatus {
        onCek?.invoke()
        return when (val next = urutan.removeFirstOrNull() ?: "pending") {
            "GALAT" -> HasilCekStatus.GalatJaringan
            "TIDAK_ADA" -> HasilCekStatus.TidakDitemukan
            is String -> HasilCekStatus.Status(petakanStatusPenyedia(penyedia, next), jumlahBerikutnya)
            else -> HasilCekStatus.Status(StatusGateway.PENDING, null)
        }
    }

    override suspend fun batalkan(gatewayOrderId: String): HasilBatal {
        batalkanDipanggil++
        return HasilBatal.Berhasil
    }
}
