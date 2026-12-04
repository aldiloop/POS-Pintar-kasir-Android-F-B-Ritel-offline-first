package com.pospintar.app.data

import com.pospintar.app.util.Ean13
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T4 kriteria selesai (bagian tanpa DB): jumlah item dan checksum barcode demo. */
class DataDemoTest {
    @Test fun jumlahPersis() {
        assertEquals(12, DataDemo.PRODUK_RITEL.size)
        assertEquals(8, DataDemo.MENU_FNB.size)
        assertEquals(listOf(1, 2, 3, 4), DataDemo.NOMOR_MEJA)
    }

    @Test fun semuaBarcodeEan13ValidPrefix200DanUnik() {
        val barcode = DataDemo.PRODUK_RITEL.map { it.barcode }
        barcode.forEach {
            assertTrue("checksum $it", Ean13.valid(it))
            assertTrue("prefix $it", it.startsWith("200"))
        }
        assertEquals(barcode.size, barcode.toSet().size)
    }

    @Test fun produkKedelapanDiBawahStokMinimum() {
        val p = DataDemo.PRODUK_RITEL[7]
        assertEquals("Keripik Singkong", p.nama)
        assertTrue(p.stok < p.stokMinimum)
        // hanya produk #8 yang di bawah minimum
        assertEquals(1, DataDemo.PRODUK_RITEL.count { it.stok < it.stokMinimum })
    }

    @Test fun promoMenuAda() {
        assertTrue(DataDemo.MENU_FNB.any { it.nama == DataDemo.MENU_PROMO_B1G1 })
    }

    @Test fun kategoriSemuaTerdaftar() {
        val kategori = (DataDemo.PRODUK_RITEL.map { it.kategori } + DataDemo.MENU_FNB.map { it.kategori }).toSet()
        assertTrue(DataDemo.KATEGORI.containsAll(kategori))
    }
}
