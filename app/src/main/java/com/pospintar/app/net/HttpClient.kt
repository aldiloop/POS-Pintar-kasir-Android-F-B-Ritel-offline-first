package com.pospintar.app.net

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineDispatcher
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Klien HTTP internal (T10A.1, R43-AC1, R44-AC7, R17-AC1).
 *
 * Dipakai ulang oleh sync REST (T10A) dan gateway pembayaran (T13A). Aturan:
 * - HTTPS saja. URL `http://` ditolak (kecuali bila pemanggil unit test memakai
 *   [HttpClientPalsu]); di rilis, network security config juga melarang cleartext (T10A.12).
 * - Timeout 10 detik per permintaan (R17-AC1); sync memakai timeout yang sama.
 * - Header/body TIDAK PERNAH dicatat di log (R34, R44-AC6): token dan payload pembayaran
 *   tidak boleh bocor ke logcat.
 * - Body respons dibatasi [UKURAN_RESPON_MAKS] (D4); lebih besar → [HasilHttp.GalatJaringan].
 * - Tanpa library pihak ketiga (spec §2.1): `HttpURLConnection` bawaan platform.
 */
data class ResponHttp(val kode: Int, val isi: String) {
    /** true untuk 2xx. */
    val sukses: Boolean get() = kode in 200..299
}

/** Hasil satu panggilan HTTP, tanpa exception untuk kasus jaringan yang umum. */
sealed interface HasilHttp {
    data class Ok(val respon: ResponHttp) : HasilHttp
    /** Tidak ada internet / DNS gagal / koneksi putus: coba lagi nanti (backoff). */
    data class GalatJaringan(val pesan: String) : HasilHttp
    /** Server tidak merespons dalam batas waktu: coba lagi nanti. */
    data object WaktuHabis : HasilHttp
}

interface HttpClient {
    suspend fun get(url: String, header: Map<String, String> = emptyMap()): HasilHttp
    suspend fun post(url: String, header: Map<String, String> = emptyMap(), body: String = ""): HasilHttp
}

/**
 * Implementasi nyata di atas `HttpURLConnection`. Panggilan jaringan yang blocking SELALU
 * dipindah ke [io] (default `Dispatchers.IO`) di sini, sehingga aman dipanggil dari
 * `viewModelScope` (main thread). Perbaikan H-01: sebelumnya dipanggil langsung di main
 * thread, sehingga Android melempar `NetworkOnMainThreadException` (QRIS gateway crash,
 * tes koneksi sync/gateway selalu gagal).
 */
class HttpClientNyata(
    private val timeoutMs: Int = 10_000,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    /** Batas ukuran body respons dalam byte (D4): body lebih besar ditolak tanpa dibaca habis. */
    private val batasRespon: Int = UKURAN_RESPON_MAKS,
) : HttpClient {
    override suspend fun get(url: String, header: Map<String, String>): HasilHttp =
        withContext(io) { panggil("GET", url, header, null) }

    override suspend fun post(url: String, header: Map<String, String>, body: String): HasilHttp =
        withContext(io) { panggil("POST", url, header, body) }

    private fun panggil(metode: String, url: String, header: Map<String, String>, body: String?): HasilHttp {
        require(url.startsWith("https://")) { "URL harus https://" }
        var koneksi: HttpURLConnection? = null
        return try {
            koneksi = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = metode
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("Accept", "application/json")
                for ((k, v) in header) setRequestProperty(k, v)
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
                }
            }
            val kode = koneksi.responseCode
            val aliran = if (kode < HttpURLConnection.HTTP_BAD_REQUEST) koneksi.inputStream else koneksi.errorStream
            // D4: tolak lebih awal bila server mengumumkan body lebih besar dari batas.
            if (koneksi.contentLengthLong > batasRespon) {
                aliran?.close()
                return HasilHttp.GalatJaringan(PESAN_TERLALU_BESAR)
            }
            val isi = if (aliran == null) "" else aliran.use { bacaTerbatas(it, batasRespon) }
                ?: return HasilHttp.GalatJaringan(PESAN_TERLALU_BESAR)
            HasilHttp.Ok(ResponHttp(kode, isi))
        } catch (e: SocketTimeoutException) {
            HasilHttp.WaktuHabis
        } catch (e: IOException) {
            HasilHttp.GalatJaringan("Tidak ada internet")
        } finally {
            koneksi?.disconnect()
        }
    }
}

/** Batas bawaan ukuran body respons HTTP: 8 MiB (D4). */
const val UKURAN_RESPON_MAKS = 8 * 1024 * 1024

/** Pesan saat body respons melebihi batas. Body/header tidak pernah ikut dicatat. */
internal const val PESAN_TERLALU_BESAR = "Respons server terlalu besar"

/**
 * Baca [aliran] sebagai UTF-8 paling banyak [batas] byte (D4). Hasil null bila isi lebih
 * besar dari [batas], sehingga respons raksasa tidak pernah dimuat utuh ke memori
 * (sebelumnya `readText()` tanpa batas bisa memicu OutOfMemoryError di worker sync).
 */
internal fun bacaTerbatas(aliran: InputStream, batas: Int): String? {
    val keluaran = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0L
    while (true) {
        val n = aliran.read(buffer)
        if (n < 0) break
        total += n
        if (total > batas) return null
        keluaran.write(buffer, 0, n)
    }
    return String(keluaran.toByteArray(), StandardCharsets.UTF_8)
}

/** Klien palsu untuk unit test: antrean respons per (metode, URL), mencatat semua permintaan. */
class HttpClientPalsu : HttpClient {
    data class Permintaan(val metode: String, val url: String, val header: Map<String, String>, val body: String?)

    val permintaan = mutableListOf<Permintaan>()
    private val antrean = ArrayDeque<HasilHttp>()
    /** Respons default bila antrean kosong. */
    var bawaan: HasilHttp = HasilHttp.GalatJaringan("Tidak ada internet")

    fun antre(vararg hasil: HasilHttp) {
        antrean.addAll(hasil)
    }

    fun ok(kode: Int = 200, isi: String = "{}") = HasilHttp.Ok(ResponHttp(kode, isi))

    override suspend fun get(url: String, header: Map<String, String>): HasilHttp {
        permintaan += Permintaan("GET", url, header, null)
        return antrean.removeFirstOrNull() ?: bawaan
    }

    override suspend fun post(url: String, header: Map<String, String>, body: String): HasilHttp {
        permintaan += Permintaan("POST", url, header, body)
        return antrean.removeFirstOrNull() ?: bawaan
    }
}
