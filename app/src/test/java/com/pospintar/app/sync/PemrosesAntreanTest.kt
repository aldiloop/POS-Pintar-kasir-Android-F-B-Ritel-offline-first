package com.pospintar.app.sync

import com.pospintar.app.data.OperasiSync
import com.pospintar.app.data.Product
import com.pospintar.app.data.SyncQueue
import com.pospintar.app.data.repository.PayloadSync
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

    private class AksesPalsu(awal: List<SyncQueue>) : AksesAntrean {
        val antrean = awal.toMutableList()
        val percobaan = mutableMapOf<Long, Int>()
        val errorTerakhir = mutableMapOf<Long, String>()
        val ditandai = mutableListOf<Triple<String, String, Long>>()

        override suspend fun ambilBatch(batas: Int): List<SyncQueue> = antrean.take(batas)
        override suspend fun hapus(ids: List<Long>) {
            antrean.removeAll { it.id in ids }
        }

        override suspend fun tambahPercobaan(id: Long, error: String) {
            percobaan[id] = (percobaan[id] ?: 0) + 1
            errorTerakhir[id] = error
        }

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
        assertEquals(1, akses.antrean.size)
        assertTrue(akses.errorTerakhir[1]!!.startsWith("PERMANEN:"))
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
