package com.pospintar.app.sync

import com.pospintar.app.net.HasilHttp
import com.pospintar.app.net.HttpClient
import com.pospintar.app.net.JsonSederhana
import com.pospintar.app.net.ResponHttp

/**
 * Server sync v1 in-memory untuk unit test (T10A.13, R43-AC12). Bukan untuk rilis.
 *
 * Mengimplementasikan [HttpClient] (bukan soket HTTP sungguhan) sehingga [RestSyncApi] dapat
 * diuji di JVM tanpa server dan tanpa jaringan. Perilaku:
 * - `Authorization: Bearer <tokenValid>` wajib; token lain → 401.
 * - `GET /v1/health` → `{"ok": true, "serverTime": <serverTime>}`.
 * - `POST /v1/sync/push` → menyimpan perubahan (LWW sederhana per entityId), menolak
 *   entityId berawalan `tolak-` dengan alasan "Validasi gagal.".
 * - `GET /v1/sync/pull?outletId=..&cursor=..&limit=..` → perubahan outlet itu setelah cursor
 *   (cursor = offset indeks sebagai string), `nextCursor`, `hasMore`.
 * - [gagal500] = true → semua panggilan menjawab 500 (untuk test backoff).
 */
class FakeSyncServer(
    var tokenValid: String = "token-oke",
    var serverTime: Long = 1_700_000_000_000L,
    var gagal500: Boolean = false,
) : HttpClient {

    data class Rekaman(
        val entityType: String,
        val entityId: String,
        val outletId: String,
        val operasi: String,
        val updatedAt: Long,
        val payload: String,
    )

    /** Semua perubahan yang pernah diterima server, urut kedatangan (= urutan pull). */
    val rekaman = mutableListOf<Rekaman>()
    val pushDiterima = mutableListOf<List<Rekaman>>()
    val permintaan = mutableListOf<Triple<String, String, Map<String, String>>>()

    private fun sah(header: Map<String, String>): Boolean =
        header["Authorization"] == "Bearer $tokenValid"

    private fun ok(isi: String) = HasilHttp.Ok(ResponHttp(200, isi))

    override suspend fun get(url: String, header: Map<String, String>): HasilHttp {
        permintaan += Triple("GET", url, header)
        if (gagal500) return HasilHttp.Ok(ResponHttp(500, "{}"))
        if (!sah(header)) return HasilHttp.Ok(ResponHttp(401, "{}"))
        val path = url.substringAfter("/v1/", "")
        return when {
            path == "health" || path.startsWith("health?") -> ok(
                "{\"ok\":true,\"serverTime\":$serverTime}"
            )
            path.startsWith("sync/pull") -> {
                val query = url.substringAfter("?", "")
                val param = query.split("&").mapNotNull {
                    val kv = it.split("=", limit = 2)
                    if (kv.size == 2) kv[0] to java.net.URLDecoder.decode(kv[1], Charsets.UTF_8.name()) else null
                }.toMap()
                val outletId = param["outletId"] ?: ""
                val limit = (param["limit"]?.toIntOrNull() ?: 500).coerceIn(1, 500)
                val offset = param["cursor"]?.toIntOrNull() ?: 0
                val cocok = rekaman.filter { it.outletId == outletId }
                val potong = cocok.drop(offset).take(limit)
                val berikutnya = offset + potong.size
                val isi = buildString {
                    append("{\"changes\":[")
                    potong.forEachIndexed { i, r ->
                        if (i > 0) append(',')
                        append("{\"entityType\":").append(JsonSederhana.tulis(r.entityType))
                        append(",\"entityId\":").append(JsonSederhana.tulis(r.entityId))
                        append(",\"outletId\":").append(JsonSederhana.tulis(r.outletId))
                        append(",\"operasi\":").append(JsonSederhana.tulis(r.operasi))
                        append(",\"updatedAt\":").append(r.updatedAt)
                        append(",\"payload\":").append(r.payload).append('}')
                    }
                    append("],\"nextCursor\":")
                    append(if (berikutnya < cocok.size) JsonSederhana.tulis(berikutnya.toString()) else "null")
                    append(",\"hasMore\":").append(berikutnya < cocok.size)
                    append(",\"serverTime\":").append(serverTime).append('}')
                }
                ok(isi)
            }
            else -> HasilHttp.Ok(ResponHttp(404, "{}"))
        }
    }

    override suspend fun post(url: String, header: Map<String, String>, body: String): HasilHttp {
        permintaan += Triple("POST", url, header)
        if (gagal500) return HasilHttp.Ok(ResponHttp(500, "{}"))
        if (!sah(header)) return HasilHttp.Ok(ResponHttp(401, "{}"))
        val isi = JsonSederhana.parseObjek(body) ?: return HasilHttp.Ok(ResponHttp(400, "{}"))
        val changes = JsonSederhana.daftarObjek(isi, "changes")
        val diterima = mutableListOf<String>()
        val ditolak = mutableListOf<Pair<String, String>>()
        val batch = mutableListOf<Rekaman>()
        for (m in changes) {
            val entityId = JsonSederhana.str(m, "entityId") ?: continue
            if (entityId.startsWith("tolak-")) {
                ditolak += entityId to "Validasi gagal."
                continue
            }
            val r = Rekaman(
                entityType = JsonSederhana.str(m, "entityType") ?: "",
                entityId = entityId,
                outletId = JsonSederhana.str(m, "outletId") ?: "",
                operasi = JsonSederhana.str(m, "operasi") ?: "UPSERT",
                updatedAt = JsonSederhana.num(m, "updatedAt") ?: 0L,
                payload = when (val p = m["payload"]) {
                    is Map<*, *> -> JsonSederhana.tulis(p)
                    is String -> p
                    else -> "{}"
                },
            )
            // LWW server sederhana: versi lama tidak menimpa versi baru.
            val lama = rekaman.indexOfFirst { it.entityId == r.entityId }
            if (lama >= 0) {
                if (r.updatedAt >= rekaman[lama].updatedAt) rekaman[lama] = r
            } else {
                rekaman += r
            }
            batch += r
            diterima += entityId
        }
        pushDiterima += batch
        val jawaban = buildString {
            append("{\"accepted\":[")
            append(diterima.joinToString(",") { JsonSederhana.tulis(it) })
            append("],\"rejected\":[")
            append(ditolak.joinToString(",") { (id, alasan) -> "{\"entityId\":${JsonSederhana.tulis(id)},\"alasan\":${JsonSederhana.tulis(alasan)}}" })
            append("],\"serverTime\":").append(serverTime).append('}')
        }
        return ok(jawaban)
    }
}
