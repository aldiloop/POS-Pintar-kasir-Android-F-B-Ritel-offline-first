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
}
