package com.pospintar.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Format tanggal Indonesia (R3-AC3), contoh `4 Des 2024, 14.05`.
 *
 * Waktu disimpan sebagai epoch millis dan ditampilkan di zona waktu perangkat.
 * Nama bulan ditulis di sini (bukan dari Locale) agar hasil identik di semua perangkat
 * dan di unit test JVM; ini format data, bukan teks UI.
 */
object TanggalFormatter {

    private val BULAN_SINGKAT = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
    )

    private val BULAN_PANJANG = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember",
    )

    private fun zdt(epochMillis: Long, zona: ZoneId): ZonedDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zona)

    /** `4 Des 2024, 14.05` */
    fun tanggalJam(epochMillis: Long, zona: ZoneId = ZoneId.systemDefault()): String {
        val w = zdt(epochMillis, zona)
        return "${tanggal(w.toLocalDate())}, ${dua(w.hour)}.${dua(w.minute)}"
    }

    /** `4 Des 2024` */
    fun tanggal(epochMillis: Long, zona: ZoneId = ZoneId.systemDefault()): String =
        tanggal(zdt(epochMillis, zona).toLocalDate())

    fun tanggal(t: LocalDate): String = "${t.dayOfMonth} ${BULAN_SINGKAT[t.monthValue - 1]} ${t.year}"

    /** `4 Desember 2024` */
    fun tanggalPanjang(t: LocalDate): String =
        "${t.dayOfMonth} ${BULAN_PANJANG[t.monthValue - 1]} ${t.year}"

    /** `14.05` */
    fun jam(epochMillis: Long, zona: ZoneId = ZoneId.systemDefault()): String {
        val w = zdt(epochMillis, zona)
        return "${dua(w.hour)}.${dua(w.minute)}"
    }

    /** `20241204` — dipakai nomor struk dan nama file. */
    fun yyyymmdd(t: LocalDate): String =
        "${t.year.toString().padStart(4, '0')}${dua(t.monthValue)}${dua(t.dayOfMonth)}"

    /** `20241204-1405` — dipakai nama file backup (T4A). */
    fun yyyymmddHHmm(epochMillis: Long, zona: ZoneId = ZoneId.systemDefault()): String {
        val w = zdt(epochMillis, zona)
        return "${yyyymmdd(w.toLocalDate())}-${dua(w.hour)}${dua(w.minute)}"
    }

    /** Tanggal lokal dari epoch millis di zona perangkat. */
    fun keTanggalLokal(epochMillis: Long, zona: ZoneId = ZoneId.systemDefault()): LocalDate =
        zdt(epochMillis, zona).toLocalDate()

    private fun dua(n: Int) = n.toString().padStart(2, '0')
}
