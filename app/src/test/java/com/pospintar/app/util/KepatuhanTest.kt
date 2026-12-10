package com.pospintar.app.util

import com.pospintar.app.util.SimulasiPph.JenisWp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** R49 (Tahap 4): simulasi PPh Final 0,5% di batas Rp500 juta + ekspor data pelanggan. */
class KepatuhanTest {
    private val juta = 1_000_000L

    @Test fun tepatDiBawahDanTepatDiBatasTidakKenaPajak() {
        val bawah = SimulasiPph.hitung(listOf(499_999_999L), 0, JenisWp.ORANG_PRIBADI)
        assertEquals(0L, bawah.totalPajak)
        assertEquals(1L, bawah.sisaBebas)
        assertNull(bawah.bulanLewatBatas)

        val pas = SimulasiPph.hitung(listOf(200 * juta, 300 * juta), 0, JenisWp.ORANG_PRIBADI)
        assertEquals(0L, pas.totalPajak)
        assertEquals(0L, pas.sisaBebas)
        assertEquals(1f, pas.rasioBatas)
        assertNull(pas.bulanLewatBatas)
    }

    @Test fun lewatBatasDiTengahBulanHanyaKelebihannyaDikenai() {
        // Jan 450 jt, Feb 100 jt → kumulatif 550 jt; kena = 50 jt di Februari → 250.000.
        val h = SimulasiPph.hitung(listOf(450 * juta, 100 * juta, 20 * juta), 0, JenisWp.ORANG_PRIBADI)
        assertEquals(0L, h.perBulan[0].pajak)
        assertEquals(50 * juta, h.perBulan[1].kenaPajak)
        assertEquals(250_000L, h.perBulan[1].pajak)
        // Maret seluruhnya di atas batas: 0,5% × 20 jt = 100.000.
        assertEquals(100_000L, h.perBulan[2].pajak)
        assertEquals(350_000L, h.totalPajak)
        assertEquals(2, h.bulanLewatBatas)
        assertEquals(0L, h.sisaBebas)
    }

    @Test fun satuRupiahDiAtasBatasDibulatkanKeBawah() {
        val h = SimulasiPph.hitung(listOf(500 * juta + 1), 0, JenisWp.ORANG_PRIBADI)
        assertEquals(1L, h.perBulan[0].kenaPajak)
        assertEquals(0L, h.totalPajak)
        assertEquals(1, h.bulanLewatBatas)
    }

    @Test fun badanTanpaBatasBebas() {
        val h = SimulasiPph.hitung(listOf(10 * juta, 30 * juta), 0, JenisWp.BADAN)
        assertEquals(50_000L, h.perBulan[0].pajak)
        assertEquals(150_000L, h.perBulan[1].pajak)
        assertEquals(200_000L, h.totalPajak)
        assertEquals(0L, h.sisaBebas)
        assertNull(h.bulanLewatBatas)
    }

    @Test fun omzetLainMemakaiBatasLebihDulu() {
        // Usaha lain 480 jt + aplikasi Jan 30 jt → 10 jt di atas batas → 50.000 di Januari.
        val h = SimulasiPph.hitung(listOf(30 * juta), 480 * juta, JenisWp.ORANG_PRIBADI)
        assertEquals(510 * juta, h.totalOmzet)
        assertEquals(30 * juta, h.omzetAplikasi)
        assertEquals(50_000L, h.totalPajak)
        assertEquals(1, h.bulanLewatBatas)

        // Usaha lain sendiri sudah 600 jt: 100 jt di atas batas + seluruh omzet aplikasi.
        val lewat = SimulasiPph.hitung(listOf(10 * juta), 600 * juta, JenisWp.ORANG_PRIBADI)
        assertEquals(500_000L + 50_000L, lewat.totalPajak)
        assertEquals(1, lewat.bulanLewatBatas)
    }

    @Test fun omzetNegatifDiabaikan() {
        val h = SimulasiPph.hitung(listOf(-5 * juta, 10 * juta), -1, JenisWp.BADAN)
        assertEquals(10 * juta, h.totalOmzet)
        assertEquals(50_000L, h.totalPajak)
    }

    private fun dataContoh() = EksporPelanggan.Data(
        nama = "Bu \"Sri\"; Warung\nBaru", telepon = "6281234567890", member = true, poin = 12,
        dibuatPada = "1 Des 2026 10.00", persetujuanPada = null,
        transaksi = listOf(EksporPelanggan.Transaksi("A-0001", "2 Des 2026 11.00", "PAID", 25_000)),
        riwayatPoin = listOf(EksporPelanggan.Poin("2 Des 2026 11.00", "EARN", 2)),
        piutang = emptyList(),
    )

    @Test fun jsonMeloloskanKarakterKhusus() {
        val j = EksporPelanggan.json(dataContoh())
        assertTrue(j.contains("\"nama\": \"Bu \\\"Sri\\\"; Warung\\nBaru\""))
        assertTrue(j.contains("\"persetujuanPada\": null"))
        assertTrue(j.contains("\"nomorStruk\": \"A-0001\""))
        assertTrue(j.contains("\"piutang\": []"))
        // JSON valid: dapat diurai parser aplikasi.
        assertTrue(com.pospintar.app.net.JsonSederhana.parseObjek(j) != null)
    }

    @Test fun csvMemakaiBomDanMengutipNilai() {
        val c = EksporPelanggan.csv(dataContoh())
        assertTrue(c.startsWith("\uFEFF"))
        val barisNama = c.lines().first { it.startsWith("Nama;") }
        assertTrue(barisNama.startsWith("Nama;\""))
        assertFalse(c.contains("Nama;Bu \"Sri\""))
        assertTrue(c.contains("A-0001"))
    }

    @Test fun csvPelangganMenetralkanFormulaTanpaMengubahTelepon() {
        val c = EksporPelanggan.csv(dataContoh().copy(nama = "=HYPERLINK(1)", telepon = "+6281234567890"))
        assertTrue(c.contains("Nama;\"'=HYPERLINK(1)\""))
        assertTrue(c.contains("Telepon;+6281234567890"))
    }
}
