package com.pospintar.app.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NomorStrukGeneratorTest {
    private val tgl = LocalDate.of(2024, 12, 4)

    @Test fun formatDasar() {
        assertEquals("TPD-20241204-0001", NomorStrukGenerator.buat("TPD", tgl, 1))
        assertEquals("TPD-20241204-0123", NomorStrukGenerator.buat("tpd", tgl, 123))
        assertEquals("TPD-20241204-10000", NomorStrukGenerator.buat("TPD", tgl, 10_000))
    }

    @Test fun denganKodePerangkat() {
        assertEquals("TPD-A1-20241204-0001", NomorStrukGenerator.buat("TPD", tgl, 1, "a1"))
    }

    @Test fun berikutnya() {
        assertEquals("TPD-20241204-0001", NomorStrukGenerator.berikutnya("TPD", tgl, null))
        assertEquals("TPD-20241204-0008", NomorStrukGenerator.berikutnya("TPD", tgl, "TPD-20241204-0007"))
        // nomor hari lain tidak dipakai sebagai acuan
        assertEquals("TPD-20241204-0001", NomorStrukGenerator.berikutnya("TPD", tgl, "TPD-20241203-0050"))
    }

    @Test fun seratusBerurutanUnik() {
        var terakhir: String? = null
        val semua = HashSet<String>()
        repeat(100) {
            terakhir = NomorStrukGenerator.berikutnya("TPD", tgl, terakhir)
            assertTrue(semua.add(terakhir!!))
        }
        assertEquals("TPD-20241204-0100", terakhir)
    }

    @Test fun usulanKode() {
        assertEquals("TPD", NomorStrukGenerator.usulanKode("Toko Pintar Demo"))
        assertEquals("KOP", NomorStrukGenerator.usulanKode("Kopi"))
        assertEquals("POS", NomorStrukGenerator.usulanKode("   "))
    }
}
