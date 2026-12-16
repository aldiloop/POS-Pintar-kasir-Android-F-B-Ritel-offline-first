package com.pospintar.app.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {
    private val hasher = Pbkdf2PinHasher()

    @Test fun cocokDanTidakCocok() {
        val h = hasher.hash("1234".toCharArray())
        assertTrue(hasher.cocok("1234".toCharArray(), h))
        assertFalse(hasher.cocok("1235".toCharArray(), h))
        assertFalse(h.contains("1234"))
    }

    @Test fun saltAcak() {
        assertNotEquals(hasher.hash("0000".toCharArray()), hasher.hash("0000".toCharArray()))
    }

    @Test fun parameterDiFormat() {
        val bagian = hasher.hash("0000".toCharArray()).split("$")
        assertTrue(bagian.size == 4 && bagian[1].toInt() >= Pbkdf2PinHasher.ITERASI_MINIMUM)
        assertTrue(java.util.Base64.getDecoder().decode(bagian[2]).size == Pbkdf2PinHasher.PANJANG_SALT)
    }

    @Test fun formatRusakDitolak() {
        assertFalse(hasher.cocok("1234".toCharArray(), "bukan-hash"))
        assertFalse(hasher.cocok("1234".toCharArray(), listOf("pbkdf2-sha256", "10", "AAAA", "AAAA").joinToString("\u0024")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun iterasiTerlaluKecilDitolak() {
        Pbkdf2PinHasher(iterasi = 1_000)
    }

    @Test fun validasiFormatPin() {
        // Terapan 2026-12-16: PIN wajib tepat 6 digit; PIN warisan 4 digit ditolak sebagai PIN baru.
        assertFalse(Pbkdf2PinHasher.formatValid("1234".toCharArray()))
        assertTrue(Pbkdf2PinHasher.formatValid("123456".toCharArray()))
        assertFalse(Pbkdf2PinHasher.formatValid("123".toCharArray()))
        assertFalse(Pbkdf2PinHasher.formatValid("12345".toCharArray()))
        assertFalse(Pbkdf2PinHasher.formatValid("12a456".toCharArray()))
    }
}
