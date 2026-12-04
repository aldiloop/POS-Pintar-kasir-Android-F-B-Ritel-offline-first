package com.pospintar.app.util

import kotlin.math.roundToLong

/*
 * Hitung HPP menu dari resep bahan baku (murni, tanpa Android/DB — dapat diuji di JVM).
 *
 * HPP = Σ (qtyPerPorsi × hargaPerSatuan), dibulatkan ke Rupiah penuh terdekat.
 * Baris dengan qty atau harga tidak positif diabaikan; resep kosong → HPP 0
 * (pemanggil memakai HPP manual bila resep kosong).
 */

/** Satu baris resep untuk perhitungan HPP. */
data class BarisResep(
    /** Jumlah satuan bahan untuk 1 porsi (boleh pecahan, mis. 0,15). */
    val qtyPerPorsi: Double,
    /** Rupiah per 1 satuan bahan. */
    val hargaPerSatuan: Long,
)

/** HPP 1 porsi menu dari daftar baris resep; 0 bila resep kosong/tidak valid. */
fun hitungHppMenu(baris: List<BarisResep>): Long {
    val total = baris
        .filter { it.qtyPerPorsi > 0 && it.hargaPerSatuan > 0 }
        .sumOf { it.qtyPerPorsi * it.hargaPerSatuan }
    if (total <= 0) return 0
    return total.roundToLong().coerceAtLeast(0)
}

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
