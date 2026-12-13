package com.pospintar.app.data

/**
 * Matriks hak akses per peran (T5.6, R25-AC2). Satu sumber kebenaran untuk guard navigasi,
 * ViewModel, dan repository (R25-AC3): tombol yang disembunyikan saja tidak cukup.
 */
enum class Permission {
    /** Transaksi, hold, meja, shift sendiri. */
    TRANSAKSI,
    /** Void/retur transaksi. */
    VOID_RETUR,
    /** Kurangi item ronde yang sudah dikirim (R12). */
    KURANGI_ITEM_RONDE,
    /** Lihat produk, kategori, stok, supplier, PO. */
    LIHAT_INVENTORI,
    /** Ubah produk, kategori, stok, supplier, PO. */
    KELOLA_INVENTORI,
    /** Pilih pelanggan di transaksi. */
    PILIH_PELANGGAN,
    /** Kelola promo, voucher, data pelanggan. */
    KELOLA_PROMO_PELANGGAN,
    LAPORAN_SEMUA_OUTLET,
    LAPORAN_OUTLET_SENDIRI,
    RINGKASAN_SHIFT_SENDIRI,
    /** Kelola semua karyawan (termasuk Manager dan Owner lain). */
    KELOLA_KARYAWAN,
    /** Kelola akun Kasir saja. */
    KELOLA_KASIR,
    PENGATURAN_PEMBAYARAN,
    PENGATURAN_OUTLET,
    GANTI_MODE,
    /** Membuka layar Pengaturan (isi per item tetap dicek). */
    BUKA_PENGATURAN,
    BACKUP_RESTORE,
    PENGATURAN_SINKRONISASI,
    KODE_PEMULIHAN,
    /** Konfirmasi manual pembayaran di atas batas nominal (R39). */
    KONFIRMASI_MANUAL_BESAR,
    TANDAI_CEK_MUTASI,
    /**
     * Mencocokkan transaksi QRIS "Verifikasi nanti" dengan mutasi (bagian 1: Owner/kasir). Hanya
     * pembayaran QRIS; konfirmasi manual kartu/e-wallet dan tinjauan bayar tetap [TANDAI_CEK_MUTASI].
     */
    REKONSILIASI_QRIS,
    /** Mengunci tablet ke mode self-order (Owner/Manager). Keluar selalu lewat PIN supervisor. */
    MODE_SELF_ORDER,
    ATUR_PRINTER,
    CETAK_STRUK,
    RESET_DATA_DEMO,
    /** Kelola meja F&B: tambah/ubah/hapus meja (R11-AC1). */
    KELOLA_MEJA,
    /** Ganti PIN milik sendiri. */
    GANTI_PIN_SENDIRI,
    /** Kasbon yang membuat total kasbon aktif pelanggan melewati batas (Keputusan Owner 3). */
    KASBON_MELEBIHI_BATAS,
}

enum class Keputusan { DIIZINKAN, BUTUH_PIN_MANAGER, DITOLAK }

/** Dilempar ViewModel/repository bila peran tidak berhak menjalankan aksi. */
class AksesDitolakException(val izin: Permission) : Exception("Akses ditolak")

object RoleGuard {
    /**
     * Sejak T5.6 rute terlindungi WAJIB punya sesi login. Nilai ini sengaja tidak dapat diubah
     * (batch 1 sempat `true` sementara sebelum login PIN ada).
     */
    val izinkanTanpaSesi: Boolean = false

    private val SEMUA = Keputusan.DIIZINKAN
    private val TIDAK = Keputusan.DITOLAK
    private val PIN_MANAGER = Keputusan.BUTUH_PIN_MANAGER

    /** Keputusan untuk (Owner, Manager, Kasir). */
    private fun tabel(izin: Permission): Triple<Keputusan, Keputusan, Keputusan> = when (izin) {
        Permission.TRANSAKSI -> Triple(SEMUA, SEMUA, SEMUA)
        Permission.VOID_RETUR -> Triple(SEMUA, SEMUA, PIN_MANAGER)
        Permission.KURANGI_ITEM_RONDE -> Triple(SEMUA, SEMUA, PIN_MANAGER)
        Permission.LIHAT_INVENTORI -> Triple(SEMUA, SEMUA, SEMUA)
        Permission.KELOLA_INVENTORI -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.PILIH_PELANGGAN -> Triple(SEMUA, SEMUA, SEMUA)
        Permission.KELOLA_PROMO_PELANGGAN -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.LAPORAN_SEMUA_OUTLET -> Triple(SEMUA, TIDAK, TIDAK)
        Permission.LAPORAN_OUTLET_SENDIRI -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.RINGKASAN_SHIFT_SENDIRI -> Triple(SEMUA, SEMUA, SEMUA)
        Permission.KELOLA_KARYAWAN -> Triple(SEMUA, TIDAK, TIDAK)
        Permission.KELOLA_KASIR -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.PENGATURAN_PEMBAYARAN -> Triple(SEMUA, TIDAK, TIDAK)
        Permission.PENGATURAN_OUTLET -> Triple(SEMUA, TIDAK, TIDAK)
        Permission.GANTI_MODE -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.BUKA_PENGATURAN -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.BACKUP_RESTORE -> Triple(SEMUA, TIDAK, TIDAK)
        Permission.PENGATURAN_SINKRONISASI -> Triple(SEMUA, TIDAK, TIDAK)
        Permission.KODE_PEMULIHAN -> Triple(SEMUA, TIDAK, TIDAK)
        Permission.KONFIRMASI_MANUAL_BESAR -> Triple(SEMUA, SEMUA, PIN_MANAGER)
        Permission.TANDAI_CEK_MUTASI -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.REKONSILIASI_QRIS -> Triple(SEMUA, SEMUA, SEMUA)
        Permission.MODE_SELF_ORDER -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.ATUR_PRINTER -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.CETAK_STRUK -> Triple(SEMUA, SEMUA, SEMUA)
        Permission.RESET_DATA_DEMO -> Triple(SEMUA, TIDAK, TIDAK)
        Permission.KELOLA_MEJA -> Triple(SEMUA, SEMUA, TIDAK)
        Permission.GANTI_PIN_SENDIRI -> Triple(SEMUA, SEMUA, SEMUA)
        Permission.KASBON_MELEBIHI_BATAS -> Triple(SEMUA, SEMUA, PIN_MANAGER)
    }

    fun cek(peran: Peran?, izin: Permission): Keputusan {
        if (peran == null) return TIDAK
        val t = tabel(izin)
        return when (peran) {
            Peran.OWNER -> t.first
            Peran.MANAGER -> t.second
            Peran.CASHIER -> t.third
        }
    }

    /** true hanya bila langsung diizinkan (tanpa persetujuan PIN Manager). */
    fun boleh(peran: Peran?, izin: Permission): Boolean = cek(peran, izin) == Keputusan.DIIZINKAN

    /** Lempar [AksesDitolakException] bila tidak langsung diizinkan. */
    fun pastikan(peran: Peran?, izin: Permission) {
        if (!boleh(peran, izin)) throw AksesDitolakException(izin)
    }

    /** Peran yang PIN-nya sah untuk "Persetujuan PIN Manager" (T5.7, R39-AC8: PIN kasir ditolak). */
    fun bolehMenyetujui(peran: Peran?): Boolean = peran == Peran.OWNER || peran == Peran.MANAGER
}

/** Aksi kelola akun karyawan (R25-AC2/AC3). */
enum class AksiAkun { TAMBAH, NONAKTIFKAN, RESET_PIN, UBAH_PERAN }

enum class PutusanAkun {
    BOLEH,
    /** Pelaku tanpa sesi sah, Kasir, atau Manager terhadap akun selain Kasir outletnya. */
    TIDAK_BERWENANG,
    /** Akun sendiri: PIN sendiri lewat Ganti PIN (wajib PIN lama); tidak boleh menonaktifkan/ubah peran sendiri. */
    AKUN_SENDIRI,
    /** Owner aktif terakhir tidak boleh dinonaktifkan atau diturunkan perannya (R25-AC3). */
    OWNER_TERAKHIR,
}

/**
 * Aturan kelola akun karyawan (perbaikan C-01). Murni JVM; dipakai repository (penegak utama)
 * dan UI (hanya untuk menyembunyikan tombol).
 *
 * - Owner: semua akun lain.
 * - Manager: hanya akun Kasir di outletnya sendiri (tambah, reset PIN, nonaktifkan), tidak boleh
 *   mengubah peran, dan tidak pernah menyentuh akun Manager/Owner.
 * - Kasir dan pelaku tanpa sesi sah: ditolak.
 * - Akun sendiri: ditolak untuk reset PIN, nonaktifkan, ubah peran.
 * - Owner aktif terakhir tidak boleh dinonaktifkan atau diturunkan perannya.
 */
object KebijakanAkun {
    /**
     * @param peranPelaku peran pelaku dari database (bukan dari pemanggil); null bila tidak ada
     *   sesi sah atau akun pelaku tidak aktif.
     * @param peranTarget peran akun target; untuk [AksiAkun.TAMBAH] = peran akun yang dibuat.
     * @param targetAdalahPelaku target = akun pelaku sendiri.
     * @param outletCocok target berada di outlet pelaku (selalu true bila pelaku tanpa outlet).
     * @param peranBaru peran baru untuk [AksiAkun.UBAH_PERAN].
     * @param targetOwnerAktif target adalah Owner yang aktif.
     * @param jumlahOwnerAktif jumlah Owner aktif saat ini (termasuk target).
     */
    fun putuskan(
        peranPelaku: Peran?,
        aksi: AksiAkun,
        peranTarget: Peran,
        targetAdalahPelaku: Boolean = false,
        outletCocok: Boolean = true,
        peranBaru: Peran? = null,
        targetOwnerAktif: Boolean = false,
        jumlahOwnerAktif: Int = 0,
    ): PutusanAkun {
        if (peranPelaku == null || peranPelaku == Peran.CASHIER) return PutusanAkun.TIDAK_BERWENANG
        if (targetAdalahPelaku && aksi != AksiAkun.TAMBAH) return PutusanAkun.AKUN_SENDIRI
        if (peranPelaku == Peran.MANAGER) {
            val bolehManager = aksi != AksiAkun.UBAH_PERAN && peranTarget == Peran.CASHIER && outletCocok
            return if (bolehManager) PutusanAkun.BOLEH else PutusanAkun.TIDAK_BERWENANG
        }
        // Owner.
        val melepasOwner = targetOwnerAktif && when (aksi) {
            AksiAkun.NONAKTIFKAN -> true
            AksiAkun.UBAH_PERAN -> peranBaru != null && peranBaru != Peran.OWNER
            else -> false
        }
        if (melepasOwner && jumlahOwnerAktif <= 1) return PutusanAkun.OWNER_TERAKHIR
        return PutusanAkun.BOLEH
    }
}
