package com.pospintar.app.util

import java.security.SecureRandom

/**
 * Pembuat kode pemulihan PIN Owner (T5A.1, R41-AC1, AC4).
 *
 * 12 karakter alfabet Crockford Base32 (tanpa I, L, O, U) dari [SecureRandom] = 60 bit.
 * Kode dikembalikan sebagai [CharArray] agar pemanggil dapat menghapus isinya setelah dipakai.
 */
class RecoveryCodeGenerator(private val random: SecureRandom = SecureRandom()) {

    /** Kode baru tanpa tanda hubung. Pemanggil wajib `fill('\u0000')` setelah selesai. */
    fun buat(): CharArray = CharArray(PANJANG) { ALFABET[random.nextInt(ALFABET.size)] }

    companion object {
        const val PANJANG = 12
        private const val PANJANG_KELOMPOK = 4

        /** Crockford Base32: 0–9 lalu A–Z tanpa I, L, O, U (32 simbol, 5 bit per karakter). */
        val ALFABET: CharArray = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray()

        /** Tampilan berkelompok `XXXX-XXXX-XXXX`. */
        fun format(kode: CharArray): String {
            val sb = StringBuilder(PANJANG + 2)
            kode.forEachIndexed { i, c ->
                if (i > 0 && i % PANJANG_KELOMPOK == 0) sb.append('-')
                sb.append(c)
            }
            return sb.toString()
        }

        /**
         * Normalisasi isian pengguna (R41-AC4): tidak peka huruf besar/kecil, spasi dan tanda hubung
         * diabaikan, O dibaca 0, I dan L dibaca 1. Mengembalikan null bila ada karakter di luar
         * alfabet (contoh U) atau panjang bukan 12.
         */
        fun normalisasi(input: CharSequence): CharArray? {
            val hasil = CharArray(PANJANG)
            var n = 0
            for (asli in input) {
                if (asli == ' ' || asli == '-' || asli == '\t' || asli == '\n') continue
                val c = when (val besar = asli.uppercaseChar()) {
                    'O' -> '0'
                    'I', 'L' -> '1'
                    else -> besar
                }
                if (c !in ALFABET || n >= PANJANG) {
                    hasil.fill('\u0000')
                    return null
                }
                hasil[n++] = c
            }
            if (n != PANJANG) {
                hasil.fill('\u0000')
                return null
            }
            return hasil
        }

        /** 4 karakter terakhir kode, untuk verifikasi "ketik ulang" (R41-AC2). */
        fun cocokEmpatTerakhir(kode: CharArray, isian: CharSequence): Boolean {
            val bersih = StringBuilder()
            for (asli in isian) {
                if (asli == ' ' || asli == '-') continue
                bersih.append(
                    when (val besar = asli.uppercaseChar()) {
                        'O' -> '0'
                        'I', 'L' -> '1'
                        else -> besar
                    }
                )
            }
            if (bersih.length != PANJANG_KELOMPOK || kode.size != PANJANG) return false
            for (i in 0 until PANJANG_KELOMPOK) {
                if (kode[PANJANG - PANJANG_KELOMPOK + i] != bersih[i]) return false
            }
            return true
        }
    }
}
