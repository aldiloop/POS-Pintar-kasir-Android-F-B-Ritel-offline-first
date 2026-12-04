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
 * - [ResepItem] menghubungkan satu menu ([Product] tipe MENU) dengan satu bahan:
 *   berapa [qtyPerPorsi] bahan dipakai untuk 1 porsi menu.
 * - HPP menu = Σ (qtyPerPorsi × hargaPerSatuan) — lihat util/HitungHpp.kt.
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

/** Satu baris resep: menu memakai [qtyPerPorsi] satuan bahan untuk 1 porsi. */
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
