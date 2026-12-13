package com.pospintar.app.util

import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.OmzetPerJam
import java.time.LocalDate

/**
 * Satu batang grafik Laporan.
 * [label] = teks pendek di bawah batang ("Min 13", "09.00"); [labelLengkap] = teks saat batang
 * diketuk ("Min, 13 Des 2026", "09.00–09.59"); [tampilLabel] false = label disembunyikan agar
 * tidak berdesakan (batang tetap digambar).
 */
data class TitikGrafik(val label: String, val labelLengkap: String, val nilai: Long, val tampilLabel: Boolean)

/**
 * Agregasi data grafik Laporan (omzet per hari dan per jam): murni, tanpa Android, diuji di JVM.
 *
 * - Hari/jam tanpa transaksi diisi 0 sehingga sumbu X selalu utuh (7/30 hari, jam operasional).
 * - Nama hari dan format jam ditulis di sini, bukan dari Locale, sama seperti [TanggalFormatter],
 *   agar hasilnya identik di semua perangkat dan di test.
 */
object DataGrafik {
    /** Urutan [java.time.DayOfWeek]: Senin = 1. */
    private val HARI_SINGKAT = arrayOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    /** Jam operasional bawaan grafik per jam (06.00–22.59); diperluas bila ada transaksi di luar itu. */
    const val JAM_BUKA = 6
    const val JAM_TUTUP = 22

    /** Pilihan rentang grafik omzet per hari. */
    val PILIHAN_HARI = listOf(7, 30)

    /** Label paling banyak di sumbu X agar tidak berdesakan di HP 360 dp. */
    private const val LABEL_MAKS = 7

    /**
     * [jumlahHari] hari terakhir sampai [hariIni] (inklusif), urut lama → baru. Tanggal dari
     * [data] yang sama dijumlahkan (gabungan beberapa outlet). Label tiap batang bila ≤ 7 hari;
     * lebih dari itu, label tiap beberapa hari dihitung mundur dari hari ini (hari ini selalu berlabel).
     */
    fun harian(data: List<OmzetHarian>, hariIni: LocalDate, jumlahHari: Int): List<TitikGrafik> {
        val n = jumlahHari.coerceAtLeast(1)
        val perTanggal = data.groupBy { it.tanggal }.mapValues { (_, l) -> l.sumOf { it.omzet } }
        val langkah = langkahLabel(n)
        return (0 until n).map { i ->
            val t = hariIni.minusDays((n - 1 - i).toLong())
            val hari = HARI_SINGKAT[t.dayOfWeek.value - 1]
            TitikGrafik(
                label = "$hari ${t.dayOfMonth}",
                labelLengkap = "$hari, ${TanggalFormatter.tanggal(t)}",
                nilai = perTanggal[t.toString()] ?: 0L,
                tampilLabel = (n - 1 - i) % langkah == 0,
            )
        }
    }

    /**
     * Omzet per jam: jam [jamBuka]..[jamTutup], diperluas bila ada omzet di luar rentang itu
     * (dibatasi 00–23). Label tiap 3 jam dari jam pertama ("06.00", "09.00", ...).
     */
    fun perJam(data: List<OmzetPerJam>, jamBuka: Int = JAM_BUKA, jamTutup: Int = JAM_TUTUP): List<TitikGrafik> {
        val perJam = data.filter { it.jam in 0..23 }.groupBy { it.jam }.mapValues { (_, l) -> l.sumOf { it.omzet } }
        val adaOmzet = perJam.filterValues { it != 0L }.keys
        val awal = minOf(jamBuka.coerceIn(0, 23), adaOmzet.minOrNull() ?: 23)
        val akhir = maxOf(jamTutup.coerceIn(0, 23), adaOmzet.maxOrNull() ?: 0).coerceAtLeast(awal)
        return (awal..akhir).map { j ->
            TitikGrafik(
                label = "${dua(j)}.00",
                labelLengkap = "${dua(j)}.00–${dua(j)}.59",
                nilai = perJam[j] ?: 0L,
                tampilLabel = (j - awal) % 3 == 0,
            )
        }
    }

    /**
     * Garis bantu sumbu Y: 0 sampai batas atas "bulat" (1/2/2,5/5 × 10^k per langkah), 3–4 garis
     * selain 0. Batas atas ≥ [maks] sehingga batang tertinggi tidak melewati grafik.
     */
    fun skalaY(maks: Long): List<Long> {
        if (maks <= 0) return listOf(0L)
        val kasar = (maks + 2) / 3 // 3 interval
        val langkah = langkahBulat(kasar)
        val jumlah = ((maks + langkah - 1) / langkah).coerceAtLeast(1)
        return (0..jumlah).map { it * langkah }
    }

    /** Indeks batang tertinggi (pertama bila seri); null bila semua 0 (grafik kosong). */
    fun indeksTertinggi(titik: List<TitikGrafik>): Int? {
        val maks = titik.maxOfOrNull { it.nilai } ?: return null
        if (maks <= 0) return null
        return titik.indexOfFirst { it.nilai == maks }
    }

    /** true bila tidak ada omzet sama sekali → tampilkan "Belum ada transaksi". */
    fun kosong(titik: List<TitikGrafik>): Boolean = titik.none { it.nilai > 0 }

    private fun langkahLabel(n: Int): Int = if (n <= LABEL_MAKS) 1 else (n + LABEL_MAKS - 1) / LABEL_MAKS

    /** Pembulatan ke atas langkah ke 1, 2, 2,5, 5 × 10^k. */
    private fun langkahBulat(nilai: Long): Long {
        var pangkat = 1L
        while (pangkat * 10 <= nilai) pangkat *= 10
        for (pengali in longArrayOf(10, 20, 25, 50, 100)) {
            val calon = pangkat * pengali / 10
            if (calon >= nilai) return calon.coerceAtLeast(1)
        }
        return pangkat * 10
    }

    private fun dua(n: Int) = n.toString().padStart(2, '0')
}
