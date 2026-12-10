package com.pospintar.app.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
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

    /** D4: 10.000 '[' bersarang dulu memicu StackOverflowError (Error, lolos dari catch Exception). */
    @Test fun bersarangSangatDalamDitolakSebagaiJsonTidakValid() {
        for (teks in listOf("[".repeat(10_000), "{\"a\":".repeat(10_000))) {
            try {
                JsonSederhana.parse(teks)
                fail("harus ditolak")
            } catch (e: IllegalArgumentException) {
                assertTrue(e.message!!.contains("terlalu dalam"))
            }
            assertNull(JsonSederhana.parseObjekAman(teks))
        }
    }

    @Test fun bersarangSampaiBatasTetapTerbaca() {
        val dalam10 = "[".repeat(10) + "1" + "]".repeat(10)
        var v: Any? = JsonSederhana.parse(dalam10)
        repeat(10) { v = (v as List<*>).single() }
        assertEquals(1L, v)
        val tepatBatas = "[".repeat(JsonSederhana.KEDALAMAN_MAKS) + "]".repeat(JsonSederhana.KEDALAMAN_MAKS)
        assertTrue(JsonSederhana.parse(tepatBatas) is List<*>)
        val lewatBatas = "[".repeat(JsonSederhana.KEDALAMAN_MAKS + 1) + "]".repeat(JsonSederhana.KEDALAMAN_MAKS + 1)
        assertNull(JsonSederhana.parseObjekAman("{\"a\":$lewatBatas}"))
        // Array/objek berurutan (bukan bersarang) tidak menambah kedalaman.
        val berurutan = (1..1000).joinToString(",", "[", "]") { "[{\"x\":[$it]}]" }
        assertEquals(1000, (JsonSederhana.parse(berurutan) as List<*>).size)
    }

    @Test fun parseObjekAmanNullUntukJsonRusakDanBukanObjek() {
        assertNull(JsonSederhana.parseObjekAman("<html>"))
        assertNull(JsonSederhana.parseObjekAman("{\"a\":}"))
        assertNull(JsonSederhana.parseObjekAman("{\"a\":1,}"))
        assertNull(JsonSederhana.parseObjekAman("[1]"))
        assertEquals(1L, JsonSederhana.parseObjekAman("{\"a\":1}")!!["a"])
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
