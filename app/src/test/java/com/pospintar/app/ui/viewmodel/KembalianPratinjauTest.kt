package com.pospintar.app.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A1 (review v2 #2): layar checkout menampilkan pratinjau kembalian `diterima − sisa`. Bila total
 * dihitung ulang saat lunas, kembalian sebenarnya bisa lebih kecil; kasir harus diberi tahu
 * sebelum pindah ke struk.
 */
class KembalianPratinjauTest {

    @Test
    fun samaDenganPratinjauTidakPerluDialog() {
        assertNull(kembalianBerbedaDariPratinjau(diterima = 80_000, sisaPratinjau = 60_000, kembalianAktual = 20_000))
    }

    @Test
    fun uangPasTidakPerluDialog() {
        assertNull(kembalianBerbedaDariPratinjau(diterima = 60_000, sisaPratinjau = 60_000, kembalianAktual = 0))
    }

    @Test
    fun kembalianLebihKecilKarenaTotalNaik() {
        // Kasus review: pratinjau 20.000, kenaikan 10.000 ditutup kembalian → serahkan 10.000.
        assertEquals(10_000L, kembalianBerbedaDariPratinjau(diterima = 80_000, sisaPratinjau = 60_000, kembalianAktual = 10_000))
    }

    @Test
    fun kembalianHabisDipakaiTetapDiberitahu() {
        assertEquals(0L, kembalianBerbedaDariPratinjau(diterima = 70_000, sisaPratinjau = 60_000, kembalianAktual = 0))
    }

    @Test
    fun kembalianLebihBesarKarenaTotalTurun() {
        // bayarTunai penuh menghitung kembalian dari total baru yang lebih kecil.
        assertEquals(30_000L, kembalianBerbedaDariPratinjau(diterima = 100_000, sisaPratinjau = 80_000, kembalianAktual = 30_000))
    }
}
