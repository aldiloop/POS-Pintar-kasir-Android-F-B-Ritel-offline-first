package com.pospintar.app.data.repository

import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.ResepItem
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.util.Jam
import com.pospintar.app.util.hitungHppMenu
import com.pospintar.app.util.BarisResep
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.flow.Flow

/**
 * Bahan baku & resep menu (HPP otomatis).
 *
 * - CRUD bahan baku; nonaktifkan hanya menyembunyikan dari pemilih resep — resep lama
 *   tetap memakai harga terakhir bahan tersebut.
 * - Resep per menu: tambah (bila bahan sudah ada di resep, qty ditimpa), ubah qty, hapus.
 * - Setiap perubahan resep memanggil [perbaruiHppDariResep]: [Product.hpp] di-update ke
 *   HPP terhitung, sehingga laporan laba dan hppSnapshot penjualan otomatis memakai
 *   HPP resep. Menu tanpa resep tidak disentuh (HPP manual tetap berlaku).
 * - Bahan/resep belum disinkronkan (hanya lokal di HP ini); syncStatus tetap ditulis
 *   PENDING mengikuti pola entity lain.
 */
class BahanBakuRepository(
    private val db: AppDatabase,
    private val jam: Jam = Jam.SISTEM,
) {
    fun observeBahan(outletId: String): Flow<List<BahanBaku>> = db.bahanBakuDao().observeSemua(outletId)

    fun observeBahanAktif(outletId: String): Flow<List<BahanBaku>> = db.bahanBakuDao().observeAktif(outletId)

    fun observeResep(productId: String): Flow<List<ResepItem>> = db.resepDao().observePerProduk(productId)

    suspend fun ambilBahan(id: String): BahanBaku? = db.bahanBakuDao().ambil(id)

    suspend fun ambilResep(productId: String): List<ResepItem> = db.resepDao().ambilPerProduk(productId)

    /** Simpan bahan baru atau ubah yang sudah ada. */
    suspend fun simpanBahan(bahan: BahanBaku): HasilSimpan {
        if (bahan.nama.isBlank()) return HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG)
        if (bahan.hargaPerSatuan < 0 || bahan.stok < 0 || bahan.stokMinimum < 0) {
            return HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        val t = jam.sekarang()
        db.bahanBakuDao().upsert(
            bahan.copy(nama = bahan.nama.trim(), satuan = bahan.satuan.trim(), updatedAt = t, syncStatus = SyncStatus.PENDING)
        )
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
     * HPP terhitung 1 porsi menu dari resep + harga bahan saat ini; null bila menu
     * tidak punya resep (pemanggil memakai HPP manual).
     */
    suspend fun hitungHpp(productId: String): Long? {
        val resep = db.resepDao().ambilPerProduk(productId)
        if (resep.isEmpty()) return null
        val baris = resep.mapNotNull { r ->
            val bahan = db.bahanBakuDao().ambil(r.bahanId) ?: return@mapNotNull null
            BarisResep(r.qtyPerPorsi, bahan.hargaPerSatuan)
        }
        if (baris.isEmpty()) return null
        return hitungHppMenu(baris)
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
