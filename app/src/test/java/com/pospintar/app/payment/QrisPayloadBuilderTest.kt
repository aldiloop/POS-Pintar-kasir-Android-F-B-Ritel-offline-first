package com.pospintar.app.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Uji QrisPayloadBuilder (T13.3, R16-AC2).
 * Vektor nyata: contoh `qr_string` dari dokumentasi Midtrans (docs.midtrans.com) —
 * CRC tag 63-nya harus cocok dengan perhitungan CRC16-CCITT kami.
 */
class QrisPayloadBuilderTest {

    /** Contoh QRIS dari dokumen Midtrans (GoPay QRIS POS Integration). */
    private val contohMidtrans =
        "00020101021226620014COM.GO-JEK.WWW011993600914349052630340210G4905263030303UKE51440014ID.CO.QRIS.WWW0215AID0607336128660303UKE5204341453033605802ID5904Test6007BANDUNG6105402845409789000.0062475036c032f87c-f773-4619-aefa-675e1f06f9210703A016304A623"

    @Test
    fun crcContohMidtransCocok() {
        assertTrue(QrisPayloadBuilder.crcValid(contohMidtrans))
        assertEquals("A623", QrisPayloadBuilder.parse(contohMidtrans).first { it.kode == "63" }.nilai)
    }

    @Test
    fun buatDinamisMengubahTag01DanSisipTag54SertaCrcValid() {
        val dinamis = QrisPayloadBuilder.buatDinamis(contohMidtrans, 25_000)
        val tag = QrisPayloadBuilder.parse(dinamis)
        assertEquals("12", tag.first { it.kode == "01" }.nilai)
        assertEquals("25000", tag.first { it.kode == "54" }.nilai)
        assertTrue(QrisPayloadBuilder.crcValid(dinamis))
        assertEquals(25_000L, QrisPayloadBuilder.jumlahDari(dinamis))
    }

    @Test
    fun buatDinamisDariStatisTanpaTag54() {
        val statis = "00020101021126580011ID.DANA.WWW01189360091400000000000210A000000000303UMI5204541453033605802ID5911TOKO CONTOH6007JAKARTA6105101556304"
        val dinamis = QrisPayloadBuilder.buatDinamis(statis, 10_000)
        assertEquals("12", QrisPayloadBuilder.parse(dinamis).first { it.kode == "01" }.nilai)
        assertEquals("10000", QrisPayloadBuilder.parse(dinamis).first { it.kode == "54" }.nilai)
        assertTrue(QrisPayloadBuilder.crcValid(dinamis))
    }

    @Test
    fun payloadStatisTanpaNominal() {
        assertNull(QrisPayloadBuilder.jumlahDari(QRIS_DEMO_STATIS))
        val dinamis = QrisPayloadBuilder.buatDinamis(QRIS_DEMO_STATIS, 5_000)
        assertTrue(QrisPayloadBuilder.crcValid(dinamis))
        assertEquals(5_000L, QrisPayloadBuilder.jumlahDari(dinamis))
    }
}
