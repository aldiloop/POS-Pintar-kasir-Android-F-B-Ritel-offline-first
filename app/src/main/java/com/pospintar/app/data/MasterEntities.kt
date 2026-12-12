package com.pospintar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Entity master (T3.1). Aturan umum (spec §2.2, R43, T3.4):
 * - Primary key UUID v4 String (lihat util/Id.kt) untuk entity yang disinkronkan.
 * - Kolom standar: outletId, createdAt, updatedAt, syncStatus, deletedAt (hapus lunak/tombstone).
 * - Uang bertipe Long (Rupiah penuh). Waktu epoch millis.
 * - Tanpa foreign key SQL agar urutan penerapan pull sync (R43-AC4) tidak terikat urutan tabel;
 *   integritas dijaga repository, kolom relasi diberi index.
 */

/** Outlet. Untuk entity ini `id` sekaligus outletId. */
@Entity(
    tableName = "outlets",
    indices = [Index(value = ["kodeStruk"], unique = true)],
)
data class Outlet(
    @PrimaryKey val id: String,
    val nama: String,
    val alamat: String? = null,
    /** Kode untuk nomor struk, contoh TPD (R9-AC3, R27-AC1). */
    val kodeStruk: String,
    val mode: ModeUsaha,
    /** Service charge dalam persen (0 = tidak ada). Ditambah di v7 (R45). */
    @ColumnInfo(defaultValue = "0")
    val servicePersen: Int = 0,
    /** Pajak dalam persen (0 = tidak ada), dihitung dari tagihan + service. Ditambah di v7 (R45). */
    @ColumnInfo(defaultValue = "0")
    val pajakPersen: Int = 0,
    /** Label pajak di struk dan laporan. Ditambah di v7 (R45). */
    @ColumnInfo(defaultValue = "'PB1'")
    val jenisPajak: JenisPajak = JenisPajak.PB1,
    /** Pembulatan total ke Rp terdekat (R48-AC3): 0 = nonaktif, 100, 500. Ditambah di v10. */
    @ColumnInfo(defaultValue = "0")
    val pembulatan: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/**
 * Pengguna aplikasi. Hash PIN TIDAK disimpan di tabel ini, melainkan di SecureStore (R33-AC1),
 * sehingga tidak pernah ikut payload sync (R43-AC7).
 */
@Entity(
    tableName = "users",
    indices = [Index(value = ["outletId"])],
)
data class User(
    @PrimaryKey val id: String,
    /** null = semua outlet (untuk Owner). */
    val outletId: String?,
    val nama: String,
    val peran: Peran,
    val aktif: Boolean = true,
    /** true selama PIN masih PIN demo (banner "Ganti PIN demo", R33-AC6). */
    val pinDemo: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["outletId", "urutan"])],
)
data class Category(
    @PrimaryKey val id: String,
    val outletId: String,
    val nama: String,
    val urutan: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

@Entity(
    tableName = "products",
    indices = [
        // Barcode unik per outlet (R18-AC3). NULL boleh berulang (barcode opsional).
        Index(value = ["outletId", "barcode"], unique = true),
        Index(value = ["outletId", "categoryId"]),
        Index(value = ["outletId", "nama"]),
        Index(value = ["outletId", "sku"]),
    ],
)
data class Product(
    @PrimaryKey val id: String,
    val outletId: String,
    val categoryId: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val nama: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val sku: String? = null,
    val barcode: String? = null,
    val hargaJual: Long,
    /**
     * HPP (modal) per porsi/pcs, disalin ke hppSnapshot saat dijual.
     * Menu ber-resep: dihitung otomatis dari resep = bahan + [biayaTenagaKerja] + overhead
     * per porsi (Keputusan Owner 1; rumus layar Hitung HPP, lihat BahanBakuRepository.hitungHpp).
     * Produk tanpa resep: HPP manual yang diketik di form produk (tidak ditambah [biayaLain]).
     */
    val hpp: Long = 0,
    /**
     * Biaya lain per porsi di luar HPP bahan (gas, kemasan, listrik, dsb.), dipakai
     * margin bersih di Kalkulator Harga. Default 0; migrasi 3 → 4 mengisi 0 untuk
     * produk lama (kolom `DEFAULT 0`, cocok dengan [ColumnInfo.defaultValue]).
     *
     * LEGASI sejak v5: artinya sama dengan [biayaOverhead] (overhead per porsi).
     * Layar Hitung HPP memakai [biayaOverhead] sebagai kanonik dan selalu menulis
     * nilai yang sama ke kolom ini, supaya DialogProduk (Kalkulator Harga) yang
     * masih membaca kolom ini tetap sepakat. Jangan tambah field ketiga yang
     * artinya sama.
     */
    @ColumnInfo(defaultValue = "0")
    val biayaLain: Long = 0,
    /**
     * Biaya tenaga kerja per porsi (Rp), di luar HPP bahan. Ditambah di v5;
     * dipakai HPP total layar Hitung HPP (bahan + tenaga kerja + overhead).
     */
    @ColumnInfo(defaultValue = "0")
    val biayaTenagaKerja: Long = 0,
    /**
     * Biaya overhead per porsi (Rp): listrik, gas, kemasan, dll. Ditambah di v5;
     * kanonik untuk overhead — lihat catatan di [biayaLain]. Nilai lama
     * [biayaLain] dipakai sebagai nilai awal field ini saat pertama dibuka
     * di layar Hitung HPP (bila kolom ini masih 0).
     */
    @ColumnInfo(defaultValue = "0")
    val biayaOverhead: Long = 0,
    /**
     * Cara hitung HPP menu ini (layar HPP & Bahan Baku): per porsi, atau per
     * batch — total biaya 1x masak dibagi [hasilBatchPorsi]. Ditambah di v6.
     * Resep di tabel `resep_item` tetap disimpan per porsi ([ResepItem.qtyPerPorsi]);
     * mode batch hanya mengubah tampilan/edit di layar HPP.
     */
    @ColumnInfo(defaultValue = "'PER_PORSI'")
    val caraHitungHpp: CaraHitungHpp = CaraHitungHpp.PER_PORSI,
    /**
     * Hasil jadi berapa porsi untuk 1x masak; hanya dipakai bila [caraHitungHpp]
     * PER_BATCH. 0 = belum diisi (diperlakukan sebagai 1). Ditambah di v6.
     */
    @ColumnInfo(defaultValue = "0")
    val hasilBatchPorsi: Int = 0,
    /** Tampil di baris "Favorit" kasir (R46-AC3). Ditambah di v8. */
    @ColumnInfo(defaultValue = "0")
    val isFavorit: Boolean = false,
    /** Satuan jual untuk tampilan, contoh pcs, bungkus, dus (R46-AC1). null = tidak diisi. Ditambah di v8. */
    val satuan: String? = null,
    /**
     * Satuan jual besar (R47-AC2), pola sama dengan [BahanBaku.satuanBeli]/[BahanBaku.faktorKonversi]:
     * 1 [satuanBesar] = [isiSatuanBesar] satuan dasar ([satuan]). [isiSatuanBesar] ≤ 1 = tidak ada.
     * [hargaSatuanBesar] 0 = isi × harga jual. Stok selalu dalam satuan dasar. Ditambah di v9.
     */
    val satuanBesar: String? = null,
    @ColumnInfo(defaultValue = "0")
    val isiSatuanBesar: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val hargaSatuanBesar: Long = 0,
    /** Barang titipan (konsinyasi, R47-AC3): [hpp] dipakai sebagai harga setor ke penitip. Ditambah di v9. */
    @ColumnInfo(defaultValue = "0")
    val isKonsinyasi: Boolean = false,
    val namaPenitip: String? = null,
    /** Nama file foto di `filesDir/foto_produk/` (R48-AC1). Lokal per HP; tidak ikut sync. v10. */
    val fotoPath: String? = null,
    /** Stok awal saat produk dibuat; invarian stok = stokAwal + Σ qty StockMovement (R19-AC5). */
    val stokAwal: Int = 0,
    /** Nilai turunan (cache) dari stokAwal + Σ mutasi; dihitung ulang setelah pull sync (R43-AC6). */
    val stok: Int = 0,
    val stokMinimum: Int = 0,
    val lacakStok: Boolean = true,
    val tipe: TipeProduk = TipeProduk.RETAIL,
    val aktif: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Mutasi stok, append-only (R19, R43-AC6). qty positif = masuk, negatif = keluar. */
@Entity(
    tableName = "stock_movements",
    indices = [
        Index(value = ["productId", "createdAt"]),
        Index(value = ["outletId", "createdAt"]),
        Index(value = ["refId"]),
    ],
)
data class StockMovement(
    @PrimaryKey val id: String,
    val outletId: String,
    val productId: String,
    val jenis: JenisMutasiStok,
    val qty: Int,
    /** Id dokumen sumber (Order, PO, dll.). */
    val refId: String? = null,
    val catatan: String? = null,
    val userId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Meja F&B (R11). Status meja tetap lokal per perangkat (R43-AC7). */
@Entity(
    tableName = "dining_tables",
    indices = [Index(value = ["outletId", "nomor"], unique = true)],
)
data class DiningTable(
    @PrimaryKey val id: String,
    val outletId: String,
    /** Nomor meja unik per outlet (R11-AC4). */
    val nomor: Int,
    val nama: String,
    val status: StatusMeja = StatusMeja.EMPTY,
    val billAktifId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/**
 * Penyimpanan kunci-nilai internal di database (lokal, tidak disinkronkan).
 * Dipakai untuk penanda versi seed demo (R36-AC7) agar tercatat atomik bersama data seed.
 */
@Entity(tableName = "app_meta")
data class AppMeta(
    @PrimaryKey val kunci: String,
    val nilai: String,
)
