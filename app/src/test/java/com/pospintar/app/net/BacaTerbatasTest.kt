package com.pospintar.app.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

/** Unit test pembacaan body HTTP terbatas (D4): body raksasa ditolak, bukan OutOfMemoryError. */
class BacaTerbatasTest {

    private fun aliran(teks: String) = ByteArrayInputStream(teks.toByteArray(Charsets.UTF_8))

    @Test fun isiDiBawahDanTepatBatasDibacaUtuh() {
        assertEquals("", bacaTerbatas(aliran(""), 10))
        assertEquals("{\"ok\":true}", bacaTerbatas(aliran("{\"ok\":true}"), 100))
        val tepat = "a".repeat(20_000)
        assertEquals(tepat, bacaTerbatas(aliran(tepat), 20_000))
    }

    @Test fun isiLewatBatasDitolak() {
        assertNull(bacaTerbatas(aliran("a".repeat(20_001)), 20_000))
        assertNull(bacaTerbatas(aliran("12345"), 4))
    }

    @Test fun batasDihitungDalamByteUtf8() {
        // "é" = 2 byte UTF-8.
        assertEquals("éé", bacaTerbatas(aliran("éé"), 4))
        assertNull(bacaTerbatas(aliran("ééé"), 5))
    }

    /** Aliran tanpa akhir berhenti dibaca tepat setelah batas terlewati. */
    @Test fun aliranTanpaAkhirBerhentiSetelahBatas() {
        var dibaca = 0L
        val tanpaAkhir = object : InputStream() {
            override fun read(): Int {
                dibaca++
                return 'x'.code
            }
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                b.fill('x'.code.toByte(), off, off + len)
                dibaca += len
                return len
            }
        }
        assertNull(bacaTerbatas(tanpaAkhir, 100_000))
        assertTrue("dibaca $dibaca", dibaca <= 100_000 + 8 * 1024)
    }

    @Test fun batasBawaan8MiB() {
        assertEquals(8 * 1024 * 1024, UKURAN_RESPON_MAKS)
    }
}
