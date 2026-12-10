package com.pospintar.app.sync

import com.pospintar.app.data.OperasiSync
import com.pospintar.app.data.Product
import com.pospintar.app.data.SyncQueue
import com.pospintar.app.data.repository.PayloadSync
import com.pospintar.app.net.HttpClientPalsu
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test logika pengiriman antrean (T10.2, T22.9 parsial). Murni JVM: [AksesAntrean]
 * in-memory dan [SyncApi] palsu, tanpa Room/WorkManager/server.
 */
class PemrosesAntreanTest {

    /**
     * Meniru SyncDao: entri dengan error berawalan "DITOLAK:" diparkir (tidak diambil lagi).
     * [hormatiParkir] = false meniru penyimpanan yang tidak maju (untuk test pengaman putaran).
     */
    private class AksesPalsu(awal: List<SyncQueue>, val hormatiParkir: Boolean = true) : AksesAntrean {
        val antrean = awal.toMutableList()
        val percobaan = mutableMapOf<Long, Int>()
        val errorTerakhir = mutableMapOf<Long, String>()
        val ditandai = mutableListOf<Triple<String, String, Long>>()

        override suspend fun ambilBatch(batas: Int): List<SyncQueue> = antrean
            .filter { !hormatiParkir || errorTerakhir[it.id]?.startsWith("DITOLAK:") != true }
            .take(batas)

        override suspend fun hapus(ids: List<Long>) {
            antrean.removeAll { it.id in ids }
        }

        override suspend fun tambahPercobaan(id: Long, error: String) {
            percobaan[id] = (percobaan[id] ?: 0) + 1
            errorTerakhir[id] = error
        }

        override suspend fun tandaiDitolak(id: Long, alasan: String) = tambahPercobaan(id, alasan)

        /** Meniru SyncDao.kirimUlangDitolak. */
        fun kirimUlangDitolak() {
            for ((id, e) in errorTerakhir.toMap()) {
                if (e.startsWith("DITOLAK:")) {
                    errorTerakhir.remove(id)
                    percobaan[id] = 0
                }
            }
        }

        fun diparkir() = antrean.filter { errorTerakhir[it.id]?.startsWith("DITOLAK:") == true }

        override suspend fun tandaiSynced(entityType: String, entityId: String, updatedAt: Long) {
            ditandai += Triple(entityType, entityId, updatedAt)
        }
    }

    private fun entri(id: Long, entityId: String = "e$id") = SyncQueue(
        id = id, entityType = "orders", entityId = entityId, outletId = "o1",
        operasi = OperasiSync.UPSERT, payload = "{}", updatedAt = 1000L, createdAt = 1000L,
    )

    private fun prosesDengan(akses: AksesPalsu, api: SyncApi) = runBlocking {
        PemrosesAntrean(akses, api).proses()
    }

    @Test fun suksesMenghapusSemua() {
        val akses = AksesPalsu(listOf(entri(1), entri(2), entri(3)))
        val hasil = prosesDengan(akses, FakeSyncApi())
        assertEquals(3, hasil.terkirim)
        assertFalse(hasil.dilewati)
        assertFalse(hasil.gagalSementara)
        assertTrue(akses.antrean.isEmpty())
        // T10.4: record sumber ikut ditandai SYNCED (dengan guard updatedAt).
        assertEquals(3, akses.ditandai.size)
        assertEquals(Triple("orders", "e1", 1000L), akses.ditandai[0])
    }

    @Test fun gagalTidakMenandaiSynced() {
        val akses = AksesPalsu(listOf(entri(1)))
        prosesDengan(akses, FakeSyncApi().apply { aturGagalSementara("timeout") })
        assertTrue(akses.ditandai.isEmpty())
        assertEquals(1, akses.antrean.size)
    }

    @Test fun gagalSementaraMempertahankanAntreanDanMencatatPercobaan() {
        val akses = AksesPalsu(listOf(entri(1), entri(2)))
        val hasil = prosesDengan(akses, FakeSyncApi().apply { aturGagalSementara("timeout") })
        assertEquals(0, hasil.terkirim)
        assertTrue(hasil.gagalSementara)
        assertEquals(2, akses.antrean.size)
        assertEquals(1, akses.percobaan[1])
        assertEquals(1, akses.percobaan[2])
        assertEquals("timeout", akses.errorTerakhir[1])
    }

    @Test fun gagalPermanenMempertahankanAntreanTanpaRetry() {
        val akses = AksesPalsu(listOf(entri(1)))
        val hasil = prosesDengan(akses, FakeSyncApi().apply { aturGagalPermanen("401 token kedaluwarsa") })
        assertEquals(0, hasil.terkirim)
        assertFalse(hasil.gagalSementara)
        assertTrue(hasil.tokenDitolak)
        assertEquals(1, akses.antrean.size)
        assertTrue(akses.errorTerakhir[1]!!.startsWith("PERMANEN:"))
    }

    /** Server menolak sebagian: yang diterima per batch, yang berawalan "tolak-" ditolak. */
    private fun apiTolakAwalan() = FakeSyncApi { batch ->
        val (tolak, terima) = batch.partition { it.entityId.startsWith("tolak-") }
        if (tolak.isEmpty()) HasilKirim.Berhasil
        else HasilKirim.Sebagian(terima.map { it.entityId }, tolak.associate { it.entityId to "Validasi gagal." })
    }

    @Test fun ditolakDiKepalaAntreanTidakMenahanEntriLain() {
        // Kode lama berhenti setelah batch pertama yang Sebagian dan mengambil ulang entri yang
        // ditolak di kepala antrean selamanya: hanya 199 terkirim, 51 tertahan.
        val semua = listOf(entri(1, "tolak-1")) + (2L..250L).map { entri(it) }
        val akses = AksesPalsu(semua)
        val api = apiTolakAwalan()
        val hasil = prosesDengan(akses, api)
        assertEquals(249, hasil.terkirim)
        assertEquals(1, hasil.ditolak)
        assertFalse(hasil.gagalSementara)
        assertEquals(listOf(1L), akses.antrean.map { it.id })
        assertEquals(1, akses.percobaan[1])
        assertTrue(akses.errorTerakhir[1]!!.startsWith(PemrosesAntrean.AWALAN_DITOLAK))
        assertTrue(akses.errorTerakhir[1]!!.contains("Validasi gagal."))

        // Proses kedua: entri parkir tidak dikirim ulang, percobaan tidak naik.
        val jumlahKirim = api.terkirim.size
        val kedua = prosesDengan(akses, api)
        assertEquals(0, kedua.terkirim)
        assertEquals(0, kedua.ditolak)
        assertEquals(jumlahKirim, api.terkirim.size)
        assertEquals(1, akses.percobaan[1])
    }

    @Test fun kirimUlangDitolakMengembalikanEntriKeAntrean() {
        val akses = AksesPalsu(listOf(entri(1, "tolak-1"), entri(2)))
        val api = apiTolakAwalan()
        prosesDengan(akses, api)
        assertEquals(1, akses.diparkir().size)
        akses.kirimUlangDitolak()
        assertTrue(akses.diparkir().isEmpty())
        val sebelum = api.terkirim.size
        val hasil = prosesDengan(akses, api)
        assertEquals(sebelum + 1, api.terkirim.size)
        assertEquals("tolak-1", api.terkirim.last().single().entityId)
        assertEquals(1, hasil.ditolak)
    }

    @Test fun seluruhBatchDitolakBerhentiDiBatchItu() {
        // Penolakan menyeluruh (misal 4xx untuk seluruh request) tidak memarkir semua antrean
        // dalam satu kali jalan; sisanya menunggu jalan berikutnya.
        val akses = AksesPalsu((1L..250L).map { entri(it, "tolak-$it") })
        val api = apiTolakAwalan()
        val hasil = prosesDengan(akses, api)
        assertEquals(1, api.terkirim.size)
        assertEquals(PemrosesAntrean.BATAS_BATCH, hasil.ditolak)
        assertEquals(250, akses.antrean.size)
        assertEquals(PemrosesAntrean.BATAS_BATCH, akses.diparkir().size)
        // Jalan berikutnya memproses sisanya, bukan mengulang yang sudah diparkir.
        val kedua = prosesDengan(akses, api)
        assertEquals(50, kedua.ditolak)
        assertEquals(50, api.terkirim[1].size)
    }

    @Test fun entriTakDisebutServerDipertahankanSebagaiGagalSementara() {
        val akses = AksesPalsu(listOf(entri(1, "e1"), entri(2, "e2")))
        val api = FakeSyncApi { HasilKirim.Sebagian(listOf("e1"), emptyMap()) }
        val hasil = prosesDengan(akses, api)
        assertEquals(1, hasil.terkirim)
        assertTrue(hasil.gagalSementara)
        assertEquals(1, api.terkirim.size)
        assertEquals(listOf(2L), akses.antrean.map { it.id })
        assertEquals(1, akses.percobaan[2])
        assertTrue(akses.diparkir().isEmpty())
    }

    @Test fun penyimpananTidakMajuTidakBerputarSelamanya() {
        val akses = AksesPalsu(listOf(entri(1, "tolak-1"), entri(2)), hormatiParkir = false)
        val api = apiTolakAwalan()
        val hasil = prosesDengan(akses, api)
        assertTrue(hasil.gagalSementara)
        assertEquals(1, api.terkirim.size)
    }

    @Test fun tokenDitolakTidakMenghapusApaPun() {
        val akses = AksesPalsu((1L..3L).map { entri(it) })
        val api = FakeSyncApi().apply { aturGagalPermanen("Token ditolak server.") }
        val hasil = prosesDengan(akses, api)
        assertTrue(hasil.tokenDitolak)
        assertFalse(hasil.gagalSementara)
        assertEquals(3, akses.antrean.size)
        assertTrue(akses.ditandai.isEmpty())
        assertTrue(akses.diparkir().isEmpty())
        assertEquals(1, api.terkirim.size)
    }

    @Test fun ujungKeUjungDenganFakeSyncServer() {
        val server = FakeSyncServer()
        val api = RestSyncApi(server, KonfigurasiSync("https://contoh.test", "token-oke", "dev-1", "A1"))
        val akses = AksesPalsu(listOf(entri(1, "tolak-1")) + (2L..5L).map { entri(it) })
        val hasil = prosesDengan(akses, api)
        assertEquals(4, hasil.terkirim)
        assertEquals(1, hasil.ditolak)
        assertEquals(4, server.rekaman.size)
        assertEquals(listOf(1L), akses.diparkir().map { it.id })
    }

    @Test fun dilewatiTidakMenghapusApaPun() {
        val akses = AksesPalsu(listOf(entri(1), entri(2)))
        val hasil = prosesDengan(akses, NoOpSyncApi)
        assertEquals(0, hasil.terkirim)
        assertTrue(hasil.dilewati)
        assertEquals(2, akses.antrean.size)
    }

    @Test fun batchDibagi200() {
        val semua = (1L..250L).map { entri(it) }
        val akses = AksesPalsu(semua)
        val api = FakeSyncApi { batch ->
            assertTrue(batch.size <= PemrosesAntrean.BATAS_BATCH)
            HasilKirim.Berhasil
        }
        val hasil = prosesDengan(akses, api)
        assertEquals(250, hasil.terkirim)
        assertEquals(2, api.terkirim.size)
        assertTrue(akses.antrean.isEmpty())
    }

    @Test fun sebagianYangDiterimaDihapusYangDitolakDicatat() {
        val akses = AksesPalsu(listOf(entri(1, "e1"), entri(2, "e2")))
        val api = FakeSyncApi { HasilKirim.Sebagian(listOf("e1"), mapOf("e2" to "Validasi gagal.")) }
        val hasil = prosesDengan(akses, api)
        assertEquals(1, hasil.terkirim)
        assertFalse(hasil.gagalSementara)
        assertEquals(1, akses.antrean.size)
        assertEquals("e2", akses.antrean[0].entityId)
        assertEquals(1, akses.percobaan[2])
        assertTrue(akses.errorTerakhir[2]!!.contains("Validasi gagal."))
        assertEquals(listOf(Triple("orders", "e1", 1000L)), akses.ditandai)
    }

    /**
     * Review D2 #1: HTTP 429/408/404 atau jawaban 2xx tak terbaca dari [RestSyncApi] tidak
     * memarkir antrean; entri tetap bisa dikirim ulang otomatis pada proses berikutnya.
     */
    @Test fun penolakanSeluruhPermintaanTidakMemarkirAntrean() {
        val jawaban = listOf(
            HttpClientPalsu().ok(429, "{}"),
            HttpClientPalsu().ok(408, "{}"),
            HttpClientPalsu().ok(404, "{}"),
            HttpClientPalsu().ok(200, "<html>portal wifi</html>"),
        )
        for (j in jawaban) {
            val akses = AksesPalsu(listOf(entri(1), entri(2)))
            val http = HttpClientPalsu().apply { antre(j) }
            val api = RestSyncApi(http, KonfigurasiSync("https://contoh.test", "token", "dev-1", "A1"))
            val hasil = prosesDengan(akses, api)
            assertTrue("$j", hasil.gagalSementara)
            assertEquals("$j", 0, hasil.ditolak)
            assertTrue("$j", akses.diparkir().isEmpty())
            assertEquals("$j", 2, akses.antrean.size)
            assertEquals("$j", 1, akses.percobaan[1])
            // Proses berikutnya mengambil entri yang sama lagi (tidak diparkir).
            assertEquals("$j", 2, runBlocking { akses.ambilBatch(200) }.size)
        }
    }

    /**
     * Review D v2 #5: jawaban 200 `{}` (mis. dari proxy) tidak mengonfirmasi apa pun. Tidak ada
     * entri yang ditandai SYNCED, dihapus, atau diparkir; semuanya dicoba lagi nanti.
     */
    @Test fun jawaban200KosongTidakMenghapusAntrean() {
        val akses = AksesPalsu(listOf(entri(1), entri(2)))
        val http = HttpClientPalsu().apply { antre(ok(200, "{}")) }
        val api = RestSyncApi(http, KonfigurasiSync("https://contoh.test", "token", "dev-1", "A1"))
        val hasil = prosesDengan(akses, api)
        assertTrue(hasil.gagalSementara)
        assertEquals(0, hasil.terkirim)
        assertEquals(0, hasil.ditolak)
        assertTrue(akses.ditandai.isEmpty())
        assertEquals(2, akses.antrean.size)
        assertTrue(akses.diparkir().isEmpty())
        assertEquals(1, akses.percobaan[1])
        assertEquals(1, akses.percobaan[2])
    }

    /** Review D v2 #5: `accepted` hanya sebagian batch, tanpa `rejected` → hanya yang disebut dihapus. */
    @Test fun acceptedSebagianHanyaMenghapusYangDisebut() {
        val akses = AksesPalsu(listOf(entri(1), entri(2), entri(3)))
        val http = HttpClientPalsu().apply { antre(ok(200, "{\"accepted\":[\"e1\",\"e3\"]}")) }
        val api = RestSyncApi(http, KonfigurasiSync("https://contoh.test", "token", "dev-1", "A1"))
        val hasil = prosesDengan(akses, api)
        assertTrue(hasil.gagalSementara)
        assertEquals(2, hasil.terkirim)
        assertEquals(0, hasil.ditolak)
        assertEquals(listOf("e2"), akses.antrean.map { it.entityId })
        assertEquals(listOf("e1", "e3"), akses.ditandai.map { it.second })
        assertTrue(akses.diparkir().isEmpty())
        assertEquals(1, akses.percobaan[2])
    }

    @Test fun payloadProdukTidakMembawaStokCache() {
        val produk = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Kopi",
            hargaJual = 10_000, stokAwal = 5, stok = 7, createdAt = 1L, updatedAt = 2L,
        )
        val payload = PayloadSync.produk(produk, 2L).payload
        assertTrue(payload.contains("\"stokAwal\":5"))
        // Stok cache (kolom `stok`) tidak boleh ikut payload: sumber kebenaran stok adalah
        // stokAwal + Σ StockMovement (R43-AC6).
        assertFalse(payload.contains("\"stok\":"))
        assertTrue(payload.contains("\"hargaJual\":10000"))
    }
}
