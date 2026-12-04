package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Ean13Test {
    @Test fun valid() {
        assertTrue(Ean13.valid("2000000000015"))
        assertTrue(Ean13.valid("8992761111111".let { Ean13.lengkapi(it.substring(0, 12)) }))
        assertFalse(Ean13.valid("2000000000016"))
        assertFalse(Ean13.valid("200000000001"))
        assertFalse(Ean13.valid("20000000000a5"))
    }

    @Test fun digitCek() {
        assertEquals(5, Ean13.digitCek("200000000001"))
        assertEquals("2000000000107", Ean13.lengkapi("200000000010"))
    }
}
