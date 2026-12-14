package com.pospintar.app.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

/** Kelompok C Stitch terbaru: isian Tukar poin di Keranjang dibatasi saldo pelanggan. */
class TukarPoinKeranjangTest {

    @Test fun isianDalamSaldo() {
        assertEquals(50L, CartViewModel.jumlahPoinDariIsian("50", 120))
    }

    @Test fun isianMelebihiSaldoDipotongKeSaldo() {
        assertEquals(120L, CartViewModel.jumlahPoinDariIsian("500", 120))
    }

    @Test fun isianKosongAtauBukanAngkaBerartiBatalTukar() {
        assertEquals(0L, CartViewModel.jumlahPoinDariIsian("", 120))
        assertEquals(0L, CartViewModel.jumlahPoinDariIsian("abc", 120))
    }

    @Test fun karakterNonAngkaDiabaikan() {
        assertEquals(1_000L, CartViewModel.jumlahPoinDariIsian("1.000", 5_000))
    }

    @Test fun saldoNolAtauNegatifSelaluNol() {
        assertEquals(0L, CartViewModel.jumlahPoinDariIsian("10", 0))
        assertEquals(0L, CartViewModel.jumlahPoinDariIsian("10", -5))
    }
}
