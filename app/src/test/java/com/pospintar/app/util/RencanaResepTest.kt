package com.pospintar.app.util

import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.ResepItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rencana ganti resep (E1): seluruh draft divalidasi sebelum ada yang ditulis.
 * Kode lama mengabaikan penolakan per bahan dan tetap menampilkan "tersimpan".
 */
class RencanaResepTest {
    private val outlet = "outlet-1"

    private fun bahan(id: String, aktif: Boolean = true, deletedAt: Long? = null, outletId: String = outlet) =
        BahanBaku(
            id = id, outletId = outletId, nama = id, satuan = "gram", hargaPerSatuan = 10,
            aktif = aktif, createdAt = 1, updatedAt = 1, deletedAt = deletedAt,
        )

    private fun resep(id: String, bahanId: String, qty: Double) = ResepItem(
        id = id, outletId = outlet, productId = "menu-1", bahanId = bahanId,
        qtyPerPorsi = qty, createdAt = 1, updatedAt = 1,
    )

    private fun rencana(
        lama: List<ResepItem>,
        draft: Map<String, Double>,
        vararg daftarBahan: BahanBaku,
    ): RencanaResep {
        val peta = daftarBahan.associateBy { it.id }
        return rencanakanResep(lama, draft, outlet) { peta[it] }
    }

    private fun ditolak(hasil: RencanaResep): RencanaResep.Ditolak {
        assertTrue("harus ditolak: $hasil", hasil is RencanaResep.Ditolak)
        return hasil as RencanaResep.Ditolak
    }

    private fun siap(hasil: RencanaResep): RencanaResep.Siap {
        assertTrue("harus siap: $hasil", hasil is RencanaResep.Siap)
        return hasil as RencanaResep.Siap
    }

    @Test
    fun `ganti resep valid menghapus baris lama dan menulis baris baru atau berubah`() {
        val lama = listOf(resep("r-a", "a", 10.0), resep("r-b", "b", 5.0), resep("r-c", "c", 2.0))
        val hasil = siap(
            rencana(lama, mapOf("a" to 10.0, "b" to 7.5, "d" to 3.0), bahan("a"), bahan("b"), bahan("c"), bahan("d"))
        )
        assertEquals(listOf("r-c"), hasil.hapus.map { it.id })
        // "a" tidak berubah: tidak ditulis ulang. "b" berubah (pakai id lama), "d" baru.
        assertEquals(listOf("b", "d"), hasil.simpan.map { it.bahanId })
        assertEquals("r-b", hasil.simpan[0].lama?.id)
        assertEquals(7.5, hasil.simpan[0].qtyPerPorsi, 0.0)
        assertNull(hasil.simpan[1].lama)
    }

    @Test
    fun `bahan nonaktif baru ditolak`() {
        val hasil = ditolak(rencana(emptyList(), mapOf("a" to 1.0, "x" to 2.0), bahan("a"), bahan("x", aktif = false)))
        assertEquals(AlasanTolakResep.BAHAN_NONAKTIF, hasil.alasan)
        assertEquals("x", hasil.bahanId)
    }

    @Test
    fun `bahan nonaktif yang sudah ada di resep lama tetap boleh`() {
        val lama = listOf(resep("r-x", "x", 2.0))
        val hasil = siap(rencana(lama, mapOf("x" to 3.0), bahan("x", aktif = false)))
        assertTrue(hasil.hapus.isEmpty())
        assertEquals("r-x", hasil.simpan.single().lama?.id)
    }

    @Test
    fun `bahan terhapus ditolak walau ada di resep lama`() {
        val lama = listOf(resep("r-x", "x", 2.0))
        val hasil = ditolak(rencana(lama, mapOf("x" to 2.0), bahan("x", deletedAt = 5)))
        assertEquals(AlasanTolakResep.BAHAN_DIHAPUS, hasil.alasan)
        assertEquals("x", hasil.bahanId)
    }

    @Test
    fun `bahan tidak ditemukan ditolak`() {
        val hasil = ditolak(rencana(emptyList(), mapOf("a" to 1.0, "hilang" to 1.0), bahan("a")))
        assertEquals(AlasanTolakResep.BAHAN_TIDAK_DITEMUKAN, hasil.alasan)
        assertEquals("hilang", hasil.bahanId)
    }

    @Test
    fun `bahan outlet lain ditolak`() {
        val hasil = ditolak(rencana(emptyList(), mapOf("y" to 1.0), bahan("y", outletId = "outlet-2")))
        assertEquals(AlasanTolakResep.BAHAN_OUTLET_LAIN, hasil.alasan)
    }

    @Test
    fun `qty nol negatif NaN atau tak hingga ditolak`() {
        for (qty in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            val hasil = ditolak(rencana(emptyList(), mapOf("a" to qty), bahan("a")))
            assertEquals("qty $qty", AlasanTolakResep.QTY_TIDAK_VALID, hasil.alasan)
            assertEquals("a", hasil.bahanId)
        }
    }

    @Test
    fun `draft kosong ditolak`() {
        val hasil = ditolak(rencana(listOf(resep("r-a", "a", 1.0)), emptyMap(), bahan("a")))
        assertEquals(AlasanTolakResep.RESEP_KOSONG, hasil.alasan)
        assertNull(hasil.bahanId)
    }

    @Test
    fun `satu bahan tidak valid menolak seluruh draft tanpa rencana hapus`() {
        // Kode lama menghapus "r-a" lalu gagal diam-diam menambah "x"; sekarang tidak ada yang dihapus.
        val lama = listOf(resep("r-a", "a", 1.0))
        val hasil = rencana(lama, mapOf("x" to 1.0), bahan("a"), bahan("x", aktif = false))
        assertEquals(AlasanTolakResep.BAHAN_NONAKTIF, ditolak(hasil).alasan)
    }

    @Test
    fun `E2 harga per satuan berubah perlu hitung ulang HPP`() {
        assertTrue(perluHitungUlangHpp(bahan("a"), bahan("a").copy(hargaPerSatuan = 12)))
    }

    @Test
    fun `E2 harga sama atau hanya faktor konversi dan nama berubah tidak perlu hitung ulang`() {
        assertFalse(perluHitungUlangHpp(bahan("a"), bahan("a")))
        assertFalse(perluHitungUlangHpp(bahan("a"), bahan("a").copy(faktorKonversi = 1000.0, nama = "Ayam", stok = 5.0)))
    }

    @Test
    fun `E2 bahan baru tidak perlu hitung ulang`() {
        assertFalse(perluHitungUlangHpp(null, bahan("a")))
    }

    @Test
    fun `baris ganda untuk bahan yang sama dirapikan`() {
        val lama = listOf(resep("r-a1", "a", 1.0), resep("r-a2", "a", 1.0))
        val hasil = siap(rencana(lama, mapOf("a" to 1.0), bahan("a")))
        assertEquals(1, hasil.hapus.size)
        assertTrue(hasil.simpan.isEmpty())
    }
}
