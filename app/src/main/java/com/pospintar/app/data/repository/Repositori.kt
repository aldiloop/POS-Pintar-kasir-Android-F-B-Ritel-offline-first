package com.pospintar.app.data.repository

import androidx.room.withTransaction
import com.pospintar.app.data.AksesDitolakException
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.Category
import com.pospintar.app.data.Customer
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.JenisMutasiStok
import com.pospintar.app.data.JenisPoin
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.Peran
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.Product
import com.pospintar.app.data.Promo
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.User
import com.pospintar.app.data.Voucher
import com.pospintar.app.util.Jam
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.NomorStrukGenerator
import com.pospintar.app.util.SecureStore
import com.pospintar.app.util.idBaru
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/*
 * Repository per domain (T4.1). UI → ViewModel → Repository → DAO (spec §2.2).
 * Operasi yang mengubah lebih dari satu tabel berjalan di `db.withTransaction` agar atomik.
 * Setiap perubahan menandai record `syncStatus = PENDING`; pengisian SyncQueue ditambahkan di T10.1.
 * Pemeriksaan hak akses per peran (RoleGuard, T5.6) untuk aksi terbatas dilakukan juga di sini.
 */

/** Hasil validasi yang ditampilkan ke pengguna dengan bahasa sehari-hari (R3-AC4). */
sealed interface HasilSimpan {
    data object Berhasil : HasilSimpan
    data class Ditolak(val alasan: Alasan) : HasilSimpan

    enum class Alasan { BARCODE_DUPLIKAT, NOMOR_MEJA_DUPLIKAT, KATEGORI_MASIH_BERISI, ALASAN_WAJIB, TIDAK_DITEMUKAN, MEJA_TERISI }
}

class AuditRepository(private val db: AppDatabase, private val jam: Jam = Jam.SISTEM) {
    suspend fun catat(outletId: String, userId: String?, aksi: String, refId: String? = null, alasan: String? = null, detail: String? = null) {
        val t = jam.sekarang()
        db.auditDao().insert(
            AuditLog(
                id = idBaru(), outletId = outletId, userId = userId, aksi = aksi, refId = refId,
                alasan = alasan, detail = detail, waktu = t, createdAt = t, updatedAt = t,
            )
        )
    }

    fun observe(outletId: String): Flow<List<AuditLog>> = db.auditDao().observe(outletId, 200)
}

class OutletRepository(
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val audit: AuditRepository,
    private val jam: Jam = Jam.SISTEM,
) {
    fun observe(id: String): Flow<Outlet?> = db.outletDao().observe(id)
    fun observeSemua(): Flow<List<Outlet>> = db.outletDao().observeSemua()
    suspend fun ambil(id: String): Outlet? = db.outletDao().ambil(id)
    suspend fun ambilPertama(): Outlet? = db.outletDao().ambilPertama()

    /** Outlet baru untuk onboarding "Mulai kosong". */
    suspend fun buat(nama: String, mode: ModeUsaha): Outlet {
        val t = jam.sekarang()
        val outlet = Outlet(
            id = idBaru(), nama = nama.trim(), kodeStruk = NomorStrukGenerator.usulanKode(nama),
            mode = mode, createdAt = t, updatedAt = t,
        )
        db.outletDao().insert(outlet)
        return outlet
    }

    /**
     * Onboarding "Mulai kosong": outlet baru + akun Owner awal TANPA PIN, atomik. Pembuatan PIN
     * Owner pertama ditangani layar login di T5 (akun tanpa hash PIN wajib membuat PIN dulu).
     */
    suspend fun buatOutletKosong(nama: String, mode: ModeUsaha, namaOwner: String): Outlet = db.withTransaction {
        val outlet = buat(nama, mode)
        val t = jam.sekarang()
        db.userDao().upsert(
            User(id = idBaru(), outletId = null, nama = namaOwner, peran = Peran.OWNER, createdAt = t, updatedAt = t)
        )
        outlet
    }

    /** Jumlah bill/transaksi terbuka; dipakai peringatan ganti mode (R4-AC4). */
    suspend fun jumlahBillTerbuka(outletId: String): Int = db.orderDao().jumlahBillTerbuka(outletId)

    /**
     * Ganti mode usaha outlet (T2.8, R4). Data tidak dihapus; bill terbuka tetap tersimpan.
     * Hanya Owner/Manager (T5.6, R25-AC2); [userId] wajib pengguna login.
     */
    suspend fun gantiMode(outletId: String, mode: ModeUsaha, userId: String) {
        pastikanIzin(userId, Permission.GANTI_MODE)
        db.withTransaction {
            val t = jam.sekarang()
            db.outletDao().ubahMode(outletId, mode, t)
            db.outletDao().ambil(outletId)?.let { db.syncDao().antrekan(PayloadSync.outlet(it, t)) }
            audit.catat(outletId, userId, AksiAudit.GANTI_MODE, refId = outletId, detail = mode.name)
        }
        settings.setOutletAktif(outletId, mode)
    }

    /**
     * Mode awal saat onboarding (sebelum ada akun login). Hanya dipakai OnboardingViewModel
     * selama onboarding belum selesai.
     */
    suspend fun terapkanModeAwal(outletId: String, mode: ModeUsaha) {
        check(!settings.onboardingSelesai.first()) { "Onboarding sudah selesai" }
        db.outletDao().ubahMode(outletId, mode, jam.sekarang())
        settings.setOutletAktif(outletId, mode)
    }

    private suspend fun pastikanIzin(userId: String, izin: Permission) {
        val user = db.userDao().ambil(userId)?.takeIf { it.aktif && it.deletedAt == null }
            ?: throw AksesDitolakException(izin)
        RoleGuard.pastikan(user.peran, izin)
    }
}

class UserRepository(private val db: AppDatabase, secureStore: SecureStore) {
    /** API hash PIN per pengguna (T5.2) di atas SecureStore dari T1.10. */
    private val kredensial = KredensialStore(secureStore)

    fun observeAktif(outletId: String): Flow<List<User>> = db.userDao().observeAktif(outletId)
    fun observe(id: String): Flow<User?> = db.userDao().observe(id)
    suspend fun ambil(id: String): User? = db.userDao().ambil(id)

    /** Hash PIN disimpan hanya di SecureStore (R33-AC1). */
    fun simpanHashPin(userId: String, hash: String) = kredensial.simpanHashPin(userId, hash)
    fun ambilHashPin(userId: String): String? = kredensial.ambilHashPin(userId)
    fun hapusHashPin(userId: String) = kredensial.hapusHashPin(userId)

    /** Hapus hash PIN, hash kode pemulihan, dan status kunci pengguna. */
    fun hapusKredensial(userId: String) = kredensial.hapusSemuaMilik(userId)

    /**
     * Pemeriksaan hak akses di lapisan repository (R25-AC3): [userId] harus pengguna aktif yang
     * perannya langsung diizinkan untuk [izin]. Melempar [AksesDitolakException] bila tidak.
     */
    suspend fun pastikanIzin(userId: String?, izin: Permission) {
        val user = userId?.let { db.userDao().ambil(it) }?.takeIf { it.aktif && it.deletedAt == null }
            ?: throw AksesDitolakException(izin)
        RoleGuard.pastikan(user.peran, izin)
    }

    companion object {
        fun kunciPin(userId: String) = KredensialStore.kunciPin(userId)
    }
}

class ProdukRepository(private val db: AppDatabase, private val jam: Jam = Jam.SISTEM) {
    fun observeKategori(outletId: String): Flow<List<Category>> = db.produkDao().observeKategori(outletId)
    fun observeProdukAktif(outletId: String): Flow<List<Product>> = db.produkDao().observeProdukAktif(outletId)
    fun observeProdukPerKategori(outletId: String, categoryId: String) =
        db.produkDao().observeProdukPerKategori(outletId, categoryId)
    fun observeStokMenipis(outletId: String): Flow<List<Product>> = db.produkDao().observeStokMenipis(outletId)

    /** Cari nama/SKU (tidak peka huruf besar/kecil) atau barcode persis (R5-AC3). */
    fun cari(outletId: String, kata: String): Flow<List<Product>> {
        val bersih = kata.trim()
        val pola = "%" + bersih.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        return db.produkDao().cari(outletId, pola, bersih)
    }

    suspend fun ambil(id: String): Product? = db.produkDao().ambil(id)
    suspend fun ambilByBarcode(outletId: String, barcode: String): Product? =
        db.produkDao().ambilByBarcode(outletId, barcode.trim())

    /** Simpan produk dengan validasi barcode unik per outlet (R18-AC3). Validasi lengkap di T14.1. */
    suspend fun simpan(produk: Product): HasilSimpan = db.withTransaction {
        val barcode = produk.barcode?.trim()?.ifEmpty { null }
        if (barcode != null) {
            val lain = db.produkDao().ambilByBarcode(produk.outletId, barcode)
            if (lain != null && lain.id != produk.id) {
                return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.BARCODE_DUPLIKAT)
            }
        }
        val t = jam.sekarang()
        val tersimpan = produk.copy(barcode = barcode, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.produkDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.produk(tersimpan, t))
        HasilSimpan.Berhasil
    }

    suspend fun simpanKategori(kategori: Category) = db.withTransaction {
        val t = jam.sekarang()
        val tersimpan = kategori.copy(updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.produkDao().upsertKategori(tersimpan)
        db.syncDao().antrekan(PayloadSync.kategori(tersimpan, t))
    }

    /** Hapus lunak kategori; ditolak bila masih berisi produk (R18-AC5). */
    suspend fun hapusKategori(kategori: Category): HasilSimpan = db.withTransaction {
        if (db.produkDao().jumlahProdukDiKategori(kategori.id) > 0) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.KATEGORI_MASIH_BERISI)
        }
        val t = jam.sekarang()
        val terhapus = kategori.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.produkDao().upsertKategori(terhapus)
        db.syncDao().antrekan(PayloadSync.kategori(terhapus, t))
        HasilSimpan.Berhasil
    }
}

class InventoryRepository(
    private val db: AppDatabase,
    private val audit: AuditRepository,
    private val jam: Jam = Jam.SISTEM,
) {
    fun observeRiwayat(productId: String): Flow<List<StockMovement>> = db.stokDao().observePerProduk(productId)

    /**
     * Penyesuaian stok / stok opname (R19-AC1): mutasi ADJUSTMENT wajib alasan, dicatat bersama
     * perubahan stok dalam satu transaksi (R19-AC2).
     */
    suspend fun sesuaikanStok(productId: String, stokBaru: Int, alasan: String, userId: String?): HasilSimpan {
        if (alasan.isBlank()) return HasilSimpan.Ditolak(HasilSimpan.Alasan.ALASAN_WAJIB)
        return db.withTransaction {
            val p = db.produkDao().ambil(productId)
                ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
            if (!p.lacakStok) return@withTransaction HasilSimpan.Berhasil // R19-AC6
            val delta = stokBaru - p.stok
            if (delta == 0) return@withTransaction HasilSimpan.Berhasil
            val t = jam.sekarang()
            val mutasi = StockMovement(
                id = idBaru(), outletId = p.outletId, productId = p.id,
                jenis = JenisMutasiStok.ADJUSTMENT, qty = delta, catatan = alasan.trim(),
                userId = userId, createdAt = t, updatedAt = t,
            )
            db.stokDao().insert(mutasi)
            db.syncDao().antrekan(PayloadSync.mutasi(mutasi, t))
            db.produkDao().tambahStok(p.id, delta, t)
            audit.catat(p.outletId, userId, AksiAudit.PENYESUAIAN_STOK, refId = p.id, alasan = alasan.trim())
            HasilSimpan.Berhasil
        }
    }

    /** Hitung ulang stok dari stokAwal + Σ mutasi (R19-AC5, R43-AC6). Mengembalikan stok hasil. */
    suspend fun hitungUlangStok(productId: String): Int? = db.withTransaction {
        val p = db.produkDao().ambil(productId) ?: return@withTransaction null
        val hasil = p.stokAwal + db.stokDao().totalMutasi(productId).toInt()
        if (hasil != p.stok) db.produkDao().tambahStok(p.id, hasil - p.stok, jam.sekarang())
        hasil
    }
}

class OrderRepository(private val db: AppDatabase) {
    fun observeOrder(id: String): Flow<Order?> = db.orderDao().observeOrder(id)
    fun observeItem(orderId: String): Flow<List<OrderItem>> = db.orderDao().observeItem(orderId)
    fun observePayment(orderId: String): Flow<List<Payment>> = db.orderDao().observePayment(orderId)
    fun observeDitahan(outletId: String): Flow<List<Order>> = db.orderDao().observePerStatus(outletId, StatusOrder.HELD)
    /** Bill OPEN (meja) di outlet — dipakai dialog gabung bill (T12.1). */
    fun observeBillTerbuka(outletId: String): Flow<List<Order>> = db.orderDao().observePerStatus(outletId, StatusOrder.OPEN)
    suspend fun jumlahBillTerbuka(outletId: String): Int = db.orderDao().jumlahBillTerbuka(outletId)

    /**
     * Nomor struk berikutnya untuk outlet dan tanggal (R9-AC3). Harus dipanggil di dalam
     * `withTransaction` checkout (T9.2) agar urutan tidak bentrok.
     */
    suspend fun nomorStrukBerikutnya(outlet: Outlet, tanggal: LocalDate, kodePerangkat: String? = null): String {
        val prefiks = NomorStrukGenerator.prefiks(outlet.kodeStruk, tanggal, kodePerangkat)
        // Prefiks hanya berisi A–Z, 0–9, dan '-' sehingga aman dipakai langsung sebagai pola LIKE.
        val terakhir = db.orderDao().nomorStrukTerakhir(outlet.id, "$prefiks%")
        return NomorStrukGenerator.berikutnya(outlet.kodeStruk, tanggal, terakhir, kodePerangkat)
    }
}

class MejaRepository(private val db: AppDatabase, private val jam: Jam = Jam.SISTEM) {
    fun observeMeja(outletId: String): Flow<List<DiningTable>> = db.mejaDao().observeMeja(outletId)

    /** Tambah/ubah meja; nomor unik per outlet (R11-AC4). CRUD lengkap di T11.1. */
    suspend fun simpan(meja: DiningTable): HasilSimpan = db.withTransaction {
        val lain = db.mejaDao().ambilByNomor(meja.outletId, meja.nomor)
        if (lain != null && lain.id != meja.id) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.NOMOR_MEJA_DUPLIKAT)
        }
        val t = jam.sekarang()
        val tersimpan = meja.copy(updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.mejaDao().upsert(tersimpan)
        // Hanya nomor/nama yang disinkronkan; status + bill aktif tetap lokal (R43-AC7).
        db.syncDao().antrekan(PayloadSync.meja(tersimpan, t))
        HasilSimpan.Berhasil
    }

    suspend fun ubahStatus(mejaId: String, status: StatusMeja, billId: String?) =
        db.mejaDao().ubahStatus(mejaId, status, billId, jam.sekarang())

    /** Hapus meja (T11.1, R11-AC1): ditolak bila meja sedang terisi. */
    suspend fun hapus(mejaId: String): HasilSimpan = db.withTransaction {
        val meja = db.mejaDao().ambil(mejaId) ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (meja.status == StatusMeja.OCCUPIED) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.MEJA_TERISI)
        }
        db.mejaDao().hapus(mejaId)
        db.syncDao().antrekan(
            com.pospintar.app.data.SyncQueue(
                entityType = PayloadSync.TABLE, entityId = mejaId, outletId = meja.outletId,
                operasi = com.pospintar.app.data.OperasiSync.DELETE, payload = "{}",
                updatedAt = jam.sekarang(), createdAt = jam.sekarang(),
            )
        )
        HasilSimpan.Berhasil
    }

    /** Ringkasan meja + total bill berjalan untuk grid (T11.2). */
    fun observeRingkasanMeja(outletId: String): Flow<List<com.pospintar.app.data.dao.RingkasanMeja>> =
        db.mejaDao().observeRingkasanMeja(outletId)
}

/** Ringkasan laporan periode (R22). Retur dan arus kas lengkap di T16. */
data class RingkasanLaporan(
    val omzet: Long,
    val labaKotor: Long,
    val labaBersih: Long,
    val jumlahTransaksi: Int,
)

class LaporanRepository(private val db: AppDatabase) {
    /** Semua angka dibaca dalam satu transaksi agar konsisten satu sama lain. */
    suspend fun ringkasan(outletId: String, dari: Long, sampai: Long): RingkasanLaporan = db.withTransaction {
        val dao = db.laporanDao()
        val omzet = dao.omzet(outletId, dari, sampai)
        val hpp = dao.totalHpp(outletId, dari, sampai)
        val pengeluaran = dao.totalPengeluaran(outletId, dari, sampai)
        RingkasanLaporan(
            omzet = omzet,
            labaKotor = omzet - hpp,
            labaBersih = omzet - hpp - pengeluaran,
            jumlahTransaksi = dao.jumlahTransaksi(outletId, dari, sampai),
        )
    }

    fun observeJumlahPerluCekMutasi(outletId: String): Flow<Int> = db.laporanDao().observeJumlahPerluCekMutasi(outletId)

    /** Daftar transaksi yang perlu dicek mutasinya (T13A.9). */
    fun observePerluCekMutasi(outletId: String): Flow<List<Order>> = db.laporanDao().observePerluCekMutasi(outletId)
}

class CrmRepository(private val db: AppDatabase, private val jam: Jam = Jam.SISTEM) {
    fun cariPelanggan(kata: String): Flow<List<Customer>> {
        val pola = "%" + kata.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        return db.pelangganDao().cari(pola)
    }

    suspend fun saldoPoin(customerId: String): Long = db.pelangganDao().saldoPoin(customerId)

    /** Catat mutasi poin di ledger lalu perbarui cache saldo, atomik (R28-AC7). */
    suspend fun catatPoin(outletId: String, customerId: String, orderId: String?, jumlah: Long, jenis: JenisPoin) {
        db.withTransaction {
            val t = jam.sekarang()
            val baris = PointLedger(
                id = idBaru(), outletId = outletId, customerId = customerId, orderId = orderId,
                jumlah = jumlah, jenis = jenis, createdAt = t, updatedAt = t,
            )
            db.pelangganDao().insertLedger(baris)
            db.syncDao().antrekan(PayloadSync.ledger(baris, t))
            db.pelangganDao().simpanCachePoin(customerId, db.pelangganDao().saldoPoin(customerId), t)
        }
    }

    fun observePromo(outletId: String): Flow<List<Promo>> = db.promoDao().observePromo(outletId)
    suspend fun promoBerlaku(outletId: String): List<Promo> = db.promoDao().ambilPromoBerlaku(outletId, jam.sekarang())

    /** Cari voucher tanpa peka huruf besar/kecil (R31-AC1). Validasi lengkap di T20. */
    suspend fun ambilVoucher(kode: String): Voucher? = db.promoDao().ambilVoucher(kode.trim())
}
