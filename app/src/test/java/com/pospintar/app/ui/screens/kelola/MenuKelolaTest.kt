package com.pospintar.app.ui.screens.kelola

import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelompok J Stitch terbaru: grid Kelola per seksi tanpa menghapus/menambah item. */
class MenuKelolaTest {

    private fun rata(mode: ModeUsaha?, peran: Peran?) = menuKelola(mode, peran).flatMap { it.second }

    @Test fun ownerFnbMelihatSemuaItemLama() {
        // 13 item = seluruh item Kelola sebelum desain baru (Pelanggan & Promo dua kartu).
        assertEquals(MenuKelola.entries.toList(), rata(ModeUsaha.FNB, Peran.OWNER))
    }

    @Test fun modeRitelTanpaMeja() {
        val isi = rata(ModeUsaha.RETAIL, Peran.OWNER)
        assertFalse(MenuKelola.BILL_MEJA in isi)
        assertFalse(MenuKelola.KELOLA_MEJA in isi)
        assertEquals(MenuKelola.entries.size - 2, isi.size)
    }

    @Test fun urutanSeksiSesuaiDesain() {
        assertEquals(
            listOf(SeksiKelola.PENJUALAN, SeksiKelola.LAPORAN, SeksiKelola.OPERASIONAL, SeksiKelola.PELANGGAN, SeksiKelola.DATA),
            menuKelola(ModeUsaha.FNB, Peran.OWNER).map { it.first },
        )
    }

    @Test fun guardPeranSamaDenganRoleGuard() {
        for (peran in Peran.entries) {
            val isi = rata(ModeUsaha.FNB, peran)
            assertEquals(RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI), MenuKelola.LAPORAN in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.TANDAI_CEK_MUTASI), MenuKelola.CEK_MUTASI in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.LAPORAN_SEMUA_OUTLET), MenuKelola.LAPORAN_PAJAK in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI), MenuKelola.PEMBELIAN in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET), MenuKelola.OUTLET in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN), MenuKelola.PROMO in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.KELOLA_MEJA), MenuKelola.KELOLA_MEJA in isi)
            assertEquals(RoleGuard.boleh(peran, Permission.BACKUP_RESTORE), MenuKelola.BACKUP in isi)
            // Selalu tampil untuk semua peran (seperti sebelumnya).
            assertTrue(MenuKelola.SHIFT in isi && MenuKelola.PIUTANG in isi && MenuKelola.SINKRONISASI in isi)
        }
    }

    @Test fun tidakAdaSeksiKosong() {
        for (peran in Peran.entries + listOf(null)) {
            for (mode in ModeUsaha.entries + listOf(null)) {
                assertTrue(menuKelola(mode, peran).all { it.second.isNotEmpty() })
            }
        }
    }
}
