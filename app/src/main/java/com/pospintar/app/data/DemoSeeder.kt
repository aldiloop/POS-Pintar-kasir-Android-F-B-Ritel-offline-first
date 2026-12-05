package com.pospintar.app.data

import androidx.room.withTransaction
import com.pospintar.app.BuildConfig
import com.pospintar.app.data.repository.UserRepository
import com.pospintar.app.util.Jam
import com.pospintar.app.util.PinHasher
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Seed data demo (R36, T4.2–T4.6).
 *
 * - Semua record ditulis dalam SATU transaksi bersama penanda versi seed di tabel `app_meta`,
 *   sehingga seed idempoten: dipanggil dua kali tidak menggandakan data (R36-AC7).
 * - Hash PIN demo dibuat lewat [PinHasher] dan disimpan di SecureStore, bukan di database (R33).
 * - "Reset Data Demo" menghapus seluruh isi database lalu seed ulang, juga dalam satu transaksi,
 *   hanya bila konfirmasi persis "RESET" (R36-AC8), dan hanya oleh Owner (T5.6).
 */
class DemoSeeder(
    private val db: AppDatabase,
    private val userRepository: UserRepository,
    private val pinHasher: PinHasher,
    private val jam: Jam = Jam.SISTEM,
) {
    sealed interface HasilReset {
        data class Berhasil(val outletId: String) : HasilReset
        data object KonfirmasiSalah : HasilReset
    }

    private class AkunSiap(val ownerId: String, val kasirId: String)

    /** Seed bila belum pernah. Mengembalikan id outlet demo. Hanya flavor demo. */
    suspend fun seedJikaPerlu(mode: ModeUsaha, namaOutlet: String = DataDemo.NAMA_OUTLET): String {
        check(BuildConfig.IS_DEMO) { "Seed demo hanya tersedia di flavor demo, bukan prod." }
        sudahDiSeed()?.let { return it }
        val akun = siapkanAkun()
        return db.withTransaction {
            sudahDiSeed() ?: tulisSemua(mode, namaOutlet, akun)
        }
    }

    /** Reset Data Demo. [konfirmasi] harus persis "RESET"; hanya Owner (T5.6). Hanya flavor demo. */
    suspend fun resetDataDemo(konfirmasi: String, mode: ModeUsaha, userId: String): HasilReset {
        check(BuildConfig.IS_DEMO) { "Reset data demo hanya tersedia di flavor demo, bukan prod." }
        if (konfirmasi != KONFIRMASI_RESET) return HasilReset.KonfirmasiSalah
        userRepository.pastikanIzin(userId, Permission.RESET_DATA_DEMO)
        val userLama = db.userDao().ambilSemua()
        val akun = siapkanAkun()
        val outletId = db.withTransaction {
            db.resetDao().hapusSemua()
            val id = tulisSemua(mode, DataDemo.NAMA_OUTLET, akun)
            val t = jam.sekarang()
            db.auditDao().insert(
                AuditLog(
                    // userId merujuk akun yang meminta reset (akun lama ikut terhapus).
                    id = idBaru(), outletId = id, userId = userId, aksi = AksiAudit.RESET_DATA_DEMO,
                    waktu = t, createdAt = t, updatedAt = t,
                )
            )
            id
        }
        // Hash PIN, kode pemulihan, dan status kunci akun lama tidak berlaku lagi.
        userLama.forEach { userRepository.hapusKredensial(it.id) }
        return HasilReset.Berhasil(outletId)
    }

    /** true bila database berisi data demo (menu "Reset Data Demo" hanya tampil bila true). */
    suspend fun adaDataDemo(): Boolean = sudahDiSeed() != null

    private suspend fun sudahDiSeed(): String? {
        val versi = db.metaDao().ambil(KUNCI_VERSI)?.toIntOrNull() ?: return null
        if (versi < VERSI_SEED) return null
        return db.metaDao().ambil(KUNCI_OUTLET)
    }

    /**
     * Hash PIN (PBKDF2, lambat secara sengaja) dihitung di luar transaksi dan disimpan ke
     * SecureStore lebih dulu. Bila transaksi gagal, hash yatim tidak berbahaya.
     */
    private suspend fun siapkanAkun(): AkunSiap = withContext(Dispatchers.Default) {
        val ownerId = idBaru()
        val kasirId = idBaru()
        val pinOwner = DataDemo.PIN_DEMO_OWNER.toCharArray()
        val pinKasir = DataDemo.PIN_DEMO_KASIR.toCharArray()
        try {
            val hashOwner = pinHasher.hash(pinOwner)
            val hashKasir = pinHasher.hash(pinKasir)
            withContext(Dispatchers.IO) {
                userRepository.simpanHashPin(ownerId, hashOwner)
                userRepository.simpanHashPin(kasirId, hashKasir)
            }
        } finally {
            pinOwner.fill('\u0000')
            pinKasir.fill('\u0000')
        }
        AkunSiap(ownerId, kasirId)
    }

    /** Tulis seluruh data demo. Harus dipanggil di dalam transaksi. */
    private suspend fun tulisSemua(mode: ModeUsaha, namaOutlet: String, akun: AkunSiap): String {
        val t = jam.sekarang()
        val outletId = idBaru()
        db.outletDao().insert(
            Outlet(
                id = outletId,
                nama = namaOutlet.trim().ifEmpty { DataDemo.NAMA_OUTLET },
                kodeStruk = DataDemo.KODE_OUTLET,
                mode = mode,
                createdAt = t,
                updatedAt = t,
            )
        )

        db.userDao().insertSemua(
            listOf(
                User(
                    id = akun.ownerId, outletId = null, nama = DataDemo.NAMA_OWNER, peran = Peran.OWNER,
                    pinDemo = true, createdAt = t, updatedAt = t,
                ),
                User(
                    id = akun.kasirId, outletId = outletId, nama = DataDemo.NAMA_KASIR, peran = Peran.CASHIER,
                    pinDemo = true, createdAt = t, updatedAt = t,
                ),
            )
        )

        val kategori = DataDemo.KATEGORI.mapIndexed { i, nama ->
            Category(id = idBaru(), outletId = outletId, nama = nama, urutan = i + 1, createdAt = t, updatedAt = t)
        }
        db.produkDao().insertKategoriSemua(kategori)
        val idKategori = kategori.associate { it.nama to it.id }

        val produkRitel = DataDemo.PRODUK_RITEL.map { p ->
            Product(
                id = idBaru(), outletId = outletId, categoryId = idKategori.getValue(p.kategori),
                nama = p.nama, barcode = p.barcode, hargaJual = p.harga, hpp = p.hpp,
                stokAwal = p.stok, stok = p.stok, stokMinimum = p.stokMinimum, lacakStok = true,
                tipe = TipeProduk.RETAIL, createdAt = t, updatedAt = t,
            )
        }
        val menu = DataDemo.MENU_FNB.map { m ->
            Product(
                id = idBaru(), outletId = outletId, categoryId = idKategori.getValue(m.kategori),
                nama = m.nama, hargaJual = m.harga, hpp = m.hpp, lacakStok = false,
                tipe = TipeProduk.MENU, createdAt = t, updatedAt = t,
            )
        }
        db.produkDao().insertSemua(produkRitel + menu)

        db.mejaDao().insertSemua(
            DataDemo.NOMOR_MEJA.map { n ->
                DiningTable(
                    id = idBaru(), outletId = outletId, nomor = n, nama = "Meja $n",
                    createdAt = t, updatedAt = t,
                )
            }
        )

        // Bahan baku + resep Ayam Geprek demo (HPP terhitung Rp9.500 = hpp menu di DataDemo).
        val bahan = DataDemo.BAHAN_BAKU.map { b ->
            BahanBaku(
                id = idBaru(), outletId = outletId, nama = b.nama, satuan = b.satuan,
                satuanBeli = b.satuanBeli, faktorKonversi = b.faktorKonversi,
                hargaPerSatuan = b.hargaPerSatuan, stok = b.stok, stokMinimum = b.stokMinimum,
                createdAt = t, updatedAt = t,
            )
        }
        db.bahanBakuDao().insertSemua(bahan)
        val idBahan = bahan.associate { it.nama to it.id }
        val ayamGeprek = menu.first { it.nama == "Ayam Geprek" }
        db.resepDao().insertSemua(
            DataDemo.RESEP_AYAM_GEPREK.map { r ->
                ResepItem(
                    id = idBaru(), outletId = outletId, productId = ayamGeprek.id,
                    bahanId = idBahan.getValue(r.bahan), qtyPerPorsi = r.qtyPerPorsi,
                    createdAt = t, updatedAt = t,
                )
            }
        )

        val esTeh = menu.first { it.nama == DataDemo.MENU_PROMO_B1G1 }
        db.promoDao().insertPromo(
            Promo(
                id = idBaru(), outletId = outletId, jenis = JenisPromo.BUY1GET1, productId = esTeh.id,
                aktif = false, createdAt = t, updatedAt = t,
            )
        )

        db.metaDao().simpan(AppMeta(KUNCI_VERSI, VERSI_SEED.toString()))
        db.metaDao().simpan(AppMeta(KUNCI_OUTLET, outletId))
        return outletId
    }

    companion object {
        const val VERSI_SEED = 1
        const val KONFIRMASI_RESET = "RESET"
        private const val KUNCI_VERSI = "seed_demo_versi"
        private const val KUNCI_OUTLET = "seed_demo_outlet_id"
    }
}
