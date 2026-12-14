package com.pospintar.app.ui.screens.kasir

import com.pospintar.app.data.MetodeBayar
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok E sisa Stitch terbaru: alasan radio Konfirmasi manual tetap memakai validasi lama. */
class KonfirmasiManualStitchTest {

    @Test fun lengkapDenganAlasanDaftar() {
        assertTrue(konfirmasiManualLengkap(MetodeBayar.CARD, "REF1234", "1234", "Kartu EDC", "", ""))
    }

    @Test fun referensiPendekAtauDigitKurangDitolak() {
        assertFalse(konfirmasiManualLengkap(MetodeBayar.CARD, "R12", "1234", "Kartu EDC", "", ""))
        assertFalse(konfirmasiManualLengkap(MetodeBayar.CARD, "REF1234", "123", "Kartu EDC", "", ""))
        assertFalse(konfirmasiManualLengkap(MetodeBayar.CARD, "REF1234", "1234", "", "", ""))
    }

    @Test fun lainnyaWajibTeks() {
        assertFalse(konfirmasiManualLengkap(MetodeBayar.QRIS, "REF1234", "1234", "Lainnya", "  ", ""))
        assertTrue(konfirmasiManualLengkap(MetodeBayar.QRIS, "REF1234", "1234", "Lainnya", "Bukti foto", ""))
    }

    @Test fun ewalletWajibNama() {
        assertFalse(konfirmasiManualLengkap(MetodeBayar.EWALLET, "REF1234", "1234", "E-Wallet lain", "", ""))
        assertTrue(konfirmasiManualLengkap(MetodeBayar.EWALLET, "REF1234", "1234", "E-Wallet lain", "", "Dompet"))
    }
}
