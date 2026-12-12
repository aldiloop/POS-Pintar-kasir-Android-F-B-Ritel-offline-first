package com.pospintar.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.pospintar.app.data.CicilanPiutang
import com.pospintar.app.data.ModifierGroup
import com.pospintar.app.data.ModifierOption
import com.pospintar.app.data.Piutang
import com.pospintar.app.data.ProductPriceTier
import kotlinx.coroutines.flow.Flow

/** Piutang + nama/telepon pelanggan untuk daftar Kelola → Piutang (R47-AC1). */
data class BarisPiutang(
    val id: String,
    val customerId: String,
    val namaPelanggan: String?,
    val telepon: String?,
    val nomorStruk: String?,
    val totalTagihan: Long,
    val sisaHutang: Long,
    val jatuhTempo: Long?,
    val lunasPada: Long?,
    val createdAt: Long,
)

/** Setoran konsinyasi per penitip (R47-AC3): terjual × harga setor (hppSnapshot). */
data class SetoranKonsinyasi(
    val namaPenitip: String,
    val qtyTerjual: Long,
    val totalJual: Long,
    val totalSetor: Long,
)

@Dao
interface TokoDao {
    // --- Harga grosir (R47-AC2) ---
    @Query("SELECT * FROM product_price_tiers WHERE productId = :productId AND deletedAt IS NULL ORDER BY minQty")
    suspend fun tierProduk(productId: String): List<ProductPriceTier>

    @Query("DELETE FROM product_price_tiers WHERE productId = :productId")
    suspend fun hapusTierProduk(productId: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTier(tier: List<ProductPriceTier>)

    // --- Modifier / topping (R48-AC1) ---
    @Query("SELECT * FROM modifier_groups WHERE productId = :productId AND deletedAt IS NULL ORDER BY urutan")
    suspend fun grupModifier(productId: String): List<ModifierGroup>

    @Query("SELECT * FROM modifier_options WHERE groupId IN (:groupIds) AND deletedAt IS NULL ORDER BY urutan")
    suspend fun opsiModifier(groupIds: List<String>): List<ModifierOption>

    @Query("SELECT DISTINCT productId FROM modifier_groups WHERE outletId = :outletId AND deletedAt IS NULL")
    fun observeProdukBermodifier(outletId: String): Flow<List<String>>

    @Query("DELETE FROM modifier_options WHERE groupId IN (SELECT id FROM modifier_groups WHERE productId = :productId)")
    suspend fun hapusOpsiProduk(productId: String)

    @Query("DELETE FROM modifier_groups WHERE productId = :productId")
    suspend fun hapusGrupProduk(productId: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGrup(g: List<ModifierGroup>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOpsi(o: List<ModifierOption>)

    // --- Piutang (R47-AC1) ---
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPiutang(p: Piutang)

    @Upsert
    suspend fun upsertPiutang(p: Piutang)

    @Query("SELECT * FROM piutang WHERE id = :id")
    suspend fun ambilPiutang(id: String): Piutang?

    @Query("SELECT * FROM piutang WHERE orderId = :orderId")
    suspend fun piutangOrder(orderId: String): Piutang?

    @Query(
        "SELECT * FROM piutang WHERE customerId = :customerId AND sisaHutang > 0 AND dibatalkanPada IS NULL " +
            "ORDER BY createdAt"
    )
    suspend fun piutangAktifPelanggan(customerId: String): List<Piutang>

    /** Total kasbon aktif pelanggan (Keputusan Owner 3), untuk tampilan batas di checkout. */
    @Query(
        "SELECT COALESCE(SUM(sisaHutang), 0) FROM piutang WHERE customerId = :customerId " +
            "AND sisaHutang > 0 AND dibatalkanPada IS NULL"
    )
    fun observeKasbonAktifPelanggan(customerId: String): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCicilan(c: CicilanPiutang)

    @Query("SELECT * FROM cicilan_piutang WHERE piutangId = :piutangId ORDER BY createdAt")
    fun observeCicilan(piutangId: String): Flow<List<CicilanPiutang>>

    @Query("SELECT * FROM cicilan_piutang WHERE piutangId = :piutangId ORDER BY createdAt")
    suspend fun ambilCicilan(piutangId: String): List<CicilanPiutang>

    @Query("SELECT COUNT(*) FROM cicilan_piutang WHERE piutangId = :piutangId")
    suspend fun jumlahCicilan(piutangId: String): Int

    /** [aktif] true = belum lunas, false = sudah lunas. Urut jatuh tempo terdekat (tanpa tempo di akhir). */
    @Query(
        "SELECT pi.id, pi.customerId, c.nama AS namaPelanggan, c.telepon, pi.nomorStruk, pi.totalTagihan, " +
            "pi.sisaHutang, pi.jatuhTempo, pi.lunasPada, pi.createdAt FROM piutang pi " +
            "LEFT JOIN customers c ON c.id = pi.customerId " +
            "WHERE pi.outletId = :outletId AND pi.dibatalkanPada IS NULL " +
            "AND ((:aktif = 1 AND pi.sisaHutang > 0) OR (:aktif = 0 AND pi.sisaHutang = 0)) " +
            "ORDER BY CASE WHEN pi.jatuhTempo IS NULL THEN 1 ELSE 0 END, pi.jatuhTempo, pi.createdAt"
    )
    fun observePiutang(outletId: String, aktif: Boolean): Flow<List<BarisPiutang>>

    /** Total "Uang di Luar" outlet (R47-AC1). */
    @Query("SELECT COALESCE(SUM(sisaHutang), 0) FROM piutang WHERE outletId = :outletId AND dibatalkanPada IS NULL")
    fun observeTotalPiutang(outletId: String): Flow<Long>

    // --- Konsinyasi (R47-AC3) ---
    @Query(
        "SELECT p.namaPenitip AS namaPenitip, " +
            "COALESCE(SUM((oi.qty - oi.qtyRetur) * oi.faktorSatuan), 0) AS qtyTerjual, " +
            "COALESCE(SUM((oi.qty - oi.qtyRetur) * oi.hargaSnapshot), 0) AS totalJual, " +
            "COALESCE(SUM((oi.qty - oi.qtyRetur) * oi.hppSnapshot), 0) AS totalSetor " +
            "FROM order_items oi JOIN orders o ON o.id = oi.orderId JOIN products p ON p.id = oi.productId " +
            "WHERE o.outletId = :outletId AND o.status = 'PAID' AND o.deletedAt IS NULL AND oi.deletedAt IS NULL " +
            "AND p.isKonsinyasi = 1 AND oi.qty > oi.qtyRetur AND o.dibayarPada BETWEEN :dari AND :sampai " +
            "GROUP BY p.namaPenitip ORDER BY p.namaPenitip"
    )
    suspend fun setoranKonsinyasi(outletId: String, dari: Long, sampai: Long): List<SetoranKonsinyasiMentah>
}

/** namaPenitip bisa NULL di SQL; dipetakan ke [SetoranKonsinyasi] di repository. */
data class SetoranKonsinyasiMentah(
    val namaPenitip: String?,
    val qtyTerjual: Long,
    val totalJual: Long,
    val totalSetor: Long,
)
