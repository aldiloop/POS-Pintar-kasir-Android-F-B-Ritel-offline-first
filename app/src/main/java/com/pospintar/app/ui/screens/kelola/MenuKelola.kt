package com.pospintar.app.ui.screens.kelola

import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard

/** Seksi grid Kelola (desain Stitch terbaru kelompok J), urut tampil. */
enum class SeksiKelola { PENJUALAN, LAPORAN, OPERASIONAL, PELANGGAN, DATA }

/** Item menu Kelola yang sudah ada di app (tanpa item karangan). */
enum class MenuKelola(val seksi: SeksiKelola) {
    CEK_MUTASI(SeksiKelola.PENJUALAN),
    PIUTANG(SeksiKelola.PENJUALAN),
    BILL_MEJA(SeksiKelola.PENJUALAN),
    KELOLA_MEJA(SeksiKelola.PENJUALAN),
    LAPORAN(SeksiKelola.LAPORAN),
    LAPORAN_PAJAK(SeksiKelola.LAPORAN),
    SHIFT(SeksiKelola.OPERASIONAL),
    PEMBELIAN(SeksiKelola.OPERASIONAL),
    OUTLET(SeksiKelola.OPERASIONAL),
    PELANGGAN(SeksiKelola.PELANGGAN),
    PROMO(SeksiKelola.PELANGGAN),
    SINKRONISASI(SeksiKelola.DATA),
    BACKUP(SeksiKelola.DATA),
}

/** Guard peran & mode usaha per item (sama dengan aturan Kelola sebelumnya). */
fun bolehTampil(menu: MenuKelola, mode: ModeUsaha?, peran: Peran?): Boolean = when (menu) {
    MenuKelola.CEK_MUTASI -> RoleGuard.boleh(peran, Permission.TANDAI_CEK_MUTASI)
    MenuKelola.PIUTANG -> true
    MenuKelola.BILL_MEJA -> mode == ModeUsaha.FNB
    MenuKelola.KELOLA_MEJA -> mode == ModeUsaha.FNB && RoleGuard.boleh(peran, Permission.KELOLA_MEJA)
    MenuKelola.LAPORAN -> RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI)
    MenuKelola.LAPORAN_PAJAK -> RoleGuard.boleh(peran, Permission.LAPORAN_SEMUA_OUTLET)
    MenuKelola.SHIFT -> true
    MenuKelola.PEMBELIAN -> RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)
    MenuKelola.OUTLET -> RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)
    MenuKelola.PELANGGAN, MenuKelola.PROMO -> RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN)
    MenuKelola.SINKRONISASI -> true
    MenuKelola.BACKUP -> RoleGuard.boleh(peran, Permission.BACKUP_RESTORE)
}

/** Menu Kelola per seksi; seksi tanpa item yang boleh tampil tidak ikut. */
fun menuKelola(mode: ModeUsaha?, peran: Peran?): List<Pair<SeksiKelola, List<MenuKelola>>> =
    SeksiKelola.entries.mapNotNull { seksi ->
        val isi = MenuKelola.entries.filter { it.seksi == seksi && bolehTampil(it, mode, peran) }
        if (isi.isEmpty()) null else seksi to isi
    }
