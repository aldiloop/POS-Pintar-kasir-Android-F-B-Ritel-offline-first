package com.pospintar.app.sync

import com.pospintar.app.data.OperasiSync
import com.pospintar.app.data.SyncCursor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test [SiklusPull] (T10A.4, R43-AC4). Murni JVM: sumber pull palsu / [FakeSyncServer]
 * dan penyimpanan in-memory, tanpa Room.
 */
class SiklusPullTest {

    private class PenyimpanPalsu(val outlet: List<String>, awal: Map<String, String?> = emptyMap()) : PenyimpanPull {
        val cursor = awal.toMutableMap()
        val diterapkan = mutableListOf<PerubahanSync>()
        var jumlahSimpanCursor = 0

        override suspend fun daftarOutletIds() = outlet
        override suspend fun ambilCursor(outletId: String) =
            if (cursor.containsKey(outletId)) SyncCursor(outletId, cursor[outletId], 0L) else null

        override suspend fun terapkan(outletId: String, batch: List<PerubahanSync>, jamSekarang: Long): HasilTerap {
            diterapkan += batch
            return HasilTerap(batch.size, 0)
        }

        override suspend fun simpanCursor(outletId: String, cursor: String?, waktu: Long) {
            this.cursor[outletId] = cursor
            jumlahSimpanCursor++
        }
    }

    private class SumberPalsu(val jawab: (String, String?) -> HasilPull) : SumberPull {
        var panggilan = 0
        override suspend fun pull(outletId: String, cursor: String?, limit: Int): HasilPull {
            panggilan++
            return jawab(outletId, cursor)
        }
    }

    private fun perubahan(id: String) =
        PerubahanSync("products", id, "o1", OperasiSync.UPSERT, 1000L, "{}")

    private val jam = { 1_700_000_000_000L }

    @Test fun cursorTidakMajuBerhentiDanDilaporkanMacet() = runBlocking {
        // Kode lama: do { ... } while (hasMore) tanpa pengaman → berputar selamanya.
        val sumber = SumberPalsu { _, _ -> HasilPull.Sukses(listOf(perubahan("p1")), "c1", true, null) }
        val penyimpan = PenyimpanPalsu(listOf("o1"))
        val hasil = SiklusPull(sumber, penyimpan, jam).jalankan()
        assertTrue(hasil.pullMacet)
        assertFalse(hasil.gagalSementara)
        assertEquals(2, sumber.panggilan) // null → c1, lalu c1 → c1 (macet)
        assertEquals("c1", penyimpan.cursor["o1"])
    }

    @Test fun cursorKosongDenganHasMoreTidakMengembalikanPosisiKeAwal() = runBlocking {
        val sumber = SumberPalsu { _, _ -> HasilPull.Sukses(emptyList(), null, true, null) }
        val penyimpan = PenyimpanPalsu(listOf("o1"), mapOf("o1" to "c5"))
        val hasil = SiklusPull(sumber, penyimpan, jam).jalankan()
        assertTrue(hasil.pullMacet)
        assertEquals(1, sumber.panggilan)
        assertEquals("c5", penyimpan.cursor["o1"])
        assertEquals(0, penyimpan.jumlahSimpanCursor)
    }

    @Test fun batasHalamanMenghentikanServerYangTerusMemberiCursorBaru() = runBlocking {
        val sumber = SumberPalsu { _, c -> HasilPull.Sukses(emptyList(), ((c?.toInt() ?: 0) + 1).toString(), true, null) }
        val penyimpan = PenyimpanPalsu(listOf("o1"))
        val hasil = SiklusPull(sumber, penyimpan, jam).jalankan()
        assertTrue(hasil.pullMacet)
        assertEquals(SiklusPull.BATAS_HALAMAN, sumber.panggilan)
    }

    @Test fun halamanNormalDitarikSemuaDenganFakeSyncServer() = runBlocking {
        val server = FakeSyncServer()
        val konfigurasi = KonfigurasiSync("https://contoh.test", "token-oke", "dev-1", "A1")
        val api = RestSyncApi(server, konfigurasi)
        repeat(1203) { i ->
            server.rekaman += FakeSyncServer.Rekaman("products", "p$i", "o1", "UPSERT", 1000L, "{}")
        }
        val penyimpan = PenyimpanPalsu(listOf("o1"))
        val hasil = SiklusPull(api, penyimpan) { server.serverTime }.jalankan()
        assertFalse(hasil.pullMacet)
        assertFalse(hasil.tokenDitolak)
        assertFalse(hasil.gagalSementara)
        assertFalse(hasil.jamTidakTepat)
        assertEquals(1203, hasil.diterapkan)
        assertEquals(1203, penyimpan.diterapkan.map { it.entityId }.toSet().size)
    }

    @Test fun tokenDitolakMenghentikanSemuaOutlet() = runBlocking {
        val sumber = SumberPalsu { _, _ -> HasilPull.TokenDitolak }
        val penyimpan = PenyimpanPalsu(listOf("o1", "o2"))
        val hasil = SiklusPull(sumber, penyimpan, jam).jalankan()
        assertTrue(hasil.tokenDitolak)
        assertEquals(1, sumber.panggilan)
        assertEquals(0, penyimpan.jumlahSimpanCursor)
    }

    @Test fun gagalSementaraSatuOutletTidakMenghentikanOutletLain() = runBlocking {
        val sumber = SumberPalsu { o, _ ->
            if (o == "o1") HasilPull.Sementara("Server tidak merespons.")
            else HasilPull.Sukses(listOf(perubahan("p1")), "c1", false, null)
        }
        val penyimpan = PenyimpanPalsu(listOf("o1", "o2"))
        val hasil = SiklusPull(sumber, penyimpan, jam).jalankan()
        assertTrue(hasil.gagalSementara)
        assertEquals(1, hasil.diterapkan)
        assertEquals("c1", penyimpan.cursor["o2"])
        assertFalse(penyimpan.cursor.containsKey("o1"))
    }

    @Test fun jamServerBerbedaJauhDitandai() = runBlocking {
        val sumber = SumberPalsu { _, _ ->
            HasilPull.Sukses(emptyList(), "c1", false, jam() + RestSyncApi.BATAS_SELISIH_JAM_MS + 1)
        }
        val hasil = SiklusPull(sumber, PenyimpanPalsu(listOf("o1")), jam).jalankan()
        assertTrue(hasil.jamTidakTepat)
    }
}
