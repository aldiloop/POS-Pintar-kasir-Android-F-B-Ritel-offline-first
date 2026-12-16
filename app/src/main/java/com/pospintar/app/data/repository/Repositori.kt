package com.pospintar.app.data.repository

import com.pospintar.app.util.BarisImpor
import com.pospintar.app.util.BiayaTambahan
import com.pospintar.app.data.JenisPajak
import androidx.room.withTransaction
import com.pospintar.app.data.AksesDitolakException
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.Category
import com.pospintar.app.data.CashMovement
import com.pospintar.app.data.Customer
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.Expense
import com.pospintar.app.data.JenisKas
import com.pospintar.app.data.JenisMutasiStok
import com.pospintar.app.data.JenisPoin
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.AksiAkun
import com.pospintar.app.data.KebijakanAkun
import com.pospintar.app.data.Permission
import com.pospintar.app.data.PutusanAkun
import com.pospintar.app.data.PurchaseOrder
import com.pospintar.app.data.PurchaseOrderItem
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.Peran
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.Product
import com.pospintar.app.data.Promo
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StatusPo
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.Supplier
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.User
import com.pospintar.app.data.Voucher
import com.pospintar.app.data.dao.KasPerMetode
import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.OmzetPerJam
import com.pospintar.app.data.dao.ProdukTerlaris
import com.pospintar.app.util.Jam
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananPin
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

    enum class Alasan { BARCODE_DUPLIKAT, NOMOR_MEJA_DUPLIKAT, KATEGORI_MASIH_BERISI, ALASAN_WAJIB, TIDAK_DITEMUKAN, MEJA_TERISI, PRODUK_PUNYA_RIWAYAT, TELEPON_DUPLIKAT, NAMA_KOSONG, HARGA_TIDAK_VALID, PIUTANG_AKTIF }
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
    fun observeRef(refId: String): Flow<List<AuditLog>> = db.auditDao().observeRef(refId)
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

    /** Tambah outlet baru (T18.1, R27-AC1); hanya Owner. */
    suspend fun tambahOutlet(nama: String, mode: ModeUsaha, userId: String): Outlet {
        pastikanIzin(userId, Permission.PENGATURAN_OUTLET)
        val outlet = buat(nama, mode)
        val t = jam.sekarang()
        db.syncDao().antrekan(PayloadSync.outlet(outlet, t))
        audit.catat(outlet.id, userId, AksiAudit.TAMBAH_OUTLET, refId = outlet.id)
        return outlet
    }

    /**
     * Ubah outlet (T18.1, R27-AC1): nama, alamat, kode struk, mode, dan service/pajak (R45);
     * hanya Owner. Parameter biaya null = tidak diubah. Persen di luar 0..50 ditolak.
     */
    suspend fun ubahOutlet(
        outletId: String, nama: String, alamat: String?, kodeStruk: String, mode: ModeUsaha, userId: String,
        servicePersen: Int? = null, pajakPersen: Int? = null, jenisPajak: JenisPajak? = null,
        pembulatan: Int? = null,
    ): HasilSimpan {
        pastikanIzin(userId, Permission.PENGATURAN_OUTLET)
        if (nama.isBlank() || kodeStruk.isBlank()) return HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG)
        val rentang = 0..BiayaTambahan.PERSEN_MAKS
        if ((servicePersen != null && servicePersen !in rentang) || (pajakPersen != null && pajakPersen !in rentang)) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        if (pembulatan != null && pembulatan !in com.pospintar.app.util.Pembulatan.PILIHAN) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        val lama = db.outletDao().ambil(outletId)
            ?: return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        val baru = lama.copy(
            nama = nama.trim(), alamat = alamat?.trim()?.takeIf { it.isNotEmpty() },
            kodeStruk = kodeStruk.trim().uppercase(), mode = mode,
            servicePersen = servicePersen ?: lama.servicePersen,
            pajakPersen = pajakPersen ?: lama.pajakPersen,
            jenisPajak = jenisPajak ?: lama.jenisPajak,
            pembulatan = pembulatan ?: lama.pembulatan,
            updatedAt = t, syncStatus = SyncStatus.PENDING,
        )
        db.outletDao().upsert(baru)
        db.syncDao().antrekan(PayloadSync.outlet(baru, t))
        val detailBiaya = if (baru.servicePersen != lama.servicePersen || baru.pajakPersen != lama.pajakPersen || baru.jenisPajak != lama.jenisPajak) {
            "; service=${lama.servicePersen}%->${baru.servicePersen}%; ${lama.jenisPajak}=${lama.pajakPersen}%->${baru.jenisPajak}=${baru.pajakPersen}%"
        } else {
            ""
        }
        audit.catat(outletId, userId, AksiAudit.TAMBAH_OUTLET, refId = outletId, detail = "ubah outlet$detailBiaya")
        return HasilSimpan.Berhasil
    }

    /** Nonaktifkan outlet (T18.1); ditolak bila ini satu-satunya outlet aktif. */
    suspend fun nonaktifkanOutlet(outletId: String, userId: String): HasilSimpan {
        pastikanIzin(userId, Permission.PENGATURAN_OUTLET)
        return db.withTransaction {
            val aktif = db.outletDao().jumlah()
            if (aktif <= 1) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
            val o = db.outletDao().ambil(outletId)
                ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
            val t = jam.sekarang()
            val tersimpan = o.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
            db.outletDao().upsert(tersimpan)
            db.syncDao().antrekan(PayloadSync.outlet(tersimpan, t))
            HasilSimpan.Berhasil
        }
    }

    suspend fun ambilSemua(): List<Outlet> = db.outletDao().daftarId().mapNotNull { db.outletDao().ambil(it) }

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

    fun observeFavorit(outletId: String): Flow<List<Product>> = db.produkDao().observeFavorit(outletId)

    /** Tandai/lepas favorit (R46-AC3) dan antrekan sync produk. */
    suspend fun aturFavorit(productId: String, favorit: Boolean): HasilSimpan = db.withTransaction {
        val p = db.produkDao().ambil(productId) ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        db.produkDao().aturFavorit(productId, favorit, t)
        db.syncDao().antrekan(PayloadSync.produk(p.copy(isFavorit = favorit, updatedAt = t), t))
        HasilSimpan.Berhasil
    }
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

    /**
     * Simpan produk dengan validasi barcode unik per outlet (R18-AC3). Validasi lengkap di T14.1.
     *
     * H-05: untuk produk yang SUDAH ada, `stok` dan `stokAwal` selalu diambil dari database di
     * dalam transaksi ini, bukan dari objek pemanggil (form bisa dibuka lama dan nilainya basi).
     * Perubahan stok hanya lewat [InventoryRepository.sesuaikanStok] (tercatat sebagai mutasi).
     */
    suspend fun simpan(produk: Product): HasilSimpan = db.withTransaction {
        val barcode = produk.barcode?.trim()?.ifEmpty { null }
        if (barcode != null) {
            val lain = db.produkDao().ambilByBarcode(produk.outletId, barcode)
            if (lain != null && lain.id != produk.id) {
                return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.BARCODE_DUPLIKAT)
            }
        }
        val t = jam.sekarang()
        val lama = db.produkDao().ambil(produk.id)
        val dasar = if (lama != null) produk.copy(stok = lama.stok, stokAwal = lama.stokAwal) else produk
        val tersimpan = dasar.copy(barcode = barcode, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.produkDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.produk(tersimpan, t))
        HasilSimpan.Berhasil
    }

    /** Nama (huruf kecil) dan barcode produk outlet; dasar cek duplikat pratinjau impor (R46-AC1). */
    suspend fun kunciDuplikat(outletId: String): Pair<Set<String>, Set<String>> {
        val semua = db.produkDao().ambilSemua(outletId)
        return semua.map { it.nama.trim().lowercase() }.toSet() to semua.mapNotNull { it.barcode?.trim()?.ifEmpty { null } }.toSet()
    }

    /**
     * Simpan hasil impor (R46-AC1) dalam SATU transaksi: gagal di tengah = tidak ada yang tersimpan.
     * Kategori dicari berdasarkan nama (tanpa beda huruf besar/kecil) dan dibuat bila belum ada.
     * Duplikat dicek ulang di dalam transaksi; baris yang ternyata duplikat dilewati.
     * Mengembalikan jumlah produk yang tersimpan.
     */
    suspend fun imporProduk(outletId: String, baris: List<BarisImpor>, userId: String?): Int = db.withTransaction {
        val t = jam.sekarang()
        val dao = db.produkDao()
        val kategori = dao.ambilKategori(outletId).associateBy { it.nama.trim().lowercase() }.toMutableMap()
        var urutan = (kategori.values.maxOfOrNull { it.urutan } ?: 0)
        val (namaAda, barcodeAda) = kunciDuplikat(outletId)
        val namaBaru = HashSet(namaAda)
        val barcodeBaru = HashSet(barcodeAda)
        var tersimpan = 0
        for (b in baris) {
            val kunciNama = b.nama.lowercase()
            if (kunciNama in namaBaru || (b.barcode != null && b.barcode in barcodeBaru)) continue
            val kat = kategori.getOrPut(b.kategori.lowercase()) {
                Category(id = idBaru(), outletId = outletId, nama = b.kategori, urutan = ++urutan, createdAt = t, updatedAt = t)
                    .also {
                        dao.upsertKategori(it)
                        db.syncDao().antrekan(PayloadSync.kategori(it, t))
                    }
            }
            val p = Product(
                id = idBaru(), outletId = outletId, categoryId = kat.id, nama = b.nama, barcode = b.barcode,
                hargaJual = b.hargaJual, hpp = b.hargaModal,
                stokAwal = b.stok ?: 0, stok = b.stok ?: 0, lacakStok = b.stok != null,
                isFavorit = b.favorit, satuan = b.satuan, createdAt = t, updatedAt = t,
            )
            dao.upsert(p)
            db.syncDao().antrekan(PayloadSync.produk(p, t))
            namaBaru += kunciNama
            b.barcode?.let { barcodeBaru += it }
            tersimpan++
        }
        if (tersimpan > 0) {
            val log = AuditLog(
                id = idBaru(), outletId = outletId, userId = userId, aksi = AksiAudit.IMPOR_PRODUK,
                detail = "jumlah=$tersimpan", waktu = t, createdAt = t, updatedAt = t,
            )
            db.auditDao().insert(log)
            db.syncDao().antrekan(PayloadSync.audit(log, t))
        }
        tersimpan
    }

    suspend fun simpanKategori(kategori: Category) = db.withTransaction {
        val t = jam.sekarang()
        val tersimpan = kategori.copy(updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.produkDao().upsertKategori(tersimpan)
        db.syncDao().antrekan(PayloadSync.kategori(tersimpan, t))
    }

    /** Validasi + simpan produk lengkap (T14.1, R18-AC2/AC3). */
    suspend fun simpanProdukLengkap(produk: Product): HasilSimpan {
        if (produk.nama.isBlank() || produk.nama.length > 60) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG)
        }
        if (produk.hargaJual < 0 || produk.hpp < 0) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        return simpan(produk)
    }

    /** Nonaktifkan produk (arsip): tidak tampil di kasir, riwayat tetap ada (R18-AC1). */
    suspend fun nonaktifkanProduk(produk: Product): HasilSimpan = db.withTransaction {
        val p = db.produkDao().ambil(produk.id)
            ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        val tersimpan = p.copy(aktif = false, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.produkDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.produk(tersimpan, t))
        HasilSimpan.Berhasil
    }

    /** Hapus permanen hanya bila produk belum pernah dipakai transaksi (R18-AC1);
     *  bila sudah ada riwayat, produk diarsipkan (nonaktif) sebagai gantinya. */
    suspend fun hapusProduk(produk: Product): HasilSimpan = db.withTransaction {
        val p = db.produkDao().ambil(produk.id)
            ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (db.produkDao().jumlahOrderItemPerProduk(p.id) > 0) {
            return@withTransaction nonaktifkanProduk(p)
        }
        val t = jam.sekarang()
        val terhapus = p.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.produkDao().upsert(terhapus)
        db.syncDao().antrekan(PayloadSync.produk(terhapus, t))
        HasilSimpan.Berhasil
    }

    /** Urutan kategori: geser satu langkah (T14.3). */
    suspend fun geserKategori(kategori: Category, naik: Boolean) = db.withTransaction {
        val t = jam.sekarang()
        val tersimpan = kategori.copy(urutan = kategori.urutan + if (naik) -1 else 1, updatedAt = t, syncStatus = SyncStatus.PENDING)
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
    companion object {
        /** Alasan mutasi ADJUSTMENT saat stok diubah dari form edit produk (H-05). */
        const val ALASAN_EDIT_FORM_PRODUK = "Ubah stok di form produk"
    }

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
        // F10: sama dengan pull sync; dibatasi ke rentang Int, tidak "berputar" seperti toInt().
        val hasil = com.pospintar.app.sync.AturanPull.stokCache(p.stokAwal, db.stokDao().totalMutasi(productId))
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
    /** Total HPP tercatat periode ini (Σ hppSnapshot × (qty − qtyRetur)) — dasar food cost %. */
    val hpp: Long = 0,
    /** Pajak terkumpul bersih setelah retur (R45); tidak termasuk omzet. */
    val pajak: Long = 0,
    /** Service charge bersih setelah retur (R45); sudah termasuk omzet. */
    val service: Long = 0,
)

class LaporanRepository(private val db: AppDatabase, private val jam: Jam = Jam.SISTEM) {
    /** Semua angka dibaca dalam satu transaksi agar konsisten satu sama lain. */
    suspend fun ringkasan(outletId: String, dari: Long, sampai: Long): RingkasanLaporan = db.withTransaction {
        val dao = db.laporanDao()
        // R22-AC1: omzet = Σ total transaksi PAID dikurangi retur periode yang sama.
        // R45: pajak adalah titipan untuk disetor, jadi dikeluarkan dari omzet; service tetap omzet.
        val pajak = dao.totalPajak(outletId, dari, sampai) - dao.pajakRetur(outletId, dari, sampai)
        val service = dao.totalService(outletId, dari, sampai) - dao.serviceRetur(outletId, dari, sampai)
        val omzet = dao.omzet(outletId, dari, sampai) - dao.totalRetur(outletId, dari, sampai) - pajak
        val hpp = dao.totalHpp(outletId, dari, sampai)
        val pengeluaran = dao.totalPengeluaran(outletId, dari, sampai)
        RingkasanLaporan(
            omzet = omzet,
            labaKotor = omzet - hpp,
            labaBersih = omzet - hpp - pengeluaran,
            jumlahTransaksi = dao.jumlahTransaksi(outletId, dari, sampai),
            hpp = hpp,
            pajak = pajak,
            service = service,
        )
    }

    /** Ringkasan gabungan semua outlet (dashboard Owner, T18.5) — dijumlahkan per outlet. */
    suspend fun ringkasanSemua(outletIds: List<String>, dari: Long, sampai: Long): RingkasanLaporan {
        var gab = RingkasanLaporan(0, 0, 0, 0)
        for (id in outletIds) {
            val r = ringkasan(id, dari, sampai)
            gab = RingkasanLaporan(
                gab.omzet + r.omzet, gab.labaKotor + r.labaKotor,
                gab.labaBersih + r.labaBersih, gab.jumlahTransaksi + r.jumlahTransaksi,
                gab.hpp + r.hpp, gab.pajak + r.pajak, gab.service + r.service,
            )
        }
        return gab
    }

    /** Arus kas periode (T16.2, R23): masuk per metode, keluar (PO + kas shift), bersih. */
    suspend fun arusKas(outletId: String, dari: Long, sampai: Long): ArusKas = db.withTransaction {
        val dao = db.laporanDao()
        val perMetode = dao.kasMasukPerMetode(outletId, dari, sampai)
        val masuk = perMetode.sumOf { it.total }
        val keluar = dao.totalBayarPo(outletId, dari, sampai) +
            dao.totalKasKeluarShift(outletId, dari, sampai) +
            dao.totalRetur(outletId, dari, sampai) +
            dao.totalPengeluaran(outletId, dari, sampai)
        ArusKas(perMetode = perMetode, totalMasuk = masuk, totalKeluar = keluar, bersih = masuk - keluar)
    }

    /** 10 produk terlaris periode (T16.3, R24-AC1); urutQty = true → qty, false → omzet. */
    suspend fun topProduk(outletId: String, dari: Long, sampai: Long, urutQty: Boolean = true): List<ProdukTerlaris> =
        if (urutQty) db.laporanDao().topProdukQty(outletId, dari, sampai)
        else db.laporanDao().topProdukOmzet(outletId, dari, sampai)

    /** Omzet per hari periode untuk grafik batang (T16.4, R24-AC2). */
    suspend fun omzetPerHari(outletId: String, dari: Long, sampai: Long): List<OmzetHarian> =
        db.laporanDao().omzetPerHari(outletId, dari, sampai)

    /** Omzet per jam periode untuk grafik per jam (T16.6, R24-AC2). */
    suspend fun omzetPerJam(outletId: String, dari: Long, sampai: Long): List<OmzetPerJam> =
        db.laporanDao().omzetPerJam(outletId, dari, sampai)

    /** Catat pengeluaran operasional (T16.1, R22-AC2); masuk ke laba bersih. */
    suspend fun catatPengeluaran(pengeluaran: Expense): HasilSimpan = db.withTransaction {
        if (pengeluaran.jumlah <= 0) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        val t = jam.sekarang()
        db.expenseDao().upsert(pengeluaran.copy(createdAt = t, updatedAt = t))
        HasilSimpan.Berhasil
    }

    /** Ubah pengeluaran (T16.2): kategori/jumlah baru, createdAt asli dipertahankan. */
    suspend fun ubahPengeluaran(id: String, kategori: String, jumlah: Long): HasilSimpan = db.withTransaction {
        if (jumlah <= 0 || kategori.isBlank()) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        val lama = db.expenseDao().ambil(id) ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        db.expenseDao().upsert(lama.copy(kategori = kategori.trim(), jumlah = jumlah, updatedAt = jam.sekarang()))
        HasilSimpan.Berhasil
    }

    /** Hapus pengeluaran (T16.2); laba bersih periode ikut berubah. */
    suspend fun hapusPengeluaran(id: String) {
        db.expenseDao().hapus(id)
    }

    fun observePengeluaran(outletId: String, dari: Long, sampai: Long): Flow<List<Expense>> =
        db.expenseDao().observeRentang(outletId, dari, sampai)

    fun observeJumlahPerluCekMutasi(outletId: String): Flow<Int> = db.laporanDao().observeJumlahPerluCekMutasi(outletId)

    /** Daftar transaksi yang perlu dicek mutasinya (T13A.9). */
    fun observePerluCekMutasi(outletId: String): Flow<List<Order>> = db.laporanDao().observePerluCekMutasi(outletId)

    /** Transaksi dengan pembayaran gateway yang perlu ditinjau Owner/Manager (H-03, M-08). */
    fun observePerluTinjauBayar(outletId: String): Flow<List<Order>> = db.laporanDao().observePerluTinjauBayar(outletId)
}

/** Arus kas periode (T16.2, R23-AC2). */
data class ArusKas(
    val perMetode: List<KasPerMetode>,
    val totalMasuk: Long,
    val totalKeluar: Long,
    val bersih: Long,
)

class CrmRepository(private val db: AppDatabase, private val jam: Jam = Jam.SISTEM) {
    companion object {
        /** Pengganti nama pelanggan yang dianonimkan (R49-AC2). */
        const val NAMA_ANONIM = "Pelanggan Terhapus"
    }

    /** Cari pelanggan dalam satu outlet saja (T18.4): kasir tidak melihat pelanggan outlet lain. */
    fun cariPelanggan(outletId: String, kata: String): Flow<List<Customer>> {
        val pola = "%" + kata.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        return db.pelangganDao().cari(outletId, pola)
    }

    /** Ambil satu pelanggan untuk pemilih pelanggan di keranjang (T19.1). */
    suspend fun ambilPelanggan(id: String): Customer? = db.pelangganDao().ambil(id)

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
    suspend fun ambilVoucher(outletId: String, kode: String): Voucher? = db.promoDao().ambilVoucher(outletId, kode.trim())

    /** Voucher yang terpasang di keranjang (Order.voucherId) untuk ditampilkan kodenya. */
    suspend fun ambilVoucherById(id: String): Voucher? = db.promoDao().ambilVoucherById(id)

    // --- T19: CRUD pelanggan (R28) ---
    /** Simpan pelanggan; telepon unik per outlet (R28-AC1) — duplikat ditolak. */
    suspend fun simpanPelanggan(customer: Customer): HasilSimpan = db.withTransaction {
        val t = jam.sekarang()
        val telepon = customer.telepon?.trim()?.takeIf { it.isNotEmpty() }
        if (telepon != null) {
            val duplikat = db.pelangganDao().ambilByTelepon(customer.outletId, telepon)
            if (duplikat != null && duplikat.id != customer.id) {
                return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TELEPON_DUPLIKAT)
            }
        }
        val tersimpan = customer.copy(telepon = telepon, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.pelangganDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.pelanggan(tersimpan, t))
        HasilSimpan.Berhasil
    }

    /**
     * Anonimkan pelanggan (R49-AC2, hak hapus UU PDP): nama → [NAMA_ANONIM], HP dihapus,
     * persetujuan dicabut. Transaksi tetap memakai customerId yang sama sehingga omzet, poin,
     * dan laporan tidak berubah; struk lama menampilkan [NAMA_ANONIM]. Ditolak bila masih ada
     * kasbon aktif (tagihan harus diselesaikan dulu).
     */
    suspend fun anonimkanPelanggan(customerId: String, userId: String?): HasilSimpan = db.withTransaction {
        val c = db.pelangganDao().ambil(customerId) ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (db.tokoDao().piutangAktifPelanggan(customerId).isNotEmpty()) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.PIUTANG_AKTIF)
        }
        val t = jam.sekarang()
        val baru = c.copy(
            nama = NAMA_ANONIM, telepon = null, member = false, persetujuanPada = null, dianonimkanPada = t,
            updatedAt = t, syncStatus = SyncStatus.PENDING,
        )
        db.pelangganDao().upsert(baru)
        db.syncDao().antrekan(PayloadSync.pelanggan(baru, t))
        val log = AuditLog(
            id = idBaru(), outletId = c.outletId, userId = userId, aksi = AksiAudit.ANONIMKAN_PELANGGAN, refId = c.id,
            waktu = t, createdAt = t, updatedAt = t,
        )
        db.auditDao().insert(log)
        db.syncDao().antrekan(PayloadSync.audit(log, t))
        HasilSimpan.Berhasil
    }

    /** Data ekspor satu pelanggan (R49-AC2). */
    suspend fun dataEkspor(customerId: String): com.pospintar.app.util.EksporPelanggan.Data? {
        val c = db.pelangganDao().ambil(customerId) ?: return null
        val tgl = { ms: Long -> com.pospintar.app.util.TanggalFormatter.tanggalJam(ms) }
        return com.pospintar.app.util.EksporPelanggan.Data(
            nama = c.nama, telepon = c.telepon, member = c.member, poin = c.poin,
            dibuatPada = tgl(c.createdAt), persetujuanPada = c.persetujuanPada?.let(tgl),
            transaksi = db.pelangganDao().transaksiPelanggan(customerId).map {
                com.pospintar.app.util.EksporPelanggan.Transaksi(it.nomorStruk, it.dibayarPada?.let(tgl), it.status.name, it.total)
            },
            riwayatPoin = db.pelangganDao().daftarLedgerPelanggan(customerId).map {
                com.pospintar.app.util.EksporPelanggan.Poin(tgl(it.createdAt), it.jenis.name, it.jumlah)
            },
            piutang = db.tokoDao().piutangAktifPelanggan(customerId).map {
                com.pospintar.app.util.EksporPelanggan.Hutang(it.nomorStruk, it.totalTagihan, it.sisaHutang, it.jatuhTempo?.let(tgl))
            },
        )
    }

    /** Nonaktifkan pelanggan (soft delete); ledger poin tetap ada (R28-AC7). */
    suspend fun nonaktifkanPelanggan(customer: Customer): HasilSimpan = db.withTransaction {
        val c = db.pelangganDao().ambil(customer.id)
            ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        val tersimpan = c.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.pelangganDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.pelanggan(tersimpan, t))
        HasilSimpan.Berhasil
    }

    suspend fun daftarPelanggan(outletId: String): List<Customer> = db.pelangganDao().daftarPelanggan(outletId)

    /** Riwayat ledger poin pelanggan (T19.6). */
    suspend fun riwayatPoin(customerId: String): List<PointLedger> =
        db.pelangganDao().daftarLedgerPelanggan(customerId)

    // --- T20: CRUD promo & voucher (R30, R31) ---
    /** Simpan promo B1G1 (R30-AC1); satu produk hanya satu promo aktif (R30-AC2). */
    suspend fun simpanPromo(promo: Promo): HasilSimpan = db.withTransaction {
        val t = jam.sekarang()
        if (promo.aktif) {
            for (p in db.promoDao().ambilPromoBerlaku(promo.outletId, t)) {
                if (p.productId == promo.productId && p.id != promo.id) {
                    db.promoDao().upsertPromo(p.copy(aktif = false, updatedAt = t, syncStatus = SyncStatus.PENDING))
                }
            }
        }
        val tersimpan = promo.copy(updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.promoDao().upsertPromo(tersimpan)
        db.syncDao().antrekan(PayloadSync.promo(tersimpan, t))
        HasilSimpan.Berhasil
    }

    suspend fun hapusPromo(promoId: String): HasilSimpan = db.withTransaction {
        val p = db.promoDao().ambilPromoById(promoId)
            ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        val tersimpan = p.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.promoDao().upsertPromo(tersimpan)
        db.syncDao().antrekan(PayloadSync.promo(tersimpan, t))
        HasilSimpan.Berhasil
    }

    /** Simpan voucher (R31-AC1); validasi nilai/kode dilakukan UI + langkahVoucher saat checkout. */
    suspend fun simpanVoucher(voucher: Voucher): HasilSimpan = db.withTransaction {
        if (voucher.kode.isBlank()) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG)
        if (voucher.nilai <= 0 || voucher.kuota <= 0) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        val t = jam.sekarang()
        val tersimpan = voucher.copy(kode = voucher.kode.trim().uppercase(), updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.promoDao().upsertVoucher(tersimpan)
        db.syncDao().antrekan(PayloadSync.voucher(tersimpan, t))
        HasilSimpan.Berhasil
    }

    suspend fun hapusVoucher(voucherId: String): HasilSimpan = db.withTransaction {
        val v = db.promoDao().ambilVoucherById(voucherId)
            ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        val tersimpan = v.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.promoDao().upsertVoucher(tersimpan)
        db.syncDao().antrekan(PayloadSync.voucher(tersimpan, t))
        HasilSimpan.Berhasil
    }

    suspend fun daftarVoucher(outletId: String): List<Voucher> = db.promoDao().daftarVoucher(outletId)
}

/** Supplier & Purchase Order (T15, R20–R21). */
class PembelianRepository(
    private val db: AppDatabase,
    private val audit: AuditRepository,
    private val jam: Jam = Jam.SISTEM,
) {
    fun observeSupplier(outletId: String): Flow<List<Supplier>> = db.pembelianDao().observeSupplier(outletId)
    fun observePo(outletId: String): Flow<List<PurchaseOrder>> = db.pembelianDao().observePo(outletId)
    suspend fun ambilPo(id: String): PurchaseOrder? = db.pembelianDao().ambilPo(id)
    suspend fun ambilItemPo(poId: String): List<PurchaseOrderItem> = db.pembelianDao().ambilItemPo(poId)

    suspend fun simpanSupplier(supplier: Supplier): HasilSimpan = db.withTransaction {
        if (supplier.nama.isBlank()) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG)
        val t = jam.sekarang()
        val tersimpan = supplier.copy(updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.pembelianDao().upsertSupplier(tersimpan)
        db.syncDao().antrekan(PayloadSync.supplier(tersimpan, t))
        HasilSimpan.Berhasil
    }

    suspend fun hapusSupplier(supplierId: String): HasilSimpan = db.withTransaction {
        val s = db.pembelianDao().ambilSupplier(supplierId)
            ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        val tersimpan = s.copy(deletedAt = t, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.pembelianDao().upsertSupplier(tersimpan)
        db.syncDao().antrekan(PayloadSync.supplier(tersimpan, t))
        HasilSimpan.Berhasil
    }

    /** Buat PO DRAFT dari daftar (productId, qty, hargaBeli); total dihitung otomatis (T15.2). */
    suspend fun buatPo(
        outletId: String, supplierId: String, baris: List<Triple<String, Int, Long>>, catatan: String? = null,
    ): HasilSimpan = db.withTransaction {
        if (baris.isEmpty() || baris.any { it.second <= 0 || it.third < 0 }) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        val t = jam.sekarang()
        val po = PurchaseOrder(
            id = idBaru(), outletId = outletId, supplierId = supplierId, status = StatusPo.DRAFT,
            tanggal = t, total = baris.sumOf { it.second.toLong() * it.third }, catatan = catatan,
            createdAt = t, updatedAt = t,
        )
        db.pembelianDao().upsertPo(po)
        db.syncDao().antrekan(PayloadSync.purchaseOrder(po, t))
        for ((productId, qty, harga) in baris) {
            val item = PurchaseOrderItem(
                id = idBaru(), outletId = outletId, poId = po.id, productId = productId,
                qtyPesan = qty, hargaBeli = harga, createdAt = t, updatedAt = t,
            )
            db.pembelianDao().upsertItemPo(item)
            db.syncDao().antrekan(PayloadSync.purchaseOrderItem(item, t))
        }
        audit.catat(outletId, null, AksiAudit.BUAT_PO, refId = po.id)
        HasilSimpan.Berhasil
    }

    /** Ubah status PO DRAFT → ORDERED atau apa pun → CANCELLED (kecuali RECEIVED). */
    suspend fun ubahStatusPo(poId: String, statusBaru: StatusPo): HasilSimpan = db.withTransaction {
        val po = db.pembelianDao().ambilPo(poId)
            ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val boleh = when (statusBaru) {
            StatusPo.ORDERED -> po.status == StatusPo.DRAFT
            StatusPo.CANCELLED -> po.status != StatusPo.RECEIVED
            else -> false
        }
        if (!boleh) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        val tersimpan = po.copy(status = statusBaru, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.pembelianDao().upsertPo(tersimpan)
        db.syncDao().antrekan(PayloadSync.purchaseOrder(tersimpan, t))
        HasilSimpan.Berhasil
    }

    /**
     * Terima barang (T15.3, R21-AC3/AC4): per item catat mutasi PURCHASE + tambah stok,
     * opsional perbarui HPP ke harga beli, PO jadi RECEIVED. Bila [bayar] true, catat juga
     * kas keluar "Bayar PO …" (R21-AC5) — seluruhnya satu transaksi.
     */
    suspend fun terimaBarang(
        poId: String, qtyDiterima: Map<String, Int>, perbaruiHpp: Boolean, bayar: Boolean, userId: String?,
    ): HasilSimpan = db.withTransaction {
        val po = db.pembelianDao().ambilPo(poId)
            ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (po.status != StatusPo.ORDERED && po.status != StatusPo.DRAFT) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        }
        val items = db.pembelianDao().ambilItemPo(poId)
        if (items.isEmpty()) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        var total = 0L
        for (item in items) {
            val diterima = (qtyDiterima[item.id] ?: item.qtyPesan).coerceIn(0, item.qtyPesan)
            total += diterima.toLong() * item.hargaBeli
            val tersimpan = item.copy(qtyDiterima = diterima, updatedAt = t, syncStatus = SyncStatus.PENDING)
            db.pembelianDao().upsertItemPo(tersimpan)
            db.syncDao().antrekan(PayloadSync.purchaseOrderItem(tersimpan, t))
            if (diterima > 0) {
                val p = db.produkDao().ambil(item.productId)
                if (p != null) {
                    val mutasi = StockMovement(
                        id = idBaru(), outletId = po.outletId, productId = p.id,
                        jenis = JenisMutasiStok.PURCHASE, qty = diterima, refId = po.id,
                        catatan = "Terima PO", userId = userId, createdAt = t, updatedAt = t,
                    )
                    db.stokDao().insert(mutasi)
                    db.syncDao().antrekan(PayloadSync.mutasi(mutasi, t))
                    // Kebijakan tetap: HPP = harga beli terakhir (bukan rata-rata). Perubahan HPP
                    // ikut diantrekan ke sync agar perangkat lain/server tidak memakai HPP lama.
                    // PayloadSync.produk tidak memuat stok, jadi urutan terhadap tambahStok aman.
                    if (perbaruiHpp && p.hpp != item.hargaBeli) {
                        val produkBaru = p.copy(hpp = item.hargaBeli, updatedAt = t, syncStatus = SyncStatus.PENDING)
                        db.produkDao().upsert(produkBaru)
                        db.syncDao().antrekan(PayloadSync.produk(produkBaru, t))
                    }
                    db.produkDao().tambahStok(p.id, diterima, t)
                }
            }
        }
        val poBaru = po.copy(
            status = StatusPo.RECEIVED, total = total, diterimaPada = t,
            dibayarPada = if (bayar) t else null, updatedAt = t, syncStatus = SyncStatus.PENDING,
        )
        db.pembelianDao().upsertPo(poBaru)
        db.syncDao().antrekan(PayloadSync.purchaseOrder(poBaru, t))
        if (bayar && total > 0) {
            val kas = CashMovement(
                id = idBaru(), outletId = po.outletId, shiftId = null, jenis = JenisKas.OUT,
                jumlah = total, alasan = "Bayar PO ${po.id.take(8)}", refId = po.id,
                userId = userId, createdAt = t, updatedAt = t,
            )
            db.shiftDao().insertKas(kas)
            db.syncDao().antrekan(PayloadSync.kas(kas, t))
        }
        audit.catat(po.outletId, userId, AksiAudit.TERIMA_BARANG, refId = po.id)
        HasilSimpan.Berhasil
    }

    /** Buat PO DRAFT dari daftar stok menipis (T15.4, R20-AC3): qty = 2× stokMinimum − stok. */
    suspend fun buatPoDariStokMenipis(outletId: String, supplierId: String): HasilSimpan {
        val menipis = db.produkDao().observeStokMenipis(outletId)
        val baris = menipis.first().mapNotNull { p ->
            val qty = (p.stokMinimum * 2 - p.stok).coerceAtLeast(1)
            if (p.lacakStok) Triple(p.id, qty, p.hpp) else null
        }
        if (baris.isEmpty()) return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        return buatPo(outletId, supplierId, baris, catatan = "Otomatis dari stok menipis")
    }
}

/** Hasil operasi shift/karyawan (T17). */
sealed interface HasilShift {
    data object Berhasil : HasilShift
    data class Ditolak(val alasan: Alasan) : HasilShift
    enum class Alasan { SUDAH_ADA_SHIFT_TERBUKA, TIDAK_ADA_SHIFT_TERBUKA, MASIH_ADA_TRANSAKSI_TERBUKA, MODAL_TIDAK_VALID, TIDAK_DITEMUKAN, PIN_TIDAK_VALID, OWNER_TERAKHIR, BUKAN_OWNER, TIDAK_BERWENANG, AKUN_SENDIRI }
}

/** Ringkasan tutup shift (T17.5, R26-AC3). */
data class RingkasanShift(
    val shift: Shift,
    val penjualanPerMetode: List<KasPerMetode>,
    val jumlahTransaksi: Int,
    val tunaiBersih: Long,
    val kasMasuk: Long,
    val kasKeluar: Long,
    val retur: Long,
    val kasSeharusnya: Long,
    val selisih: Long,
)

/** Shift & kas laci (T17, R26). */
class ShiftRepository(
    private val db: AppDatabase,
    private val audit: AuditRepository,
    private val jam: Jam = Jam.SISTEM,
) {
    fun observeShiftTerbuka(outletId: String, kasirId: String): Flow<Shift?> =
        db.shiftDao().observeShiftTerbuka(outletId, kasirId)

    suspend fun shiftTerbuka(outletId: String, kasirId: String): Shift? =
        db.shiftDao().ambilShiftTerbuka(outletId, kasirId)

    fun observeRiwayat(outletId: String): Flow<List<Shift>> = db.shiftDao().observeRiwayat(outletId)
    fun observeKas(shiftId: String): Flow<List<CashMovement>> = db.shiftDao().observeKas(shiftId)

    /** Buka shift dengan modal awal (T17.2, R26-AC1); satu shift terbuka per kasir. */
    suspend fun bukaShift(outletId: String, kasirId: String, modalAwal: Long): HasilShift = db.withTransaction {
        if (modalAwal < 0) return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.MODAL_TIDAK_VALID)
        if (db.shiftDao().ambilShiftTerbuka(outletId, kasirId) != null) {
            return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.SUDAH_ADA_SHIFT_TERBUKA)
        }
        val t = jam.sekarang()
        val shift = Shift(id = idBaru(), outletId = outletId, kasirId = kasirId, mulai = t, modalAwal = modalAwal, createdAt = t, updatedAt = t)
        db.shiftDao().insert(shift)
        db.syncDao().antrekan(PayloadSync.shift(shift, t))
        audit.catat(outletId, kasirId, AksiAudit.BUKA_SHIFT, refId = shift.id)
        HasilShift.Berhasil
    }

    /** Kas masuk/keluar manual di luar penjualan (T17.3, R26-AC2); alasan wajib. */
    suspend fun catatKas(shiftId: String, jenis: JenisKas, jumlah: Long, alasan: String, userId: String?): HasilShift = db.withTransaction {
        if (jumlah <= 0 || alasan.isBlank()) return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.MODAL_TIDAK_VALID)
        val shift = db.shiftDao().ambilShift(shiftId)
            ?: return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN)
        if (shift.selesai != null) return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_ADA_SHIFT_TERBUKA)
        val t = jam.sekarang()
        val kas = CashMovement(
            id = idBaru(), outletId = shift.outletId, shiftId = shiftId, jenis = jenis,
            jumlah = jumlah, alasan = alasan.trim().take(120), userId = userId, createdAt = t, updatedAt = t,
        )
        db.shiftDao().insertKas(kas)
        db.syncDao().antrekan(PayloadSync.kas(kas, t))
        HasilShift.Berhasil
    }

    /** Kas seharusnya di laci saat tutup (R26-AC3), tanpa hitung kas akhir. */
    suspend fun hitungKasSeharusnya(shiftId: String): Long = db.withTransaction {
        val shift = db.shiftDao().ambilShift(shiftId) ?: return@withTransaction 0L
        shift.modalAwal + db.shiftDao().tunaiBersihShift(shiftId) +
            db.shiftDao().kasMasukShift(shiftId) - db.shiftDao().kasKeluarShift(shiftId) -
            db.shiftDao().returShift(shiftId)
    }

    /**
     * Tutup shift (T17.4, R26-AC3/AC4): hitung kas seharusnya, simpan kas akhir tercatat +
     * selisih. Ditolak bila masih ada transaksi OPEN tanpa meja milik kasir — transaksi meja
     * tetap boleh terbuka (bill meja ditutup esok hari oleh shift berikutnya).
     */
    suspend fun tutupShift(shiftId: String, kasAkhir: Long): HasilShift = db.withTransaction {
        val shift = db.shiftDao().ambilShift(shiftId)
            ?: return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN)
        if (shift.selesai != null) return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_ADA_SHIFT_TERBUKA)
        val terbuka = db.orderDao().jumlahOpenTanpaMeja(shift.outletId, shift.kasirId)
        if (terbuka > 0) return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.MASIH_ADA_TRANSAKSI_TERBUKA)
        val t = jam.sekarang()
        val seharusnya = shift.modalAwal + db.shiftDao().tunaiBersihShift(shiftId) +
            db.shiftDao().kasMasukShift(shiftId) - db.shiftDao().kasKeluarShift(shiftId) -
            db.shiftDao().returShift(shiftId)
        val tersimpan = shift.copy(
            selesai = t, kasAkhirTercatat = kasAkhir, kasAkhirSistem = seharusnya,
            selisih = kasAkhir - seharusnya, updatedAt = t, syncStatus = SyncStatus.PENDING,
        )
        db.shiftDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.shift(tersimpan, t))
        audit.catat(shift.outletId, shift.kasirId, AksiAudit.TUTUP_SHIFT, refId = shift.id, detail = "selisih=${kasAkhir - seharusnya}")
        HasilShift.Berhasil
    }

    /**
     * Ubah modal awal shift yang masih terbuka (R26-AC7), misalnya setelah shift dibuka otomatis
     * dengan modal dari kas akhir shift sebelumnya. Dicatat di AuditLog (nilai lama → baru).
     */
    suspend fun ubahModalAwal(shiftId: String, modalBaru: Long, userId: String?): HasilShift = db.withTransaction {
        if (modalBaru < 0) return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.MODAL_TIDAK_VALID)
        val shift = db.shiftDao().ambilShift(shiftId)
            ?: return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN)
        if (shift.selesai != null) return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_ADA_SHIFT_TERBUKA)
        if (shift.modalAwal == modalBaru) return@withTransaction HasilShift.Berhasil
        val t = jam.sekarang()
        val tersimpan = shift.copy(modalAwal = modalBaru, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.shiftDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.shift(tersimpan, t))
        audit.catat(shift.outletId, userId, AksiAudit.UBAH_MODAL_SHIFT, refId = shift.id, detail = "dari=${shift.modalAwal}; ke=$modalBaru")
        HasilShift.Berhasil
    }

    /** Ringkasan shift untuk layar tutup shift & riwayat (T17.5). */
    suspend fun ringkasanShift(shiftId: String): RingkasanShift? = db.withTransaction {
        val shift = db.shiftDao().ambilShift(shiftId) ?: return@withTransaction null
        val tunai = db.shiftDao().tunaiBersihShift(shiftId)
        val masuk = db.shiftDao().kasMasukShift(shiftId)
        val keluar = db.shiftDao().kasKeluarShift(shiftId)
        val retur = db.shiftDao().returShift(shiftId)
        val seharusnya = shift.modalAwal + tunai + masuk - keluar - retur
        RingkasanShift(
            shift = shift,
            penjualanPerMetode = db.shiftDao().penjualanPerMetodeShift(shiftId),
            jumlahTransaksi = db.shiftDao().jumlahTransaksiShift(shiftId),
            tunaiBersih = tunai, kasMasuk = masuk, kasKeluar = keluar, retur = retur,
            kasSeharusnya = seharusnya,
            selisih = (shift.kasAkhirTercatat ?: seharusnya) - seharusnya,
        )
    }
}

/** Karyawan: tambah, nonaktifkan, reset PIN, ubah peran (T17.1, R25). */
class KaryawanRepository(
    private val db: AppDatabase,
    private val layananPin: LayananPin,
    private val audit: AuditRepository,
    /**
     * Id pengguna sesi login yang sah (lolos verifikasi PIN, tidak terkunci), dari
     * [com.pospintar.app.ui.navigation.SessionManager.userIdTerautentikasi]. Pelaku TIDAK
     * diterima dari parameter pemanggil, dan perannya selalu dibaca ulang dari database
     * (perbaikan C-01).
     */
    private val sesiPelaku: () -> String?,
    private val jam: Jam = Jam.SISTEM,
) {
    fun observeAktif(outletId: String): Flow<List<User>> = db.userDao().observeAktif(outletId)

    suspend fun daftarSemua(outletId: String): List<User> =
        db.userDao().ambilSemua().filter { it.outletId == outletId || (it.outletId == null && it.peran == Peran.OWNER) }

    /** Pelaku dari sesi tepercaya; null bila tanpa sesi, terkunci, nonaktif, atau terhapus. */
    private suspend fun pelakuSah(): User? {
        val id = sesiPelaku() ?: return null
        return db.userDao().ambil(id)?.takeIf { it.aktif && it.deletedAt == null }
    }

    private fun outletCocok(pelaku: User, outletTarget: String?): Boolean =
        pelaku.outletId == null || pelaku.outletId == outletTarget

    private fun aktifSah(u: User) = u.aktif && u.deletedAt == null

    /** Keputusan [KebijakanAkun] untuk [pelaku] terhadap [target]; jumlah Owner dihitung di transaksi pemanggil. */
    private suspend fun putuskan(pelaku: User?, aksi: AksiAkun, target: User, peranBaru: Peran? = null): PutusanAkun {
        val targetOwnerAktif = target.peran == Peran.OWNER && aktifSah(target)
        return KebijakanAkun.putuskan(
            peranPelaku = pelaku?.peran,
            aksi = aksi,
            peranTarget = target.peran,
            targetAdalahPelaku = pelaku?.id == target.id,
            outletCocok = pelaku?.let { outletCocok(it, target.outletId) } ?: false,
            peranBaru = peranBaru,
            targetOwnerAktif = targetOwnerAktif,
            jumlahOwnerAktif = if (targetOwnerAktif) db.userDao().ambilAktifPerPeran(Peran.OWNER).size else 0,
        )
    }

    private fun ditolak(p: PutusanAkun): HasilShift.Ditolak = HasilShift.Ditolak(
        when (p) {
            PutusanAkun.AKUN_SENDIRI -> HasilShift.Alasan.AKUN_SENDIRI
            PutusanAkun.OWNER_TERAKHIR -> HasilShift.Alasan.OWNER_TERAKHIR
            else -> HasilShift.Alasan.TIDAK_BERWENANG
        }
    )

    /** Tambah karyawan (T17.1): Owner semua peran; Manager hanya Kasir outletnya (R25-AC2); PIN wajib valid. */
    suspend fun tambah(nama: String, peran: Peran, outletId: String?, pin: CharArray): HasilShift {
        val pelaku = pelakuSah() ?: return HasilShift.Ditolak(HasilShift.Alasan.TIDAK_BERWENANG)
        val putusan = KebijakanAkun.putuskan(
            peranPelaku = pelaku.peran, aksi = AksiAkun.TAMBAH, peranTarget = peran,
            outletCocok = outletCocok(pelaku, outletId),
        )
        if (putusan != PutusanAkun.BOLEH) return ditolak(putusan)
        if (!LayananPin.pinBaruValid(pin)) return HasilShift.Ditolak(HasilShift.Alasan.PIN_TIDAK_VALID)
        if (nama.isBlank()) return HasilShift.Ditolak(HasilShift.Alasan.PIN_TIDAK_VALID)
        val t = jam.sekarang()
        val user = User(
            id = idBaru(), outletId = outletId, nama = nama.trim(), peran = peran,
            createdAt = t, updatedAt = t,
        )
        db.withTransaction {
            db.userDao().upsert(user)
            db.syncDao().antrekan(PayloadSync.pengguna(user, t))
            audit.catat(outletId ?: "", pelaku.id, AksiAudit.TAMBAH_KARYAWAN, refId = user.id, detail = peran.name)
        }
        layananPin.simpanPin(user.id, pin)
        return HasilShift.Berhasil
    }

    /** Nonaktifkan karyawan; Owner terakhir yang aktif tidak boleh dinonaktifkan (R25-AC3). */
    suspend fun nonaktifkan(userId: String): HasilShift = db.withTransaction {
        val pelaku = pelakuSah() ?: return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_BERWENANG)
        val target = db.userDao().ambil(userId)?.takeIf { it.deletedAt == null }
            ?: return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN)
        val putusan = putuskan(pelaku, AksiAkun.NONAKTIFKAN, target)
        if (putusan != PutusanAkun.BOLEH) return@withTransaction ditolak(putusan)
        val t = jam.sekarang()
        val tersimpan = target.copy(aktif = false, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.userDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.pengguna(tersimpan, t))
        audit.catat(target.outletId ?: "", pelaku.id, AksiAudit.NONAKTIFKAN_KARYAWAN, refId = userId)
        HasilShift.Berhasil
    }

    /**
     * Reset PIN karyawan (T17.1, R25-AC4) tanpa PIN lama, hanya oleh pelaku berwenang. PIN sendiri
     * wajib lewat Ganti PIN (PIN lama); PIN Owner yang lupa lewat kode pemulihan.
     */
    suspend fun resetPin(userId: String, pinBaru: CharArray): HasilShift {
        val pelaku = pelakuSah() ?: return HasilShift.Ditolak(HasilShift.Alasan.TIDAK_BERWENANG)
        val target = db.userDao().ambil(userId)?.takeIf { it.deletedAt == null }
            ?: return HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN)
        val putusan = putuskan(pelaku, AksiAkun.RESET_PIN, target)
        if (putusan != PutusanAkun.BOLEH) return ditolak(putusan)
        if (!LayananPin.pinBaruValid(pinBaru)) return HasilShift.Ditolak(HasilShift.Alasan.PIN_TIDAK_VALID)
        layananPin.simpanPin(userId, pinBaru)
        db.withTransaction {
            db.userDao().tandaiPinDiganti(userId, jam.sekarang())
            audit.catat(target.outletId ?: "", pelaku.id, AksiAudit.RESET_PIN_KARYAWAN, refId = userId)
        }
        return HasilShift.Berhasil
    }

    /** Ubah peran: hanya Owner, bukan peran sendiri; Owner terakhir tidak boleh diturunkan (R25-AC3). */
    suspend fun ubahPeran(userId: String, peranBaru: Peran): HasilShift = db.withTransaction {
        val pelaku = pelakuSah() ?: return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_BERWENANG)
        val target = db.userDao().ambil(userId)?.takeIf { it.deletedAt == null }
            ?: return@withTransaction HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN)
        val putusan = putuskan(pelaku, AksiAkun.UBAH_PERAN, target, peranBaru)
        if (putusan != PutusanAkun.BOLEH) return@withTransaction ditolak(putusan)
        val t = jam.sekarang()
        val tersimpan = target.copy(peran = peranBaru, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.userDao().upsert(tersimpan)
        db.syncDao().antrekan(PayloadSync.pengguna(tersimpan, t))
        audit.catat(target.outletId ?: "", pelaku.id, AksiAudit.UBAH_PERAN, refId = userId, detail = peranBaru.name)
        HasilShift.Berhasil
    }
}
