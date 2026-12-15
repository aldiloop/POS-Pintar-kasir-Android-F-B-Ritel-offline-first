package com.pospintar.app.util

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.Base64

/**
 * Penyimpanan data sensitif (R33, R40-AC2, T1.10).
 *
 * Dipakai untuk: kunci database SQLCipher, hash PIN, hash kode pemulihan, token sync, API key gateway.
 * Dibungkus antarmuka agar implementasi EncryptedSharedPreferences (alpha, temuan F5) mudah diganti
 * di masa depan (contoh Tink + DataStore) tanpa mengubah pemanggil.
 *
 * Aturan: nilai dari store ini TIDAK BOLEH dicatat di log atau ditampilkan utuh.
 */
interface SecureStore {
    fun ambilString(kunci: String): String?
    fun simpanString(kunci: String, nilai: String)
    fun ambilBytes(kunci: String): ByteArray?
    fun simpanBytes(kunci: String, nilai: ByteArray)
    fun hapus(kunci: String)
    fun ada(kunci: String): Boolean
    /** Hapus semua entri (alur "Mulai dari kosong", R40-AC5). */
    fun hapusSemua()
}

/** Dilempar bila penyimpanan terenkripsi tidak dapat dibuka (Keystore direset, file rusak). */
class SecureStoreTidakTerbacaException(penyebab: Throwable) :
    Exception("Penyimpanan aman tidak dapat dibuka", penyebab)

/**
 * Implementasi [SecureStore] di atas EncryptedSharedPreferences dengan MasterKey AES256_GCM
 * (Android Keystore). Kunci pref dienkripsi AES256_SIV, nilai AES256_GCM.
 *
 * Penulisan memakai `commit()` (sinkron) agar data seperti kunci database pasti tersimpan
 * sebelum database dibuat. Panggil dari luar main thread.
 */
class EncryptedPrefsSecureStore(private val context: Context) : SecureStore {

    @Volatile
    private var prefsCache: SharedPreferences? = null

    private fun prefs(): SharedPreferences {
        prefsCache?.let { return it }
        synchronized(this) {
            prefsCache?.let { return it }
            val dibuat = try {
                val masterKey = MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context,
                    NAMA_FILE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            } catch (e: Exception) {
                // Pesan asli tidak diteruskan ke UI (R34-AC5).
                throw SecureStoreTidakTerbacaException(e)
            }
            prefsCache = dibuat
            return dibuat
        }
    }

    override fun ambilString(kunci: String): String? = baca { prefs().getString(kunci, null) }

    override fun simpanString(kunci: String, nilai: String) {
        // check() di dalam baca{} supaya commit() gagal ikut terklasifikasi sebagai
        // penyimpanan aman bermasalah (vc6), bukan IllegalStateException mentah.
        baca {
            check(prefs().edit().putString(kunci, nilai).commit()) {
                "Gagal menyimpan ke penyimpanan aman"
            }
        }
    }

    override fun ambilBytes(kunci: String): ByteArray? =
        ambilString(kunci)?.let { Base64.getDecoder().decode(it) }

    override fun simpanBytes(kunci: String, nilai: ByteArray) =
        simpanString(kunci, Base64.getEncoder().encodeToString(nilai))

    override fun hapus(kunci: String) {
        baca { prefs().edit().remove(kunci).commit() }
    }

    override fun ada(kunci: String): Boolean = baca { prefs().contains(kunci) }

    override fun hapusSemua() {
        baca { prefs().edit().clear().commit() }
    }

    /**
     * Reset total saat penyimpanan aman tidak terbaca (Keystore direset / file rusak), dipakai
     * alur "Mulai dari kosong" (R40-AC5). File lama DISALIN dulu ke nama cadangan (tidak dihapus),
     * lalu isi file dikosongkan lewat SharedPreferences biasa (agar cache memori proses ikut bersih)
     * dan master key Keystore lama dihapus supaya dibuat ulang.
     */
    fun resetTotal(akhiran: String) {
        synchronized(this) {
            prefsCache = null
            val dir = java.io.File(context.applicationInfo.dataDir, "shared_prefs")
            val file = java.io.File(dir, "$NAMA_FILE.xml")
            if (file.exists()) {
                try {
                    file.copyTo(java.io.File(dir, "$NAMA_FILE-terkunci-$akhiran.bak"), overwrite = true)
                } catch (diabaikan: java.io.IOException) {
                }
            }
            context.getSharedPreferences(NAMA_FILE, Context.MODE_PRIVATE).edit().clear().commit()
            try {
                val ks = java.security.KeyStore.getInstance("AndroidKeyStore")
                ks.load(null)
                ks.deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)
            } catch (diabaikan: Exception) {
            }
        }
    }

    private inline fun <T> baca(blok: () -> T): T = try {
        blok()
    } catch (e: SecureStoreTidakTerbacaException) {
        throw e
    } catch (e: SecurityException) {
        throw SecureStoreTidakTerbacaException(e)
    } catch (e: java.security.GeneralSecurityException) {
        throw SecureStoreTidakTerbacaException(e)
    } catch (e: IllegalStateException) {
        // commit() gagal (check(ok)) / Keystore Android menolak operasi → diklasifikasi
        // supaya penelepon membedakan "penyimpanan aman bermasalah" dari galat tak terduga.
        throw SecureStoreTidakTerbacaException(e)
    } catch (e: java.io.IOException) {
        // Disk penuh / berkas pref tidak bisa ditulis saat fresh install.
        throw SecureStoreTidakTerbacaException(e)
    }

    companion object {
        const val NAMA_FILE = "pospintar_aman"
    }
}

/** Implementasi di memori untuk unit test (bukan untuk rilis). */
class InMemorySecureStore : SecureStore {
    private val data = HashMap<String, String>()
    @Synchronized override fun ambilString(kunci: String) = data[kunci]
    @Synchronized override fun simpanString(kunci: String, nilai: String) { data[kunci] = nilai }
    override fun ambilBytes(kunci: String) = ambilString(kunci)?.let { Base64.getDecoder().decode(it) }
    override fun simpanBytes(kunci: String, nilai: ByteArray) =
        simpanString(kunci, Base64.getEncoder().encodeToString(nilai))
    @Synchronized override fun hapus(kunci: String) { data.remove(kunci) }
    @Synchronized override fun ada(kunci: String) = data.containsKey(kunci)
    @Synchronized override fun hapusSemua() = data.clear()
}
