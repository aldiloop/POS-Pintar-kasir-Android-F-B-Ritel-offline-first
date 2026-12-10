package com.pospintar.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/* Entity pembelian, CRM, promo, sync, dan audit (T3.3, T3.4). */

@Entity(
    tableName = "suppliers",
    indices = [Index(value = ["outletId", "nama"])],
)
data class Supplier(
    @PrimaryKey val id: String,
    val outletId: String,
    val nama: String,
    val telepon: String? = null,
    val alamat: String? = null,
    val catatan: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Purchase Order (R21). */
@Entity(
    tableName = "purchase_orders",
    indices = [Index(value = ["outletId", "status"]), Index(value = ["supplierId"])],
)
data class PurchaseOrder(
    @PrimaryKey val id: String,
    val outletId: String,
    val supplierId: String,
    val status: StatusPo = StatusPo.DRAFT,
    val tanggal: Long,
    val total: Long = 0,
    val catatan: String? = null,
    val diterimaPada: Long? = null,
    /** Waktu pembayaran PO; dicatat sebagai kas keluar (R21-AC5). */
    val dibayarPada: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

@Entity(
    tableName = "purchase_order_items",
    indices = [Index(value = ["poId"]), Index(value = ["productId"])],
)
data class PurchaseOrderItem(
    @PrimaryKey val id: String,
    val outletId: String,
    val poId: String,
    val productId: String,
    val qtyPesan: Int,
    val qtyDiterima: Int? = null,
    val hargaBeli: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Pelanggan (R28). Nomor HP unik (NULL boleh berulang). */
@Entity(
    tableName = "customers",
    indices = [Index(value = ["telepon"], unique = true), Index(value = ["nama"])],
)
data class Customer(
    @PrimaryKey val id: String,
    /** Outlet tempat pelanggan didaftarkan. */
    val outletId: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val nama: String,
    /** Disimpan dalam bentuk ternormalisasi (contoh 0812...); null bila tidak diisi. */
    val telepon: String? = null,
    val member: Boolean = false,
    /** Cache saldo poin = Σ PointLedger.jumlah (R28-AC7); bukan sumber kebenaran. */
    val poin: Long = 0,
    /** Waktu pelanggan menyetujui pemakaian datanya (R49-AC2, UU PDP); null = data lama. v11. */
    val persetujuanPada: Long? = null,
    /** Waktu data pribadi dianonimkan (R49-AC2); nama diganti, HP dihapus. v11. */
    val dianonimkanPada: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Promo Buy 1 Get 1 (R30). */
@Entity(
    tableName = "promos",
    indices = [Index(value = ["outletId", "productId"])],
)
data class Promo(
    @PrimaryKey val id: String,
    val outletId: String,
    val jenis: JenisPromo = JenisPromo.BUY1GET1,
    val productId: String,
    val mulai: Long? = null,
    val selesai: Long? = null,
    val aktif: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Voucher (R31). Kode unik, tidak peka huruf besar/kecil (kolatasi NOCASE). */
@Entity(
    tableName = "vouchers",
    indices = [Index(value = ["kode"], unique = true)],
)
data class Voucher(
    @PrimaryKey val id: String,
    val outletId: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val kode: String,
    val jenis: JenisVoucher,
    /** Rupiah untuk NOMINAL, persen 1–100 untuk PERSEN. */
    val nilai: Long,
    val minBelanja: Long = 0,
    val maksPotongan: Long? = null,
    val kuota: Int,
    /** Nilai turunan dari transaksi PAID yang memakai voucher (R43-AC6). */
    val terpakai: Int = 0,
    val berlakuSampai: Long? = null,
    val aktif: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/**
 * Antrean sinkronisasi (R10-AC2). Lokal per perangkat, tidak ikut disinkronkan.
 *
 * `terakhirError` berawalan `DITOLAK:` berarti entri ditolak server dan "diparkir": tidak
 * diambil lagi oleh `SyncDao.ambilBatch` sampai Owner menekan "Kirim ulang yang ditolak"
 * (R43-AC2). Error lain (jaringan, `PERMANEN:` token) tetap ikut dikirim ulang.
 */
@Entity(
    tableName = "sync_queue",
    indices = [Index(value = ["entityType", "entityId"]), Index(value = ["outletId"])],
)
data class SyncQueue(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: String,
    val outletId: String,
    val operasi: OperasiSync,
    /** JSON tanpa data sensitif (tanpa hash PIN / kode pemulihan, R43-AC7). */
    val payload: String,
    val updatedAt: Long,
    val percobaan: Int = 0,
    val terakhirError: String? = null,
    val createdAt: Long,
)

/** Posisi pull terakhir per outlet (R43-AC4). Lokal per perangkat. */
@Entity(tableName = "sync_cursors")
data class SyncCursor(
    @PrimaryKey val outletId: String,
    val cursorPull: String? = null,
    val waktuSyncTerakhir: Long? = null,
)

/** Mutasi poin pelanggan, append-only; saldo = Σ jumlah (R28-AC7). */
@Entity(
    tableName = "point_ledger",
    indices = [Index(value = ["customerId"]), Index(value = ["orderId"])],
)
data class PointLedger(
    @PrimaryKey val id: String,
    val outletId: String,
    val customerId: String,
    val orderId: String? = null,
    val jumlah: Long,
    val jenis: JenisPoin,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)

/** Log audit, append-only. [aksi] berisi konstanta [AksiAudit]. */
@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["outletId", "waktu"]), Index(value = ["refId"])],
)
data class AuditLog(
    @PrimaryKey val id: String,
    val outletId: String,
    val userId: String? = null,
    val aksi: String,
    val refId: String? = null,
    val alasan: String? = null,
    /** Detail tambahan tanpa data sensitif (tanpa PIN, kode, key, nomor kartu). */
    val detail: String? = null,
    val waktu: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deletedAt: Long? = null,
)
