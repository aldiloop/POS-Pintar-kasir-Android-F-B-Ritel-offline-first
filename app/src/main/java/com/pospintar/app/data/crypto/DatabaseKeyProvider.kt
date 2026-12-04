package com.pospintar.app.data.crypto

import com.pospintar.app.util.SecureStore
import java.security.SecureRandom

/**
 * Penyedia kunci database SQLCipher (R40-AC2, T1.10).
 *
 * - Kunci 32 byte dari [SecureRandom], dibuat sekali saat pertama dibutuhkan.
 * - Disimpan hanya di [SecureStore] (EncryptedSharedPreferences, MasterKey AES256_GCM).
 * - Tidak di-hardcode, tidak diturunkan dari PIN, tidak dicatat di log, tidak ikut backup.
 * - Dibaca sekali per proses lalu disimpan di memori proses (R40-AC7).
 *
 * Kunci diberikan ke SQLCipher dalam format kunci mentah `x'<64 hex>'` sehingga SQLCipher
 * tidak menjalankan KDF tambahan saat membuka database (mempercepat cold start, R37-AC1).
 */
class DatabaseKeyProvider(
    private val secureStore: SecureStore,
    private val random: SecureRandom = SecureRandom(),
) {
    @Volatile
    private var cache: ByteArray? = null

    /** true bila kunci sudah pernah dibuat dan masih tersimpan. */
    fun adaKunci(): Boolean = cache != null || secureStore.ada(KUNCI_DB)

    /**
     * Kunci yang sudah ada, atau null bila tidak ada. TIDAK membuat kunci baru;
     * dipakai saat file database sudah ada agar kunci hilang terdeteksi (R40-AC5).
     */
    @Synchronized
    fun ambilKunci(): ByteArray? {
        cache?.let { return it.copyOf() }
        val tersimpan = secureStore.ambilBytes(KUNCI_DB) ?: return null
        if (tersimpan.size != PANJANG_KUNCI) return null
        cache = tersimpan
        return tersimpan.copyOf()
    }

    /** Kunci yang ada, atau kunci baru bila belum ada (hanya untuk database yang belum dibuat). */
    @Synchronized
    fun ambilAtauBuatKunci(): ByteArray {
        ambilKunci()?.let { return it }
        val baru = ByteArray(PANJANG_KUNCI).also { random.nextBytes(it) }
        secureStore.simpanBytes(KUNCI_DB, baru)
        cache = baru
        return baru.copyOf()
    }

    /**
     * Pasang [kunci] yang sudah dipakai membuat database hasil restore (T4A.7) sebagai kunci
     * perangkat. Hanya dipakai restore dari layar "Database tidak dapat dibuka" setelah file lama
     * dipindahkan dan penyimpanan aman direset. Array [kunci] tidak diubah.
     */
    @Synchronized
    fun pasangKunci(kunci: ByteArray) {
        require(kunci.size == PANJANG_KUNCI)
        secureStore.simpanBytes(KUNCI_DB, kunci)
        cache?.fill(0)
        cache = kunci.copyOf()
    }

    /** Kunci acak baru yang TIDAK disimpan (untuk DB sementara restore saat kunci lama hilang). */
    fun buatKunciSementara(): ByteArray = ByteArray(PANJANG_KUNCI).also { random.nextBytes(it) }

    /** Hapus kunci (hanya untuk alur "Mulai dari kosong" setelah file DB lama dipindahkan). */
    @Synchronized
    fun hapusKunci() {
        cache?.fill(0)
        cache = null
        secureStore.hapus(KUNCI_DB)
    }

    /** Lupakan cache memori (contoh setelah penyimpanan aman diganti). */
    @Synchronized
    fun lupakanCache() {
        cache?.fill(0)
        cache = null
    }

    companion object {
        const val PANJANG_KUNCI = 32
        private const val KUNCI_DB = "db_kunci_v1"

        private val HEX = "0123456789abcdef".toCharArray()

        /** Ubah kunci mentah menjadi passphrase SQLCipher `x'..'` (byte ASCII). */
        fun keSqlCipherPassphrase(kunci: ByteArray): ByteArray {
            val sb = StringBuilder(3 + kunci.size * 2)
            sb.append("x'")
            for (b in kunci) {
                val v = b.toInt() and 0xFF
                sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
            }
            sb.append('\'')
            val hasil = sb.toString().toByteArray(Charsets.US_ASCII)
            sb.setLength(0)
            return hasil
        }
    }
}
