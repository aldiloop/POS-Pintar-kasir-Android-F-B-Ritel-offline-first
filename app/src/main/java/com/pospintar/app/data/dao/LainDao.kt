package com.pospintar.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.Customer
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.Promo
import com.pospintar.app.data.PurchaseOrder
import com.pospintar.app.data.PurchaseOrderItem
import com.pospintar.app.data.Supplier
import com.pospintar.app.data.SyncCursor
import com.pospintar.app.data.SyncQueue
import com.pospintar.app.data.Voucher
import kotlinx.coroutines.flow.Flow

@Dao
interface PembelianDao {
    @Query("SELECT * FROM suppliers WHERE outletId = :outletId AND deletedAt IS NULL ORDER BY nama")
    fun observeSupplier(outletId: String): Flow<List<Supplier>>

    @Upsert
    suspend fun upsertSupplier(supplier: Supplier)

    @Query("SELECT * FROM purchase_orders WHERE outletId = :outletId AND deletedAt IS NULL ORDER BY tanggal DESC")
    fun observePo(outletId: String): Flow<List<PurchaseOrder>>

    @Query("SELECT * FROM purchase_orders WHERE id = :id")
    suspend fun ambilPo(id: String): PurchaseOrder?

    @Upsert
    suspend fun upsertPo(po: PurchaseOrder)

    @Query("SELECT * FROM purchase_order_items WHERE poId = :poId AND deletedAt IS NULL")
    suspend fun ambilItemPo(poId: String): List<PurchaseOrderItem>

    @Upsert
    suspend fun upsertItemPo(item: PurchaseOrderItem)

    @Query("SELECT * FROM suppliers WHERE id = :id")
    suspend fun ambilSupplier(id: String): Supplier?

    @Query("SELECT * FROM purchase_order_items WHERE id = :id")
    suspend fun ambilItemPoById(id: String): PurchaseOrderItem?
}

@Dao
interface PelangganDao {
    @Query(
        "SELECT * FROM customers WHERE outletId = :outletId AND deletedAt IS NULL AND dianonimkanPada IS NULL " +
            "AND (nama LIKE :pola ESCAPE '\\' OR telepon LIKE :pola ESCAPE '\\') " +
            "ORDER BY nama LIMIT 50"
    )
    fun cari(outletId: String, pola: String): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun ambil(id: String): Customer?

    @Query("SELECT * FROM customers WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun daftarPelanggan(outletId: String): List<Customer>

    @Query("SELECT * FROM point_ledger WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun daftarLedger(outletId: String): List<PointLedger>

    @Query("SELECT * FROM customers WHERE outletId = :outletId AND telepon = :telepon AND deletedAt IS NULL")
    suspend fun ambilByTelepon(outletId: String, telepon: String): Customer?

    @Upsert
    suspend fun upsert(customer: Customer)

    /** Riwayat transaksi pelanggan untuk ekspor data (R49-AC2). */
    @Query(
        "SELECT * FROM orders WHERE customerId = :customerId AND deletedAt IS NULL AND status IN ('PAID','VOID') ORDER BY dibayarPada"
    )
    suspend fun transaksiPelanggan(customerId: String): List<com.pospintar.app.data.Order>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLedger(ledger: PointLedger)

    /** Saldo poin = Σ ledger (R28-AC7). */
    @Query("SELECT COALESCE(SUM(jumlah), 0) FROM point_ledger WHERE customerId = :customerId AND deletedAt IS NULL")
    suspend fun saldoPoin(customerId: String): Long

    @Query("UPDATE customers SET poin = :poin, updatedAt = :waktu WHERE id = :id")
    suspend fun simpanCachePoin(id: String, poin: Long, waktu: Long)

    @Query("UPDATE customers SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiPelangganSynced(id: String, updatedAt: Long)

    @Query("UPDATE point_ledger SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiLedgerSynced(id: String, updatedAt: Long)

    @Query("SELECT * FROM point_ledger WHERE id = :id")
    suspend fun ambilLedger(id: String): PointLedger?

    @Query("SELECT * FROM point_ledger WHERE orderId = :orderId AND deletedAt IS NULL ORDER BY createdAt")
    suspend fun daftarLedgerOrder(orderId: String): List<PointLedger>

    @Query("SELECT * FROM point_ledger WHERE customerId = :customerId AND deletedAt IS NULL ORDER BY createdAt DESC")
    suspend fun daftarLedgerPelanggan(customerId: String): List<PointLedger>
}

@Dao
interface PromoDao {
    @Query("SELECT * FROM promos WHERE outletId = :outletId AND deletedAt IS NULL")
    fun observePromo(outletId: String): Flow<List<Promo>>

    /** Promo aktif yang berlaku pada [sekarang] (R30-AC4). */
    @Query(
        "SELECT * FROM promos WHERE outletId = :outletId AND aktif = 1 AND deletedAt IS NULL " +
            "AND (mulai IS NULL OR mulai <= :sekarang) AND (selesai IS NULL OR selesai >= :sekarang)"
    )
    suspend fun ambilPromoBerlaku(outletId: String, sekarang: Long): List<Promo>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPromo(promo: Promo)

    @Upsert
    suspend fun upsertPromo(promo: Promo)

    @Query("SELECT COUNT(*) FROM promos WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun jumlahPromo(outletId: String): Int

    /** Kolom kode berkolasi NOCASE sehingga pencarian tidak peka huruf besar/kecil (R31-AC1). */
    @Query("SELECT * FROM vouchers WHERE outletId = :outletId AND kode = :kode AND deletedAt IS NULL")
    suspend fun ambilVoucher(outletId: String, kode: String): Voucher?

    @Upsert
    suspend fun upsertVoucher(voucher: Voucher)

    @Query("SELECT * FROM vouchers WHERE id = :id")
    suspend fun ambilVoucherById(id: String): Voucher?

    /** Jumlah pemakaian voucher dari transaksi PAID (R43-AC6). */
    @Query("SELECT COUNT(*) FROM orders WHERE voucherId = :voucherId AND status = 'PAID' AND deletedAt IS NULL")
    suspend fun jumlahPakaiVoucher(voucherId: String): Int

    @Query("UPDATE vouchers SET terpakai = :terpakai, updatedAt = :waktu WHERE id = :id")
    suspend fun simpanTerpakai(id: String, terpakai: Int, waktu: Long)

    @Query("SELECT * FROM promos WHERE id = :id")
    suspend fun ambilPromoById(id: String): Promo?

    @Query("SELECT * FROM vouchers WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun daftarVoucher(outletId: String): List<Voucher>
}

@Dao
interface SyncDao {
    @Insert
    suspend fun antrekan(item: SyncQueue): Long

    /**
     * Batch kirim berikutnya (FIFO). Entri yang ditolak server ("diparkir", `terakhirError`
     * berawalan `DITOLAK:`) dilewati agar tidak menahan antrean di belakangnya (R43-AC2).
     */
    @Query("SELECT * FROM sync_queue WHERE terakhirError IS NULL OR terakhirError NOT LIKE 'DITOLAK:%' ORDER BY id LIMIT :batas")
    suspend fun ambilBatch(batas: Int): List<SyncQueue>

    /** Semua entri antrean, termasuk yang diparkir (untuk cek duplikasi pendaftaran awal). */
    @Query("SELECT * FROM sync_queue ORDER BY id")
    suspend fun ambilSemua(): List<SyncQueue>

    @Query("DELETE FROM sync_queue WHERE id IN (:ids)")
    suspend fun hapus(ids: List<Long>)

    /** Naikkan hitungan percobaan kirim + simpan pesan error terakhir (T10.2). */
    @Query("UPDATE sync_queue SET percobaan = percobaan + 1, terakhirError = :error WHERE id = :id")
    suspend fun tambahPercobaan(id: Long, error: String)

    /** Jumlah entri yang masih akan dikirim (tidak termasuk yang ditolak server). */
    @Query("SELECT COUNT(*) FROM sync_queue WHERE terakhirError IS NULL OR terakhirError NOT LIKE 'DITOLAK:%'")
    fun observeJumlahPending(): Flow<Int>

    /** Jumlah entri yang ditolak server dan diparkir (R44-AC5). */
    @Query("SELECT COUNT(*) FROM sync_queue WHERE terakhirError LIKE 'DITOLAK:%'")
    fun observeJumlahDitolak(): Flow<Int>

    /** Alasan penolakan entri parkir terbaru (berawalan `DITOLAK: `), null bila tidak ada. */
    @Query("SELECT terakhirError FROM sync_queue WHERE terakhirError LIKE 'DITOLAK:%' ORDER BY id DESC LIMIT 1")
    fun observeAlasanDitolakTerakhir(): Flow<String?>

    /**
     * Kembalikan semua entri parkir ke antrean kirim (tombol "Kirim ulang yang ditolak"):
     * error dihapus dan percobaan diulang dari 0. Mengembalikan jumlah entri yang diubah.
     */
    @Query("UPDATE sync_queue SET terakhirError = NULL, percobaan = 0 WHERE terakhirError LIKE 'DITOLAK:%'")
    suspend fun kirimUlangDitolak(): Int

    @Query("SELECT * FROM sync_cursors WHERE outletId = :outletId")
    suspend fun ambilCursor(outletId: String): SyncCursor?

    @Upsert
    suspend fun simpanCursor(cursor: SyncCursor)
}

@Dao
interface AuditDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: AuditLog)

    @Query("UPDATE audit_logs SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiSynced(id: String, updatedAt: Long)

    @Query("SELECT * FROM audit_logs WHERE outletId = :outletId AND deletedAt IS NULL ORDER BY waktu DESC LIMIT :batas")
    fun observe(outletId: String, batas: Int): Flow<List<AuditLog>>

    @Query("SELECT * FROM audit_logs WHERE id = :id")
    suspend fun ambil(id: String): AuditLog?

    @Query("SELECT * FROM audit_logs WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun daftarAudit(outletId: String): List<AuditLog>

    @Query("SELECT * FROM audit_logs WHERE refId = :refId AND deletedAt IS NULL ORDER BY waktu ASC")
    fun observeRef(refId: String): Flow<List<AuditLog>>

    @Query("SELECT * FROM audit_logs WHERE refId = :refId AND deletedAt IS NULL ORDER BY waktu ASC")
    suspend fun daftarRef(refId: String): List<AuditLog>
}

/**
 * Penghapusan seluruh isi tabel untuk "Reset Data Demo" (R36-AC8). Dipanggil di dalam
 * `withTransaction` bersama seed ulang agar atomik.
 */
@Dao
abstract class ResetDao {
    @Query("DELETE FROM outlets") abstract suspend fun hapusOutlet()
    @Query("DELETE FROM users") abstract suspend fun hapusUser()
    @Query("DELETE FROM categories") abstract suspend fun hapusKategori()
    @Query("DELETE FROM products") abstract suspend fun hapusProduk()
    @Query("DELETE FROM stock_movements") abstract suspend fun hapusMutasiStok()
    @Query("DELETE FROM dining_tables") abstract suspend fun hapusMeja()
    @Query("DELETE FROM orders") abstract suspend fun hapusOrder()
    @Query("DELETE FROM order_items") abstract suspend fun hapusOrderItem()
    @Query("DELETE FROM payments") abstract suspend fun hapusPayment()
    @Query("DELETE FROM shifts") abstract suspend fun hapusShift()
    @Query("DELETE FROM cash_movements") abstract suspend fun hapusKas()
    @Query("DELETE FROM expenses") abstract suspend fun hapusPengeluaran()
    @Query("DELETE FROM suppliers") abstract suspend fun hapusSupplier()
    @Query("DELETE FROM purchase_orders") abstract suspend fun hapusPo()
    @Query("DELETE FROM purchase_order_items") abstract suspend fun hapusItemPo()
    @Query("DELETE FROM customers") abstract suspend fun hapusPelanggan()
    @Query("DELETE FROM promos") abstract suspend fun hapusPromo()
    @Query("DELETE FROM vouchers") abstract suspend fun hapusVoucher()
    @Query("DELETE FROM sync_queue") abstract suspend fun hapusAntreanSync()
    @Query("DELETE FROM sync_cursors") abstract suspend fun hapusCursorSync()
    @Query("DELETE FROM point_ledger") abstract suspend fun hapusLedgerPoin()
    @Query("DELETE FROM audit_logs") abstract suspend fun hapusAudit()
    @Query("DELETE FROM app_meta") abstract suspend fun hapusMeta()
    @Query("DELETE FROM bahan_baku") abstract suspend fun hapusBahanBaku()
    @Query("DELETE FROM resep_item") abstract suspend fun hapusResep()
    @Query("DELETE FROM pembelian_bahan") abstract suspend fun hapusPembelianBahan()
    @Query("DELETE FROM product_price_tiers") abstract suspend fun hapusTierHarga()
    @Query("DELETE FROM piutang") abstract suspend fun hapusPiutang()
    @Query("DELETE FROM cicilan_piutang") abstract suspend fun hapusCicilan()
    @Query("DELETE FROM modifier_groups") abstract suspend fun hapusGrupModifier()
    @Query("DELETE FROM modifier_options") abstract suspend fun hapusOpsiModifier()

    /** Hapus semua tabel. Harus dipanggil di dalam transaksi. */
    open suspend fun hapusSemua() {
        hapusOutlet(); hapusUser(); hapusKategori(); hapusProduk(); hapusMutasiStok(); hapusMeja()
        hapusOrder(); hapusOrderItem(); hapusPayment(); hapusShift(); hapusKas(); hapusPengeluaran()
        hapusSupplier(); hapusPo(); hapusItemPo(); hapusPelanggan(); hapusPromo(); hapusVoucher()
        hapusAntreanSync(); hapusCursorSync(); hapusLedgerPoin(); hapusAudit(); hapusMeta()
        hapusBahanBaku(); hapusResep(); hapusPembelianBahan()
        hapusTierHarga(); hapusPiutang(); hapusCicilan(); hapusGrupModifier(); hapusOpsiModifier()
    }
}
