package com.pospintar.app.util

import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.printer.CetakRingkasanShift
import com.pospintar.app.printer.ReceiptRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aturan kontrol toko Tahap 2 (R47). */
class KontrolTokoTest {
    private val tier = listOf(HargaGrosir.Tier(12, 2_800), HargaGrosir.Tier(48, 2_600))

    @Test
    fun `harga grosir mengikuti tier tertinggi yang terpenuhi`() {
        assertEquals(3_000L, HargaGrosir.hargaSatuanDasar(3_000, tier, 11))
        assertEquals(2_800L, HargaGrosir.hargaSatuanDasar(3_000, tier, 12))
        assertEquals(2_800L, HargaGrosir.hargaSatuanDasar(3_000, tier, 47))
        assertEquals(2_600L, HargaGrosir.hargaSatuanDasar(3_000, tier, 48))
        // Tier tidak boleh menaikkan harga di atas harga jual.
        assertEquals(3_000L, HargaGrosir.hargaSatuanDasar(3_000, listOf(HargaGrosir.Tier(5, 9_000)), 10))
    }

    @Test
    fun `satuan besar dan validasi tier`() {
        assertEquals(72_000L, HargaGrosir.hargaSatuanBesar(3_000, 24, 0))
        assertEquals(65_000L, HargaGrosir.hargaSatuanBesar(3_000, 24, 65_000))
        assertTrue(HargaGrosir.valid(3_000, tier))
        assertFalse(HargaGrosir.valid(3_000, listOf(HargaGrosir.Tier(1, 2_000))))
        assertFalse(HargaGrosir.valid(3_000, listOf(HargaGrosir.Tier(12, 2_000), HargaGrosir.Tier(12, 1_900))))
        assertFalse(HargaGrosir.valid(3_000, listOf(HargaGrosir.Tier(12, 3_500))))
    }

    @Test
    fun `kasbon cicil sampai lunas`() {
        var sisa = 100_000L
        val a = HitungPiutang.cicil(sisa, 30_000) as HitungPiutang.HasilCicilan.Berhasil
        assertEquals(70_000L, a.sisaBaru); assertFalse(a.lunas); sisa = a.sisaBaru
        assertEquals(HitungPiutang.HasilCicilan.JumlahTidakValid, HitungPiutang.cicil(sisa, 80_000))
        assertEquals(HitungPiutang.HasilCicilan.JumlahTidakValid, HitungPiutang.cicil(sisa, 0))
        val b = HitungPiutang.cicil(sisa, 70_000) as HitungPiutang.HasilCicilan.Berhasil
        assertEquals(0L, b.sisaBaru); assertTrue(b.lunas)
        assertEquals(HitungPiutang.HasilCicilan.SudahLunas, HitungPiutang.cicil(0, 1_000))
    }

    @Test
    fun `cicilan tunai wajib shift terbuka, non-tunai tidak`() {
        assertEquals(HitungPiutang.HasilCicilan.TanpaShift, HitungPiutang.cicil(100_000, 30_000, tunai = true, adaShiftTerbuka = false))
        assertEquals(HitungPiutang.HasilCicilan.Berhasil(70_000, false), HitungPiutang.cicil(100_000, 30_000, tunai = true, adaShiftTerbuka = true))
        assertEquals(HitungPiutang.HasilCicilan.Berhasil(0, true), HitungPiutang.cicil(100_000, 100_000, tunai = false, adaShiftTerbuka = false))
        // Validasi jumlah/lunas tetap didahulukan.
        assertEquals(HitungPiutang.HasilCicilan.JumlahTidakValid, HitungPiutang.cicil(100_000, 0, tunai = true, adaShiftTerbuka = false))
        assertEquals(HitungPiutang.HasilCicilan.JumlahTidakValid, HitungPiutang.cicil(100_000, 150_000, tunai = true, adaShiftTerbuka = false))
        assertEquals(HitungPiutang.HasilCicilan.SudahLunas, HitungPiutang.cicil(0, 1_000, tunai = true, adaShiftTerbuka = false))
    }

    @Test
    fun `retur kasbon memotong piutang dulu`() {
        assertEquals(20_000L to 0L, HitungPiutang.potongRetur(50_000, 20_000))
        assertEquals(10_000L to 15_000L, HitungPiutang.potongRetur(10_000, 25_000))
        assertEquals(0L to 5_000L, HitungPiutang.potongRetur(0, 5_000))
    }

    @Test
    fun `teks tagihan berisi rincian dan total`() {
        val t = HitungPiutang.teksTagihan(
            "Warung Aldi", "Budi",
            listOf(
                HitungPiutang.BarisTagihan("AS-1", "1 Des 2026", 25_000, "8 Des 2026"),
                HitungPiutang.BarisTagihan(null, "3 Des 2026", 10_000, null),
            ),
        )
        assertTrue(t.startsWith("Halo Budi,"))
        assertTrue(t.contains("Warung Aldi"))
        assertTrue(t.contains("1 Des 2026 (AS-1): *Rp25.000*, jatuh tempo 8 Des 2026"))
        assertTrue(t.contains("Total sisa: *Rp35.000*"))
    }

    @Test
    fun `opname selisih besar`() {
        assertEquals(-3, StockOpname.selisih(10, 7))
        assertFalse(StockOpname.besar(-3, 5_000))
        assertTrue(StockOpname.besar(-10, 0))
        assertTrue(StockOpname.besar(2, 60_000))
    }

    @Test
    fun `pecahan kas dan ringkasan tutup kasir muat 32 kolom`() {
        val pecahan = mapOf(100_000L to 3, 50_000L to 1, 2_000L to 4, 500L to 2)
        assertEquals(359_000L, PecahanKas.total(pecahan))
        val data = CetakRingkasanShift.Data(
            namaOutlet = "aldi store", kasir = "Pemilik", mulai = "7 Des 2026, 06.00", selesai = "7 Des 2026, 21.00",
            modalAwal = 200_000, penjualanTunai = 150_000, kasMasuk = 30_000, kasKeluar = 20_000, retur = 0,
            seharusnya = 360_000, kasAkhir = 359_000, jumlahTransaksi = 12,
            perMetode = listOf(MetodeBayar.CASH to 150_000L, MetodeBayar.QRIS to 75_000L), pecahan = pecahan,
        )
        val baris = ReceiptRenderer.keBaris(CetakRingkasanShift.elemen(data), 32)
        assertTrue(baris.all { it.length <= 32 })
        val teks = baris.joinToString("\n")
        assertTrue(teks.contains("Seharusnya"))
        assertTrue(teks.contains("-Rp1.000"))
        assertTrue(teks.contains("QRIS"))
    }
}
