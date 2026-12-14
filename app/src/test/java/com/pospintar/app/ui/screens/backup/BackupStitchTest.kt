package com.pospintar.app.ui.screens.backup

import com.pospintar.app.R
import com.pospintar.app.backup.RingkasanData
import com.pospintar.app.ui.screens.ketikanCocok
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok N Data & bantuan Stitch terbaru: kartu status cadangan, ringkasan label-nilai, ketik konfirmasi. */
class BackupStitchTest {

    @Test fun statusCadanganIkutBackupTerakhir() {
        assertEquals(StatusCadangan.BELUM, statusCadangan(null))
        assertEquals(StatusCadangan.SUDAH, statusCadangan(1_700_000_000_000L))
    }

    @Test fun ringkasanEmpatBarisLabelNilai() {
        val r = RingkasanData(listOf("Toko A", "Toko B"), jumlahTransaksi = 1240, jumlahProduk = 148, jumlahPelanggan = 12, transaksiTerakhir = null)
        assertEquals(
            listOf(
                R.string.pulihkan_label_outlet to "Toko A, Toko B",
                R.string.pulihkan_label_transaksi to "1240",
                R.string.pulihkan_label_produk to "148",
                R.string.pulihkan_label_pelanggan to "12",
            ),
            barisRingkasanPulihkan(r),
        )
    }

    @Test fun outletKosongTampilStrip() {
        val r = RingkasanData(emptyList(), 0, 0, 0, null)
        assertEquals("-", barisRingkasanPulihkan(r).first().second)
    }

    @Test fun tombolBahayaHanyaBilaKetikanPersis() {
        assertTrue(ketikanCocok("PULIHKAN", "PULIHKAN"))
        assertFalse(ketikanCocok("pulihkan", "PULIHKAN"))
        assertFalse(ketikanCocok("PULIHKAN ", "PULIHKAN"))
        assertFalse(ketikanCocok("", "HAPUS"))
    }
}
