package com.pospintar.app.util

import kotlin.math.abs

/**
 * Format Rupiah (R3-AC2, R24-AC3). Uang selalu Long dalam Rupiah penuh, tanpa desimal.
 *
 * Contoh: `format(12500)` → `Rp12.500`; `ringkas(1_200_000)` → `1,2 jt`.
 * Implementasi tanpa Locale agar hasil sama di semua perangkat dan di unit test JVM.
 */
object RupiahFormatter {

    /** `Rp12.500`, `-Rp5.000`, `Rp0`. */
    fun format(nilai: Long): String {
        val tanda = if (nilai < 0) "-" else ""
        return "${tanda}Rp${kelompokkanRibuan(nilai)}"
    }

    /** Angka saja dengan pemisah titik, contoh `12.500` (tanpa "Rp"). */
    fun angka(nilai: Long): String {
        val tanda = if (nilai < 0) "-" else ""
        return tanda + kelompokkanRibuan(nilai)
    }

    /**
     * Format ringkas untuk label grafik: `500`, `12,5 rb`, `1,2 jt`, `3 M`, `1,5 T`.
     * Satu angka desimal (dibulatkan setengah ke atas), ",0" dihilangkan.
     */
    fun ringkas(nilai: Long): String {
        val tanda = if (nilai < 0) "-" else ""
        val mutlak = if (nilai == Long.MIN_VALUE) Long.MAX_VALUE else abs(nilai)
        if (mutlak < 1_000) return tanda + mutlak.toString()

        var indeks = SATUAN.indexOfLast { mutlak >= it.first }
        // nilai dalam persepuluhan satuan, dibulatkan
        var persepuluhan = bagiBulat(mutlak, SATUAN[indeks].first / 10)
        if (persepuluhan >= 10_000 && indeks < SATUAN.lastIndex) {
            // contoh 999.950 → "1.000 rb" seharusnya "1 jt"
            indeks += 1
            persepuluhan = bagiBulat(mutlak, SATUAN[indeks].first / 10)
        }
        val bulat = persepuluhan / 10
        val desimal = persepuluhan % 10
        val teks = if (desimal == 0L) kelompokkanRibuan(bulat) else "${kelompokkanRibuan(bulat)},$desimal"
        return "$tanda$teks ${SATUAN[indeks].second}"
    }

    private val SATUAN = listOf(
        1_000L to "rb",
        1_000_000L to "jt",
        1_000_000_000L to "M",
        1_000_000_000_000L to "T",
    )

    private fun bagiBulat(a: Long, b: Long): Long = (a + b / 2) / b

    private fun kelompokkanRibuan(nilai: Long): String {
        val digit = if (nilai == Long.MIN_VALUE) "9223372036854775808" else abs(nilai).toString()
        val sb = StringBuilder(digit.length + digit.length / 3)
        val awal = digit.length % 3
        for ((i, c) in digit.withIndex()) {
            if (i > 0 && (i - awal) % 3 == 0) sb.append('.')
            sb.append(c)
        }
        return sb.toString()
    }

    /**
     * Parse input pengguna ("12.500", "Rp 12.500", "12500") menjadi Long; null bila tidak valid.
     */
    fun parse(teks: String): Long? {
        val bersih = teks.replace("Rp", "", ignoreCase = true).replace(".", "").replace(" ", "").trim()
        if (bersih.isEmpty()) return null
        return bersih.toLongOrNull()
    }
}
