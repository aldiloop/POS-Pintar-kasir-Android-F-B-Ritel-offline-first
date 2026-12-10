package com.pospintar.app.util

import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.ProdukTerlaris
import com.pospintar.app.data.repository.ArusKas
import com.pospintar.app.data.repository.RingkasanLaporan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit test ekspor CSV laporan (T16.5, R22-AC4/R23-AC3/R24-AC3). */
class EksporCsvTest {

    private fun contoh() = EksporCsv.laporan(
        judulPeriode = "hari ini (4 Des 2026)",
        ringkasan = RingkasanLaporan(omzet = 500_000, labaKotor = 200_000, labaBersih = 150_000, jumlahTransaksi = 12),
        arusKas = ArusKas(
            perMetode = listOf(
                com.pospintar.app.data.dao.KasPerMetode(com.pospintar.app.data.MetodeBayar.CASH, 300_000),
                com.pospintar.app.data.dao.KasPerMetode(com.pospintar.app.data.MetodeBayar.QRIS, 200_000),
            ),
            totalMasuk = 500_000, totalKeluar = 50_000, bersih = 450_000,
        ),
        topProduk = listOf(ProdukTerlaris("p1", "Kopi; Gula", 10, 100_000)),
        omzetHarian = listOf(OmzetHarian("2026-12-04", 500_000)),
    )

    @Test fun `csv diawali BOM utf-8`() {
        assertTrue(contoh().startsWith("\uFEFF"))
    }

    @Test fun `csv memuat ringkasan dan arus kas`() {
        val csv = contoh()
        assertTrue(csv.contains("Omzet;500000"))
        assertTrue(csv.contains("Laba bersih;150000"))
        assertTrue(csv.contains("Jumlah transaksi;12"))
        assertTrue(csv.contains("CASH;300000"))
        assertTrue(csv.contains("QRIS;200000"))
        assertTrue(csv.contains("Kas bersih;450000"))
    }

    @Test fun `nama produk dengan pemisah dibungkus petik`() {
        val csv = contoh()
        assertTrue(csv.contains("\"Kopi; Gula\";10;100000"))
    }

    @Test fun `csv memuat omzet harian`() {
        assertTrue(contoh().contains("2026-12-04;500000"))
    }

    @Test fun `sel csv lolos petik ganda`() {
        assertEquals("\"a\"\"b\"", EksporCsv.csv("a\"b"))
        assertEquals("biasa", EksporCsv.csv("biasa"))
    }

    // --- E6: injeksi formula CSV ---

    @Test fun `sel diawali sama dengan dinetralkan`() {
        assertEquals(
            "\"'=HYPERLINK(\"\"http://contoh.invalid\"\",\"\"klik\"\")\"",
            EksporCsv.csv("=HYPERLINK(\"http://contoh.invalid\",\"klik\")"),
        )
    }

    @Test fun `sel diawali plus minus at dinetralkan`() {
        assertEquals("\"'+SUM(1)\"", EksporCsv.csv("+SUM(1)"))
        assertEquals("\"'-1+1\"", EksporCsv.csv("-1+1"))
        assertEquals("\"'@cmd\"", EksporCsv.csv("@cmd"))
        assertEquals("\"'-Teh\"", EksporCsv.csv("-Teh"))
    }

    @Test fun `sel diawali tab atau cr dinetralkan`() {
        assertEquals("\"'\t=1+1\"", EksporCsv.csv("\t=1+1"))
        assertEquals("\"'\r=1+1\"", EksporCsv.csv("\r=1+1"))
    }

    @Test fun `angka dan nomor telepon tidak diubah`() {
        assertEquals("+6281234", EksporCsv.csv("+6281234"))
        assertEquals("-5000", EksporCsv.csv("-5000"))
        assertEquals("+62 812-3456", EksporCsv.csv("+62 812-3456"))
        assertEquals("081234", EksporCsv.csv("081234"))
    }

    @Test fun `teks biasa tidak diubah`() {
        assertEquals("Kopi Susu", EksporCsv.csv("Kopi Susu"))
        assertEquals("Es teh = manis", EksporCsv.csv("Es teh = manis"))
        assertEquals("", EksporCsv.csv(""))
    }

    @Test fun `nama produk berformula di laporan dinetralkan`() {
        val csv = EksporCsv.laporan(
            judulPeriode = "uji",
            ringkasan = RingkasanLaporan(omzet = 0, labaKotor = 0, labaBersih = 0, jumlahTransaksi = 0),
            arusKas = ArusKas(perMetode = emptyList(), totalMasuk = 0, totalKeluar = 0, bersih = 0),
            topProduk = listOf(ProdukTerlaris("p1", "=1+1", 2, 10_000)),
            omzetHarian = emptyList(),
        )
        assertTrue(csv.contains("\"'=1+1\";2;10000"))
        assertTrue(csv.lines().none { it.startsWith("=1+1") })
    }
}
