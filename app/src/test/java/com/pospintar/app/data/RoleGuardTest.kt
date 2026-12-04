package com.pospintar.app.data

import com.pospintar.app.ui.navigation.Rute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T5.6: matriks hak akses R25-AC2 dan guard navigasi (R25-AC3). */
class RoleGuardTest {
    private val O = Peran.OWNER
    private val M = Peran.MANAGER
    private val K = Peran.CASHIER

    private fun cek(izin: Permission, owner: Keputusan, manager: Keputusan, kasir: Keputusan) {
        assertEquals("$izin Owner", owner, RoleGuard.cek(O, izin))
        assertEquals("$izin Manager", manager, RoleGuard.cek(M, izin))
        assertEquals("$izin Kasir", kasir, RoleGuard.cek(K, izin))
    }

    @Test fun matriksR25() {
        val Y = Keputusan.DIIZINKAN
        val N = Keputusan.DITOLAK
        val P = Keputusan.BUTUH_PIN_MANAGER
        cek(Permission.TRANSAKSI, Y, Y, Y)
        cek(Permission.VOID_RETUR, Y, Y, P)
        cek(Permission.KURANGI_ITEM_RONDE, Y, Y, P)
        cek(Permission.LIHAT_INVENTORI, Y, Y, Y)
        cek(Permission.KELOLA_INVENTORI, Y, Y, N)
        cek(Permission.PILIH_PELANGGAN, Y, Y, Y)
        cek(Permission.KELOLA_PROMO_PELANGGAN, Y, Y, N)
        cek(Permission.LAPORAN_SEMUA_OUTLET, Y, N, N)
        cek(Permission.LAPORAN_OUTLET_SENDIRI, Y, Y, N)
        cek(Permission.RINGKASAN_SHIFT_SENDIRI, Y, Y, Y)
        cek(Permission.KELOLA_KARYAWAN, Y, N, N)
        cek(Permission.KELOLA_KASIR, Y, Y, N)
        cek(Permission.PENGATURAN_PEMBAYARAN, Y, N, N)
        cek(Permission.PENGATURAN_OUTLET, Y, N, N)
        cek(Permission.GANTI_MODE, Y, Y, N)
        cek(Permission.BACKUP_RESTORE, Y, N, N)
        cek(Permission.PENGATURAN_SINKRONISASI, Y, N, N)
        cek(Permission.KODE_PEMULIHAN, Y, N, N)
        cek(Permission.KONFIRMASI_MANUAL_BESAR, Y, Y, P)
        cek(Permission.TANDAI_CEK_MUTASI, Y, Y, N)
        cek(Permission.ATUR_PRINTER, Y, Y, N)
        cek(Permission.CETAK_STRUK, Y, Y, Y)
        cek(Permission.RESET_DATA_DEMO, Y, N, N)
    }

    @Test fun tanpaSesiSelaluDitolak() {
        assertFalse(RoleGuard.izinkanTanpaSesi)
        Permission.entries.forEach { assertEquals(Keputusan.DITOLAK, RoleGuard.cek(null, it)) }
        Rute.entries.filter { it.izin != null }.forEach { assertFalse("${it.name} tanpa sesi", it.boleh(null)) }
    }

    @Test fun kasirTidakBisaMembukaRuteAdminLewatNavigasiLangsung() {
        assertFalse(Rute.PENGATURAN.boleh(K))
        assertFalse(Rute.BACKUP.boleh(K))
        assertFalse(Rute.KEAMANAN_AKUN.boleh(K))
        assertTrue(Rute.BERANDA.boleh(K))
        assertTrue(Rute.GANTI_PIN.boleh(K))
    }

    @Test fun managerHanyaPengaturanModeBukanBackup() {
        assertTrue(Rute.PENGATURAN.boleh(M))
        assertFalse(Rute.BACKUP.boleh(M))
        assertFalse(Rute.KEAMANAN_AKUN.boleh(M))
    }

    @Test fun ownerSemuaRute() {
        Rute.entries.forEach { assertTrue(it.name, it.boleh(O)) }
    }

    @Test fun ruteTanpaLoginTerbuka() {
        listOf(Rute.ONBOARDING, Rute.KEAMANAN, Rute.LOGIN, Rute.LUPA_PIN, Rute.PULIHKAN_BACKUP)
            .forEach { assertTrue(it.boleh(null)) }
    }

    @Test fun hanyaOwnerManagerBolehMenyetujui() {
        assertTrue(RoleGuard.bolehMenyetujui(O))
        assertTrue(RoleGuard.bolehMenyetujui(M))
        assertFalse(RoleGuard.bolehMenyetujui(K))
        assertFalse(RoleGuard.bolehMenyetujui(null))
    }

    @Test(expected = AksesDitolakException::class)
    fun pastikanMelemparUntukKasir() {
        RoleGuard.pastikan(K, Permission.BACKUP_RESTORE)
    }
}
