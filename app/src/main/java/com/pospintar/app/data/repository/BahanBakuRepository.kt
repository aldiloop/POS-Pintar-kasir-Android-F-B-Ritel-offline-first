package com.pospintar.app.data.repository

import androidx.room.withTransaction
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.PembelianBahan
import com.pospintar.app.data.Product
import com.pospintar.app.data.ResepItem
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.faktorKonversiEfektif
import com.pospintar.app.data.satuanBeliEfektif
import com.pospintar.app.util.AlasanTolakResep
import com.pospintar.app.util.Jam
import com.pospintar.app.util.RencanaResep
import com.pospintar.app.util.rencanakanResep
import com.pospintar.app.util.hitungHargaRataRata
import com.pospintar.app.util.hitungHppPorsiProduk
import com.pospintar.app.util.overheadPorsi
import com.pospintar.app.util.BarisResep
import com.pospintar.app.util.idBaru
import com.pospintar.app.util.perluHitungUlangHpp
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToLong

/**
 * Bahan baku & resep menu (HPP otomatis).
 *
 * - CRUD bahan baku; nonaktifkan hanya menyembunyikan dari pemilih resep — resep lama
 *   tetap memakai harga terakhir bahan tersebut.
 * - Resep per menu: tambah (bila bahan sudah ada di resep, qty ditimpa), ubah qty, hapus.
 * - Setiap perubahan resep memanggil [perbaruiHppDariResep]: [Product.hpp] di-update ke
 *   HPP per porsi lengkap (bahan + tenaga kerja + overhead, Keputusan Owner 1; rumus
 *   sama dengan layar Hitung HPP lewat [hitungHppPorsiProduk]), sehingga laporan laba dan
 *   hppSnapshot penjualan BARU memakai HPP lengkap. Penjualan lama tetap memakai
 *   hppSnapshot lamanya. Menu tanpa resep tidak disentuh (HPP manual tetap berlaku).
 * - Bahan/resep belum disinkronkan (hanya lokal di HP ini); syncStatus tetap ditulis
 *   PENDING mengikuti pola entity lain.
 */
/** Hasil [BahanBakuRepository.simpanResepLengkap]. Selain [Berhasil], tidak ada yang tersimpan. */
sealed interface HasilSimpanResep {
    /** Produk, resep, dan HPP tersimpan; [produk] = isi produk terbaru dari database. */
    data class Berhasil(val produk: Product) : HasilSimpanResep
    /** Simpan produk ditolak (nama/harga/barcode). */
    data class ProdukDitolak(val alasan: HasilSimpan.Alasan) : HasilSimpanResep
    /** Draft resep tidak valid; [bahanId] bahan penyebabnya (null bila draft kosong). */
    data class ResepDitolak(val alasan: AlasanTolakResep, val bahanId: String?) : HasilSimpanResep
    /** Resep hanya untuk produk tipe MENU. */
    data object BukanMenu : HasilSimpanResep
}

class BahanBakuRepository(
    private val db: AppDatabase,
    private val jam: Jam = Jam.SISTEM,
) {
    fun observeBahan(outletId: String): Flow<List<BahanBaku>> = db.bahanBakuDao().observeSemua(outletId)

    fun observeBahanAktif(outletId: String): Flow<List<BahanBaku>> = db.bahanBakuDao().observeAktif(outletId)

    fun observeResep(productId: String): Flow<List<ResepItem>> = db.resepDao().observePerProduk(productId)

    /** Riwayat pembelian bahan satu outlet, terbaru dulu (nota kulakan). */
    fun observePembelianTerakhir(outletId: String): Flow<List<PembelianBahan>> =
        db.pembelianBahanDao().observeTerakhir(outletId)

    suspend fun ambilBahan(id: String): BahanBaku? = db.bahanBakuDao().ambil(id)

    suspend fun ambilResep(productId: String): List<ResepItem> = db.resepDao().ambilPerProduk(productId)

    /**
     * Simpan bahan baru atau ubah yang sudah ada (termasuk satuan beli + faktor konversi).
     * Bila harga per satuan berubah, HPP semua menu yang memakai bahan ini dihitung ulang
     * (beserta antrean sync produk) dalam transaksi yang sama, seperti [beliBahan].
     */
    suspend fun simpanBahan(bahan: BahanBaku): HasilSimpan {
        if (bahan.nama.isBlank()) return HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG)
        if (bahan.hargaPerSatuan < 0 || bahan.stok < 0 || bahan.stokMinimum < 0) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        if (bahan.faktorKonversi != null && bahan.faktorKonversi <= 0) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        val t = jam.sekarang()
        val baru = bahan.copy(
            nama = bahan.nama.trim(), satuan = bahan.satuan.trim(),
            satuanBeli = bahan.satuanBeli?.trim()?.ifEmpty { null },
            faktorKonversi = bahan.faktorKonversi?.takeIf { it > 0 },
            updatedAt = t, syncStatus = SyncStatus.PENDING,
        )
        db.withTransaction {
            val lama = db.bahanBakuDao().ambil(bahan.id)
            db.bahanBakuDao().upsert(baru)
            if (perluHitungUlangHpp(lama, baru)) {
                for (productId in db.resepDao().produkPemakaiBahan(bahan.id)) {
                    perbaruiHppDariResep(productId)
                }
            }
        }
        return HasilSimpan.Berhasil
    }

    /** Nonaktifkan bahan: tidak tampil di pemilih resep; resep lama tetap jalan. */
    suspend fun nonaktifkanBahan(bahan: BahanBaku): HasilSimpan {
        val lama = db.bahanBakuDao().ambil(bahan.id)
            ?: return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        db.bahanBakuDao().upsert(lama.copy(aktif = false, updatedAt = t, syncStatus = SyncStatus.PENDING))
        return HasilSimpan.Berhasil
    }

    /**
     * Beli bahan dari supplier (nota kulakan) — harga rata-rata tertimbang (Average).
     *
     * [qtyBeli] dalam satuan beli, [hargaPerSatuanBeli] Rupiah per 1 satuan beli.
     * Stok bertambah `qtyBeli × faktorKonversi` (satuan pakai); harga per satuan pakai
     * dihitung ulang rata-rata tertimbang; HPP semua menu yang memakai bahan ini
     * dihitung ulang. Satu transaksi atomik: nota + stok + harga + HPP menu.
     */
    suspend fun beliBahan(bahanId: String, qtyBeli: Double, hargaPerSatuanBeli: Long): HasilSimpan {
        if (qtyBeli <= 0 || hargaPerSatuanBeli < 0) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        val bahan = db.bahanBakuDao().ambil(bahanId)
            ?: return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (!bahan.aktif || bahan.deletedAt != null) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        }
        val faktor = bahan.faktorKonversiEfektif
        val qtyPakai = qtyBeli * faktor
        val hargaPakaiBaru = hargaPerSatuanBeli.toDouble() / faktor
        val hargaRata = hitungHargaRataRata(bahan.stok, bahan.hargaPerSatuan, qtyPakai, hargaPakaiBaru)
        val t = jam.sekarang()
        val total = (qtyBeli * hargaPerSatuanBeli).roundToLong().coerceAtLeast(0)
        db.withTransaction {
            db.pembelianBahanDao().insert(
                PembelianBahan(
                    id = idBaru(), outletId = bahan.outletId, bahanId = bahan.id,
                    qtyBeli = qtyBeli, satuanBeli = bahan.satuanBeliEfektif,
                    hargaPerSatuanBeli = hargaPerSatuanBeli, totalHarga = total,
                    hargaRataBaru = hargaRata, createdAt = t, updatedAt = t,
                )
            )
            db.bahanBakuDao().upsert(
                bahan.copy(
                    stok = bahan.stok + qtyPakai, hargaPerSatuan = hargaRata,
                    updatedAt = t, syncStatus = SyncStatus.PENDING,
                )
            )
            for (productId in db.resepDao().produkPemakaiBahan(bahanId)) {
                perbaruiHppDariResep(productId)
            }
        }
        return HasilSimpan.Berhasil
    }

    /**
     * Tambah bahan ke resep menu; bila bahan sudah ada di resep, qty ditimpa.
     * Hanya untuk produk tipe MENU.
     */
    suspend fun tambahResep(productId: String, bahanId: String, qtyPerPorsi: Double): HasilSimpan {
        if (qtyPerPorsi <= 0) return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        val produk = db.produkDao().ambil(productId)
            ?: return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (produk.tipe != TipeProduk.MENU) return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        val bahan = db.bahanBakuDao().ambil(bahanId)
            ?: return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (!bahan.aktif || bahan.deletedAt != null) return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val t = jam.sekarang()
        val lama = db.resepDao().ambilPerProdukBahan(productId, bahanId)
        val item = (lama ?: ResepItem(
            id = idBaru(), outletId = produk.outletId, productId = productId, bahanId = bahanId,
            qtyPerPorsi = qtyPerPorsi, createdAt = t, updatedAt = t,
        )).copy(qtyPerPorsi = qtyPerPorsi, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.resepDao().upsert(item)
        perbaruiHppDariResep(productId)
        return HasilSimpan.Berhasil
    }

    /**
     * Simpan produk menu + ganti seluruh resepnya + hitung ulang HPP dalam SATU transaksi
     * (layar HPP & Bahan Baku, "Simpan ke produk").
     *
     * Draft [qtyPerPorsi] (bahanId → jumlah per porsi) divalidasi lewat [rencanakanResep]
     * SEBELUM ada yang ditulis: satu bahan tidak valid = produk dan resep tidak berubah.
     * [simpanProduk] dipanggil di dalam transaksi ini (mis. ProdukRepository.simpanProdukLengkap;
     * withTransaction bersarang ikut transaksi luar). Exception apa pun membatalkan semuanya.
     * HPP dihitung dari resep + tenaga kerja + overhead produk yang baru tersimpan
     * ([perbaruiHppDariResep], Keputusan Owner 1).
     */
    suspend fun simpanResepLengkap(
        produk: Product,
        qtyPerPorsi: Map<String, Double>,
        simpanProduk: suspend (Product) -> HasilSimpan,
    ): HasilSimpanResep = db.withTransaction {
        if (produk.tipe != TipeProduk.MENU) return@withTransaction HasilSimpanResep.BukanMenu
        val bahan = qtyPerPorsi.keys.associateWith { db.bahanBakuDao().ambil(it) }
        val rencana = rencanakanResep(
            resepLama = db.resepDao().ambilPerProduk(produk.id),
            qtyPerPorsi = qtyPerPorsi,
            outletId = produk.outletId,
            cariBahan = { bahan[it] },
        )
        val siap = when (rencana) {
            is RencanaResep.Ditolak -> return@withTransaction HasilSimpanResep.ResepDitolak(rencana.alasan, rencana.bahanId)
            is RencanaResep.Siap -> rencana
        }
        val hasilProduk = simpanProduk(produk)
        if (hasilProduk is HasilSimpan.Ditolak) {
            return@withTransaction HasilSimpanResep.ProdukDitolak(hasilProduk.alasan)
        }
        val t = jam.sekarang()
        for (r in siap.hapus) db.resepDao().hapus(r.id)
        for (b in siap.simpan) {
            val item = (b.lama ?: ResepItem(
                id = idBaru(), outletId = produk.outletId, productId = produk.id, bahanId = b.bahanId,
                qtyPerPorsi = b.qtyPerPorsi, createdAt = t, updatedAt = t,
            )).copy(qtyPerPorsi = b.qtyPerPorsi, updatedAt = t, syncStatus = SyncStatus.PENDING)
            db.resepDao().upsert(item)
        }
        perbaruiHppDariResep(produk.id)
        val tersimpan = db.produkDao().ambil(produk.id)
            ?: throw IllegalStateException("Produk hilang setelah disimpan")
        HasilSimpanResep.Berhasil(tersimpan)
    }

    /** Ubah qty satu baris resep; qty ≤ 0 menghapus baris. */
    suspend fun ubahQtyResep(resepId: String, qtyPerPorsi: Double): HasilSimpan {
        val lama = db.resepDao().ambil(resepId)
            ?: return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (qtyPerPorsi <= 0) return hapusResep(resepId)
        val t = jam.sekarang()
        db.resepDao().upsert(lama.copy(qtyPerPorsi = qtyPerPorsi, updatedAt = t, syncStatus = SyncStatus.PENDING))
        perbaruiHppDariResep(lama.productId)
        return HasilSimpan.Berhasil
    }

    /** Hapus satu baris resep; HPP menu dihitung ulang (bila resep habis, HPP manual bertahan). */
    suspend fun hapusResep(resepId: String): HasilSimpan {
        val lama = db.resepDao().ambil(resepId)
            ?: return HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        db.resepDao().hapus(resepId)
        perbaruiHppDariResep(lama.productId)
        return HasilSimpan.Berhasil
    }

    /**
     * HPP 1 porsi menu = bahan (resep × harga bahan saat ini) + tenaga kerja + overhead
     * per porsi produk (Keputusan Owner 1), dengan rumus layar Hitung HPP
     * ([hitungHppPorsiProduk]). null bila produk tidak ada atau menu tidak punya resep
     * yang valid (pemanggil memakai HPP manual).
     */
    suspend fun hitungHpp(productId: String): Long? {
        val produk = db.produkDao().ambil(productId) ?: return null
        val resep = db.resepDao().ambilPerProduk(productId)
        if (resep.isEmpty()) return null
        val baris = resep.mapNotNull { r ->
            val bahan = db.bahanBakuDao().ambil(r.bahanId) ?: return@mapNotNull null
            BarisResep(r.qtyPerPorsi, bahan.hargaPerSatuan)
        }
        if (baris.isEmpty()) return null
        return hitungHppPorsiProduk(
            resepPerPorsi = baris,
            caraHitung = produk.caraHitungHpp,
            hasilBatchPorsi = produk.hasilBatchPorsi,
            biayaTenagaKerjaPorsi = produk.biayaTenagaKerja,
            biayaOverheadPorsi = overheadPorsi(produk),
        ).total
    }

    /**
     * Hitung ulang HPP semua menu ber-resep (sekali setelah pembaruan Keputusan Owner 1,
     * supaya HPP lama yang hanya bahan menjadi HPP lengkap). Aman diulang: produk yang
     * HPP-nya sudah benar dilewati oleh [perbaruiHppDariResep]. Satu transaksi.
     */
    suspend fun hitungUlangHppSemuaMenuBerResep() {
        db.withTransaction {
            for (productId in db.resepDao().semuaProdukBerResep()) {
                perbaruiHppDariResep(productId)
            }
        }
    }

    /**
     * Tulis HPP terhitung ke [Product.hpp] (beserta antrean sync produk). Tidak melakukan
     * apa pun bila menu tidak punya resep — HPP manual lama dipertahankan.
     */
    suspend fun perbaruiHppDariResep(productId: String) {
        val hpp = hitungHpp(productId) ?: return
        val produk = db.produkDao().ambil(productId) ?: return
        if (produk.hpp == hpp) return
        val t = jam.sekarang()
        val baru = produk.copy(hpp = hpp, updatedAt = t, syncStatus = SyncStatus.PENDING)
        db.produkDao().upsert(baru)
        db.syncDao().antrekan(PayloadSync.produk(baru, t))
    }
}
