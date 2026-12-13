package com.pospintar.app.ui.navigation

import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import kotlinx.coroutines.flow.StateFlow

/**
 * Definisi rute (T2.3, T5.6). [izin] = null berarti rute tidak butuh login (onboarding, login,
 * pemulihan). Rute lain dicek terhadap matriks [RoleGuard] (R25-AC2) saat dibuka, termasuk saat
 * dibuka langsung lewat navigasi (R25-AC3).
 */
enum class Rute(
    val path: String,
    val izin: Permission?,
    /**
     * Rute yang membuat PENJUALAN BARU. Saat masa aktivasi prod habis atau jam HP mundur,
     * rute ini diganti layar penjelasan (lihat PosNavHost). Rute lain (laporan, backup,
     * riwayat/struk, shift, piutang, QRIS yang sedang berjalan) tetap bisa dibuka.
     */
    val penjualanBaru: Boolean = false,
) {
    /** Kode aktivasi (hanya flavor prod, sebelum onboarding/login). */
    AKTIVASI("aktivasi", null),
    ONBOARDING("onboarding", null),
    KEAMANAN("onboarding/keamanan", null),
    /** Restore dari onboarding (R2-AC5). ViewModel tetap memeriksa konteks (lihat PulihkanViewModel). */
    PULIHKAN_BACKUP("pulihkan-backup", null),
    LOGIN("login", null),
    LUPA_PIN("login/lupa-pin", null),
    // Manager hanya boleh mengubah mode (R25-AC2); pembatasan per item di dalam layar.
    PENGATURAN("pengaturan", Permission.BUKA_PENGATURAN),
    BACKUP("pengaturan/backup", Permission.BACKUP_RESTORE),
    KEAMANAN_AKUN("pengaturan/keamanan", Permission.KODE_PEMULIHAN),
    GANTI_PIN("akun/ganti-pin", Permission.GANTI_PIN_SENDIRI),
    // --- Kasir (T6–T9A) ---
    KASIR("kasir", Permission.TRANSAKSI, penjualanBaru = true),
    KERANJANG("kasir/keranjang", Permission.TRANSAKSI, penjualanBaru = true),
    DITAHAN("kasir/ditahan", Permission.TRANSAKSI, penjualanBaru = true),
    SCAN("kasir/scan", Permission.TRANSAKSI, penjualanBaru = true),
    CHECKOUT("kasir/checkout?orderId={orderId}", Permission.TRANSAKSI, penjualanBaru = true),
    /** Struk/detail transaksi. Argumen: orderId (path), salinan & baru (query, Boolean). */
    STRUK("kasir/struk/{orderId}?salinan={salinan}&baru={baru}", Permission.TRANSAKSI),
    RIWAYAT("kasir/riwayat", Permission.CETAK_STRUK),
    /** Slot "Tambah sebagai produk baru" dari scan (T7.4); form produk lengkap di T14.2. */
    PRODUK_BARU("produk/baru?barcode={barcode}", Permission.KELOLA_INVENTORI),
    PRINTER("pengaturan/printer", Permission.ATUR_PRINTER),
    // --- Sinkronisasi (T10A, R44) — Owner saja ---
    SINKRONISASI("pengaturan/sinkronisasi", Permission.PENGATURAN_SINKRONISASI),
    // --- Meja F&B (T11–T12) ---
    /** Bill meja F&B. Argumen: tableId (path). */
    MEJA("meja/{tableId}", Permission.TRANSAKSI, penjualanBaru = true),
    /** Daftar meja F&B (pengganti grid meja di Beranda yang dihapus). */
    MEJA_DAFTAR("daftar-meja", Permission.TRANSAKSI, penjualanBaru = true),
    /** Kelola meja (CRUD). Owner/Manager. */
    MEJA_KELOLA("pengaturan/meja", Permission.KELOLA_MEJA),
    // --- Pembayaran (T13–T13A) ---
    PEMBAYARAN("pengaturan/pembayaran", Permission.PENGATURAN_PEMBAYARAN),
    /** Ambang checklist QRIS, retensi foto bukti, fitur lanjutan (OCR/notifikasi). Owner. */
    PENGATURAN_QRIS("pengaturan/konfirmasi-qris", Permission.PENGATURAN_PEMBAYARAN),
    /** Tampilkan QRIS dinamis untuk satu Order. Argumen: orderId (path). */
    QRIS("kasir/qris/{orderId}", Permission.TRANSAKSI),
    /** Kasir: pesanan self-order dari tablet yang menunggu konfirmasi (bagian 4). */
    SELF_ORDER_PESANAN("kelola/self-order", Permission.TRANSAKSI),
    /** Owner/Manager: atur lalu kunci tablet ini ke mode self-order (bagian 4). */
    SELF_ORDER_MULAI("kelola/self-order/mulai", Permission.MODE_SELF_ORDER),
    /** Daftar transaksi yang perlu dicek mutasi (R39-AC11). */
    CEK_MUTASI("laporan/cek-mutasi", Permission.REKONSILIASI_QRIS),
    // --- Inventori (T14–T15) ---
    /** Daftar produk + kategori + stok menipis (T14). */
    PRODUK("produk", Permission.KELOLA_INVENTORI),
    /** Produk & Stok → ⋮ → Impor Produk (R46-AC1). */
    IMPOR_PRODUK("produk/impor", Permission.KELOLA_INVENTORI),
    /** Produk & Stok → ⋮ → Stock Opname (R47-AC3). */
    STOCK_OPNAME("produk/opname", Permission.KELOLA_INVENTORI),
    /** Kelola → Piutang (R47-AC1); kasir boleh mencatat cicilan. */
    PIUTANG("kelola/piutang", Permission.TRANSAKSI),
    /** Hitung HPP ala Kalkuliner: bahan baku, HPP, harga saran, target jual, belanja, simulasi promo. */
    HITUNG_HPP("hitung-hpp", Permission.KELOLA_INVENTORI),
    /** Layar HPP yang langsung memuat satu menu (dari form produk "Atur resep & HPP"). */
    HITUNG_HPP_MENU("hitung-hpp/{produkId}", Permission.KELOLA_INVENTORI),
    /** Supplier & Purchase Order (T15). */
    PEMBELIAN("pembelian", Permission.KELOLA_INVENTORI),
    // --- Laporan (T16) ---
    /** Laporan & analitik (T16). Manager: outlet sendiri; Owner: boleh gabungan. */
    LAPORAN("laporan", Permission.LAPORAN_OUTLET_SENDIRI),
    // --- Shift & karyawan (T17) ---
    /** Shift & karyawan (T17). Kasir: shift sendiri; tab karyawan hanya Owner/Manager. */
    SHIFT("shift", Permission.TRANSAKSI),
    // --- Outlet (T18) ---
    /** Outlet & dashboard Owner (T18). */
    OUTLET("pengaturan/outlet", Permission.PENGATURAN_OUTLET),
    // --- CRM & promo (T19–T20) ---
    /** Pelanggan, promo B1G1 & voucher (T19–T20). */
    CRM("pelanggan", Permission.KELOLA_PROMO_PELANGGAN),
    // --- Kepatuhan & dukungan (R49) ---
    /** Simulasi PPh Final UMKM 0,5% (R49-AC1): data semua outlet → hak Owner. */
    LAPORAN_PAJAK("kelola/laporan-pajak", Permission.LAPORAN_SEMUA_OUTLET),
    /** Paket migrasi .posbackup (DB + foto + printer) dan pulihkan di HP baru (R49-AC3). */
    PAKET_BACKUP("kelola/paket-backup", Permission.BACKUP_RESTORE),
    /** Layar Kelola utama (Stitch Screen 9). */
    KELOLA("kelola", Permission.TRANSAKSI),
    /** Layar Akun utama (Stitch Screen 10). */
    AKUN("akun", Permission.GANTI_PIN_SENDIRI),
    /** Bantuan: tutorial, WhatsApp support, changelog (R49-AC4). Semua peran. */
    BANTUAN("pengaturan/bantuan", Permission.GANTI_PIN_SENDIRI),
    CHANGELOG("pengaturan/bantuan/apa-yang-baru", Permission.GANTI_PIN_SENDIRI),
    /** Status + perpanjang kode aktivasi (hanya prod). Semua peran boleh memasukkan kode. */
    PERPANJANG_AKTIVASI("pengaturan/aktivasi", Permission.GANTI_PIN_SENDIRI),
    ;

    /** Boleh dibuka oleh [peran]? Rute terlindungi tanpa sesi selalu ditolak. */
    fun boleh(peran: Peran?): Boolean {
        val butuh = izin ?: return true
        if (peran == null) return RoleGuard.izinkanTanpaSesi
        return RoleGuard.boleh(peran, butuh)
    }
}

/** Bangun path rute berargumen (T9.4, T9A.7). */
object TujuanRute {
    fun struk(orderId: String, salinan: Boolean, baru: Boolean) =
        "kasir/struk/" + android.net.Uri.encode(orderId) + "?salinan=$salinan&baru=$baru"

    fun produkBaru(barcode: String) = "produk/baru?barcode=" + android.net.Uri.encode(barcode)

    fun meja(tableId: String) = "meja/" + android.net.Uri.encode(tableId)

    fun checkout(orderId: String? = null) =
        if (orderId == null) "kasir/checkout" else "kasir/checkout?orderId=" + android.net.Uri.encode(orderId)

    fun hitungHppMenu(produkId: String) = "hitung-hpp/" + android.net.Uri.encode(produkId)

    fun qris(orderId: String) = "kasir/qris/" + android.net.Uri.encode(orderId)
}

/** Sumber peran pengguna yang sedang login; diisi [SessionManager] (T5.5). */
interface PenyediaSesi {
    val peranAktif: StateFlow<Peran?>
}
