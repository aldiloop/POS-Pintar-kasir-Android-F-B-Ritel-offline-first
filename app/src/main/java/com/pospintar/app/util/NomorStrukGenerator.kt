package com.pospintar.app.util

import java.time.LocalDate

/**
 * Generator nomor struk (R9-AC3): `KODE-YYYYMMDD-NNNN`, berurutan per hari per outlet.
 * Bila sync antar perangkat aktif (R43-AC10), kode perangkat 2 karakter disisipkan:
 * `KODE-KP-YYYYMMDD-NNNN`.
 *
 * Fungsi murni; urutan terakhir dibaca dari database oleh repository (T9.3).
 */
object NomorStrukGenerator {

    /** Prefiks untuk satu hari, contoh `TPD-20241204-` atau `TPD-A1-20241204-`. */
    fun prefiks(kodeOutlet: String, tanggal: LocalDate, kodePerangkat: String? = null): String {
        val kode = normalkanKode(kodeOutlet)
        val kp = kodePerangkat?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
        val tgl = TanggalFormatter.yyyymmdd(tanggal)
        return if (kp == null) "$kode-$tgl-" else "$kode-$kp-$tgl-"
    }

    /** Nomor struk lengkap. Urutan dimulai dari 1, minimal 4 digit (lebih dari 9999 tetap valid). */
    fun buat(kodeOutlet: String, tanggal: LocalDate, urutan: Int, kodePerangkat: String? = null): String {
        require(urutan >= 1) { "Urutan struk dimulai dari 1" }
        return prefiks(kodeOutlet, tanggal, kodePerangkat) + urutan.toString().padStart(4, '0')
    }

    /**
     * Nomor berikutnya berdasarkan nomor terakhir hari itu (null = belum ada transaksi hari itu).
     */
    fun berikutnya(
        kodeOutlet: String,
        tanggal: LocalDate,
        nomorTerakhir: String?,
        kodePerangkat: String? = null,
    ): String {
        val p = prefiks(kodeOutlet, tanggal, kodePerangkat)
        val urutanTerakhir = nomorTerakhir
            ?.takeIf { it.startsWith(p) }
            ?.removePrefix(p)
            ?.toIntOrNull() ?: 0
        return buat(kodeOutlet, tanggal, urutanTerakhir + 1, kodePerangkat)
    }

    /** Kode outlet: huruf/angka besar, maksimal 6 karakter. */
    fun normalkanKode(kode: String): String =
        kode.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)

    /**
     * Usulan kode struk dari nama outlet (contoh "Warung Bu Sri" → "WBS", "Kopi" → "KOP").
     */
    fun usulanKode(namaOutlet: String): String {
        val kata = namaOutlet.trim().split(Regex("\\s+"))
            .map { k -> k.filter { it.isLetterOrDigit() && it.code < 128 } }
            .filter { it.isNotEmpty() }
        val kode = when {
            kata.isEmpty() -> "POS"
            kata.size == 1 -> kata[0].take(3)
            else -> kata.take(3).joinToString("") { it.take(1) }
        }
        return normalkanKode(kode).ifEmpty { "POS" }
    }
}
