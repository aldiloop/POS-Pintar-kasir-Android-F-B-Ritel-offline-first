package com.pospintar.app.util

import com.pospintar.app.data.JenisVoucher
import com.pospintar.app.data.Voucher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test langkah promo & formula shift (T19–T22, R26-AC3, R28–R31).
 * Semua murni JVM: tanpa Android, tanpa DB.
 */
class LangkahPromoTest {

    private fun voucher(
        jenis: JenisVoucher = JenisVoucher.NOMINAL,
        nilai: Long = 10_000,
        minBelanja: Long = 0,
        maksPotongan: Long? = null,
        kuota: Int = 10,
        terpakai: Int = 0,
        berlakuSampai: Long? = null,
        aktif: Boolean = true,
    ) = Voucher(
        id = "v1", outletId = "o1", kode = "HEMAT", jenis = jenis, nilai = nilai,
        minBelanja = minBelanja, maksPotongan = maksPotongan, kuota = kuota,
        terpakai = terpakai, berlakuSampai = berlakuSampai, aktif = aktif,
        createdAt = 0, updatedAt = 0,
    )

    // --- B1G1 (R30-AC2) ---
    @Test fun `b1g1 tiap 2 unit gratis 1`() {
        val langkah = langkahB1g1(setOf("p1"))
        val baris = listOf(BarisHarga("p1", 10_000, 3), BarisHarga("p2", 5_000, 4))
        assertEquals(10_000L, langkah.potongan(baris, 50_000))
    }

    @Test fun `b1g1 qty 1 tidak gratis`() {
        assertEquals(0L, langkahB1g1(setOf("p1")).potongan(listOf(BarisHarga("p1", 10_000, 1)), 10_000))
    }

    // --- Member (R29-AC2/AC3) ---
    @Test fun `member 10 persen dari sisa`() {
        assertEquals(9_000L, langkahMember(10).potongan(emptyList(), 90_000))
    }

    @Test fun `member 0 persen tidak memotong`() {
        assertEquals(0L, langkahMember(0).potongan(emptyList(), 90_000))
    }

    // --- Voucher (R31-AC1/AC2) ---
    @Test fun `voucher nominal dipakai penuh`() {
        assertNull(validasiVoucher(voucher(), 50_000, 1_000))
        assertEquals(10_000L, langkahVoucher(voucher(), 1_000).potongan(emptyList(), 50_000))
    }

    @Test fun `voucher persen dibatasi maks potongan`() {
        val v = voucher(jenis = JenisVoucher.PERSEN, nilai = 50, maksPotongan = 5_000)
        assertEquals(5_000L, langkahVoucher(v, 1_000).potongan(emptyList(), 100_000))
    }

    @Test fun `voucher kedaluwarsa ditolak`() {
        assertEquals(AlasanVoucher.KEDALUWARSA, validasiVoucher(voucher(berlakuSampai = 500), 50_000, 1_000))
    }

    @Test fun `voucher kuota habis ditolak`() {
        assertEquals(AlasanVoucher.KUOTA_HABIS, validasiVoucher(voucher(kuota = 2, terpakai = 2), 50_000, 1_000))
    }

    @Test fun `voucher di bawah min belanja ditolak`() {
        assertEquals(AlasanVoucher.DI_BAWAH_MINIMAL, validasiVoucher(voucher(minBelanja = 100_000), 50_000, 1_000))
    }

    @Test fun `voucher nonaktif ditolak`() {
        assertEquals(AlasanVoucher.NONAKTIF, validasiVoucher(voucher(aktif = false), 50_000, 1_000))
    }

    @Test fun `voucher null ditolak`() {
        assertEquals(AlasanVoucher.TIDAK_ADA, validasiVoucher(null, 50_000, 1_000))
    }

    // --- Poin (R28-AC3/AC4) ---
    @Test fun `poin ditukar dibatasi saldo dan 50 persen sisa`() {
        val langkah = LangkahPoin(poinTersedia = 1_000, nilaiPerPoin = 100, maksPersen = 50)
        // Sisa 100.000 → batas 50% = 50.000; saldo 1.000 poin = 100.000 → dipakai 50.000.
        assertEquals(50_000L, langkah.potongan(emptyList(), 100_000))
        assertEquals(500L, langkah.poinDitukar)
    }

    @Test fun `poin ditukar dibatasi saldo kecil`() {
        val langkah = LangkahPoin(poinTersedia = 100, nilaiPerPoin = 100, maksPersen = 50)
        assertEquals(10_000L, langkah.potongan(emptyList(), 100_000))
        assertEquals(100L, langkah.poinDitukar)
    }

    @Test fun `poin diperoleh 1 per 10 ribu`() {
        assertEquals(5L, poinDiperoleh(55_000, 10_000))
        assertEquals(0L, poinDiperoleh(0, 10_000))
        assertEquals(0L, poinDiperoleh(55_000, 0))
    }

    // --- Urutan global R31-AC5 ---
    @Test fun `urutan b1g1 lalu member lalu voucher lalu poin`() {
        val kalkulator = PriceCalculator(
            promoB1g1 = langkahB1g1(setOf("p1")),
            diskonMember = langkahMember(10),
            voucher = langkahVoucher(voucher(nilai = 5_000), 1_000),
            poin = LangkahPoin(poinTersedia = 100, nilaiPerPoin = 100, maksPersen = 50),
        )
        // Subtotal: p1 3×10.000 = 30.000 + p2 1×20.000 = 20.000 → 50.000.
        // B1G1: 1×10.000 → sisa 40.000. Member 10% → 4.000 → sisa 36.000.
        // Voucher 5.000 → sisa 31.000. Poin 100×100 = 10.000 → total 21.000.
        val r = kalkulator.hitung(
            listOf(BarisHarga("p1", 10_000, 3), BarisHarga("p2", 20_000, 1))
        )
        assertEquals(50_000L, r.subtotal)
        assertEquals(10_000L, r.potonganPromo)
        assertEquals(4_000L, r.diskonMember)
        assertEquals(5_000L, r.diskonVoucher)
        assertEquals(10_000L, r.potonganPoin)
        assertEquals(21_000L, r.total)
    }

    @Test fun `total tidak pernah negatif walau voucher melebihi sisa`() {
        val kalkulator = PriceCalculator(voucher = langkahVoucher(voucher(nilai = 999_999), 1_000))
        val r = kalkulator.hitung(listOf(BarisHarga("p1", 10_000, 1)))
        assertTrue(r.total >= 0)
        assertEquals(0L, r.total)
    }

    // --- Formula shift (R26-AC3) ---
    @Test fun `kas seharusnya modal tambah tunai tambah masuk kurang keluar kurang retur`() {
        // Modal 100.000 + tunai bersih 250.000 + masuk 20.000 − keluar 15.000 − retur 10.000.
        assertEquals(345_000L, hitungKasSeharusnya(100_000, 250_000, 20_000, 15_000, 10_000))
    }

    @Test fun `kas seharusnya nol bila tidak ada transaksi`() {
        assertEquals(50_000L, hitungKasSeharusnya(50_000, 0, 0, 0, 0))
    }

    // --- Bagi rata (R14-AC2) ---
    @Test fun `bagi rata sisa di bagian pertama`() {
        assertEquals(listOf(34L, 33L, 33L), bagiRata(100, 3))
        assertEquals(listOf(50L, 50L), bagiRata(100, 2))
    }
}
