package com.pospintar.app.util

import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.ResepItem

/*
 * Rencana ganti resep menu (murni, tanpa Android/DB — dapat diuji di JVM).
 *
 * Dipakai "Simpan ke produk" di layar HPP & Bahan Baku: SELURUH draft divalidasi
 * dulu sebelum ada yang ditulis. Satu bahan tidak valid = seluruh simpan ditolak,
 * sehingga produk dan resep tidak pernah tersimpan setengah.
 */

/**
 * Apakah HPP menu pemakai bahan perlu dihitung ulang setelah bahan [lama] diubah jadi [baru].
 * HPP resep = Σ qtyPerPorsi × hargaPerSatuan (lihat hitungHppMenu), jadi hanya perubahan
 * [BahanBaku.hargaPerSatuan] yang mengubah HPP; faktor konversi, nama, stok tidak.
 * Bahan baru ([lama] null) belum dipakai resep mana pun.
 */
fun perluHitungUlangHpp(lama: BahanBaku?, baru: BahanBaku): Boolean =
    lama != null && lama.hargaPerSatuan != baru.hargaPerSatuan

/** Alasan draft resep ditolak. */
enum class AlasanTolakResep {
    /** Draft tidak berisi bahan. */
    RESEP_KOSONG,
    /** Jumlah per porsi ≤ 0, NaN, atau tak hingga. */
    QTY_TIDAK_VALID,
    /** Bahan tidak ada di database. */
    BAHAN_TIDAK_DITEMUKAN,
    /** Bahan sudah dihapus (deletedAt terisi). */
    BAHAN_DIHAPUS,
    /** Bahan milik outlet lain. */
    BAHAN_OUTLET_LAIN,
    /** Bahan nonaktif dan belum ada di resep lama (bahan nonaktif tidak boleh ditambahkan baru). */
    BAHAN_NONAKTIF,
}

/** Satu baris resep yang perlu ditulis; [lama] null = baris baru. */
data class BarisRencanaResep(val bahanId: String, val qtyPerPorsi: Double, val lama: ResepItem?)

sealed interface RencanaResep {
    /** Draft valid: [hapus] baris lama yang tidak ada di draft, [simpan] baris baru/berubah. */
    data class Siap(val hapus: List<ResepItem>, val simpan: List<BarisRencanaResep>) : RencanaResep

    /** Draft ditolak; [bahanId] bahan penyebabnya (null bila draft kosong). */
    data class Ditolak(val alasan: AlasanTolakResep, val bahanId: String?) : RencanaResep
}

/**
 * Susun rencana ganti resep menu [outletId] dari [resepLama] ke [qtyPerPorsi]
 * (bahanId → jumlah per porsi). [cariBahan] mengembalikan bahan menurut id
 * (null = tidak ada).
 *
 * Bahan yang SUDAH ada di resep lama boleh tetap dipakai walau kini nonaktif
 * (nonaktifkan hanya menyembunyikan dari pemilih resep; resep lama tetap jalan).
 * Bahan nonaktif yang baru ditambahkan, bahan terhapus, tidak ditemukan, atau
 * milik outlet lain ditolak. Baris yang qty-nya sama dengan resep lama tidak
 * ditulis ulang. Bila resep lama memuat beberapa baris untuk bahan yang sama,
 * hanya satu yang dipertahankan; sisanya masuk [RencanaResep.Siap.hapus].
 */
fun rencanakanResep(
    resepLama: List<ResepItem>,
    qtyPerPorsi: Map<String, Double>,
    outletId: String,
    cariBahan: (String) -> BahanBaku?,
): RencanaResep {
    if (qtyPerPorsi.isEmpty()) return RencanaResep.Ditolak(AlasanTolakResep.RESEP_KOSONG, null)
    val lamaPerBahan = resepLama.associateBy { it.bahanId }
    val simpan = ArrayList<BarisRencanaResep>()
    for ((bahanId, qty) in qtyPerPorsi) {
        if (!qty.isFinite() || qty <= 0) return RencanaResep.Ditolak(AlasanTolakResep.QTY_TIDAK_VALID, bahanId)
        val bahan = cariBahan(bahanId)
            ?: return RencanaResep.Ditolak(AlasanTolakResep.BAHAN_TIDAK_DITEMUKAN, bahanId)
        if (bahan.deletedAt != null) return RencanaResep.Ditolak(AlasanTolakResep.BAHAN_DIHAPUS, bahanId)
        if (bahan.outletId != outletId) return RencanaResep.Ditolak(AlasanTolakResep.BAHAN_OUTLET_LAIN, bahanId)
        val lama = lamaPerBahan[bahanId]
        if (!bahan.aktif && lama == null) return RencanaResep.Ditolak(AlasanTolakResep.BAHAN_NONAKTIF, bahanId)
        if (lama == null || lama.qtyPerPorsi != qty) simpan += BarisRencanaResep(bahanId, qty, lama)
    }
    // Baris ganda untuk bahan yang sama (data lama) ikut dihapus; satu baris per bahan dipertahankan.
    val hapus = resepLama.filter { it.bahanId !in qtyPerPorsi || lamaPerBahan[it.bahanId]?.id != it.id }
    return RencanaResep.Siap(hapus = hapus, simpan = simpan)
}
