package com.pospintar.app.sync

import com.pospintar.app.data.OperasiSync
import com.pospintar.app.data.SyncQueue
import com.pospintar.app.net.HasilHttp
import com.pospintar.app.net.HttpClient
import com.pospintar.app.net.JsonSederhana

/**
 * Klien REST sinkronisasi v1 (T10A.1–T10A.2, R43-AC1).
 *
 * Kontrak server (spec R43-AC1, didokumentasikan lengkap di README T24.4):
 * - `GET /v1/health` → `200 { "ok": true, "serverTime": <epoch ms> }`
 * - `POST /v1/sync/push`, body `{ "deviceId", "changes": [...] }` (maks 200) →
 *   `{ "accepted": [entityId], "rejected": [{ "entityId", "alasan" }], "serverTime" }`
 * - `GET /v1/sync/pull?outletId=<id>&cursor=<c>&limit=500` →
 *   `{ "changes": [...], "nextCursor", "hasMore", "serverTime" }`
 *
 * Header: `Authorization: Bearer <token>` dan `X-Device-Id`. Token/URL tidak pernah dicatat
 * di log atau pesan error (R44-AC6). Hanya HTTPS (T10A.12).
 */
data class PerubahanSync(
    val entityType: String,
    val entityId: String,
    val outletId: String,
    val operasi: OperasiSync,
    val updatedAt: Long,
    /** Payload JSON mentah record (objek datar, tanpa data sensitif — lihat T10.1). */
    val payload: String,
)

data class TolakanSync(val entityId: String, val alasan: String)

data class HasilPush(
    val diterima: List<String>,
    val ditolak: List<TolakanSync>,
    val serverTime: Long?,
)

sealed interface HasilPull {
    data class Sukses(
        val perubahan: List<PerubahanSync>,
        val cursorBerikutnya: String?,
        val masihAda: Boolean,
        val serverTime: Long?,
    ) : HasilPull

    /** HTTP 401/403: sync berhenti, token harus diperbarui Owner (R43-AC2). */
    data object TokenDitolak : HasilPull

    /** 5xx / timeout / tidak ada internet: backoff, coba lagi nanti (R43-AC2). */
    data class Sementara(val pesan: String) : HasilPull
}

sealed interface HasilTesKoneksi {
    data class Ok(val serverTime: Long, val selisihJamMs: Long) : HasilTesKoneksi
    data object TokenDitolak : HasilTesKoneksi
    data class Gagal(val pesan: String) : HasilTesKoneksi
}

class RestSyncApi(
    private val http: HttpClient,
    private val konfigurasi: KonfigurasiSync,
) : SyncApi, SumberPull {

    private fun header(): Map<String, String> = mapOf(
        "Authorization" to "Bearer ${konfigurasi.token}",
        "X-Device-Id" to konfigurasi.deviceId,
    )

    private fun url(path: String) = konfigurasi.urlDasar + path

    /** GET /v1/health (R44-AC1): dipakai tombol "Tes Koneksi" dan peringatan selisih jam. */
    suspend fun tesKoneksi(jamSekarangMs: Long = System.currentTimeMillis()): HasilTesKoneksi {
        return when (val hasil = http.get(url("/v1/health"), header())) {
            is HasilHttp.Ok -> when (hasil.respon.kode) {
                401, 403 -> HasilTesKoneksi.TokenDitolak
                in 200..299 -> {
                    // Dipanggil dari ViewModel tanpa penangkap exception: JSON rusak/terlalu
                    // dalam harus menjadi "Gagal", bukan crash (D4).
                    val isi = JsonSederhana.parseObjekAman(hasil.respon.isi)
                    val serverTime = isi?.let { JsonSederhana.num(it, "serverTime") }
                    if (isi?.let { JsonSederhana.bool(it, "ok") } == true && serverTime != null) {
                        HasilTesKoneksi.Ok(serverTime, jamSekarangMs - serverTime)
                    } else {
                        HasilTesKoneksi.Gagal("Server menjawab di luar format yang diharapkan.")
                    }
                }
                else -> HasilTesKoneksi.Gagal("Server menjawab kode ${hasil.respon.kode}.")
            }
            HasilHttp.WaktuHabis -> HasilTesKoneksi.Gagal("Server tidak merespons.")
            is HasilHttp.GalatJaringan -> HasilTesKoneksi.Gagal("Tidak ada internet.")
        }
    }

    /** Hasil mentah push: dibedakan 401 vs gagal sementara agar [kirimBatch] tidak perlu
     *  panggilan kesehatan tambahan (yang akan memboroskan antrean test dan kuota). */
    sealed interface HasilPushMentah {
        data class Sukses(val hasil: HasilPush) : HasilPushMentah
        data object TokenDitolak : HasilPushMentah
        data class Sementara(val pesan: String) : HasilPushMentah
    }

    /** POST /v1/sync/push (R43-AC1–AC3). Idempoten: kirim ulang perubahan sama tidak duplikat. */
    suspend fun push(perubahan: List<PerubahanSync>): HasilPushMentah {
        if (perubahan.isEmpty()) return HasilPushMentah.Sukses(HasilPush(emptyList(), emptyList(), null))
        val body = StringBuilder()
        body.append("{\"deviceId\":").append(JsonSederhana.tulis(konfigurasi.deviceId)).append(",\"changes\":[")
        for ((i, c) in perubahan.withIndex()) {
            if (i > 0) body.append(',')
            body.append("{\"entityType\":").append(JsonSederhana.tulis(c.entityType))
                .append(",\"entityId\":").append(JsonSederhana.tulis(c.entityId))
                .append(",\"outletId\":").append(JsonSederhana.tulis(c.outletId))
                .append(",\"operasi\":").append(JsonSederhana.tulis(c.operasi.name))
                .append(",\"updatedAt\":").append(c.updatedAt)
                .append(",\"payload\":").append(c.payload).append('}')
        }
        body.append("]}")
        return when (val hasil = http.post(url("/v1/sync/push"), header(), body.toString())) {
            is HasilHttp.Ok -> when (hasil.respon.kode) {
                401, 403 -> HasilPushMentah.TokenDitolak
                in 200..299 -> {
                    // Jawaban rusak/terlalu dalam: server mungkin sudah menerima batch, dan kirim
                    // ulang idempoten, jadi dicoba lagi nanti (bukan diparkir sebagai ditolak).
                    val isi = JsonSederhana.parseObjekAman(hasil.respon.isi)
                        ?: return HasilPushMentah.Sementara("Jawaban server tidak dapat dibaca.")
                    val diterima = (isi["accepted"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val ditolak = JsonSederhana.daftarObjek(isi, "rejected").map {
                        TolakanSync(JsonSederhana.str(it, "entityId") ?: "", JsonSederhana.str(it, "alasan") ?: "Ditolak server.")
                    }
                    HasilPushMentah.Sukses(HasilPush(diterima, ditolak, JsonSederhana.num(isi, "serverTime")))
                }
                // Kode lain (5xx, 408/429, 404/413 karena salah konfigurasi, dst.) menolak seluruh
                // permintaan tanpa alasan per perubahan: dicoba lagi nanti dengan backoff, tidak
                // diparkir. Hanya penolakan per entityId di jawaban 2xx yang diparkir.
                else -> HasilPushMentah.Sementara("Server menjawab kode ${hasil.respon.kode}.")
            }
            HasilHttp.WaktuHabis -> HasilPushMentah.Sementara("Server tidak merespons.")
            is HasilHttp.GalatJaringan -> HasilPushMentah.Sementara("Tidak ada internet.")
        }
    }

    /**
     * Implementasi [SyncApi] untuk [PemrosesAntrean] (T10.2): batch antrean → push.
     * - Setiap entityId disebut di `accepted` dan tidak ada yang ditolak → [HasilKirim.Berhasil].
     * - Selain itu → [HasilKirim.Sebagian] (yang diterima SYNCED, yang ditolak diparkir, yang
     *   tidak disebut server dicoba lagi oleh [PemrosesAntrean] — R43-AC2).
     * - 401/403 → [HasilKirim.Permanen] "Token ditolak server.".
     * - Kode lain, jawaban 2xx tidak terbaca, timeout, tanpa internet → [HasilKirim.Sementara].
     */
    override suspend fun kirimBatch(batch: List<SyncQueue>): HasilKirim {
        val perubahan = batch.map {
            PerubahanSync(it.entityType, it.entityId, it.outletId, it.operasi, it.updatedAt, it.payload)
        }
        return when (val hasil = push(perubahan)) {
            is HasilPushMentah.Sukses -> {
                // Berhasil hanya bila server menyebut setiap entityId di `accepted`. Jawaban 2xx
                // yang tidak menyebut sebagian entri (mis. `{}` dari proxy) bukan konfirmasi:
                // entri itu tetap di antrean dan dicoba lagi oleh PemrosesAntrean.
                val h = hasil.hasil
                val diterima = h.diterima.toSet()
                if (h.ditolak.isEmpty() && batch.all { it.entityId in diterima }) HasilKirim.Berhasil
                else HasilKirim.Sebagian(h.diterima, h.ditolak.associate { it.entityId to it.alasan })
            }
            HasilPushMentah.TokenDitolak -> HasilKirim.Permanen("Token ditolak server.")
            is HasilPushMentah.Sementara -> HasilKirim.Sementara(hasil.pesan)
        }
    }

    /** GET /v1/sync/pull (R43-AC1, AC4). Cursor null = tarik dari awal. */
    override suspend fun pull(outletId: String, cursor: String?, limit: Int): HasilPull {
        val query = buildString {
            append("/v1/sync/pull?outletId=").append(urlEncode(outletId))
            append("&limit=").append(limit.coerceIn(1, 500))
            if (cursor != null) append("&cursor=").append(urlEncode(cursor))
        }
        return when (val hasil = http.get(url(query), header())) {
            is HasilHttp.Ok -> when (hasil.respon.kode) {
                401, 403 -> HasilPull.TokenDitolak
                in 200..299 -> {
                    val isi = JsonSederhana.parseObjekAman(hasil.respon.isi)
                        ?: return HasilPull.Sementara("Jawaban server tidak dapat dibaca.")
                    val perubahan = JsonSederhana.daftarObjek(isi, "changes").mapNotNull { m ->
                        val entityType = JsonSederhana.str(m, "entityType") ?: return@mapNotNull null
                        val entityId = JsonSederhana.str(m, "entityId") ?: return@mapNotNull null
                        val outlet = JsonSederhana.str(m, "outletId") ?: outletId
                        val operasi = JsonSederhana.str(m, "operasi")?.let {
                            runCatching { OperasiSync.valueOf(it) }.getOrNull()
                        } ?: OperasiSync.UPSERT
                        val updatedAt = JsonSederhana.num(m, "updatedAt") ?: return@mapNotNull null
                        val payload = when (val p = m["payload"]) {
                            is Map<*, *> -> JsonSederhana.tulis(p)
                            is String -> p
                            else -> "{}"
                        }
                        PerubahanSync(entityType, entityId, outlet, operasi, updatedAt, payload)
                    }
                    HasilPull.Sukses(
                        perubahan,
                        JsonSederhana.str(isi, "nextCursor"),
                        JsonSederhana.bool(isi, "hasMore") ?: false,
                        JsonSederhana.num(isi, "serverTime"),
                    )
                }
                in 500..599 -> HasilPull.Sementara("Server menjawab kode ${hasil.respon.kode}.")
                else -> HasilPull.Sementara("Server menjawab kode ${hasil.respon.kode}.")
            }
            HasilHttp.WaktuHabis -> HasilPull.Sementara("Server tidak merespons.")
            is HasilHttp.GalatJaringan -> HasilPull.Sementara("Tidak ada internet.")
        }
    }

    private fun urlEncode(teks: String): String =
        java.net.URLEncoder.encode(teks, Charsets.UTF_8.name()).replace("+", "%20")

    companion object {
        /** Batas batch push (R43-AC2) dan pull (R43-AC1). */
        const val BATAS_PUSH = 200
        const val BATAS_PULL = 500
        /** Selisih jam yang memicu peringatan (R43-AC9): 5 menit. */
        const val BATAS_SELISIH_JAM_MS = 5 * 60 * 1000L
    }
}
