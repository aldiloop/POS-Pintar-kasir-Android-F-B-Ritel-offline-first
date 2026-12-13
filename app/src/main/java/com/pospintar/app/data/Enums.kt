package com.pospintar.app.data

/** Enum domain (spec §2.3). Disimpan di Room sebagai nama enum lewat [Converters]. */

enum class ModeUsaha { RETAIL, FNB }

enum class Peran { OWNER, MANAGER, CASHIER }

enum class TipeProduk { RETAIL, MENU }

/** Cara hitung HPP satu menu: per porsi, atau per batch (1x masak dibagi jumlah porsi). */
enum class CaraHitungHpp { PER_PORSI, PER_BATCH }

/** Jenis pajak outlet untuk label struk dan laporan (R45): PB1 restoran atau PPN. */
enum class JenisPajak { PB1, PPN }

enum class JenisMutasiStok { SALE, RETURN, PURCHASE, ADJUSTMENT }

enum class StatusMeja { EMPTY, OCCUPIED }

/**
 * Status Order. Self-order (bagian 4): AWAITING_PAYMENT (QR tampil di tablet) →
 * AWAITING_CASHIER_CONFIRM (pelanggan menekan "Saya sudah bayar") → PAID (kasir "Sudah masuk"),
 * atau EXPIRED (batas waktu lewat; masuk daftar tinjauan) / CANCELLED (dibatalkan pelanggan).
 * Hanya PAID yang masuk omzet dan memotong stok.
 */
enum class StatusOrder { OPEN, HELD, PAID, VOID, MERGED, AWAITING_PAYMENT, AWAITING_CASHIER_CONFIRM, EXPIRED, CANCELLED }

/** Asal pesanan: kasir atau tablet self-order (bagian 4; ditampilkan di laporan). */
enum class SumberPesanan { KASIR, SELF_ORDER }

enum class MetodeBayar { CASH, CARD, EWALLET, QRIS }

enum class StatusBayar { PENDING, SUCCESS, FAILED, EXPIRED }

/** Sumber kepastian pembayaran (R39). */
enum class Verifikasi { TUNAI, GATEWAY, MANUAL, DEMO }

enum class PenyediaGateway { MIDTRANS, XENDIT }

/**
 * Status verifikasi pembayaran non-tunai di Order (QRIS statis, kartu/e-wallet manual, gateway).
 * - [PENDING_VERIFICATION]: uang belum dicocokkan (kasir memilih "Verifikasi nanti", atau
 *   konfirmasi manual kartu/e-wallet). Order bertanda `perluCekMutasi`.
 * - [VERIFIED_MANUAL]: kasir sudah mengecek layar bukti bayar pelanggan, atau Owner/kasir
 *   mencocokkan dengan mutasi bank.
 * - [VERIFIED_AUTO]: dipastikan otomatis (gateway, atau notifikasi pembayaran yang cocok dengan
 *   tepat satu transaksi).
 * null = tunai / data lama tanpa pembayaran non-tunai.
 */
enum class StatusVerifikasi { VERIFIED_MANUAL, VERIFIED_AUTO, PENDING_VERIFICATION }

/** Pengaturan "Hapus foto bukti otomatis" (privasi). */
enum class RetensiFotoBukti { SETELAH_REKONSILIASI, HARI_7, HARI_30, JANGAN_HAPUS }

/** Hasil pengecekan mutasi untuk pembayaran manual (R39-AC11). */
enum class HasilCekMutasi { SUDAH_DICEK, TIDAK_DITEMUKAN }

enum class JenisKas { IN, OUT }

enum class StatusPo { DRAFT, ORDERED, RECEIVED, CANCELLED }

enum class JenisPromo { BUY1GET1 }

enum class JenisVoucher { NOMINAL, PERSEN }

enum class OperasiSync { UPSERT, DELETE }

enum class JenisPoin { EARN, REDEEM, REVERSAL }

/** Status sinkronisasi per record (glosarium spec). */
enum class SyncStatus { PENDING, SYNCED }

/**
 * Aksi AuditLog. Disimpan sebagai String (bukan enum) agar record dari versi aplikasi lain
 * yang masuk lewat sync (R43) tidak membuat crash saat dibaca.
 */
object AksiAudit {
    const val VOID_TRANSAKSI = "VOID_TRANSAKSI"
    const val RETUR = "RETUR"
    const val HAPUS_HOLD = "HAPUS_HOLD"
    const val IMPOR_PRODUK = "IMPOR_PRODUK"
    const val KASBON = "KASBON"
    const val CICILAN_PIUTANG = "CICILAN_PIUTANG"
    const val STOCK_OPNAME = "STOCK_OPNAME"
    const val TUKAR_BARANG = "TUKAR_BARANG"
    const val ANONIMKAN_PELANGGAN = "ANONIMKAN_PELANGGAN"
    const val KURANGI_ITEM_RONDE = "KURANGI_ITEM_RONDE"
    const val KONFIRMASI_MANUAL = "KONFIRMASI_MANUAL"
    const val NOMINAL_TIDAK_COCOK = "NOMINAL_TIDAK_COCOK"
    const val CEK_MUTASI = "CEK_MUTASI"
    /** Pembayaran QRIS dipastikan otomatis dari notifikasi pembayaran yang cocok. */
    const val VERIFIKASI_OTOMATIS = "VERIFIKASI_OTOMATIS"
    /** Berkas foto bukti bayar dihapus sesuai pengaturan retensi (catatan transaksi tetap). */
    const val FOTO_BUKTI_DIHAPUS = "FOTO_BUKTI_DIHAPUS"
    /** Uang gateway diterima tetapi penjualan belum bisa diselesaikan (H-03). */
    const val BAYAR_PERLU_TINJAU = "BAYAR_PERLU_TINJAU"
    /** Gateway SUCCESS untuk transaksi yang sudah lunas/batal atau sudah tertutup penuh (M-08). */
    const val PEMBAYARAN_GANDA = "PEMBAYARAN_GANDA"
    /** Tinjauan: penjualan dilanjutkan oleh Owner/Manager (H-03). */
    const val TINJAU_BAYAR_LANJUT = "TINJAU_BAYAR_LANJUT"
    /** Tinjauan: uang dicatat sudah dikembalikan ke pelanggan (H-03, M-08). */
    const val TINJAU_BAYAR_KEMBALI = "TINJAU_BAYAR_KEMBALI"
    /** Total dihitung ulang saat lunas naik dan pembayaran kurang; Order tetap OPEN (A1). */
    const val TOTAL_BERUBAH = "TOTAL_BERUBAH"
    /** Total dihitung ulang saat lunas turun; pembayaran berlebih perlu dikembalikan manual (A1). */
    const val LEBIH_BAYAR = "LEBIH_BAYAR"
    const val RESET_PIN_KODE_PEMULIHAN = "RESET_PIN_KODE_PEMULIHAN"
    const val BUAT_ULANG_KODE_PEMULIHAN = "BUAT_ULANG_KODE_PEMULIHAN"
    const val RESTORE_BACKUP = "RESTORE_BACKUP"
    const val GANTI_MODE = "GANTI_MODE"
    const val TAMBAH_OUTLET = "TAMBAH_OUTLET"
    const val BUKA_SHIFT = "BUKA_SHIFT"
    const val TUTUP_SHIFT = "TUTUP_SHIFT"
    const val UBAH_MODAL_SHIFT = "UBAH_MODAL_SHIFT"
    const val TAMBAH_KARYAWAN = "TAMBAH_KARYAWAN"
    const val NONAKTIFKAN_KARYAWAN = "NONAKTIFKAN_KARYAWAN"
    const val RESET_PIN_KARYAWAN = "RESET_PIN_KARYAWAN"
    const val UBAH_PERAN = "UBAH_PERAN"
    const val TERIMA_BARANG = "TERIMA_BARANG"
    const val BUAT_PO = "BUAT_PO"
    const val RESET_DATA_DEMO = "RESET_DATA_DEMO"
    const val PENYESUAIAN_STOK = "PENYESUAIAN_STOK"
    const val PINDAH_MEJA = "PINDAH_MEJA"
    const val GABUNG_BILL = "GABUNG_BILL"
    const val SPLIT_BILL = "SPLIT_BILL"
}
