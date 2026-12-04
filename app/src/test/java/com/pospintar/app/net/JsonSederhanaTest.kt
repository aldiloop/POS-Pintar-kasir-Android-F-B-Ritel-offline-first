package com.pospintar.app.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit test parser JSON minimal (T10A.1). */
class JsonSederhanaTest {

    @Test fun parseObjekDasar() {
        val m = JsonSederhana.parseObjek("{\"ok\":true,\"serverTime\":1700000000000,\"nama\":\"Kopi\"}")!!
        assertEquals(true, m["ok"])
        assertEquals(1_700_000_000_000L, m["serverTime"])
        assertEquals("Kopi", m["nama"])
    }

    @Test fun parseArrayDanNested() {
        val m = JsonSederhana.parseObjek("{\"accepted\":[\"a\",\"b\"],\"rejected\":[{\"entityId\":\"c\",\"alasan\":\"x\"}]}")!!
        assertEquals(listOf("a", "b"), m["accepted"])
        val ditolak = JsonSederhana.daftarObjek(m, "rejected")
        assertEquals(1, ditolak.size)
        assertEquals("c", ditolak[0]["entityId"])
    }

    @Test fun parseEscapeDanNull() {
        val m = JsonSederhana.parseObjek("{\"teks\":\"a\\\"b\\n c\",\"kosong\":null,\"angka\":12.5}")!!
        assertEquals("a\"b\n c", m["teks"])
        assertNull(m["kosong"])
        assertEquals(12.5, m["angka"])
    }

    @Test fun tulisRoundTrip() {
        val m = JsonSederhana.parseObjek("{\"id\":\"e1\",\"jumlah\":25000,\"aktif\":false}")!!
        val teks = JsonSederhana.tulis(m)
        val ulang = JsonSederhana.parseObjek(teks)!!
        assertEquals("e1", ulang["id"])
        assertEquals(25_000L, ulang["jumlah"])
        assertEquals(false, ulang["aktif"])
    }

    @Test fun parseTidakValidMelempar() {
        var gagal = false
        try {
            JsonSederhana.parse("{\"a\":}")
        } catch (e: IllegalArgumentException) {
            gagal = true
        }
        assertTrue(gagal)
    }

    @Test fun numMengembalikanNullUntukBukanAngka() {
        val m = JsonSederhana.parseObjek("{\"a\":\"x\"}")!!
        assertNull(JsonSederhana.num(m, "a"))
        assertNull(JsonSederhana.num(m, "tidakAda"))
    }
}
