package com.pospintar.app.util

import com.pospintar.app.data.CaraHitungHpp
import com.pospintar.app.data.Product
import com.pospintar.app.data.TipeProduk
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Keputusan Owner 1: HPP produk ber-resep = bahan + tenaga kerja + overhead per porsi,
 * satu rumus untuk layar Hitung HPP ([hitungRincianHppPorsi]) dan Product.hpp
 * ([hitungHppPorsiProduk], dipakai BahanBakuRepository dan form produk).
 */
class HitungHppPorsiTest {

    /** Ayam Geprek demo: bahan 9.500 per porsi (lihat HitungHppTest). */
    private val resepGeprek = listOf(
        BarisResep(120.0, 60),
        BarisResep(15.0, 20),
        BarisResep(150.0, 12),
        BarisResep(10.0, 20),
    )

    @Test
    fun `per porsi HPP produk termasuk tenaga kerja dan overhead`() {
        val r = hitungHppPorsiProduk(resepGeprek, CaraHitungHpp.PER_PORSI, 0, 1_000, 500)
        assertEquals(9_500L, r.bahan)
        assertEquals(1_000L, r.tenagaKerja)
        assertEquals(500L, r.overhead)
        // Hasil lama repository (bahan saja) = 9.500; sekarang HPP lengkap 11.000.
        assertEquals(11_000L, r.total)
    }

    @Test
    fun `per batch 20 porsi dibagi rata per komponen`() {
        // Soto 1 panci: bahan 150.000, tenaga 40.000, overhead 10.000, jadi 20 porsi.
        val r = hitungRincianHppPorsi(listOf(BarisResep(1.0, 150_000)), 20, 40_000, 10_000)
        assertEquals(RincianHppPorsi(7_500, 2_000, 500), r)
        assertEquals(10_000L, r.total)
    }

    /** Simulasi simpan layar Hitung HPP lalu hitung ulang dari data tersimpan (repository). */
    private fun cekParitas(barisLayar: List<BarisResep>, jumlah: Int, totalTenaga: Long, totalOverhead: Long) {
        val layar = hitungRincianHppPorsi(barisLayar, jumlah, totalTenaga, totalOverhead)
        val cara = if (jumlah > 1) CaraHitungHpp.PER_BATCH else CaraHitungHpp.PER_PORSI
        // HitungHppViewModel.simpanKeProduk: qty per porsi = qty tampil ÷ jumlah; biaya = per porsi layar.
        val resepTersimpan = barisLayar.map { it.copy(qtyPerPorsi = it.qtyPerPorsi / jumlah) }
        val hasilTersimpan = if (cara == CaraHitungHpp.PER_BATCH) jumlah else 0
        val produk = hitungHppPorsiProduk(resepTersimpan, cara, hasilTersimpan, layar.tenagaKerja, layar.overhead)
        assertEquals(layar, produk)
        assertEquals(layar.total, produk.total)
    }

    @Test
    fun `HPP tersimpan sama dengan HPP per porsi di layar`() {
        cekParitas(resepGeprek, 1, 1_000, 500)
        cekParitas(listOf(BarisResep(1.0, 150_000)), 20, 40_000, 10_000)
        cekParitas(listOf(BarisResep(1.0, 10_000), BarisResep(2.5, 333)), 3, 1_000, 100)
    }

    @Test
    fun `pembulatan setengah ke genap tetap sama di layar dan produk`() {
        // Bahan 10.001 ÷ 2 = 5.000,5 → 5.000; tenaga 3 ÷ 2 = 1,5 → 2; overhead 1 ÷ 2 = 0,5 → 0.
        val layar = hitungRincianHppPorsi(listOf(BarisResep(1.0, 10_001)), 2, 3, 1)
        assertEquals(RincianHppPorsi(5_000, 2, 0), layar)
        assertEquals(5_002L, layar.total)
        cekParitas(listOf(BarisResep(1.0, 10_001)), 2, 3, 1)
    }

    private fun produk(biayaOverhead: Long, biayaLain: Long) = Product(
        id = "p1", outletId = "o1", categoryId = "k1", nama = "Menu", hargaJual = 15_000,
        biayaOverhead = biayaOverhead, biayaLain = biayaLain, tipe = TipeProduk.MENU,
        createdAt = 1L, updatedAt = 1L,
    )

    @Test
    fun `overhead memakai biayaLain bila biayaOverhead nol`() {
        assertEquals(700L, overheadPorsi(produk(biayaOverhead = 0, biayaLain = 700)))
        assertEquals(500L, overheadPorsi(produk(biayaOverhead = 500, biayaLain = 700)))
        assertEquals(0L, overheadPorsi(produk(biayaOverhead = 0, biayaLain = -50)))
    }

    @Test
    fun `nilai negatif dijepit ke nol`() {
        val r = hitungHppPorsiProduk(resepGeprek, CaraHitungHpp.PER_PORSI, 0, -1_000, -500)
        assertEquals(RincianHppPorsi(9_500, 0, 0), r)
        val batch = hitungRincianHppPorsi(listOf(BarisResep(-1.0, 1_000)), -5, -100, -100)
        assertEquals(RincianHppPorsi(0, 0, 0), batch)
    }

    @Test
    fun `resep kosong bahan nol tetapi tenaga dan overhead tetap dihitung`() {
        val r = hitungHppPorsiProduk(emptyList(), CaraHitungHpp.PER_BATCH, 4, 1_000, 250)
        assertEquals(RincianHppPorsi(0, 1_000, 250), r)
        assertEquals(1_250L, r.total)
    }

    @Test
    fun `PER_BATCH dengan hasil 0 dianggap 1 porsi`() {
        val r = hitungHppPorsiProduk(listOf(BarisResep(1.0, 8_000)), CaraHitungHpp.PER_BATCH, 0, 1_000, 500)
        assertEquals(9_500L, r.total)
    }
}
