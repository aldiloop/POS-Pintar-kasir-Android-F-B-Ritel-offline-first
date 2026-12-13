package com.pospintar.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.pospintar.app.data.dao.AuditDao
import com.pospintar.app.data.dao.BahanBakuDao
import com.pospintar.app.data.dao.PembelianBahanDao
import com.pospintar.app.data.dao.ResepDao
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
import com.pospintar.app.data.dao.TokoDao
import com.pospintar.app.data.dao.UserDao

/**
 * Database Room versi 2 (T3.7). Skema diekspor ke `app/schemas/` (argumen KSP room.schemaLocation).
 *
 * - Migrasi berikutnya WAJIB didefinisikan eksplisit di [MIGRASI]; tidak ada
 *   `fallbackToDestructiveMigration` (R37-AC4).
 * - Tanpa `allowMainThreadQueries` (R37-AC3).
 * - Di aplikasi, database selalu dibuka lewat SQLCipher (lihat data/crypto/DatabaseManager, R40-AC1).
 * - v2: tabel `bahan_baku` + `resep_item` (HPP menu otomatis dari resep bahan baku).
 * - v3: kolom konversi satuan di `bahan_baku` (`satuanBeli`, `faktorKonversi`) +
 *   tabel `pembelian_bahan` (nota kulakan + harga rata-rata tertimbang).
 * - v4: kolom `biayaLain` di `products` (biaya lain per porsi untuk margin bersih).
 * - v5: kolom `biayaTenagaKerja` + `biayaOverhead` di `products` (HPP total layar
 *   Hitung HPP: bahan + tenaga kerja + overhead; `biayaOverhead` kanonik,
 *   `biayaLain` dipertahankan sebagai cermin nilainya — lihat MasterEntities.kt).
 * - v6: kolom `caraHitungHpp` + `hasilBatchPorsi` di `products` (cara hitung HPP
 *   bebas per menu: per porsi atau per batch; resep tetap disimpan per porsi).
 * - v7: service charge + pajak (R45): `servicePersen`, `pajakPersen`, `jenisPajak` di `outlets`;
 *   `service`, `servicePersen`, `pajak`, `pajakPersen`, `jenisPajak` di `orders`.
 * - v8: `isFavorit` + `satuan` di `products` (baris Favorit kasir dan impor produk, R46).
 * - v9: grosir/satuan besar/konsinyasi di `products`, `faktorSatuan`/`satuanSnapshot` di
 *   `order_items`, tabel `product_price_tiers`, `piutang`, `cicilan_piutang` (R47).
 * - v10: `products.fotoPath`, `outlets/orders.pembulatan`, `order_items.modifierTeks/modifierKunci`,
 *   tabel `modifier_groups`, `modifier_options` (R48).
 * - v11: `customers.persetujuanPada`, `customers.dianonimkanPada` (UU PDP, R49).
 * - v12: `orders.perluTinjauBayar/alasanTinjauBayar`, `payments.dikembalikanPada/dikembalikanOleh`
 *   (tinjauan pembayaran QRIS: H-03, M-08).
 * - v13: `orders.statusVerifikasi/dikonfirmasiPada/dikonfirmasiOleh/fotoBuktiPath/direkonsiliasiPada`
 *   (konfirmasi QRIS statis sederhana + foto bukti opsional). Data lama di-backfill dari payments.
 * - v14: `orders.sumber/nomorAntrean/kedaluwarsaPada/perangkatSelfOrder` + indeks
 *   `(outletId, sumber, status)` (mode self-order tablet). Status Order baru AWAITING_PAYMENT,
 *   AWAITING_CASHIER_CONFIRM, EXPIRED, CANCELLED disimpan sebagai teks di kolom `status` lama.
 */
@Database(
    entities = [
        Outlet::class, User::class, Category::class, Product::class, StockMovement::class,
        DiningTable::class, Order::class, OrderItem::class, Payment::class, Shift::class,
        CashMovement::class, Expense::class, Supplier::class, PurchaseOrder::class,
        PurchaseOrderItem::class, Customer::class, Promo::class, Voucher::class, SyncQueue::class,
        SyncCursor::class, PointLedger::class, AuditLog::class, AppMeta::class,
        BahanBaku::class, ResepItem::class, PembelianBahan::class,
        ProductPriceTier::class, Piutang::class, CicilanPiutang::class,
        ModifierGroup::class, ModifierOption::class,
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
    abstract fun bahanBakuDao(): BahanBakuDao
    abstract fun resepDao(): ResepDao
    abstract fun pembelianBahanDao(): PembelianBahanDao
    abstract fun tokoDao(): TokoDao

    companion object {
        const val VERSI = 14
        const val NAMA_FILE = "pospintar.db"

        /**
         * Migrasi 1 → 2: tabel bahan baku + resep (HPP menu otomatis).
         * DDL mengikuti persis skema Room untuk entity [BahanBaku]/[ResepItem]
         * (urutan kolom = urutan field, indeks `index_<tabel>_<kolom>`).
         */
        val MIGRASI_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `bahan_baku` (" +
                        "`id` TEXT NOT NULL, `outletId` TEXT NOT NULL, `nama` TEXT NOT NULL, " +
                        "`satuan` TEXT NOT NULL, `hargaPerSatuan` INTEGER NOT NULL, " +
                        "`stok` REAL NOT NULL, `stokMinimum` REAL NOT NULL, `aktif` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`syncStatus` TEXT NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bahan_baku_outletId` ON `bahan_baku` (`outletId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bahan_baku_outletId_nama` ON `bahan_baku` (`outletId`, `nama`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `resep_item` (" +
                        "`id` TEXT NOT NULL, `outletId` TEXT NOT NULL, `productId` TEXT NOT NULL, " +
                        "`bahanId` TEXT NOT NULL, `qtyPerPorsi` REAL NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`syncStatus` TEXT NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_resep_item_productId` ON `resep_item` (`productId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_resep_item_bahanId` ON `resep_item` (`bahanId`)")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_resep_item_productId_bahanId` " +
                        "ON `resep_item` (`productId`, `bahanId`)"
                )
            }
        }

        /**
         * Migrasi 2 → 3: konversi satuan bahan + tabel pembelian bahan.
         * Kolom baru dibuat NULLABLE (tanpa DEFAULT) agar cocok dengan skema Room
         * hasil KSP; baris lama langsung di-backfill (satuan beli = satuan pakai,
         * faktor 1) sehingga perilakunya tidak berubah.
         * (Deklarasi ini WAJIB sebelum [MIGRASI]: companion object diinisialisasi
         * mengikuti urutan deklarasi.)
         */
        val MIGRASI_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `bahan_baku` ADD COLUMN `satuanBeli` TEXT")
                db.execSQL("ALTER TABLE `bahan_baku` ADD COLUMN `faktorKonversi` REAL")
                db.execSQL(
                    "UPDATE `bahan_baku` SET `satuanBeli` = `satuan`, `faktorKonversi` = 1.0"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pembelian_bahan` (" +
                        "`id` TEXT NOT NULL, `outletId` TEXT NOT NULL, `bahanId` TEXT NOT NULL, " +
                        "`qtyBeli` REAL NOT NULL, `satuanBeli` TEXT NOT NULL, " +
                        "`hargaPerSatuanBeli` INTEGER NOT NULL, `totalHarga` INTEGER NOT NULL, " +
                        "`hargaRataBaru` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `syncStatus` TEXT NOT NULL, " +
                        "`deletedAt` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pembelian_bahan_outletId` ON `pembelian_bahan` (`outletId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pembelian_bahan_bahanId` ON `pembelian_bahan` (`bahanId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pembelian_bahan_outletId_createdAt` ON `pembelian_bahan` (`outletId`, `createdAt`)")
            }
        }

        /**
         * Migrasi 3 → 4: kolom `biayaLain` di `products` (Kalkulator Harga).
         * Kolom NOT NULL dengan `DEFAULT 0` agar cocok dengan skema Room hasil KSP
         * (`@ColumnInfo(defaultValue = "0")` di [Product]) dan produk lama terisi 0.
         * (Deklarasi ini WAJIB sebelum [MIGRASI]: companion object diinisialisasi
         * mengikuti urutan deklarasi.)
         */
        val MIGRASI_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `biayaLain` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migrasi 4 → 5: kolom `biayaTenagaKerja` + `biayaOverhead` di `products`
         * (HPP total layar Hitung HPP). Kolom NOT NULL dengan `DEFAULT 0` agar
         * cocok dengan skema Room hasil KSP (`@ColumnInfo(defaultValue = "0")`
         * di [Product]) dan produk lama terisi 0.
         * (Deklarasi ini WAJIB sebelum [MIGRASI]: companion object diinisialisasi
         * mengikuti urutan deklarasi.)
         */
        val MIGRASI_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `biayaTenagaKerja` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `biayaOverhead` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Migrasi 5 → 6: kolom `caraHitungHpp` + `hasilBatchPorsi` di `products`
         * (cara hitung HPP bebas per menu). `caraHitungHpp` TEXT NOT NULL dengan
         * DEFAULT 'PER_PORSI' agar cocok dengan skema Room hasil KSP
         * (`@ColumnInfo(defaultValue = "'PER_PORSI'")` di [Product]);
         * `hasilBatchPorsi` INTEGER NOT NULL DEFAULT 0 seperti kolom Long lainnya.
         * (Deklarasi ini WAJIB sebelum [MIGRASI]: companion object diinisialisasi
         * mengikuti urutan deklarasi.)
         */
        val MIGRASI_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `caraHitungHpp` TEXT NOT NULL DEFAULT 'PER_PORSI'")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `hasilBatchPorsi` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Service charge + pajak (R45). Default 0 / 'PB1' = data lama tanpa pajak. */
        val MIGRASI_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `outlets` ADD COLUMN `servicePersen` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `outlets` ADD COLUMN `pajakPersen` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `outlets` ADD COLUMN `jenisPajak` TEXT NOT NULL DEFAULT 'PB1'")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `service` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `servicePersen` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `pajak` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `pajakPersen` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `jenisPajak` TEXT NOT NULL DEFAULT 'PB1'")
            }
        }

        /** Produk favorit + satuan (R46). Default 0 / NULL = produk lama tidak berubah. */
        val MIGRASI_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `isFavorit` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `satuan` TEXT")
            }
        }

        /**
         * Kontrol toko (R47). Kolom baru default 0/1/NULL sehingga data lama tidak berubah; DDL
         * tabel baru mengikuti persis skema Room ([ProductPriceTier], [Piutang], [CicilanPiutang]).
         */
        val MIGRASI_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `satuanBesar` TEXT")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `isiSatuanBesar` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `hargaSatuanBesar` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `isKonsinyasi` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `products` ADD COLUMN `namaPenitip` TEXT")
                db.execSQL("ALTER TABLE `order_items` ADD COLUMN `faktorSatuan` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `order_items` ADD COLUMN `satuanSnapshot` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `product_price_tiers` (`id` TEXT NOT NULL, `outletId` TEXT NOT NULL, " +
                        "`productId` TEXT NOT NULL, `minQty` INTEGER NOT NULL, `hargaGrosir` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_product_price_tiers_productId` ON `product_price_tiers` (`productId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `piutang` (`id` TEXT NOT NULL, `outletId` TEXT NOT NULL, " +
                        "`customerId` TEXT NOT NULL, `orderId` TEXT NOT NULL, `nomorStruk` TEXT, `totalTagihan` INTEGER NOT NULL, " +
                        "`sisaHutang` INTEGER NOT NULL, `jatuhTempo` INTEGER, `lunasPada` INTEGER, `dibatalkanPada` INTEGER, " +
                        "`dibuatOleh` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_piutang_outletId` ON `piutang` (`outletId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_piutang_customerId` ON `piutang` (`customerId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_piutang_orderId` ON `piutang` (`orderId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `cicilan_piutang` (`id` TEXT NOT NULL, `outletId` TEXT NOT NULL, " +
                        "`piutangId` TEXT NOT NULL, `jumlah` INTEGER NOT NULL, `tunai` INTEGER NOT NULL, `catatan` TEXT, " +
                        "`userId` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cicilan_piutang_piutangId` ON `cicilan_piutang` (`piutangId`)")
            }
        }

        /** Operasional Tahap 3 (R48): foto produk, modifier, pembulatan. */
        val MIGRASI_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `products` ADD COLUMN `fotoPath` TEXT")
                db.execSQL("ALTER TABLE `outlets` ADD COLUMN `pembulatan` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `pembulatan` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `order_items` ADD COLUMN `modifierTeks` TEXT")
                db.execSQL("ALTER TABLE `order_items` ADD COLUMN `modifierKunci` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `modifier_groups` (`id` TEXT NOT NULL, `outletId` TEXT NOT NULL, " +
                        "`productId` TEXT NOT NULL, `nama` TEXT NOT NULL, `wajib` INTEGER NOT NULL, `maksPilih` INTEGER NOT NULL, " +
                        "`urutan` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_modifier_groups_productId` ON `modifier_groups` (`productId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `modifier_options` (`id` TEXT NOT NULL, `groupId` TEXT NOT NULL, " +
                        "`nama` TEXT NOT NULL, `tambahanHarga` INTEGER NOT NULL, `urutan` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, PRIMARY KEY(`id`))"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_modifier_options_groupId` ON `modifier_options` (`groupId`)")
            }
        }

        /** Kepatuhan data pelanggan (R49-AC2): timestamp persetujuan + anonimisasi. */
        val MIGRASI_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `customers` ADD COLUMN `persetujuanPada` INTEGER")
                db.execSQL("ALTER TABLE `customers` ADD COLUMN `dianonimkanPada` INTEGER")
            }
        }

        /** Tinjauan pembayaran gateway (H-03, M-08). Default 0 / NULL = data lama tanpa tinjauan. */
        val MIGRASI_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `perluTinjauBayar` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `alasanTinjauBayar` TEXT")
                db.execSQL("ALTER TABLE `payments` ADD COLUMN `dikembalikanPada` INTEGER")
                db.execSQL("ALTER TABLE `payments` ADD COLUMN `dikembalikanOleh` TEXT")
            }
        }

        /**
         * Konfirmasi QRIS sederhana (v13). Semua kolom baru NULLABLE (data lama tetap valid), lalu
         * diisi dari data yang sudah ada:
         * - dikonfirmasiPada/Oleh = Payment manual (MANUAL/DEMO, SUCCESS) pertama Order itu;
         * - perluCekMutasi = 1 → PENDING_VERIFICATION;
         * - sudah dicek "Sudah dicek di mutasi" → VERIFIED_MANUAL (+ direkonsiliasiPada);
         *   "Tidak ditemukan" → tetap PENDING_VERIFICATION dengan direkonsiliasiPada (sudah ditinjau);
         * - ada Payment QRIS GATEWAY SUCCESS → VERIFIED_AUTO.
         * Kolom/status lama (perluCekMutasi, verifikasi, hasilCekMutasi) tidak diubah.
         */
        val MIGRASI_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `statusVerifikasi` TEXT")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `dikonfirmasiPada` INTEGER")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `dikonfirmasiOleh` TEXT")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `fotoBuktiPath` TEXT")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `direkonsiliasiPada` INTEGER")
                val manual = "p.orderId = orders.id AND p.status = 'SUCCESS' AND p.verifikasi IN ('MANUAL', 'DEMO') AND p.deletedAt IS NULL"
                db.execSQL(
                    "UPDATE `orders` SET " +
                        "`dikonfirmasiPada` = (SELECT MIN(p.createdAt) FROM payments p WHERE $manual), " +
                        "`dikonfirmasiOleh` = (SELECT p.dibuatOleh FROM payments p WHERE $manual ORDER BY p.createdAt LIMIT 1) " +
                        "WHERE EXISTS (SELECT 1 FROM payments p WHERE $manual)"
                )
                db.execSQL("UPDATE `orders` SET `statusVerifikasi` = 'PENDING_VERIFICATION' WHERE `perluCekMutasi` = 1")
                db.execSQL(
                    "UPDATE `orders` SET `statusVerifikasi` = 'VERIFIED_MANUAL', " +
                        "`direkonsiliasiPada` = (SELECT MAX(p.dicekMutasiPada) FROM payments p WHERE $manual) " +
                        "WHERE `statusVerifikasi` IS NULL AND EXISTS (SELECT 1 FROM payments p WHERE $manual " +
                        "AND p.hasilCekMutasi = 'SUDAH_DICEK')"
                )
                db.execSQL(
                    "UPDATE `orders` SET `statusVerifikasi` = 'PENDING_VERIFICATION', " +
                        "`direkonsiliasiPada` = (SELECT MAX(p.dicekMutasiPada) FROM payments p WHERE $manual) " +
                        "WHERE `statusVerifikasi` IS NULL AND EXISTS (SELECT 1 FROM payments p WHERE $manual " +
                        "AND p.hasilCekMutasi = 'TIDAK_DITEMUKAN')"
                )
                db.execSQL(
                    "UPDATE `orders` SET `statusVerifikasi` = 'VERIFIED_AUTO' WHERE `statusVerifikasi` IS NULL AND EXISTS " +
                        "(SELECT 1 FROM payments p WHERE p.orderId = orders.id AND p.status = 'SUCCESS' " +
                        "AND p.verifikasi = 'GATEWAY' AND p.metode = 'QRIS' AND p.deletedAt IS NULL)"
                )
            }
        }

        /**
         * Mode self-order (v14). `sumber` NOT NULL DEFAULT 'KASIR' sehingga semua transaksi lama
         * tercatat dari kasir; kolom lain nullable. Status Order baru tidak butuh perubahan skema.
         */
        val MIGRASI_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `sumber` TEXT NOT NULL DEFAULT 'KASIR'")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `nomorAntrean` TEXT")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `kedaluwarsaPada` INTEGER")
                db.execSQL("ALTER TABLE `orders` ADD COLUMN `perangkatSelfOrder` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_orders_outletId_sumber_status` ON `orders` (`outletId`, `sumber`, `status`)")
            }
        }

        /** Daftar migrasi eksplisit. */
        val MIGRASI = arrayOf(
            MIGRASI_1_2, MIGRASI_2_3, MIGRASI_3_4, MIGRASI_4_5, MIGRASI_5_6, MIGRASI_6_7, MIGRASI_7_8, MIGRASI_8_9,
            MIGRASI_9_10, MIGRASI_10_11, MIGRASI_11_12, MIGRASI_12_13, MIGRASI_13_14,
        )

        /** Bangun database dengan open helper SQLCipher dari [DatabaseManager]. */
        fun bangun(context: Context, factory: SupportSQLiteOpenHelper.Factory): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAMA_FILE)
                .openHelperFactory(factory)
                .addMigrations(*MIGRASI)
                .build()
    }
}
