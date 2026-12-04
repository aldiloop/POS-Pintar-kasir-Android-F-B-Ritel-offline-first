package com.pospintar.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.pospintar.app.data.dao.AuditDao
import com.pospintar.app.data.dao.ExpenseDao
import com.pospintar.app.data.dao.LaporanDao
import com.pospintar.app.data.dao.MejaDao
import com.pospintar.app.data.dao.MetaDao
import com.pospintar.app.data.dao.OrderDao
import com.pospintar.app.data.dao.OutletDao
import com.pospintar.app.data.dao.PelangganDao
import com.pospintar.app.data.dao.PembelianDao
import com.pospintar.app.data.dao.ProdukDao
import com.pospintar.app.data.dao.PromoDao
import com.pospintar.app.data.dao.ResetDao
import com.pospintar.app.data.dao.ShiftDao
import com.pospintar.app.data.dao.StokDao
import com.pospintar.app.data.dao.SyncDao
import com.pospintar.app.data.dao.UserDao

/**
 * Database Room versi 1 (T3.7). Skema diekspor ke `app/schemas/` (argumen KSP room.schemaLocation).
 *
 * - Migrasi berikutnya WAJIB didefinisikan eksplisit di [MIGRASI]; tidak ada
 *   `fallbackToDestructiveMigration` (R37-AC4).
 * - Tanpa `allowMainThreadQueries` (R37-AC3).
 * - Di aplikasi, database selalu dibuka lewat SQLCipher (lihat data/crypto/DatabaseManager, R40-AC1).
 */
@Database(
    entities = [
        Outlet::class, User::class, Category::class, Product::class, StockMovement::class,
        DiningTable::class, Order::class, OrderItem::class, Payment::class, Shift::class,
        CashMovement::class, Expense::class, Supplier::class, PurchaseOrder::class,
        PurchaseOrderItem::class, Customer::class, Promo::class, Voucher::class, SyncQueue::class,
        SyncCursor::class, PointLedger::class, AuditLog::class, AppMeta::class,
    ],
    version = AppDatabase.VERSI,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun outletDao(): OutletDao
    abstract fun userDao(): UserDao
    abstract fun produkDao(): ProdukDao
    abstract fun stokDao(): StokDao
    abstract fun mejaDao(): MejaDao
    abstract fun orderDao(): OrderDao
    abstract fun shiftDao(): ShiftDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun laporanDao(): LaporanDao
    abstract fun pembelianDao(): PembelianDao
    abstract fun pelangganDao(): PelangganDao
    abstract fun promoDao(): PromoDao
    abstract fun syncDao(): SyncDao
    abstract fun auditDao(): AuditDao
    abstract fun metaDao(): MetaDao
    abstract fun resetDao(): ResetDao

    companion object {
        const val VERSI = 1
        const val NAMA_FILE = "pospintar.db"

        /** Daftar migrasi eksplisit (kosong di versi 1). */
        val MIGRASI = arrayOf<androidx.room.migration.Migration>()

        /** Bangun database dengan open helper SQLCipher dari [DatabaseManager]. */
        fun bangun(context: Context, factory: SupportSQLiteOpenHelper.Factory): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAMA_FILE)
                .openHelperFactory(factory)
                .addMigrations(*MIGRASI)
                .build()
    }
}
