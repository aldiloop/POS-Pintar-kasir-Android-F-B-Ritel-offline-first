package com.pospintar.app.util

/*
 * Kalkulator Harga Jual (murni, tanpa Android/DB — dapat diuji di JVM).
 *
 * Definisi yang dipakai di seluruh aplikasi (juga tampil di UI form produk):
 * - Markup % = (hargaJual − HPP) / HPP × 100%
 * - Margin kotor % = (hargaJual − HPP) / hargaJual × 100%
 * - Margin bersih % = (hargaJual − HPP − biayaLain) / hargaJual × 100%
 *   (biayaLain = biaya lain per porsi: gas, kemasan, listrik, dsb.)
 * - Laba per pcs = hargaJual − HPP − biayaLain
 *
 * Harga saran dibulatkan KE ATAS ke kelipatan Rp500 terdekat (ramah tunai).
 * Pembulatan tengah (x,5) memakai setengah ke genap (bulatGenap),
 * konsisten dengan pembulatan HPP di [hitungHargaRataRata].
 */

/** Bulatkan harga ke atas ke kelipatan Rp500 terdekat; 0 bila harga ≤ 0. */
fun bulatkanKe500Naik(harga: Long): Long {
    if (harga <= 0) return 0
    return ((harga + 499) / 500) * 500
}

/** Markup % dari HPP dan harga jual; null bila HPP atau harga tidak positif. */
fun markupDariHarga(hpp: Long, hargaJual: Long): Double? {
    if (hpp <= 0 || hargaJual <= 0) return null
    return (hargaJual - hpp).toDouble() / hpp.toDouble() * 100.0
}

/** Margin kotor % dari HPP dan harga jual; null bila harga tidak positif. */
fun marginKotorDariHarga(hpp: Long, hargaJual: Long): Double? {
    if (hargaJual <= 0) return null
    return (hargaJual - hpp).toDouble() / hargaJual.toDouble() * 100.0
}

/** Margin bersih % dari HPP, harga jual, dan biaya lain per porsi; null bila harga tidak positif. */
fun marginBersihDariHarga(hpp: Long, hargaJual: Long, biayaLain: Long = 0): Double? {
    if (hargaJual <= 0) return null
    return (hargaJual - hpp - biayaLain).toDouble() / hargaJual.toDouble() * 100.0
}

/** Laba per pcs = harga jual − HPP − biaya lain (boleh negatif bila harga di bawah modal). */
fun labaPerPcs(hpp: Long, hargaJual: Long, biayaLain: Long = 0): Long =
    hargaJual - hpp - biayaLain

/**
 * Harga jual saran dari HPP + target markup %, dibulatkan ke atas ke Rp500.
 * 0 bila HPP tidak positif atau markup negatif.
 */
fun hargaDariMarkup(hpp: Long, markupPersen: Double): Long {
    if (hpp <= 0 || markupPersen < 0 || !markupPersen.isFinite()) return 0
    val mentah = hpp.toDouble() * (1.0 + markupPersen / 100.0)
    if (!mentah.isFinite() || mentah <= 0) return 0
    // bulatGenap dulu untuk membersihkan noise floating-point (mis. 19000.000000000004),
    // baru bulatkan ke atas ke kelipatan 500.
    return bulatkanKe500Naik(bulatGenap(mentah))
}

/**
 * Harga jual saran dari HPP + biaya lain + target margin bersih %,
 * dibulatkan ke atas ke Rp500. Rumus: harga = (HPP + biayaLain) / (1 − margin/100).
 * 0 bila margin tidak masuk akal (< 0 atau ≥ 100) atau modal tidak positif.
 */
fun hargaDariMarginBersih(hpp: Long, biayaLain: Long, marginPersen: Double): Long {
    if (marginPersen < 0 || marginPersen >= 100 || !marginPersen.isFinite()) return 0
    val modal = hpp + biayaLain
    if (modal <= 0) return 0
    val mentah = modal.toDouble() / (1.0 - marginPersen / 100.0)
    if (!mentah.isFinite() || mentah <= 0) return 0
    return bulatkanKe500Naik(bulatGenap(mentah))
}

/** Bulatkan harga ke atas ke kelipatan [kelipatan] (mis. 100, 500, 1000); 0 bila harga ≤ 0. */
fun bulatkanKeAtas(harga: Long, kelipatan: Long): Long {
    if (harga <= 0) return 0
    if (kelipatan <= 1) return harga
    return ((harga + kelipatan - 1) / kelipatan) * kelipatan
}

/**
 * Harga jual dari modal per porsi + target untung %, dibulatkan ke atas ke [kelipatan].
 * [dariHargaJual] true = margin (untung % dari harga jual: harga = modal ÷ (1 − %));
 * false = markup (untung % dari modal: harga = modal × (1 + %)).
 * 0 bila modal ≤ 0, persen negatif, atau margin ≥ 100%.
 */
fun hargaDariTargetUntung(modal: Long, persen: Double, dariHargaJual: Boolean, kelipatan: Long): Long {
    if (modal <= 0 || persen < 0 || !persen.isFinite()) return 0
    if (dariHargaJual && persen >= 100) return 0
    val mentah = if (dariHargaJual) modal.toDouble() / (1.0 - persen / 100.0)
    else modal.toDouble() * (1.0 + persen / 100.0)
    if (!mentah.isFinite() || mentah <= 0) return 0
    return bulatkanKeAtas(bulatGenap(mentah), kelipatan)
}
