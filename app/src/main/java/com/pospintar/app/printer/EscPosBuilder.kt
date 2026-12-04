package com.pospintar.app.printer

import java.io.ByteArrayOutputStream
import java.text.Normalizer

/** Perataan teks ESC/POS (`ESC a n`). */
enum class Rata(internal val kode: Int) { KIRI(0), TENGAH(1), KANAN(2) }

/**
 * Penyusun perintah ESC/POS murni tanpa Android (T9A.1, R42-AC4–AC6). Diuji dengan byte acuan
 * (golden) di `EscPosBuilderTest`/`ReceiptRendererTest`.
 *
 * Perintah yang dipakai:
 * - `ESC @` (1B 40) inisialisasi, lalu `ESC t 0` (1B 74 00) memilih code page CP437.
 * - `ESC a n` perataan, `ESC E n` tebal, `GS ! n` ukuran ganda (0x11) / normal (0x00).
 * - `LF` (0A) akhir baris, `ESC d n` feed n baris, `GS V 66 0` (1D 56 42 00) potong kertas.
 * - QR native `GS ( k` model 2 (fungsi 165, 167, 169, 180, 181).
 * - Gambar raster `GS v 0` (1D 76 30 00 xL xH yL yH data), 1 bit per titik, MSB = kiri.
 *
 * Teks selalu dilewatkan [Transliterasi.keAscii] sehingga hanya byte ASCII 0x20–0x7E yang
 * dikirim (subset CP437 yang sama di semua printer); karakter lain diganti padanan atau "?".
 */
class EscPosBuilder {
    private val buf = ByteArrayOutputStream()

    private fun tulis(vararg b: Int) {
        for (x in b) buf.write(x and 0xFF)
    }

    fun init(): EscPosBuilder = apply {
        tulis(ESC, '@'.code)
        tulis(ESC, 't'.code, 0)
    }

    fun rata(r: Rata): EscPosBuilder = apply { tulis(ESC, 'a'.code, r.kode) }

    fun tebal(aktif: Boolean): EscPosBuilder = apply { tulis(ESC, 'E'.code, if (aktif) 1 else 0) }

    /** Lebar dan tinggi ganda (`GS ! 0x11`); false kembali normal (`GS ! 0x00`). */
    fun ukuranGanda(aktif: Boolean): EscPosBuilder = apply { tulis(GS, '!'.code, if (aktif) 0x11 else 0x00) }

    /** Teks tanpa baris baru. Karakter non-ASCII ditransliterasi. */
    fun teks(s: String): EscPosBuilder = apply {
        buf.write(Transliterasi.keAscii(s).toByteArray(Charsets.US_ASCII))
    }

    /** Teks + LF. */
    fun baris(s: String = ""): EscPosBuilder = teks(s).also { tulis(LF) }

    fun feed(n: Int): EscPosBuilder = apply { tulis(ESC, 'd'.code, n.coerceIn(0, 255)) }

    /** Potong kertas (feed lalu potong sebagian; printer tanpa pisau mengabaikan perintah ini). */
    fun potong(): EscPosBuilder = apply { tulis(GS, 'V'.code, 66, 0) }

    /**
     * QR native `GS ( k` model 2. [ukuranModul] 1–16 titik, [koreksi] 'L','M','Q','H'.
     * Data dikirim apa adanya (UTF-8), tidak ditransliterasi, agar payload QRIS tidak berubah.
     */
    fun qr(data: String, ukuranModul: Int = 6, koreksi: Char = 'M'): EscPosBuilder = apply {
        val isi = data.toByteArray(Charsets.UTF_8)
        require(isi.size in 1..MAKS_DATA_QR) { "Data QR 1–$MAKS_DATA_QR byte" }
        val ec = when (koreksi) { 'L' -> 48; 'M' -> 49; 'Q' -> 50; 'H' -> 51; else -> 49 }
        tulis(GS, '('.code, 'k'.code, 4, 0, 49, 65, 50, 0) // fungsi 165: model 2
        tulis(GS, '('.code, 'k'.code, 3, 0, 49, 67, ukuranModul.coerceIn(1, 16)) // 167: ukuran modul
        tulis(GS, '('.code, 'k'.code, 3, 0, 49, 69, ec) // 169: tingkat koreksi galat
        val n = isi.size + 3
        tulis(GS, '('.code, 'k'.code, n and 0xFF, (n shr 8) and 0xFF, 49, 80, 48) // 180: simpan data
        buf.write(isi)
        tulis(GS, '('.code, 'k'.code, 3, 0, 49, 81, 48) // 181: cetak simbol
    }

    /**
     * Gambar raster `GS v 0` mode normal. [piksel] berukuran lebar × tinggi, baris demi baris;
     * true = titik hitam.
     */
    fun raster(lebar: Int, tinggi: Int, piksel: BooleanArray): EscPosBuilder = apply {
        require(lebar > 0 && tinggi > 0 && piksel.size == lebar * tinggi) { "Ukuran raster tidak cocok" }
        val bytePerBaris = (lebar + 7) / 8
        tulis(GS, 'v'.code, '0'.code, 0, bytePerBaris and 0xFF, (bytePerBaris shr 8) and 0xFF, tinggi and 0xFF, (tinggi shr 8) and 0xFF)
        for (y in 0 until tinggi) {
            for (bx in 0 until bytePerBaris) {
                var b = 0
                for (bit in 0 until 8) {
                    val x = bx * 8 + bit
                    if (x < lebar && piksel[y * lebar + x]) b = b or (0x80 ushr bit)
                }
                buf.write(b)
            }
        }
    }

    fun bytes(): ByteArray = buf.toByteArray()

    companion object {
        const val ESC = 0x1B
        const val GS = 0x1D
        const val LF = 0x0A
        const val MAKS_DATA_QR = 7089
    }
}

/**
 * Transliterasi ke ASCII cetak (R42-AC5): "é" → "e", "—" → "-", karakter lain → "?". Tidak pernah
 * melempar exception. Baris baru dipertahankan, tab menjadi spasi.
 */
object Transliterasi {
    private val KHUSUS = mapOf(
        '\u2014' to "-", '\u2013' to "-", '\u2012' to "-", '\u2212' to "-", '\u00AD' to "",
        '\u2018' to "'", '\u2019' to "'", '\u201A' to "'", '\u201C' to "\"", '\u201D' to "\"", '\u201E' to "\"",
        '\u2026' to "...", '\u2022' to "*", '\u00B7' to ".", '\u00D7' to "x", '\u00F7' to "/",
        '\u00A0' to " ", '\u2009' to " ", '\u202F' to " ",
        '\u00DF' to "ss", '\u00C6' to "AE", '\u00E6' to "ae", '\u0152' to "OE", '\u0153' to "oe",
        '\u00D8' to "O", '\u00F8' to "o", '\u0141' to "L", '\u0142' to "l", '\u0110' to "D", '\u0111' to "d",
        '\u20AC' to "EUR", '\u00A9' to "(C)", '\u00AE' to "(R)", '\u2122' to "TM", '\u00B0' to "o",
    )

    fun keAscii(s: String): String {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i)
            i += Character.charCount(cp)
            when {
                cp == '\n'.code -> sb.append('\n')
                cp == '\t'.code -> sb.append(' ')
                cp in 0x20..0x7E -> sb.append(cp.toChar())
                cp <= 0xFFFF && KHUSUS.containsKey(cp.toChar()) -> sb.append(KHUSUS.getValue(cp.toChar()))
                else -> {
                    val dasar = Normalizer.normalize(String(Character.toChars(cp)), Normalizer.Form.NFD)
                        .filter { it.code in 0x20..0x7E }
                    sb.append(dasar.ifEmpty { "?" })
                }
            }
        }
        return sb.toString()
    }
}
