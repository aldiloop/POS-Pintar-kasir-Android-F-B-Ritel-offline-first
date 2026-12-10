package com.pospintar.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Entitas kontrol toko Tahap 2 (R47, Room v9). Tabel lokal per perangkat: belum ikut sync REST
 * (R43), tetapi ikut backup `.posbak` karena backup membaca semua tabel Room.
 */

/**
 * Harga grosir bertingkat (R47-AC2): beli ≥ [minQty] satuan dasar → harga per satuan dasar
 * [hargaGrosir]. Tier dengan minQty terbesar yang terpenuhi yang dipakai.
 */
@Entity(
    tableName = "product_price_tiers",
    indices = [Index(value = ["productId"])],
)
data class ProductPriceTier(
    @PrimaryKey val id: String,
    val outletId: String,
    val productId: String,
    val minQty: Int,
    val hargaGrosir: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

/**
 * Piutang / kasbon pelanggan (R47-AC1): satu baris per transaksi yang dibayar dengan kasbon.
 * [sisaHutang] = [totalTagihan] − Σ cicilan (termasuk potongan retur). Lunas bila sisa 0.
 */
@Entity(
    tableName = "piutang",
    indices = [Index(value = ["outletId"]), Index(value = ["customerId"]), Index(value = ["orderId"], unique = true)],
)
data class Piutang(
    @PrimaryKey val id: String,
    val outletId: String,
    val customerId: String,
    val orderId: String,
    val nomorStruk: String?,
    val totalTagihan: Long,
    val sisaHutang: Long,
    /** Epoch ms; null = tanpa jatuh tempo. */
    val jatuhTempo: Long?,
    val lunasPada: Long? = null,
    /** Diisi bila transaksinya di-void (piutang tidak ditagih lagi). */
    val dibatalkanPada: Long? = null,
    val dibuatOleh: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Riwayat cicilan piutang (R47-AC1). [tunai] true = uang masuk ke laci shift. */
@Entity(
    tableName = "cicilan_piutang",
    indices = [Index(value = ["piutangId"])],
)
data class CicilanPiutang(
    @PrimaryKey val id: String,
    val outletId: String,
    val piutangId: String,
    val jumlah: Long,
    val tunai: Boolean,
    /** Contoh "Transfer BCA", atau "Potongan retur". */
    val catatan: String?,
    val userId: String?,
    val createdAt: Long,
)

/**
 * Grup modifier/topping per produk (R48-AC1, mode F&B), contoh "Level gula", "Ukuran".
 * [maksPilih] 1 = pilih satu; > 1 = boleh pilih beberapa. [wajib] true = minimal satu.
 */
@Entity(
    tableName = "modifier_groups",
    indices = [Index(value = ["productId"])],
)
data class ModifierGroup(
    @PrimaryKey val id: String,
    val outletId: String,
    val productId: String,
    val nama: String,
    val wajib: Boolean,
    val maksPilih: Int,
    val urutan: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)

/** Pilihan dalam grup modifier dengan tambahan harga (boleh 0). */
@Entity(
    tableName = "modifier_options",
    indices = [Index(value = ["groupId"])],
)
data class ModifierOption(
    @PrimaryKey val id: String,
    val groupId: String,
    val nama: String,
    val tambahanHarga: Long,
    val urutan: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
)
