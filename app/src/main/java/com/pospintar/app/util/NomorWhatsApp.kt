package com.pospintar.app.util

/**
 * Nomor tujuan WhatsApp untuk kirim struk (R46-AC4). Nomor hanya dipakai membuka chat;
 * tidak disimpan ke database maupun kontak HP.
 */
object NomorWhatsApp {
    sealed interface Hasil {
        /** Kosong: WhatsApp dibuka tanpa tujuan, pengguna memilih chat sendiri. */
        data object Kosong : Hasil
        data class Valid(val nomor: String) : Hasil
        data object TidakValid : Hasil
    }

    /**
     * "0812-3456-7890" / "812 3456 7890" / "+62 812…" / "62812…" → "6281234567890".
     * Nomor berawalan "+" dengan kode negara lain dipertahankan (8–15 digit, aturan E.164).
     */
    fun normalisasi(masukan: String): Hasil {
        val mentah = masukan.trim()
        if (mentah.isEmpty()) return Hasil.Kosong
        if (mentah.any { !(it.isDigit() || it in " -().+") }) return Hasil.TidakValid
        val internasional = mentah.startsWith("+")
        var d = mentah.filter { it.isDigit() }
        if (!internasional || d.startsWith("62")) {
            d = when {
                d.startsWith("62") -> d
                d.startsWith("0") -> "62" + d.drop(1)
                d.startsWith("8") -> "62$d"
                else -> return Hasil.TidakValid
            }
            // Indonesia: 62 + 8xx + 7–11 digit → 10–14 digit total.
            return if (d.startsWith("628") && d.length in 10..14) Hasil.Valid(d) else Hasil.TidakValid
        }
        return if (d.length in 8..15 && !d.startsWith("0")) Hasil.Valid(d) else Hasil.TidakValid
    }

    /** Link `https://wa.me/<nomor>?text=…`; tanpa nomor WhatsApp menampilkan pemilih chat. */
    fun linkChat(nomor: String?, teks: String): String =
        "https://wa.me/" + (nomor ?: "") + "?text=" + java.net.URLEncoder.encode(teks, "UTF-8").replace("+", "%20")

    /** Teks struk dibungkus ``` agar WhatsApp menampilkannya rata (huruf monospace). */
    fun teksStruk(teks: String): String = "```\n" + teks.trimEnd() + "\n```"
}
