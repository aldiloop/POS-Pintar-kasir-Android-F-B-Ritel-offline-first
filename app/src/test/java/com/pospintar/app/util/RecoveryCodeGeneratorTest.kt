package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T5A.8: generator kode pemulihan (alfabet, panjang, format, normalisasi; R41-AC1, AC4). */
class RecoveryCodeGeneratorTest {
    private val gen = RecoveryCodeGenerator()

    @Test fun panjangDanAlfabetCrockford() {
        repeat(200) {
            val k = gen.buat()
            assertEquals(12, k.size)
            k.forEach { c -> assertTrue("karakter $c", c in RecoveryCodeGenerator.ALFABET) }
            assertTrue(k.none { it == 'I' || it == 'L' || it == 'O' || it == 'U' })
        }
        assertEquals(32, RecoveryCodeGenerator.ALFABET.size)
        assertEquals(32, RecoveryCodeGenerator.ALFABET.toSet().size)
    }

    @Test fun semuaSimbolMunculDanKodeBerbeda() {
        val terlihat = HashSet<Char>()
        val kode = HashSet<String>()
        repeat(500) { val k = gen.buat(); terlihat.addAll(k.toList()); kode.add(String(k)) }
        assertEquals(32, terlihat.size)
        assertEquals(500, kode.size)
    }

    @Test fun formatBerkelompok() {
        assertEquals("ABCD-EFGH-JKMN", RecoveryCodeGenerator.format("ABCDEFGHJKMN".toCharArray()))
        assertTrue(Regex("^[0-9A-Z]{4}-[0-9A-Z]{4}-[0-9A-Z]{4}$").matches(RecoveryCodeGenerator.format(gen.buat())))
    }

    @Test fun normalisasiIsian() {
        val harapan = "0123ABCD1111"
        assertEquals(harapan, String(RecoveryCodeGenerator.normalisasi("0123-ABCD-1111")!!))
        assertEquals(harapan, String(RecoveryCodeGenerator.normalisasi("o123 abcd iLl1")!!))
        assertEquals(harapan, String(RecoveryCodeGenerator.normalisasi(" O123abcd-I-L-1-1 ")!!))
    }

    @Test fun normalisasiMenolakYangTidakValid() {
        assertNull(RecoveryCodeGenerator.normalisasi("0123-ABCD-111"))       // 11 karakter
        assertNull(RecoveryCodeGenerator.normalisasi("0123-ABCD-11111"))     // 13 karakter
        assertNull(RecoveryCodeGenerator.normalisasi("0123-ABCD-111U"))      // U bukan Crockford
        assertNull(RecoveryCodeGenerator.normalisasi("0123-ABCD-111!"))
        assertNull(RecoveryCodeGenerator.normalisasi(""))
    }

    @Test fun empatKarakterTerakhir() {
        val k = "ABCDEFGHJK01".toCharArray()
        assertTrue(RecoveryCodeGenerator.cocokEmpatTerakhir(k, "JK01"))
        assertTrue(RecoveryCodeGenerator.cocokEmpatTerakhir(k, "jkO1"))
        assertFalse(RecoveryCodeGenerator.cocokEmpatTerakhir(k, "JK0"))
        assertFalse(RecoveryCodeGenerator.cocokEmpatTerakhir(k, "HJK0"))
        assertNotEquals("ABCD", "JK01")
    }
}
