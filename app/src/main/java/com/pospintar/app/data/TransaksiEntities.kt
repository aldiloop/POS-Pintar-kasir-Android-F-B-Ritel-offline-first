package com.pospintar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/* Entity transaksi (T3.2, T3.4). Lihat aturan umum di MasterEntities.kt. */

/** Order = keranjang/bill/transaksi (R7–R14). */
@Entity(
    tableName = "orders",
    indices = [
        // Nomor struk unik per outlet (R9-AC3). NULL untuk Order OPEN/HELD yang belum dibayar.
        Index(value = ["outletId", "nomorStruk"], unique = true),
        Index(value = ["outletId", "status"]),
        Index(value = ["outletId", "dibayarPada"]),
        Index(value = ["tableId"]),
        Index(value = ["shiftId"]),
        Index(value = ["customerId"]),
        Index(value = ["outletId", "perluCekMutasi"]),
        Index(value = ["outletId", "sumber", "status"]),
    ],
)
data class Order(
    @PrimaryKey val id: String,
    val outletId: String,
    val nomorStruk: String? = null,
    /** null = Ritel atau F&B "Bawa Pulang". */
    val tableId: String? = null,
    val customerId: String? = null,
    val shiftId: String? = null,
    val kasirId: String? = null,
    val status: StatusOrder = StatusOrder.OPEN,
    /** Label hold, contoh nama pembeli (R8-AC1). */
    val label: String? = null,
    val subtotal: Long = 0,
    val diskonPromo: Long = 0,
    val diskonMember: Long = 0,
    val diskonVoucher: Long = 0,
    val potonganPoin: Long = 0,
    /** Total semua diskon (jumlah empat kolom di atas). */
    val diskon: Long = 0,
    val total: Long = 0,
    /**
     * Service charge dan pajak (R45), sudah termasuk di [total]. Persen dan jenis pajak disalin
     * dari outlet saat dihitung agar struk lama tidak berubah bila pengaturan outlet diubah.
     * Ditambah di v7.
     */
    @ColumnInfo(defaultValue = "0")
    val service: Long = 0,
    @ColumnInfo(defaultValue = "0")
    val servicePersen: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val pajak: Long = 0,
    @ColumnInfo(defaultValue = "0")
    val pajakPersen: Int = 0,
    @ColumnInfo(defaultValue = "'PB1'")
    val jenisPajak: JenisPajak = JenisPajak.PB1,
    /** Selisih pembulatan total (boleh negatif), sudah termasuk di [total] (R48-AC3). v10. */
    @ColumnInfo(defaultValue = "0")
    val pembulatan: Long = 0,
    val voucherId: String? = null,
    val poinDitukar: Long = 0,
    val catatan: String? = null,
    /** true jika ada pembayaran konfirmasi manual yang belum dicek mutasinya (R39-AC9). */
    val perluCekMutasi: Boolean = false,
    /**
     * true bila uang gateway sudah diterima tetapi penjualan belum bisa diselesaikan (stok kurang /
     * tanpa shift), atau ada pembayaran ganda. Owner/Manager meninjau: lanjutkan penjualan atau
     * kembalikan uang (H-03, M-08). Order bertanda ini tidak dipakai sebagai keranjang aktif. v12.
     */
    @ColumnInfo(defaultValue = "0")
    val perluTinjauBayar: Boolean = false,
    /** Kode alasan tinjauan: STOK_KURANG, BAHAN_KURANG, TANPA_SHIFT, PEMBAYARAN_GANDA, LAINNYA. v12. */
    val alasanTinjauBayar: String? = null,
    /**
     * Status verifikasi pembayaran non-tunai (lihat [StatusVerifikasi]); null = tunai/data lama.
     * Selaras dengan [perluCekMutasi]: PENDING_VERIFICATION yang belum dicocokkan → perluCekMutasi.
     * v13.
     */
    val statusVerifikasi: StatusVerifikasi? = null,
    /** Waktu kasir mengonfirmasi pembayaran manual/QRIS (epoch ms). v13. */
    val dikonfirmasiPada: Long? = null,
    /** userId kasir yang mengonfirmasi pembayaran manual/QRIS. v13. */
    val dikonfirmasiOleh: String? = null,
    /**
     * Nama berkas foto bukti bayar di penyimpanan privat aplikasi (`filesDir/bukti_bayar/`), opsional.
     * Hanya di perangkat ini: tidak disinkronkan dan tidak ikut backup. Dihapus otomatis sesuai
     * pengaturan retensi; kolom lain (waktu, kasir) tetap. v13.
     */
    val fotoBuktiPath: String? = null,
    /** Waktu pembayaran dicocokkan dengan mutasi (cek mutasi / otomatis setelah pending). v13. */
    val direkonsiliasiPada: Long? = null,
    /** Asal pesanan: kasir atau tablet self-order (bagian 4). v14. */
    @ColumnInfo(defaultValue = "'KASIR'")
    val sumber: SumberPesanan = SumberPesanan.KASIR,
    /** Nomor antrean self-order yang mudah dibaca, contoh "A-012" (unik per prefiks per hari). v14. */
    val nomorAntrean: String? = null,
    /** Batas waktu bayar QR self-order (epoch ms); lewat = EXPIRED. v14. */
    val kedaluwarsaPada: Long? = null,
    /** Id tablet self-order pembuat pesanan (satu QR aktif per tablet). v14. */
    val perangkatSelfOrder: String? = null,
    /** Bill tujuan bila status MERGED (R13-AC2). */
    val digabungKeId: String? = null,
    /** Bill induk untuk sub-bill split per item (R14-AC1). */
    val splitDariId: String? = null,
    val dibayarPada: Long? = null,
    val alasanVoid: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Baris Order. Harga & HPP disimpan sebagai snapshot (R18-AC6). */
@Entity(
    tableName = "order_items",
    indices = [Index(value = ["orderId"]), Index(value = ["productId"])],
)
data class OrderItem(
    @PrimaryKey val id: String,
    val outletId: String,
    val orderId: String,
    val productId: String,
    val namaSnapshot: String,
    val hargaSnapshot: Long,
    val hppSnapshot: Long,
    val qty: Int,
    val ronde: Int = 1,
    /** true setelah "Simpan Ronde"/"Kirim ke Dapur" (R12-AC3). */
    val rondeTerkirim: Boolean = false,
    val diskonItem: Long = 0,
    val catatan: String? = null,
    /** Jumlah unit yang sudah diretur dari baris ini (T9.6, R9-AC7). Tidak pernah > qty. */
    val qtyRetur: Int = 0,
    /**
     * Isi satu unit jual dalam satuan dasar (R47-AC2): 1 = satuan dasar, 24 = 1 dus isi 24.
     * [qty], [hargaSnapshot], dan [hppSnapshot] per unit jual; stok dipotong [qty] × faktor. v9.
     */
    @ColumnInfo(defaultValue = "1")
    val faktorSatuan: Int = 1,
    /** Nama unit jual saat dijual, contoh "dus"; null = satuan dasar. v9. */
    val satuanSnapshot: String? = null,
    /** Modifier terpilih untuk struk/tiket dapur, contoh "Gula: Less • Extra keju" (R48-AC1). v10. */
    val modifierTeks: String? = null,
    /** Id opsi modifier terurut (kunci gabung baris): baris dengan modifier beda tidak digabung. v10. */
    val modifierKunci: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Pembayaran (R15–R17, R39). Append-only setelah final. */
@Entity(
    tableName = "payments",
    indices = [
        Index(value = ["orderId"]),
        Index(value = ["outletId", "status"]),
        Index(value = ["gatewayOrderId"], unique = true),
    ],
)
data class Payment(
    @PrimaryKey val id: String,
    val outletId: String,
    val orderId: String,
    val metode: MetodeBayar,
    /** Label pilihan, contoh "GoPay" untuk E-Wallet (R15-AC1). */
    val labelMetode: String? = null,
    val jumlah: Long,
    val kembalian: Long = 0,
    /** Nomor referensi EDC/bukti bayar (R39-AC7). */
    val referensi: String? = null,
    val status: StatusBayar = StatusBayar.PENDING,
    val verifikasi: Verifikasi,
    val penyedia: PenyediaGateway? = null,
    /** Nomor struk + sufiks percobaan (R39-AC1). Unik bila ada. */
    val gatewayOrderId: String? = null,
    /** Payload QR yang ditampilkan (QRIS dinamis); tidak pernah dicatat di log. */
    val qrPayload: String? = null,
    val kedaluwarsaPada: Long? = null,
    /** 4 digit terakhir kartu/HP pembayar; nomor lengkap tidak pernah disimpan (R39-AC7). */
    val empatDigitTerakhir: String? = null,
    val alasanManual: String? = null,
    /** userId Manager/Owner yang menyetujui di atas batas nominal (R39-AC8). */
    val disetujuiOleh: String? = null,
    val dibuatOleh: String? = null,
    /** Kolom cek mutasi (R39-AC11). */
    val dicekMutasiOleh: String? = null,
    val dicekMutasiPada: Long? = null,
    val hasilCekMutasi: HasilCekMutasi? = null,
    /**
     * Uang pembayaran ini sudah dikembalikan ke pelanggan di luar aplikasi (refund lewat dashboard
     * gateway/transfer), dicatat saat tinjauan pembayaran (H-03, M-08). Tidak dihitung lagi sebagai
     * uang masuk. v12.
     */
    val dikembalikanPada: Long? = null,
    val dikembalikanOleh: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Shift kasir (R26). Satu shift terbuka per kasir per outlet dijaga repository. */
@Entity(
    tableName = "shifts",
    indices = [Index(value = ["outletId", "kasirId", "selesai"])],
)
data class Shift(
    @PrimaryKey val id: String,
    val outletId: String,
    val kasirId: String,
    val mulai: Long,
    val selesai: Long? = null,
    val modalAwal: Long,
    val kasAkhirTercatat: Long? = null,
    val kasAkhirSistem: Long? = null,
    val selisih: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/**
 * Kas masuk/keluar di luar penjualan (R26-AC2) dan uang retur yang dikembalikan ke pembeli
 * (R9-AC7, T9.6). Append-only.
 * - [shiftId] null bila belum ada shift terbuka (data shift baru aktif di T17).
 * - [refId] terisi id Order untuk kas keluar retur; null untuk kas masuk/keluar manual shift.
 *   Laporan arus kas (T16) memisahkan "retur" dan "kas keluar shift" dengan kolom ini (R23-AC2).
 */
@Entity(
    tableName = "cash_movements",
    indices = [Index(value = ["shiftId"]), Index(value = ["outletId", "createdAt"]), Index(value = ["refId"])],
)
data class CashMovement(
    @PrimaryKey val id: String,
    val outletId: String,
    val shiftId: String?,
    val jenis: JenisKas,
    val jumlah: Long,
    val alasan: String,
    val refId: String? = null,
    val userId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Pengeluaran operasional (R22-AC3). */
@Entity(
    tableName = "expenses",
    indices = [Index(value = ["outletId", "tanggal"])],
)
data class Expense(
    @PrimaryKey val id: String,
    val outletId: String,
    val kategori: String,
    val jumlah: Long,
    val tanggal: Long,
    val catatan: String? = null,
    val userId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)
