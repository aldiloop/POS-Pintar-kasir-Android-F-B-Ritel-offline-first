package com.pospintar.app.payment

import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.net.HasilHttp
import com.pospintar.app.net.HttpClient
import com.pospintar.app.net.JsonSederhana
import java.util.Base64

/**
 * Gateway nyata via [HttpClient] (T13A.1, R16-AC5, R17-AC1).
 *
 * - Hanya URL dasar publik sebagai konstanta; kunci (Server Key / Secret Key) diteruskan
 *   pemanggil dari SecureStore — TIDAK PERNAH ditulis di kode, resource, atau log (R34).
 * - Timeout 10 detik (HttpClientNyata). Basic auth: Base64(kunci + ":").
 * - Midtrans Core API (docs.midtrans.com): POST /v2/charge payment_type qris →
 *   `qr_string` + `transaction_status`; GET /v2/{order_id}/status; POST /v2/{order_id}/cancel.
 * - Xendit QR Code API: POST /qr_codes {external_id, amount, type DYNAMIC} → `qr_string`,
 *   `status` ACTIVE/COMPLETED/EXPIRED; GET /qr_codes/{id}. Xendit TIDAK menyediakan
 *   endpoint batal untuk QR code — QR kedaluwarsa sendiri ([HasilBatal.TidakDidukung]).
 * Kedua implementasi BELUM teruji dengan kunci sandbox pemilik; uji manual T13A.11
 * (kriteria: Order PAID hanya setelah gateway SUCCESS) wajib dilakukan sebelum dipakai
 * menerima pembayaran sungguhan.
 */
class MidtransGateway(
    private val http: HttpClient,
    private val serverKey: String,
    private val sandbox: Boolean,
    private val jamSekarang: () -> Long = { System.currentTimeMillis() },
) : PaymentGateway {
    override val penyedia = PenyediaGateway.MIDTRANS

    private val dasar get() = if (sandbox) "https://api.sandbox.midtrans.com" else "https://api.midtrans.com"

    private fun auth() = mapOf(
        "Authorization" to "Basic " + Base64.getEncoder().encodeToString("$serverKey:".toByteArray(Charsets.UTF_8)),
    )

    override suspend fun buatQris(gatewayOrderId: String, jumlah: Long, kedaluwarsaMenit: Int): HasilBuatQris {
        val body = JsonSederhana.tulis(
            mapOf(
                "payment_type" to "qris",
                "transaction_details" to mapOf("order_id" to gatewayOrderId, "gross_amount" to jumlah),
                "qris" to mapOf("acquirer" to "gopay"),
                "custom_expiry" to mapOf("expiry_duration" to kedaluwarsaMenit, "unit" to "minute"),
            ),
        )
        return when (val h = http.post("$dasar/v2/charge", auth(), body)) {
            is HasilHttp.WaktuHabis, is HasilHttp.GalatJaringan ->
                HasilBuatQris.Gagal("Tidak ada internet. Coba lagi.")
            is HasilHttp.Ok -> {
                val r = h.respon
                if (r.kode == 401 || r.kode == 403) return HasilBuatQris.TanpaKunci
                if (!r.sukses) return HasilBuatQris.Gagal("Gateway menolak permintaan (kode ${r.kode}).")
                val json = jsonAman(r.isi) ?: return HasilBuatQris.Gagal("Respons gateway tidak bisa dibaca.")
                val qr = JsonSederhana.str(json, "qr_string")
                val status = JsonSederhana.str(json, "transaction_status") ?: "pending"
                if (qr.isNullOrBlank()) return HasilBuatQris.Gagal("Gateway tidak mengembalikan kode QR.")
                if (petakanStatusPenyedia(penyedia, status) == StatusGateway.EXPIRED) {
                    return HasilBuatQris.Gagal("QR sudah kedaluwarsa di gateway.")
                }
                HasilBuatQris.Berhasil(
                    QrisDibuat(gatewayOrderId, qr, jamSekarang() + kedaluwarsaMenit * 60_000L),
                )
            }
        }
    }

    override suspend fun cekStatus(gatewayOrderId: String): HasilCekStatus {
        return when (val h = http.get("$dasar/v2/$gatewayOrderId/status", auth())) {
            is HasilHttp.WaktuHabis, is HasilHttp.GalatJaringan -> HasilCekStatus.GalatJaringan
            is HasilHttp.Ok -> {
                val r = h.respon
                if (r.kode == 404) return HasilCekStatus.TidakDitemukan
                if (!r.sukses) return HasilCekStatus.GalatJaringan
                val json = jsonAman(r.isi) ?: return HasilCekStatus.GalatJaringan
                // A3: Midtrans mengirim gross_amount sebagai teks desimal ("10000.00").
                val jumlah = JsonSederhana.rupiah(json, "gross_amount")
                HasilCekStatus.Status(petakanStatusPenyedia(penyedia, JsonSederhana.str(json, "transaction_status")), jumlah)
            }
        }
    }

    override suspend fun batalkan(gatewayOrderId: String): HasilBatal {
        return when (val h = http.post("$dasar/v2/$gatewayOrderId/cancel", auth(), "{}")) {
            is HasilHttp.WaktuHabis, is HasilHttp.GalatJaringan -> HasilBatal.GalatJaringan
            is HasilHttp.Ok -> if (h.respon.sukses) HasilBatal.Berhasil else HasilBatal.GalatJaringan
        }
    }

    /**
     * Tes koneksi nyata (T13A.2): satu panggilan baca status order yang tidak ada.
     * 404 = kunci diterima server (order memang tidak ada); 401/403 = kunci salah.
     */
    suspend fun tesKoneksi(): HasilTesKoneksi {
        return when (val h = http.get("$dasar/v2/tes-koneksi-${System.currentTimeMillis()}/status", auth())) {
            is HasilHttp.WaktuHabis, is HasilHttp.GalatJaringan -> HasilTesKoneksi.GalatJaringan
            is HasilHttp.Ok -> when (h.respon.kode) {
                401, 403 -> HasilTesKoneksi.KunciSalah
                404 -> HasilTesKoneksi.Ok
                else -> HasilTesKoneksi.GalatJaringan
            }
        }
    }
}

class XenditGateway(
    private val http: HttpClient,
    private val secretKey: String,
    private val jamSekarang: () -> Long = { System.currentTimeMillis() },
) : PaymentGateway {
    override val penyedia = PenyediaGateway.XENDIT

    private fun auth() = mapOf(
        "Authorization" to "Basic " + Base64.getEncoder().encodeToString("$secretKey:".toByteArray(Charsets.UTF_8)),
        "X-API-VERSION" to "2022-07-31",
    )

    override suspend fun buatQris(gatewayOrderId: String, jumlah: Long, kedaluwarsaMenit: Int): HasilBuatQris {
        val kedaluwarsa = java.time.Instant.ofEpochMilli(jamSekarang() + kedaluwarsaMenit * 60_000L).toString()
        val body = JsonSederhana.tulis(
            mapOf(
                "external_id" to gatewayOrderId,
                "amount" to jumlah,
                "type" to "DYNAMIC",
                "expires_at" to kedaluwarsa,
            ),
        )
        return when (val h = http.post("https://api.xendit.co/qr_codes", auth(), body)) {
            is HasilHttp.WaktuHabis, is HasilHttp.GalatJaringan ->
                HasilBuatQris.Gagal("Tidak ada internet. Coba lagi.")
            is HasilHttp.Ok -> {
                val r = h.respon
                if (r.kode == 401 || r.kode == 403) return HasilBuatQris.TanpaKunci
                if (!r.sukses) return HasilBuatQris.Gagal("Gateway menolak permintaan (kode ${r.kode}).")
                val json = jsonAman(r.isi) ?: return HasilBuatQris.Gagal("Respons gateway tidak bisa dibaca.")
                val qr = JsonSederhana.str(json, "qr_string")
                if (qr.isNullOrBlank()) return HasilBuatQris.Gagal("Gateway tidak mengembalikan kode QR.")
                HasilBuatQris.Berhasil(
                    QrisDibuat(gatewayOrderId, qr, jamSekarang() + kedaluwarsaMenit * 60_000L),
                )
            }
        }
    }

    override suspend fun cekStatus(gatewayOrderId: String): HasilCekStatus {
        return when (val h = http.get("https://api.xendit.co/qr_codes/$gatewayOrderId", auth())) {
            is HasilHttp.WaktuHabis, is HasilHttp.GalatJaringan -> HasilCekStatus.GalatJaringan
            is HasilHttp.Ok -> {
                val r = h.respon
                if (r.kode == 404) return HasilCekStatus.TidakDitemukan
                if (!r.sukses) return HasilCekStatus.GalatJaringan
                val json = jsonAman(r.isi) ?: return HasilCekStatus.GalatJaringan
                val jumlah = JsonSederhana.rupiah(json, "amount")
                HasilCekStatus.Status(petakanStatusPenyedia(penyedia, JsonSederhana.str(json, "status")), jumlah)
            }
        }
    }

    /** Xendit tidak menyediakan endpoint batal QR code; QR kedaluwarsa sendiri. */
    override suspend fun batalkan(gatewayOrderId: String): HasilBatal = HasilBatal.TidakDidukung

    /** Tes koneksi nyata (T13A.2): satu panggilan baca daftar QR (limit 1). */
    suspend fun tesKoneksi(): HasilTesKoneksi {
        return when (val h = http.get("https://api.xendit.co/qr_codes?limit=1", auth())) {
            is HasilHttp.WaktuHabis, is HasilHttp.GalatJaringan -> HasilTesKoneksi.GalatJaringan
            is HasilHttp.Ok -> when (h.respon.kode) {
                401, 403 -> HasilTesKoneksi.KunciSalah
                in 200..299 -> HasilTesKoneksi.Ok
                else -> HasilTesKoneksi.GalatJaringan
            }
        }
    }
}

/**
 * Parse JSON respons gateway tanpa melempar exception (perbaikan H-01): respons yang bukan JSON
 * (contoh halaman HTML dari proxy/Wi-Fi publik) dianggap "tidak bisa dibaca", bukan crash.
 */
internal fun jsonAman(teks: String): Map<String, Any?>? = runCatching { JsonSederhana.parseObjek(teks) }.getOrNull()
