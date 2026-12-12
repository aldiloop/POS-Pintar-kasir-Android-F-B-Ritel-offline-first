package com.pospintar.app.util

import com.pospintar.app.data.CaraHitungHpp
import com.pospintar.app.data.Product
import java.math.BigDecimal
import java.math.RoundingMode

/*
 * Hitung HPP menu dari resep bahan baku (murni, tanpa Android/DB — dapat diuji di JVM).
 *
 * HPP = Σ (qtyPerPorsi × hargaPerSatuan), dibulatkan ke Rupiah penuh terdekat.
 * Baris dengan qty atau harga tidak positif diabaikan; resep kosong → HPP 0
 * (pemanggil memakai HPP manual bila resep kosong).
 */

/** Bulatkan ke Rupiah penuh terdekat, setengah ke genap (banker's rounding). */
fun bulatGenap(x: Double): Long =
    BigDecimal.valueOf(x).setScale(0, RoundingMode.HALF_EVEN).toLong()

/** Satu baris resep untuk perhitungan HPP. */
data class BarisResep(
    /** Jumlah satuan bahan untuk 1 porsi (boleh pecahan, mis. 0,15). */
    val qtyPerPorsi: Double,
    /** Rupiah per 1 satuan bahan. */
    val hargaPerSatuan: Long,
)

/**
 * Harga rata-rata tertimbang (Average) per satuan pakai setelah pembelian bahan.
 *
 * hargaBaru = (stokLama × hargaLama + qtyBaru × hargaBaruPerSatuan) / (stokLama + qtyBaru),
 * dibulatkan ke Rupiah terdekat. Stok lama 0 → harga beli baru dipakai langsung;
 * qty beli 0/negatif → harga lama tidak berubah. FIFO sengaja tidak dipakai:
 * rata-rata tertimbang membuat HPP tidak loncat-loncat saat harga pasar berubah.
 */
fun hitungHargaRataRata(
    stokLama: Double,
    hargaLama: Long,
    qtyBaru: Double,
    hargaBaruPerSatuan: Double,
): Long {
    if (qtyBaru <= 0) return hargaLama.coerceAtLeast(0)
    if (stokLama <= 0) return bulatGenap(hargaBaruPerSatuan).coerceAtLeast(0)
    val penyebut = stokLama + qtyBaru
    if (penyebut <= 0) return hargaLama.coerceAtLeast(0)
    val total = stokLama * hargaLama.toDouble() + qtyBaru * hargaBaruPerSatuan
    // Pembulatan setengah ke genap (banker's rounding), sesuai HargaRataRataTest.
    return bulatGenap(total / penyebut).coerceAtLeast(0)
}

/** Food cost % = HPP / omzet × 100; null bila belum ada omzet di periode itu. */
fun hitungFoodCostPersen(omzet: Long, hpp: Long): Double? {
    if (omzet <= 0) return null
    return hpp.toDouble() / omzet.toDouble() * 100.0
}

/** Status food cost terhadap target 30%: ≤ 30% aman, 30–35% waspada, > 35% terlalu tinggi. */
enum class StatusFoodCost { AMAN, WASPADA, TERLALU_TINGGI }

fun statusFoodCost(persen: Double): StatusFoodCost = when {
    persen <= 30.0 -> StatusFoodCost.AMAN
    persen <= 35.0 -> StatusFoodCost.WASPADA
    else -> StatusFoodCost.TERLALU_TINGGI
}

/**
 * Format persen 1 desimal dengan koma ("27,5%", "30%"). Nol di belakang koma dibuang.
 */
fun formatPersen(nilai: Double): String {
    if (!nilai.isFinite()) return "0%"
    val dibulatkan = kotlin.math.round(nilai * 10) / 10.0
    val teks = if (dibulatkan == kotlin.math.floor(dibulatkan)) {
        dibulatkan.toLong().toString()
    } else {
        dibulatkan.toString().replace('.', ',')
    }
    return "$teks%"
}
/** HPP 1 porsi menu dari daftar baris resep; 0 bila resep kosong/tidak valid. */
fun hitungHppMenu(baris: List<BarisResep>): Long {
    val total = baris
        .filter { it.qtyPerPorsi > 0 && it.hargaPerSatuan > 0 }
        .sumOf { it.qtyPerPorsi * it.hargaPerSatuan }
    if (total <= 0) return 0
    return bulatGenap(total).coerceAtLeast(0)
}

/**
 * HPP per porsi dari total biaya 1x masak dibagi jumlah porsi yang dihasilkan
 * (cara hitung PER_BATCH: mis. soto 1 panci Rp150.000 jadi 20 porsi → Rp7.500).
 * 0 bila total tidak positif atau porsi ≤ 0 (aman: tidak pernah bagi nol).
 * Pembulatan setengah ke genap, seperti HPP lainnya.
 */
fun hitungHppPerPorsiBatch(totalBiayaBatch: Long, hasilPorsi: Long): Long {
    if (totalBiayaBatch <= 0 || hasilPorsi <= 0) return 0
    return bulatGenap(totalBiayaBatch.toDouble() / hasilPorsi.toDouble()).coerceAtLeast(0)
}

/**
 * HPP total 1 porsi = biaya bahan baku + biaya tenaga kerja + biaya overhead.
 * Semua komponen dijepit ke ≥ 0 (nilai negatif dari input lama diabaikan);
 * hasil 0 bila ketiganya 0. Sejak Keputusan Owner 1, [Product.hpp] menu ber-resep
 * juga memakai rumus ini (lewat [hitungHppPorsiProduk]), sama dengan layar Hitung HPP.
 */
fun hitungHppTotal(biayaBahan: Long, biayaTenagaKerja: Long, biayaOverhead: Long): Long =
    (biayaBahan.coerceAtLeast(0) + biayaTenagaKerja.coerceAtLeast(0) + biayaOverhead.coerceAtLeast(0))
        .coerceAtLeast(0)

/** Rincian HPP 1 porsi; [total] = bahan + tenaga kerja + overhead (= "HPP per porsi" di layar). */
data class RincianHppPorsi(val bahan: Long, val tenagaKerja: Long, val overhead: Long) {
    val total: Long get() = hitungHppTotal(bahan, tenagaKerja, overhead)
}

/**
 * Rumus HPP per porsi layar Hitung HPP (satu-satunya sumber, Keputusan Owner 1).
 * [barisProduksi] = jumlah bahan untuk SELURUH produksi; [totalTenagaKerja] dan
 * [totalOverhead] juga total untuk seluruh produksi. Tiap komponen dibagi
 * [jumlahProduksi] (minimal 1) dengan [hitungHppPerPorsiBatch].
 */
fun hitungRincianHppPorsi(
    barisProduksi: List<BarisResep>,
    jumlahProduksi: Int,
    totalTenagaKerja: Long,
    totalOverhead: Long,
): RincianHppPorsi {
    val n = jumlahProduksi.coerceAtLeast(1).toLong()
    return RincianHppPorsi(
        bahan = hitungHppPerPorsiBatch(hitungHppMenu(barisProduksi), n),
        tenagaKerja = hitungHppPerPorsiBatch(totalTenagaKerja, n),
        overhead = hitungHppPerPorsiBatch(totalOverhead, n),
    )
}

/**
 * HPP per porsi dari data produk yang tersimpan (resep per porsi + biaya per porsi),
 * dipakai repository dan form produk. Data dikembalikan ke bentuk "seluruh produksi"
 * seperti saat layar Hitung HPP menyimpannya (qty × jumlah, biaya × jumlah), lalu
 * dihitung dengan [hitungRincianHppPorsi] supaya hasilnya sama dengan layar.
 * Jumlah = [hasilBatchPorsi] (minimal 1) bila PER_BATCH, selain itu 1.
 */
fun hitungHppPorsiProduk(
    resepPerPorsi: List<BarisResep>,
    caraHitung: CaraHitungHpp,
    hasilBatchPorsi: Int,
    biayaTenagaKerjaPorsi: Long,
    biayaOverheadPorsi: Long,
): RincianHppPorsi {
    val jumlah = if (caraHitung == CaraHitungHpp.PER_BATCH) hasilBatchPorsi.coerceAtLeast(1) else 1
    return hitungRincianHppPorsi(
        barisProduksi = resepPerPorsi.map { it.copy(qtyPerPorsi = it.qtyPerPorsi * jumlah) },
        jumlahProduksi = jumlah,
        totalTenagaKerja = biayaTenagaKerjaPorsi.coerceAtLeast(0) * jumlah,
        totalOverhead = biayaOverheadPorsi.coerceAtLeast(0) * jumlah,
    )
}

/**
 * Overhead per porsi produk: [Product.biayaOverhead] (kanonik sejak v5), atau
 * [Product.biayaLain] untuk data lama yang belum punya overhead. Sama dengan
 * HitungHppViewModel.muatDraft.
 */
fun overheadPorsi(produk: Product): Long =
    produk.biayaOverhead.takeIf { it > 0 } ?: produk.biayaLain.coerceAtLeast(0)

/**
 * Parse jumlah pecahan dari input pengguna ("0,15", "120", "120.5") menjadi Double;
 * null bila kosong/tidak valid/≤ 0. Koma desimal Indonesia diterima.
 */
fun parseJumlahDesimal(teks: String): Double? {
    val bersih = teks.trim().replace(',', '.')
    if (bersih.isEmpty()) return null
    val nilai = bersih.toDoubleOrNull() ?: return null
    if (!nilai.isFinite() || nilai <= 0) return null
    return nilai
}

/**
 * Format jumlah pecahan untuk tampil ("120", "0,15", "2,5"). Maksimal 3 desimal,
 * nol di belakang koma dibuang, koma sebagai pemisah desimal.
 */
fun formatJumlah(nilai: Double): String {
    if (!nilai.isFinite()) return "0"
    val dibulatkan = kotlin.math.round(nilai * 1000) / 1000.0
    val teks = dibulatkan.toString()
    if ('.' !in teks) return teks
    return teks.trimEnd('0').trimEnd('.').replace('.', ',')
}
