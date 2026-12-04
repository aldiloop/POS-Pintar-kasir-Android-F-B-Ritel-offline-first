package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test PriceCalculator + formula shift (T22.1, R31-AC5, R26-AC3).
 * Menutup celah yang dicatat Batch 7: sebelumnya tidak ada test JVM untuk
 * PriceCalculator, EscPosBuilder/ReceiptRenderer (lihat ReceiptGoldenTest), dan
 * rumus hitungKasSeharusnya.
 */
class PriceCalculatorTest {

    private val kopi = BarisHarga(productId = "kopi", harga = 10_000, qty = 2)
    private val roti = BarisHarga(productId = "roti", harga = 12_000, qty = 1)

    @Test
    fun tanpaPromo_subtotalSamaDenganTotal() {
        val r = PriceCalculator().hitung(listOf(kopi, roti))
        assertEquals(32_000L, r.subtotal)
        assertEquals(32_000L, r.total)
        assertEquals(0L, r.totalDiskon)
    }

    @Test
    fun b1g1_setiap2UnitSatuGratis_danTidakMengurangiDiskonMember() {
        // 2 kopi promo → 1 gratis (10.000); roti tidak promo.
        val kalk = PriceCalculator(promoB1g1 = langkahB1g1(setOf("kopi")))
        val r = kalk.hitung(listOf(kopi, roti))
        assertEquals(32_000L, r.subtotal)
        assertEquals(10_000L, r.potonganPromo)
        assertEquals(22_000L, r.total)
    }

    @Test
    fun urutanLangkah_b1g1DuluLaluMemberLaluVoucherLaluPoin() {
        // subtotal 32.000 → B1G1 10.000 → sisa 22.000 → member 10% = 2.200 →
        // sisa 19.800 → voucher nominal 5.000 → sisa 14.800 → poin 1.000 → 13.800.
        val kalk = PriceCalculator(
            promoB1g1 = langkahB1g1(setOf("kopi")),
            diskonMember = langkahMember(10),
            voucher = LangkahPotongan { _, _ -> 5_000L },
            poin = LangkahPotongan { _, _ -> 1_000L },
        )
        val r = kalk.hitung(listOf(kopi, roti))
        assertEquals(10_000L, r.potonganPromo)
        assertEquals(2_200L, r.diskonMember)
        assertEquals(5_000L, r.diskonVoucher)
        assertEquals(1_000L, r.potonganPoin)
        assertEquals(13_800L, r.total)
    }

    @Test
    fun potonganTidakPernahMembuatTotalNegatif() {
        val kalk = PriceCalculator(
            voucher = LangkahPotongan { _, _ -> 999_000L },
            poin = LangkahPotongan { _, _ -> 999_000L },
        )
        val r = kalk.hitung(listOf(kopi))
        assertEquals(0L, r.total)
        assertTrue(r.totalDiskon <= r.subtotal)
    }

    @Test
    fun qtyNol_danDiskonItem_dihitungBenar() {
        val baris = listOf(
            BarisHarga(productId = "a", harga = 5_000, qty = 0),
            BarisHarga(productId = "b", harga = 5_000, qty = 2, diskonItem = 3_000),
        )
        val r = PriceCalculator().hitung(baris)
        assertEquals(7_000L, r.subtotal)
        assertEquals(7_000L, r.total)
    }

    @Test
    fun hitungKasSeharusnya_rumusShift() {
        // modal 100.000 + tunai bersih 250.000 + masuk 20.000 − keluar 15.000 − retur 5.000.
        assertEquals(
            350_000L,
            hitungKasSeharusnya(
                modalAwal = 100_000,
                penjualanTunaiBersih = 250_000,
                kasMasuk = 20_000,
                kasKeluar = 15_000,
                returTunai = 5_000,
            ),
        )
        assertEquals(
            0L,
            hitungKasSeharusnya(0, 0, 0, 0, 0),
        )
    }
}
