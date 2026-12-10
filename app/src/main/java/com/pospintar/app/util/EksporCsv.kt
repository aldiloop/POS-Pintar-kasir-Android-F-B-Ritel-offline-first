package com.pospintar.app.util

import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.ProdukTerlaris
import com.pospintar.app.data.repository.ArusKas
import com.pospintar.app.data.repository.RingkasanLaporan

/**
 * Ekspor laporan ke CSV (T16.5, R22-AC4/R23-AC3/R24-AC3): file teks biasa yang bisa dibuka
 * di spreadsheet. **Peringatan: file CSV tidak terenkripsi** — jangan dibagikan sembarangan;
 * layar laporan menampilkan peringatan itu sebelum ekspor.
 *
 * Format: UTF-8 dengan BOM agar Excel Indonesia membaca huruf Indonesia dengan benar,
 * pemisah `;` (sesuai locale Indonesia), angka rupiah tanpa pemisah ribuan agar tidak
 * bentrok dengan pemisah kolom.
 */
object EksporCsv {

    /** Isi CSV ringkasan + arus kas + produk terlaris + omzet harian satu periode. */
    fun laporan(
        judulPeriode: String,
        ringkasan: RingkasanLaporan,
        arusKas: ArusKas,
        topProduk: List<ProdukTerlaris>,
        omzetHarian: List<OmzetHarian>,
    ): String = buildString {
        append('\uFEFF')
        appendLine("POS Pintar - Laporan $judulPeriode")
        appendLine()
        appendLine("Ringkasan")
        appendLine("Omzet;${ringkasan.omzet}")
        appendLine("Laba kotor;${ringkasan.labaKotor}")
        appendLine("Laba bersih;${ringkasan.labaBersih}")
        appendLine("Jumlah transaksi;${ringkasan.jumlahTransaksi}")
        // R45: hanya ditulis bila ada, agar CSV toko tanpa pajak tidak berubah.
        if (ringkasan.service != 0L) appendLine("Service charge (termasuk omzet);${ringkasan.service}")
        if (ringkasan.pajak != 0L) appendLine("Pajak terkumpul (di luar omzet);${ringkasan.pajak}")
        appendLine()
        appendLine("Arus kas")
        appendLine("Metode;Kas masuk")
        for (baris in arusKas.perMetode) {
            appendLine("${baris.metode.name};${baris.total}")
        }
        appendLine("Total masuk;${arusKas.totalMasuk}")
        appendLine("Total keluar;${arusKas.totalKeluar}")
        appendLine("Kas bersih;${arusKas.bersih}")
        appendLine()
        appendLine("Produk terlaris")
        appendLine("Produk;Qty terjual;Omzet")
        for (p in topProduk) {
            appendLine("${csv(p.nama)};${p.qty};${p.omzet}")
        }
        appendLine()
        appendLine("Omzet per hari")
        appendLine("Tanggal;Omzet")
        for (h in omzetHarian) {
            appendLine("${h.tanggal};${h.omzet}")
        }
    }

    /** Angka/nomor telepon biasa, contoh "+6281234", "-5000", "0812 3456-789". */
    private val polaAngka = Regex("^[+-]?[0-9][0-9 .\\-]*$")

    /**
     * Satu sel CSV: dibungkus tanda petik bila mengandung pemisah/petik/baris baru.
     *
     * Cegah injeksi formula (CSV injection): teks dari pengguna (nama produk/pelanggan, dll.)
     * yang diawali `=`, `+`, `-`, `@`, tab, atau CR bisa dijalankan sebagai formula oleh
     * spreadsheet. Sel seperti itu diberi awalan petik tunggal `'` (dibaca sebagai teks) dan
     * dibungkus tanda petik. Pengecualian: angka atau nomor telepon biasa ([polaAngka]) seperti
     * "+6281234" dan "-5000" tidak diubah, karena hanya berisi digit, spasi, titik, dan tanda
     * minus sehingga tidak bisa memanggil fungsi spreadsheet.
     */
    fun csv(nilai: String): String {
        val formula = nilai.isNotEmpty() && nilai[0] in AWALAN_FORMULA && !polaAngka.matches(nilai)
        val isi = if (formula) "'$nilai" else nilai
        val perluPetik = formula || isi.contains(';') || isi.contains('"') || isi.contains('\n') || isi.contains('\r')
        return if (perluPetik) "\"" + isi.replace("\"", "\"\"") + "\"" else isi
    }

    private const val AWALAN_FORMULA = "=+-@\t\r"
}
