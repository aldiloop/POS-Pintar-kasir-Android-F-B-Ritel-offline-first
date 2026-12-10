package com.pospintar.app.sync

import com.pospintar.app.data.OperasiSync
import com.pospintar.app.data.SyncQueue
import com.pospintar.app.net.HttpClientPalsu
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test [RestSyncApi] dengan [FakeSyncServer] (T10A.13, R43-AC12 parsial).
 * Murni JVM, tanpa jaringan. Kasus pull-apply ke Room ada di androidTest (PenerapPullTest).
 */
class RestSyncApiTest {

    private val server = FakeSyncServer()
    private val konfigurasi = KonfigurasiSync("https://contoh.test", "token-oke", "dev-1", "A1")
    private val api = RestSyncApi(server, konfigurasi)

    private fun entri(id: Long, entityId: String, updatedAt: Long = 1000L) = SyncQueue(
        id = id, entityType = "orders", entityId = entityId, outletId = "o1",
        operasi = OperasiSync.UPSERT, payload = "{\"id\":\"$entityId\"}", updatedAt = updatedAt, createdAt = updatedAt,
    )

    @Test fun tesKoneksiBerhasil() = runBlocking {
        val hasil = api.tesKoneksi(server.serverTime)
        assertTrue(hasil is HasilTesKoneksi.Ok)
        assertEquals(0L, (hasil as HasilTesKoneksi.Ok).selisihJamMs)
    }

    @Test fun tesKoneksiTokenDitolak() = runBlocking {
        val apiSalah = RestSyncApi(server, konfigurasi.copy(token = "salah"))
        assertTrue(apiSalah.tesKoneksi() is HasilTesKoneksi.TokenDitolak)
    }

    @Test fun tesKoneksiTanpaInternet() = runBlocking {
        val apiMati = RestSyncApi(HttpClientPalsu(), konfigurasi)
        assertTrue(apiMati.tesKoneksi() is HasilTesKoneksi.Gagal)
    }

    /** D4: jawaban health rusak atau bersarang sangat dalam menjadi Gagal, bukan exception di ViewModel. */
    @Test fun tesKoneksiJawabanRusakAtauTerlaluDalamGagalBersih() = runBlocking {
        for (isi in listOf("<html>portal wifi</html>", "[".repeat(10_000))) {
            val http = HttpClientPalsu().apply { antre(ok(200, isi)) }
            val hasil = RestSyncApi(http, konfigurasi).tesKoneksi()
            assertTrue("isi ${isi.take(10)}", hasil is HasilTesKoneksi.Gagal)
        }
    }

    @Test fun pushSemuaDiterima() = runBlocking {
        val hasil = api.kirimBatch(listOf(entri(1, "e1"), entri(2, "e2")))
        assertTrue(hasil is HasilKirim.Berhasil)
        assertEquals(2, server.rekaman.size)
    }

    @Test fun pushSebagianDitolak() = runBlocking {
        val hasil = api.kirimBatch(listOf(entri(1, "e1"), entri(2, "tolak-e2")))
        assertTrue(hasil is HasilKirim.Sebagian)
        val sebagian = hasil as HasilKirim.Sebagian
        assertEquals(listOf("e1"), sebagian.diterima)
        assertEquals("Validasi gagal.", sebagian.ditolak["tolak-e2"])
    }

    @Test fun pushTokenDitolakJadiPermanen() = runBlocking {
        val apiSalah = RestSyncApi(server, konfigurasi.copy(token = "salah"))
        val hasil = apiSalah.kirimBatch(listOf(entri(1, "e1")))
        assertTrue(hasil is HasilKirim.Permanen)
        assertEquals("Token ditolak server.", (hasil as HasilKirim.Permanen).pesan)
    }

    @Test fun pushServer500JadiSementara() = runBlocking {
        server.gagal500 = true
        val hasil = api.kirimBatch(listOf(entri(1, "e1")))
        assertTrue(hasil is HasilKirim.Sementara)
        server.gagal500 = false
    }

    /**
     * Review D2 #1: kode yang menolak seluruh permintaan tanpa alasan per perubahan (408/429
     * sementara, 404/413/400 salah konfigurasi) dicoba lagi nanti, bukan "semua ditolak" yang
     * akan diparkir.
     */
    @Test fun pushKodeTolakSeluruhPermintaanJadiSementara() = runBlocking {
        for (kode in listOf(400, 404, 408, 413, 429, 302)) {
            val http = HttpClientPalsu().apply { antre(ok(kode, "{}")) }
            val hasil = RestSyncApi(http, konfigurasi).kirimBatch(listOf(entri(1, "e1")))
            assertTrue("kode $kode: $hasil", hasil is HasilKirim.Sementara)
            assertEquals("Server menjawab kode $kode.", (hasil as HasilKirim.Sementara).pesan)
        }
    }

    /** Review D2 #1 + D4 #6: jawaban 2xx rusak/bukan objek/terlalu dalam dicoba lagi, tanpa exception. */
    @Test fun pushJawaban2xxTakTerbacaJadiSementara() = runBlocking {
        for (isi in listOf("<html>portal wifi</html>", "[1,2]", "[".repeat(10_000))) {
            val http = HttpClientPalsu().apply { antre(ok(200, isi)) }
            val hasil = RestSyncApi(http, konfigurasi).kirimBatch(listOf(entri(1, "e1")))
            assertTrue("isi ${isi.take(10)}: $hasil", hasil is HasilKirim.Sementara)
            assertEquals("Jawaban server tidak dapat dibaca.", (hasil as HasilKirim.Sementara).pesan)
        }
    }

    /**
     * Review D v2 #5: jawaban 2xx yang tidak menyebut setiap entri di `accepted` bukan Berhasil;
     * yang diterima hanya id yang benar-benar disebut server.
     */
    @Test fun pushJawaban2xxTanpaKonfirmasiLengkapBukanBerhasil() = runBlocking {
        val batch = listOf(entri(1, "e1"), entri(2, "e2"))
        val kasus = mapOf(
            "{}" to emptyList(),
            "{\"accepted\":[],\"rejected\":[]}" to emptyList(),
            "{\"accepted\":[\"e2\"]}" to listOf("e2"),
        )
        for ((isi, harapan) in kasus) {
            val http = HttpClientPalsu().apply { antre(ok(200, isi)) }
            val hasil = RestSyncApi(http, konfigurasi).kirimBatch(batch)
            assertTrue("isi $isi: $hasil", hasil is HasilKirim.Sebagian)
            val sebagian = hasil as HasilKirim.Sebagian
            assertEquals("isi $isi", harapan, sebagian.diterima)
            assertTrue("isi $isi", sebagian.ditolak.isEmpty())
        }
    }

    /** Review D4 #6: envelope pull rusak/terlalu dalam menjadi Sementara, bukan exception. */
    @Test fun pullJawabanTakTerbacaJadiSementara() = runBlocking {
        for (isi in listOf("<html>portal wifi</html>", "{\"changes\":" + "[".repeat(10_000))) {
            val http = HttpClientPalsu().apply { antre(ok(200, isi)) }
            val hasil = RestSyncApi(http, konfigurasi).pull("o1", null)
            assertTrue("isi ${isi.take(10)}: $hasil", hasil is HasilPull.Sementara)
        }
    }

    @Test fun pullMengembalikanPerubahanDenganCursor() = runBlocking {
        api.kirimBatch(listOf(entri(1, "e1"), entri(2, "e2"), entri(3, "e3")))
        val pertama = api.pull("o1", null, limit = 2)
        assertTrue(pertama is HasilPull.Sukses)
        val p1 = pertama as HasilPull.Sukses
        assertEquals(2, p1.perubahan.size)
        assertTrue(p1.masihAda)
        assertEquals("e1", p1.perubahan[0].entityId)
        val kedua = api.pull("o1", p1.cursorBerikutnya, limit = 2)
        val p2 = kedua as HasilPull.Sukses
        assertEquals(1, p2.perubahan.size)
        assertEquals("e3", p2.perubahan[0].entityId)
        assertTrue(!p2.masihAda)
    }

    @Test fun pullTokenDitolak() = runBlocking {
        val apiSalah = RestSyncApi(server, konfigurasi.copy(token = "salah"))
        assertTrue(apiSalah.pull("o1", null) is HasilPull.TokenDitolak)
    }

    @Test fun pullTanpaInternetJadiSementara() = runBlocking {
        val apiMati = RestSyncApi(HttpClientPalsu(), konfigurasi)
        assertTrue(apiMati.pull("o1", null) is HasilPull.Sementara)
    }

    @Test fun pushMengirimHeaderAuthDanDeviceId() = runBlocking {
        api.kirimBatch(listOf(entri(1, "e1")))
        val (metode, url, header) = server.permintaan.last()
        assertEquals("POST", metode)
        assertTrue(url.endsWith("/v1/sync/push"))
        assertEquals("Bearer token-oke", header["Authorization"])
        assertEquals("dev-1", header["X-Device-Id"])
    }
}
