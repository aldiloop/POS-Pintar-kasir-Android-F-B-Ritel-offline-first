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

    /** A3: nominal rupiah dari gateway bisa angka atau teks desimal ("10000.00"). */
    @Test fun rupiahMenerimaAngkaDanTeksDesimalUtuh() {
        val m = JsonSederhana.parseObjek(
            """{"a":10000,"b":10000.0,"c":"10000","d":"10000.00","e":"10000.0","f":" 10000.00 ","g":"0.00"}""",
        )!!
        for (k in listOf("a", "b", "c", "d", "e", "f")) assertEquals("kunci $k", 10_000L, JsonSederhana.rupiah(m, k))
        assertEquals(0L, JsonSederhana.rupiah(m, "g"))
        assertEquals(7L, JsonSederhana.rupiah(mapOf("i" to 7), "i"))
    }

    @Test fun rupiahNullUntukPecahanNegatifKosongDanRusak() {
        val m = JsonSederhana.parseObjek(
            """{"a":"10000.50","b":10000.5,"c":"-10000","d":-5,"e":"","f":"   ","g":"abc","h":"99999999999999999999","i":null,"j":true}""",
        )!!
        for (k in listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "tidakAda")) {
            assertNull("kunci $k", JsonSederhana.rupiah(m, k))
        }
    }
}
