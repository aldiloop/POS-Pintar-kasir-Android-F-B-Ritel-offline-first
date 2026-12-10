package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Normalisasi nomor kirim struk WhatsApp (R46-AC4). */
class NomorWhatsAppTest {
    private fun valid(n: String) = (NomorWhatsApp.normalisasi(n) as NomorWhatsApp.Hasil.Valid).nomor

    @Test
    fun `awalan 08 jadi 628`() {
        assertEquals("6281234567890", valid("081234567890"))
        assertEquals("6281234567890", valid("0812-3456-7890"))
        assertEquals("6281234567890", valid("0812 3456 7890"))
        assertEquals("6281234567890", valid("81234567890"))
        assertEquals("6281234567890", valid("+62 812 3456 7890"))
        assertEquals("6281234567890", valid("6281234567890"))
    }

    @Test
    fun `kosong dan tidak valid`() {
        assertEquals(NomorWhatsApp.Hasil.Kosong, NomorWhatsApp.normalisasi("  "))
        assertEquals(NomorWhatsApp.Hasil.TidakValid, NomorWhatsApp.normalisasi("0212345678")) // telepon rumah
        assertEquals(NomorWhatsApp.Hasil.TidakValid, NomorWhatsApp.normalisasi("0812"))
        assertEquals(NomorWhatsApp.Hasil.TidakValid, NomorWhatsApp.normalisasi("08abc"))
    }

    @Test
    fun `nomor luar negeri dengan plus dipertahankan`() {
        assertEquals("60123456789", valid("+60 12-345 6789"))
    }

    @Test
    fun `link chat ter-encode dan teks monospace`() {
        val link = NomorWhatsApp.linkChat("6281234567890", "Total Rp10.000\nTerima kasih & sampai jumpa")
        assertEquals("https://wa.me/6281234567890?text=Total%20Rp10.000%0ATerima%20kasih%20%26%20sampai%20jumpa", link)
        assertTrue(NomorWhatsApp.linkChat(null, "a").startsWith("https://wa.me/?text="))
        assertEquals("```\nA\nB\n```", NomorWhatsApp.teksStruk("A\nB\n"))
    }
}
