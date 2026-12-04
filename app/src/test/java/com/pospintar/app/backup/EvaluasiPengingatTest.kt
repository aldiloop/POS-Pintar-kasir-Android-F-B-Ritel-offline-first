package com.pospintar.app.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T4A.9 (R38-AC10): ambang N hari / M transaksi, tunda 1 hari, mati. */
class EvaluasiPengingatTest {
    private val hari = EvaluasiPengingat.HARI_MS
    private val awal = 10 * hari

    @Test fun transaksiMencapaiAmbang() {
        val a = AturanPengingat()
        assertEquals(AlasanPengingat.Transaksi(50), EvaluasiPengingat.periksa(a, awal + 1000, awal, null, 50))
        assertNull(EvaluasiPengingat.periksa(a, awal + 1000, awal, null, 49))
    }

    @Test fun hariTanpaBackup() {
        val a = AturanPengingat(hari = 3)
        assertNull(EvaluasiPengingat.periksa(a, awal + 2 * hari, awal, null, 0))
        assertEquals(AlasanPengingat.Hari(3), EvaluasiPengingat.periksa(a, awal + 3 * hari, awal, null, 0))
    }

    @Test fun belumPernahBackupMemakaiWaktuMulai() {
        val a = AturanPengingat()
        assertEquals(AlasanPengingat.BelumPernah, EvaluasiPengingat.periksa(a, awal + hari, null, awal, 0))
        assertNull(EvaluasiPengingat.periksa(a, awal + hari - 1, null, awal, 0))
    }

    @Test fun setelahCheckoutHanyaSyaratTransaksi() {
        val a = AturanPengingat()
        assertNull(EvaluasiPengingat.periksa(a, awal + 30 * hari, awal, null, 1, hanyaTransaksi = true))
        assertEquals(AlasanPengingat.Transaksi(60), EvaluasiPengingat.periksa(a, awal, awal, null, 60, hanyaTransaksi = true))
    }

    @Test fun tundaDanMati() {
        val sekarang = awal + 5 * hari
        val tunda = AturanPengingat(tundaSampai = EvaluasiPengingat.tundaSatuHari(sekarang))
        assertNull(EvaluasiPengingat.periksa(tunda, sekarang, awal, null, 500))
        assertEquals(AlasanPengingat.Transaksi(500), EvaluasiPengingat.periksa(tunda, sekarang + hari, awal, null, 500))
        assertNull(EvaluasiPengingat.periksa(AturanPengingat(aktif = false), sekarang, awal, null, 500))
    }
}
