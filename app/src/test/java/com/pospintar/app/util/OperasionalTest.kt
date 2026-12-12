package com.pospintar.app.util

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.pospintar.app.data.OrderItem
import com.pospintar.app.payment.QrisPayloadBuilder
import com.pospintar.app.printer.ReceiptRenderer
import com.pospintar.app.printer.TiketDapur
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Operasional Tahap 3 (R48): QRIS offline, modifier, pembulatan, HID, tiket dapur. */
class OperasionalTest {
    private fun tlv(k: String, v: String) = k + v.length.toString().padStart(2, '0') + v

    /** QRIS statis berformat benar (TLV panjang tepat) + CRC dihitung. */
    private val statis = (
        tlv("00", "01") + tlv("01", "11") +
            tlv("26", tlv("00", "ID.DANA.WWW") + tlv("01", "936009140000000000") + tlv("02", "A00000000") + tlv("03", "UMI")) +
            tlv("52", "5414") + tlv("53", "360") + tlv("58", "ID") + tlv("59", "TOKO CONTOH") + tlv("60", "JAKARTA") +
            tlv("61", "10155") + "6304"
        ).let { it + QrisPayloadBuilder.crc16(it) }

    @Test
    fun `qris dinamis offline terbaca scanner dengan nominal pas`() {
        assertTrue(QrisPayloadBuilder.crcValid(statis))
        val dinamis = QrisPayloadBuilder.buatDinamis(statis, 87_500)
        val tag = QrisPayloadBuilder.parse(dinamis).map { it.kode }
        // Tag 54 tepat setelah 53, CRC tetap terakhir.
        assertEquals(tag.indexOf("53") + 1, tag.indexOf("54"))
        assertEquals("63", tag.last())
        assertTrue(QrisPayloadBuilder.crcValid(dinamis))

        // Render QR lalu baca balik seperti aplikasi bank memindai.
        val m = QRCodeWriter().encode(dinamis, BarcodeFormat.QR_CODE, 400, 400)
        val px = IntArray(m.width * m.height) { i -> if (m.get(i % m.width, i / m.width)) 0xFF000000.toInt() else -1 }
        val terbaca = DekoderBarcode.dekodeGambarQr(px, m.width, m.height)
        assertEquals(dinamis, terbaca)
        assertEquals(87_500L, QrisPayloadBuilder.jumlahDari(terbaca!!))
        assertEquals("12", QrisPayloadBuilder.parse(terbaca).first { it.kode == "01" }.nilai)
    }

    @Test
    fun `crc rusak ditolak`() {
        assertFalse(QrisPayloadBuilder.crcValid(statis.dropLast(1) + "0"))
        assertFalse(QrisPayloadBuilder.crcValid("000201"))
    }

    private val gula = PilihModifier.Grup(
        "g1", "Gula", wajib = true, maks = 1,
        opsi = listOf(PilihModifier.Opsi("o1", "Normal", 0), PilihModifier.Opsi("o2", "Less", 0)),
    )
    private val topping = PilihModifier.Grup(
        "g2", "Topping", wajib = false, maks = 2,
        opsi = listOf(PilihModifier.Opsi("t1", "Keju", 3_000), PilihModifier.Opsi("t2", "Boba", 4_000), PilihModifier.Opsi("t3", "Jelly", 2_000)),
    )

    @Test
    fun `modifier wajib dan maks pilih`() {
        val g = listOf(gula, topping)
        assertFalse(PilihModifier.valid(g, emptyMap()))
        var t = PilihModifier.ketuk(topping, emptySet(), "t1")
        t = PilihModifier.ketuk(topping, t, "t2")
        assertEquals(setOf("t1", "t2"), PilihModifier.ketuk(topping, t, "t3")) // penuh, tidak bertambah
        val pilihan = mapOf("g1" to PilihModifier.ketuk(gula, setOf("o1"), "o2"), "g2" to t)
        assertTrue(PilihModifier.valid(g, pilihan))
        val h = PilihModifier.ringkas(g, pilihan)!!
        assertEquals(7_000L, h.tambahan)
        assertEquals("Gula: Less • Topping: Keju, Boba", h.teks)
        assertEquals("o2,t1,t2", h.kunci)
        assertNull(PilihModifier.ringkas(g, emptyMap()))
    }

    @Test
    fun `pembulatan ke kelipatan terdekat`() {
        assertEquals(50L, Pembulatan.selisih(115_450, 100))
        assertEquals(-40L, Pembulatan.selisih(115_440, 100))
        assertEquals(-200L, Pembulatan.selisih(115_700, 500))
        assertEquals(250L, Pembulatan.selisih(115_250, 500))
        assertEquals(0L, Pembulatan.selisih(115_437, 0))
        // Kalkulator: 100.000 + service 5% + PB1 10% = 115.500 → bulat 500 tetap 115.500; bulat 100 tetap.
        val r = PriceCalculator(biaya = BiayaTambahan(5, 11, 500)).hitung(listOf(BarisHarga("a", 100_000, 1)))
        assertEquals(116_550L, r.total - r.pembulatan) // 100.000 + 5.000 + 11.550
        assertEquals(116_500L, r.total)
        assertEquals(100_000L, r.totalSebelumBiaya)
    }

    @Test
    fun `penyangga barcode gun hanya menerima ketikan cepat`() {
        val hid = PenyanggaHid()
        "8991234567890".forEachIndexed { i, c -> hid.karakter(c, 1_000L + i * 10) }
        assertEquals("8991234567890", hid.enter(1_140))
        // Ketikan manual lambat diabaikan.
        "1234".forEachIndexed { i, c -> hid.karakter(c, 5_000L + i * 500) }
        assertNull(hid.enter(7_000))
        // Terlalu pendek.
        "12".forEachIndexed { i, c -> hid.karakter(c, 9_000L + i * 5) }
        assertNull(hid.enter(9_020))
    }

    @Test
    fun `tiket dapur tanpa harga dan muat 32 kolom`() {
        val item = listOf(
            OrderItem(
                id = "1", outletId = "o", orderId = "x", productId = "p", namaSnapshot = "Es Kopi Susu Gula Aren", hargaSnapshot = 21_000,
                hppSnapshot = 0, qty = 2, catatan = "es sedikit", modifierTeks = "Gula: Less • Topping: Boba", createdAt = 0, updatedAt = 0,
            ),
        )
        val baris = ReceiptRenderer.keBaris(TiketDapur.elemen("Kafe Aldi", "Meja 3", "8 Des 2026, 10.00", TiketDapur.dariItem(item)), 32)
        val teks = baris.joinToString("\n")
        assertTrue(baris.all { it.length <= 32 })
        assertTrue(teks.contains("2x Es Kopi Susu Gula Aren"))
        assertTrue(teks.contains("+ Topping: Boba"))
        assertTrue(teks.contains("* es sedikit"))
        assertFalse(teks.contains("Rp"))
    }

    @Test
    fun `validasi dan penstabil barcode mencegah false positive`() {
        assertFalse(DekoderBarcode.barcodeValid(null))
        assertFalse(DekoderBarcode.barcodeValid(""))
        assertFalse(DekoderBarcode.barcodeValid("12"))
        assertFalse(DekoderBarcode.barcodeValid("a\u0001b"))
        assertTrue(DekoderBarcode.barcodeValid("123"))
        assertTrue(DekoderBarcode.barcodeValid("8991234567890"))

        var waktu = 1_000L
        val jam = Jam { waktu }
        val penstabil = PenstabilScan(jam, ambang = 2, jendelaMs = 1_500L)

        // Bacaan pertama kode asing tidak langsung stabil.
        assertFalse(penstabil.periksaStabil("999999"))
        // Bacaan kedua dalam jendela waktu menjadi stabil.
        waktu += 200L
        assertTrue(penstabil.periksaStabil("999999"))

        // Bacaan acak/berubah-ubah tidak menjadi stabil.
        waktu += 2_000L
        assertFalse(penstabil.periksaStabil("111111"))
        waktu += 100L
        assertFalse(penstabil.periksaStabil("222222"))
    }
}
