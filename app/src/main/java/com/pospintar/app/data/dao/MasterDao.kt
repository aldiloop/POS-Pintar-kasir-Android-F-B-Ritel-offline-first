package com.pospintar.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.pospintar.app.data.AppMeta
import com.pospintar.app.data.Category
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import kotlinx.coroutines.flow.Flow

/*
 * DAO per agregat (T3.6): query Flow untuk UI, fungsi suspend untuk tulis.
 * Semua query transaksional difilter outletId (R27-AC5) dan mengabaikan baris terhapus lunak.
 */

@Dao
interface OutletDao {
    @Query("SELECT * FROM outlets WHERE deletedAt IS NULL ORDER BY nama")
    fun observeSemua(): Flow<List<Outlet>>

    @Query("SELECT * FROM outlets WHERE id = :id")
    fun observe(id: String): Flow<Outlet?>

    @Query("SELECT * FROM outlets WHERE id = :id")
    suspend fun ambil(id: String): Outlet?

    /** Semua id outlet (untuk pull per outlet, T10A.4). */
    @Query("SELECT id FROM outlets WHERE deletedAt IS NULL")
    suspend fun daftarId(): List<String>

    @Query("SELECT * FROM outlets WHERE deletedAt IS NULL ORDER BY createdAt LIMIT 1")
    suspend fun ambilPertama(): Outlet?

    @Query("SELECT COUNT(*) FROM outlets WHERE deletedAt IS NULL")
    suspend fun jumlah(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(outlet: Outlet)

    @Upsert
    suspend fun upsert(outlet: Outlet)

    @Query("UPDATE outlets SET mode = :mode, updatedAt = :waktu, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun ubahMode(id: String, mode: ModeUsaha, waktu: Long)

    @Query("UPDATE outlets SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiSynced(id: String, updatedAt: Long)
}

@Dao
interface UserDao {
    @Query(
        "SELECT * FROM users WHERE deletedAt IS NULL AND aktif = 1 " +
            "AND (outletId IS NULL OR outletId = :outletId) ORDER BY peran, nama"
    )
    fun observeAktif(outletId: String): Flow<List<User>>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun ambil(id: String): User?

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: String): Flow<User?>

    @Query("SELECT * FROM users WHERE deletedAt IS NULL AND aktif = 1 AND peran = :peran ORDER BY nama")
    suspend fun ambilAktifPerPeran(peran: Peran): List<User>

    /** PIN demo sudah diganti → banner "Ganti PIN demo" hilang (R33-AC6). */
    @Query("UPDATE users SET pinDemo = 0, updatedAt = :waktu, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun tandaiPinDiganti(id: String, waktu: Long)

    @Query("UPDATE users SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiSynced(id: String, updatedAt: Long)

    @Query("SELECT * FROM users")
    suspend fun ambilSemua(): List<User>

    @Query("SELECT COUNT(*) FROM users WHERE deletedAt IS NULL")
    suspend fun jumlah(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSemua(users: List<User>)

    @Upsert
    suspend fun upsert(user: User)
}

@Dao
interface ProdukDao {
    // --- Kategori ---
    @Query("SELECT * FROM categories WHERE outletId = :outletId AND deletedAt IS NULL ORDER BY urutan, nama")
    fun observeKategori(outletId: String): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE outletId = :outletId AND deletedAt IS NULL ORDER BY urutan, nama")
    suspend fun ambilKategori(outletId: String): List<Category>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun ambilKategoriById(id: String): Category?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertKategoriSemua(kategori: List<Category>)

    @Upsert
    suspend fun upsertKategori(kategori: Category)

    @Query("SELECT COUNT(*) FROM products WHERE categoryId = :categoryId AND deletedAt IS NULL")
    suspend fun jumlahProdukDiKategori(categoryId: String): Int

    // --- Produk ---
    @Query(
        "SELECT * FROM products WHERE outletId = :outletId AND aktif = 1 AND deletedAt IS NULL ORDER BY nama"
    )
    fun observeProdukAktif(outletId: String): Flow<List<Product>>

    /** Produk favorit aktif untuk baris "Favorit" kasir (R46-AC3). */
    @Query(
        "SELECT * FROM products WHERE outletId = :outletId AND isFavorit = 1 AND aktif = 1 AND deletedAt IS NULL ORDER BY nama"
    )
    fun observeFavorit(outletId: String): Flow<List<Product>>

    /** Semua produk belum dihapus (cek duplikat impor, R46-AC1). */
    @Query("SELECT * FROM products WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun ambilSemua(outletId: String): List<Product>

    @Query("UPDATE products SET isFavorit = :favorit, updatedAt = :waktu, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun aturFavorit(id: String, favorit: Boolean, waktu: Long)

    @Query(
        "SELECT * FROM products WHERE outletId = :outletId AND categoryId = :categoryId " +
            "AND aktif = 1 AND deletedAt IS NULL ORDER BY nama"
    )
    fun observeProdukPerKategori(outletId: String, categoryId: String): Flow<List<Product>>

    /** [pola] sudah berbentuk `%kata%`; escape karakter LIKE dikerjakan pemanggil (T6.3). */
    @Query(
        "SELECT * FROM products WHERE outletId = :outletId AND aktif = 1 AND deletedAt IS NULL " +
            "AND (nama LIKE :pola ESCAPE '\\' OR sku LIKE :pola ESCAPE '\\' OR barcode = :kata) ORDER BY nama"
    )
    fun cari(outletId: String, pola: String, kata: String): Flow<List<Product>>

    @Query(
        "SELECT * FROM products WHERE outletId = :outletId AND lacakStok = 1 AND stokMinimum > 0 " +
            "AND stok <= stokMinimum AND aktif = 1 AND deletedAt IS NULL ORDER BY nama"
    )
    fun observeStokMenipis(outletId: String): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun ambil(id: String): Product?

    /** Semua produk outlet (aktif maupun tidak) untuk pendaftaran awal sync (T10A.10). */
    @Query("SELECT * FROM products WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun daftarProduk(outletId: String): List<Product>

    @Query("SELECT * FROM products WHERE outletId = :outletId AND barcode = :barcode AND deletedAt IS NULL")
    suspend fun ambilByBarcode(outletId: String, barcode: String): Product?

    @Query("SELECT COUNT(*) FROM products WHERE outletId = :outletId AND tipe = :tipe AND deletedAt IS NULL")
    suspend fun jumlah(outletId: String, tipe: TipeProduk): Int

    /** Jumlah baris OrderItem yang memakai produk (T14.1: hapus permanen hanya tanpa riwayat). */
    @Query("SELECT COUNT(*) FROM order_items WHERE productId = :productId AND deletedAt IS NULL")
    suspend fun jumlahOrderItemPerProduk(productId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSemua(produk: List<Product>)

    @Upsert
    suspend fun upsert(produk: Product)

    @Query(
        "UPDATE products SET stok = stok + :delta, updatedAt = :waktu, syncStatus = 'PENDING' WHERE id = :id"
    )
    suspend fun tambahStok(id: String, delta: Int, waktu: Long)

    @Query("UPDATE products SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiProdukSynced(id: String, updatedAt: Long)

    /** Set nilai stok absolut hasil hitung ulang (stokAwal + Σ mutasi) setelah pull (T10A.7, R43-AC6). */
    @Query("UPDATE products SET stok = :stok, updatedAt = :waktu WHERE id = :id")
    suspend fun setStok(id: String, stok: Int, waktu: Long)

    @Query("UPDATE categories SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiKategoriSynced(id: String, updatedAt: Long)
}

@Dao
interface StokDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(mutasi: StockMovement)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSemua(mutasi: List<StockMovement>)

    @Query("SELECT * FROM stock_movements WHERE productId = :productId AND deletedAt IS NULL ORDER BY createdAt DESC")
    fun observePerProduk(productId: String): Flow<List<StockMovement>>

    /** Σ qty mutasi produk, untuk invarian stok (R19-AC5) dan hitung ulang setelah sync (R43-AC6). */
    @Query("SELECT COALESCE(SUM(qty), 0) FROM stock_movements WHERE productId = :productId AND deletedAt IS NULL")
    suspend fun totalMutasi(productId: String): Long

    @Query("SELECT * FROM stock_movements WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun daftarMutasi(outletId: String): List<StockMovement>

    @Query("UPDATE stock_movements SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiSynced(id: String, updatedAt: Long)

    /** Cek keberadaan mutasi (append-only): pull hanya insert bila belum ada (T10A.7). */
    @Query("SELECT * FROM stock_movements WHERE id = :id")
    suspend fun ambil(id: String): StockMovement?
}

@Dao
interface MejaDao {
    @Query("SELECT * FROM dining_tables WHERE outletId = :outletId AND deletedAt IS NULL ORDER BY nomor")
    fun observeMeja(outletId: String): Flow<List<DiningTable>>

    @Query("SELECT * FROM dining_tables WHERE id = :id")
    suspend fun ambil(id: String): DiningTable?

    @Query("SELECT * FROM dining_tables WHERE outletId = :outletId AND nomor = :nomor AND deletedAt IS NULL")
    suspend fun ambilByNomor(outletId: String, nomor: Int): DiningTable?

    @Query("SELECT COUNT(*) FROM dining_tables WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun jumlah(outletId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSemua(meja: List<DiningTable>)

    @Upsert
    suspend fun upsert(meja: DiningTable)

    @Query(
        "UPDATE dining_tables SET status = :status, billAktifId = :billId, updatedAt = :waktu WHERE id = :id"
    )
    suspend fun ubahStatus(id: String, status: StatusMeja, billId: String?, waktu: Long)

    @Query("UPDATE dining_tables SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiSynced(id: String, updatedAt: Long)

    /** Hapus meja (T11.1). Dipanggil repository hanya bila meja Kosong. */
    @Query("DELETE FROM dining_tables WHERE id = :id")
    suspend fun hapus(id: String)

    /** Ringkasan meja + bill berjalan untuk grid (T11.2): total dan waktu dibuka bill. */
    @Query(
        "SELECT m.id AS mejaId, m.nomor AS nomor, m.nama AS nama, m.status AS status, " +
            "m.billAktifId AS billAktifId, COALESCE(o.total, 0) AS total, o.createdAt AS dibukaPada " +
            "FROM dining_tables m LEFT JOIN orders o ON o.id = m.billAktifId AND o.status = 'OPEN' " +
            "WHERE m.outletId = :outletId AND m.deletedAt IS NULL ORDER BY m.nomor"
    )
    fun observeRingkasanMeja(outletId: String): Flow<List<RingkasanMeja>>
}

/** Satu baris grid meja (T11.2). `total`/`dibukaPada` null bila meja Kosong. */
data class RingkasanMeja(
    val mejaId: String,
    val nomor: Int,
    val nama: String,
    val status: StatusMeja,
    val billAktifId: String?,
    val total: Long,
    val dibukaPada: Long?,
)

@Dao
interface MetaDao {
    @Query("SELECT nilai FROM app_meta WHERE kunci = :kunci")
    suspend fun ambil(kunci: String): String?

    @Upsert
    suspend fun simpan(meta: AppMeta)
}
