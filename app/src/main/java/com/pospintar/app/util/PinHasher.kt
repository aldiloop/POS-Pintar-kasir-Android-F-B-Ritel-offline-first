package com.pospintar.app.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hash PIN (R33-AC1, AC5). Dibuat lebih awal untuk seed akun demo (T4.5); dipakai penuh di T5.1.
 */
interface PinHasher {
    /** Hash PIN dalam format terenkode yang memuat parameter, salt, dan hash. */
    fun hash(pin: CharArray): String

    /** Bandingkan PIN dengan hash tersimpan memakai perbandingan waktu-konstan. */
    fun cocok(pin: CharArray, tersimpan: String): Boolean
}

/**
 * PBKDF2WithHmacSHA256, salt acak 16 byte per hash, minimal 100.000 iterasi, output 256 bit.
 * Format simpan: `pbkdf2-sha256$<iterasi>$<salt base64>$<hash base64>`.
 */
class Pbkdf2PinHasher(
    private val iterasi: Int = ITERASI_DEFAULT,
    private val random: SecureRandom = SecureRandom(),
) : PinHasher {

    init {
        require(iterasi >= ITERASI_MINIMUM) { "Iterasi PBKDF2 minimal $ITERASI_MINIMUM" }
    }

    override fun hash(pin: CharArray): String {
        val salt = ByteArray(PANJANG_SALT).also { random.nextBytes(it) }
        val hasil = turunkan(pin, salt, iterasi)
        val enc = Base64.getEncoder()
        val teks = listOf(PREFIKS, iterasi.toString(), enc.encodeToString(salt), enc.encodeToString(hasil))
            .joinToString(PEMISAH)
        hasil.fill(0)
        return teks
    }

    override fun cocok(pin: CharArray, tersimpan: String): Boolean {
        val bagian = tersimpan.split(PEMISAH)
        if (bagian.size != 4 || bagian[0] != PREFIKS) return false
        val iter = bagian[1].toIntOrNull() ?: return false
        if (iter < ITERASI_MINIMUM) return false
        val dec = Base64.getDecoder()
        val salt: ByteArray
        val harapan: ByteArray
        try {
            salt = dec.decode(bagian[2])
            harapan = dec.decode(bagian[3])
        } catch (e: IllegalArgumentException) {
            return false
        }
        val aktual = turunkan(pin, salt, iter)
        val sama = MessageDigest.isEqual(aktual, harapan)
        aktual.fill(0)
        return sama
    }

    private fun turunkan(pin: CharArray, salt: ByteArray, iter: Int): ByteArray {
        val spec = PBEKeySpec(pin, salt, iter, PANJANG_HASH_BIT)
        try {
            return SecretKeyFactory.getInstance(ALGORITMA).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val ALGORITMA = "PBKDF2WithHmacSHA256"
        const val ITERASI_MINIMUM = 100_000
        const val ITERASI_DEFAULT = 120_000
        const val PANJANG_SALT = 16
        const val PANJANG_HASH_BIT = 256
        private const val PREFIKS = "pbkdf2-sha256"
        private const val PEMISAH = "$"

        /** PIN valid: tepat 6 digit angka (R25-AC1, terapan 2026-12-16). */
        fun formatValid(pin: CharArray): Boolean = pin.size == 6 && pin.all { it in '0'..'9' }
    }
}
