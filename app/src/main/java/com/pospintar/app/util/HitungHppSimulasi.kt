package com.pospintar.app.util

/*
 * Simulasi Hitung HPP ala Kalkuliner (murni, tanpa Android/DB — dapat diuji di JVM).
 *
 * Dipakai layar Hitung HPP:
 * - Target penjualan: berapa porsi harus terjual per hari untuk mencapai target laba.
 * - Kebutuhan belanja: bahan yang harus dibeli untuk sejumlah porsi.
 * - Simulasi promo: harga + laba per porsi setelah diskon.
 *
 * Harga saran dari target margin/markup TIDAK di sini — pakai fungsi yang sudah ada
 * di HargaJual.kt (hargaDariMarkup / hargaDariMarginBersih), dibulatkan ke atas
 * ke kelipatan Rp500.
 */

/**
 * Berapa porsi harus terjual per hari untuk mencapai [targetLabaPerHari] dengan
 * [labaPerPorsi] per porsi; dibulatkan ke atas (9,2 porsi → 10 porsi).
 * 0 bila target atau laba tidak positif (target tidak bisa dicapai).
 */
fun porsiUntukTargetLaba(targetLabaPerHari: Long, labaPerPorsi: Long): Long {
    if (targetLabaPerHari <= 0 || labaPerPorsi <= 0) return 0
    return (targetLabaPerHari + labaPerPorsi - 1) / labaPerPorsi
}

/** Satu bahan untuk perhitungan kebutuhan belanja (dipetakan dari ResepDenganBahan di UI). */
data class BahanBelanjaInput(
    val nama: String,
    /** Jumlah satuan pakai untuk 1 porsi (mis. 120 gram). */
    val qtyPerPorsi: Double,
    /** 1 satuan beli = N satuan pakai (mis. 1 kg = 1000 gram); 1 bila sama. */
    val faktorKonversi: Double,
    /** Satuan beli (mis. "kg", "liter"). */
    val satuanBeli: String,
    /** Rupiah per 1 satuan pakai (mis. Rp60/gram). */
    val hargaPerSatuanPakai: Long,
)

/** Satu baris kebutuhan belanja: berapa yang harus dibeli + perkiraan biayanya. */
data class BarisBelanja(
    val nama: String,
    /** Jumlah dalam satuan beli (mis. 12 kg). */
    val jumlahBeli: Double,
    val satuanBeli: String,
    /** Perkiraan biaya = jumlahBeli × harga per satuan beli (Rupiah, dibulatkan). */
    val biaya: Long,
)

/**
 * Kebutuhan belanja untuk [porsi] porsi: tiap bahan dihitung jumlah belinya
 * (qty per porsi × porsi ÷ faktor konversi) dan perkiraan biayanya.
 * Baris dengan qty atau harga tidak valid diabaikan; porsi ≤ 0 → daftar kosong.
 */
fun kebutuhanBelanja(bahan: List<BahanBelanjaInput>, porsi: Double): List<BarisBelanja> {
    if (porsi <= 0 || !porsi.isFinite()) return emptyList()
    return bahan.filter { it.qtyPerPorsi > 0 && it.hargaPerSatuanPakai > 0 }.map { b ->
        val faktor = b.faktorKonversi.takeIf { it > 0 } ?: 1.0
        val jumlahBeli = b.qtyPerPorsi * porsi / faktor
        val biaya = bulatGenap(b.qtyPerPorsi * porsi * b.hargaPerSatuanPakai).coerceAtLeast(0)
        BarisBelanja(b.nama, jumlahBeli, b.satuanBeli, biaya)
    }
}

/** Total perkiraan biaya belanja dari [baris] kebutuhan belanja. */
fun totalBiayaBelanja(baris: List<BarisBelanja>): Long = baris.sumOf { it.biaya }

/**
 * Harga setelah diskon: [diskonPersen] dijepit ke 0–100 (di atas 100% → gratis).
 * Dibulatkan ke Rupiah penuh terdekat (setengah ke genap, seperti HPP).
 */
fun hargaSetelahDiskon(hargaJual: Long, diskonPersen: Double): Long {
    if (hargaJual <= 0) return 0
    if (!diskonPersen.isFinite()) return hargaJual
    val diskon = diskonPersen.coerceIn(0.0, 100.0)
    return bulatGenap(hargaJual.toDouble() * (1.0 - diskon / 100.0)).coerceAtLeast(0)
}

/** Laba per porsi setelah diskon; boleh negatif (rugi) — UI menampilkannya jelas. */
fun labaSetelahDiskon(hargaDiskon: Long, hpp: Long, biayaLain: Long = 0): Long =
    hargaDiskon - hpp - biayaLain
