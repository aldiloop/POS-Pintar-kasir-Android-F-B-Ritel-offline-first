package com.pospintar.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.PembelianBahan
import com.pospintar.app.data.ResepItem
import kotlinx.coroutines.flow.Flow

/*
 * DAO bahan baku & resep (HPP otomatis menu).
 * Query Flow untuk UI, fungsi suspend untuk tulis; difilter outletId dan
 * mengabaikan baris terhapus lunak — mengikuti pola MasterDao.
 */

@Dao
interface BahanBakuDao {
    @Query("SELECT * FROM bahan_baku WHERE outletId = :outletId AND deletedAt IS NULL ORDER BY nama")
    fun observeSemua(outletId: String): Flow<List<BahanBaku>>

    @Query(
        "SELECT * FROM bahan_baku WHERE outletId = :outletId AND aktif = 1 " +
            "AND deletedAt IS NULL ORDER BY nama"
    )
    fun observeAktif(outletId: String): Flow<List<BahanBaku>>

    @Query("SELECT * FROM bahan_baku WHERE id = :id")
    suspend fun ambil(id: String): BahanBaku?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSemua(bahan: List<BahanBaku>)

    @Upsert
    suspend fun upsert(bahan: BahanBaku)

    /** Ubah stok sebesar [delta] (negatif = pemakaian saat penjualan). */
    @Query("UPDATE bahan_baku SET stok = stok + :delta, updatedAt = :waktu, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun tambahStok(id: String, delta: Double, waktu: Long)

    /** Jumlah baris resep yang memakai bahan (untuk larangan hapus permanen). */
    @Query("SELECT COUNT(*) FROM resep_item WHERE bahanId = :bahanId AND deletedAt IS NULL")
    suspend fun jumlahResepPerBahan(bahanId: String): Int

    @Query("UPDATE bahan_baku SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiSynced(id: String, updatedAt: Long)
}

@Dao
interface ResepDao {
    @Query("SELECT * FROM resep_item WHERE productId = :productId AND deletedAt IS NULL ORDER BY createdAt")
    fun observePerProduk(productId: String): Flow<List<ResepItem>>

    @Query("SELECT * FROM resep_item WHERE productId = :productId AND deletedAt IS NULL")
    suspend fun ambilPerProduk(productId: String): List<ResepItem>

    @Query("SELECT * FROM resep_item WHERE id = :id")
    suspend fun ambil(id: String): ResepItem?

    @Query(
        "SELECT * FROM resep_item WHERE productId = :productId AND bahanId = :bahanId " +
            "AND deletedAt IS NULL"
    )
    suspend fun ambilPerProdukBahan(productId: String, bahanId: String): ResepItem?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSemua(item: List<ResepItem>)

    @Upsert
    suspend fun upsert(item: ResepItem)

    @Query("DELETE FROM resep_item WHERE id = :id")
    suspend fun hapus(id: String)

    @Query("UPDATE resep_item SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiSynced(id: String, updatedAt: Long)

    /** Id produk (menu) yang resepnya memakai bahan — untuk hitung ulang HPP setelah beli. */
    @Query("SELECT DISTINCT productId FROM resep_item WHERE bahanId = :bahanId AND deletedAt IS NULL")
    suspend fun produkPemakaiBahan(bahanId: String): List<String>

    /** Id semua produk yang punya resep aktif — untuk hitung ulang HPP sekali (Keputusan Owner 1). */
    @Query("SELECT DISTINCT productId FROM resep_item WHERE deletedAt IS NULL")
    suspend fun semuaProdukBerResep(): List<String>
}

@Dao
interface PembelianBahanDao {
    /** Riwayat pembelian bahan satu outlet, terbaru dulu. */
    @Query(
        "SELECT * FROM pembelian_bahan WHERE outletId = :outletId AND deletedAt IS NULL " +
            "ORDER BY createdAt DESC LIMIT :batas"
    )
    fun observeTerakhir(outletId: String, batas: Int = 50): Flow<List<PembelianBahan>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(pembelian: PembelianBahan)

    @Query("UPDATE pembelian_bahan SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiSynced(id: String, updatedAt: Long)
}
