package com.pospintar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Bahan baku & resep menu (HPP otomatis).
 *
 * - [BahanBaku] adalah master bahan (mis. Ayam, Minyak Goreng, Beras): nama, satuan
 *   pemakaian (teks bebas: "gram", "ml", "pcs"), harga per 1 satuan, dan stok.
 *   Stok dan jumlah per porsi memakai Double agar pecahan wajar (mis. 0,15 kg,
 *   120 gram); uang tetap Long Rupiah penuh seperti entity lain.
 * - Konversi satuan (UoM): bahan dibeli dalam [BahanBaku.satuanBeli] (mis. "kg")
 *   dan dipakai dalam [BahanBaku.satuan] (mis. "gram"); 1 satuan beli =
 *   [BahanBaku.faktorKonversi] satuan pakai. Kolom baru ini nullable agar migrasi
 *   2 → 3 aman (tanpa DEFAULT): null berarti "sama dengan satuan pakai" / faktor 1.
 * - [PembelianBahan] mencatat tiap pembelian bahan dari supplier beserta harga
 *   rata-rata tertimbang baru — dasar audit harga beli (FIFO tidak dipakai;
 *   harga memakai rata-rata tertimbang, paling cocok untuk kuliner).
 * - [ResepItem] menghubungkan satu menu ([Product] tipe MENU) dengan satu bahan:
 *   berapa [qtyPerPorsi] bahan dipakai untuk 1 porsi menu.
 * - Biaya bahan menu = Σ (qtyPerPorsi × hargaPerSatuan); [Product.hpp] menu ber-resep =
 *   bahan + tenaga kerja + overhead per porsi (Keputusan Owner 1) — lihat util/HitungHpp.kt.
 *   Bila menu tidak punya resep, HPP manual [Product.hpp] tetap dipakai.
 * - Tanpa foreign key SQL (mengikuti pola entity lain): integritas dijaga repository.
 * - Belum disinkronkan (R43): perubahan bahan/resep hanya lokal di HP ini (v1 fitur ini).
 */

/** Bahan baku untuk resep menu. */
@Entity(
    tableName = "bahan_baku",
    indices = [
        Index(value = ["outletId"]),
        Index(value = ["outletId", "nama"]),
    ],
)
data class BahanBaku(
    @PrimaryKey val id: String,
    val outletId: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val nama: String,
    /** Satuan pemakaian, teks bebas: "gram", "ml", "pcs", "kg". */
    val satuan: String,
    /** Satuan beli dari supplier, teks bebas: "kg", "liter", "dus". Null = sama dengan [satuan]. */
    val satuanBeli: String? = null,
    /**
     * Faktor konversi: 1 [satuanBeli] = N [satuan] (mis. 1 kg = 1000 gram).
     * Null / ≤ 0 berarti 1 (beli dan pakai memakai satuan yang sama).
     */
    val faktorKonversi: Double? = null,
    /** Rupiah per 1 [satuan]. */
    val hargaPerSatuan: Long,
    /** Stok dalam [satuan]; boleh pecahan (mis. 0,5 kg). */
    val stok: Double = 0.0,
    val stokMinimum: Double = 0.0,
    val aktif: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Satuan beli efektif: bila kosong, sama dengan satuan pakai. */
val BahanBaku.satuanBeliEfektif: String
    get() = satuanBeli?.trim()?.ifEmpty { null } ?: satuan

/** Faktor konversi efektif: 1 satuan beli = N satuan pakai; 1 bila tidak diisi. */
val BahanBaku.faktorKonversiEfektif: Double
    get() = faktorKonversi?.takeIf { it > 0 } ?: 1.0

/** Satu pembelian bahan baku dari supplier (nota kulakan). */
@Entity(
    tableName = "pembelian_bahan",
    indices = [
        Index(value = ["outletId"]),
        Index(value = ["bahanId"]),
        Index(value = ["outletId", "createdAt"]),
    ],
)
data class PembelianBahan(
    @PrimaryKey val id: String,
    val outletId: String,
    val bahanId: String,
    /** Jumlah yang dibeli, dalam satuan beli. */
    val qtyBeli: Double,
    /** Satuan beli saat pembelian (snapshot, mis. "kg"). */
    val satuanBeli: String,
    /** Rupiah per 1 satuan beli. */
    val hargaPerSatuanBeli: Long,
    /** Total bayar = qtyBeli × hargaPerSatuanBeli (Rupiah, dibulatkan). */
    val totalHarga: Long,
    /** Harga rata-rata tertimbang baru per satuan pakai setelah pembelian ini (audit). */
    val hargaRataBaru: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Satu baris resep: menu memakai [qtyPerPorsi] satuan bahan untuk 1 porsi.
 * Disimpan SELALU per porsi — mode PER_BATCH hanya mengubah tampilan/edit di
 * layar HPP (jumlah total 1x masak dibagi hasil porsi saat disimpan), supaya
 * pengurangan stok di kasir dan laporan tetap benar. */
@Entity(
    tableName = "resep_item",
    indices = [
        Index(value = ["productId"]),
        Index(value = ["bahanId"]),
        Index(value = ["productId", "bahanId"], unique = true),
    ],
)
data class ResepItem(
    @PrimaryKey val id: String,
    val outletId: String,
    val productId: String,
    val bahanId: String,
    /** Jumlah [BahanBaku.satuan] yang dipakai untuk 1 porsi menu. */
    val qtyPerPorsi: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Satu baris resep beserta data bahannya (untuk UI). */
data class ResepDenganBahan(
    val resep: ResepItem,
    val bahan: BahanBaku,
)
