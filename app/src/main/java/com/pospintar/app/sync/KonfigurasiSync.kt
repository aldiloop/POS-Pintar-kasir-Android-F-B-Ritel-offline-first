package com.pospintar.app.sync

import com.pospintar.app.data.SettingsStore
import com.pospintar.app.util.SecureStore
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.flow.first

/**
 * Konfigurasi backend sinkronisasi milik owner (T10A, R44).
 *
 * - URL dasar + kode perangkat + deviceId: DataStore ([SettingsStore], non-sensitif).
 * - Token akses: hanya di [SecureStore] (EncryptedSharedPreferences), tidak pernah di DataStore,
 *   log, backup `.posbak`, atau kode (R44-AC1, R33-AC2). Token tidak ikut backup karena
 *   [KredensialStore.bolehDibackup] hanya mengizinkan kunci PIN/kode pemulihan.
 * - Sync hanya aktif setelah "Tes Koneksi" berhasil (R44-AC2); menghapus URL/token
 *   mengembalikan aplikasi ke [NoOpSyncApi] tanpa menghapus data lokal (R44-AC3).
 */
data class KonfigurasiSync(
    val urlDasar: String,
    val token: String,
    val deviceId: String,
    val kodePerangkat: String,
)

class KonfigurasiSyncStore(
    private val settings: SettingsStore,
    private val secure: SecureStore,
) {
    /** Baca konfigurasi bila lengkap (URL https + token + kode 2 karakter). null bila belum. */
    suspend fun baca(): KonfigurasiSync? {
        val url = settings.syncUrl.first()?.trim()?.removeSuffix("/") ?: return null
        if (!url.startsWith("https://")) return null
        val token = secure.ambilString(KUNCI_TOKEN)?.takeIf { it.isNotBlank() } ?: return null
        val kode = settings.syncKodePerangkat.first()?.trim()?.uppercase() ?: return null
        if (kode.length != 2 || kode.any { !it.isLetterOrDigit() }) return null
        val deviceId = settings.syncDeviceId.first() ?: idBaru().also { settings.setSyncDeviceId(it) }
        return KonfigurasiSync(url, token, deviceId, kode)
    }

    /** 4 karakter terakhir token untuk tampilan (R44-AC1); tidak pernah tampil utuh. */
    fun empatTerakhirToken(): String? {
        val token = secure.ambilString(KUNCI_TOKEN) ?: return null
        return if (token.length <= 4) "****" else "****" + token.takeLast(4)
    }

    suspend fun simpanUrl(url: String) = settings.setSyncUrl(url)
    suspend fun simpanKode(kode: String) = settings.setSyncKodePerangkat(kode)
    suspend fun simpanToken(token: String) = secure.simpanString(KUNCI_TOKEN, token)

    /** Hapus URL + token + status aktif → kembali ke NoOp (R44-AC3). Data lokal tidak dihapus. */
    suspend fun hapus() {
        settings.setSyncUrl(null)
        settings.setSyncKodePerangkat(null)
        settings.setSyncAktif(false)
        settings.setSyncStatus(null)
        settings.setSyncDitolak(0)
        secure.hapus(KUNCI_TOKEN)
    }

    companion object {
        const val KUNCI_TOKEN = "sync_token"
    }
}
