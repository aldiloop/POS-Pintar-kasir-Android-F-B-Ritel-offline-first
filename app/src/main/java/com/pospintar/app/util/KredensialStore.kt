package com.pospintar.app.util

/**
 * API hash PIN, hash kode pemulihan, dan status penguncian per pengguna (T5.2, T5A.2) di atas
 * [SecureStore] dari T1.10 (EncryptedSharedPreferences, MasterKey AES256_GCM, R33-AC1/AC2).
 *
 * Yang disimpan hanya hash PBKDF2 (lihat [PinHasher]), tidak pernah PIN atau kode asli.
 * Semua fungsi melakukan I/O ke penyimpanan aman: panggil dari luar main thread.
 */
class KredensialStore(private val store: SecureStore) {

    // --- Hash PIN ---
    fun simpanHashPin(userId: String, hash: String) = store.simpanString(kunciPin(userId), hash)
    fun ambilHashPin(userId: String): String? = store.ambilString(kunciPin(userId))
    fun adaPin(userId: String): Boolean = store.ada(kunciPin(userId))
    fun hapusHashPin(userId: String) = store.hapus(kunciPin(userId))

    // --- Hash kode pemulihan (hanya Owner, R41-AC3) ---
    fun simpanHashKode(userId: String, hash: String) = store.simpanString(kunciKode(userId), hash)
    fun ambilHashKode(userId: String): String? = store.ambilString(kunciKode(userId))
    fun adaKode(userId: String): Boolean = store.ada(kunciKode(userId))
    fun hapusHashKode(userId: String) = store.hapus(kunciKode(userId))

    // --- Status penguncian ---
    fun ambilKunciPin(userId: String): StatusKunci = StatusKunci.dariTeks(store.ambilString(kunciStatusPin(userId)))

    fun simpanKunciPin(userId: String, status: StatusKunci) =
        simpanStatus(kunciStatusPin(userId), status)

    /** Penguncian fitur kode pemulihan berlaku untuk seluruh fitur, bukan per Owner (R41-AC5). */
    fun ambilKunciKode(): StatusKunci = StatusKunci.dariTeks(store.ambilString(KUNCI_STATUS_KODE))

    fun simpanKunciKode(status: StatusKunci) = simpanStatus(KUNCI_STATUS_KODE, status)

    private fun simpanStatus(kunci: String, status: StatusKunci) {
        if (status == StatusKunci.AWAL) store.hapus(kunci) else store.simpanString(kunci, status.keTeks())
    }

    /** Hapus semua kredensial milik satu pengguna (contoh sebelum data restore dipasang). */
    fun hapusSemuaMilik(userId: String) {
        store.hapus(kunciPin(userId))
        store.hapus(kunciKode(userId))
        store.hapus(kunciStatusPin(userId))
    }

    /**
     * Rahasia yang ikut backup `.posbak` (R38-AC3): hanya hash PIN dan hash kode pemulihan untuk
     * pengguna di [userIds]. Kunci database, token sync, dan API key gateway tidak pernah termasuk
     * (R38-AC4) karena kuncinya tidak berawalan [PREFIKS_PIN]/[PREFIKS_KODE].
     */
    fun rahasiaUntukBackup(userIds: Collection<String>): Map<String, String> {
        val hasil = LinkedHashMap<String, String>()
        for (id in userIds.sorted()) {
            store.ambilString(kunciPin(id))?.let { hasil[kunciPin(id)] = it }
            store.ambilString(kunciKode(id))?.let { hasil[kunciKode(id)] = it }
        }
        return hasil
    }

    /** Baca nilai mentah (untuk rollback restore). Hanya kunci yang lolos [bolehDibackup]. */
    fun ambilMentah(kunci: String): String? {
        require(bolehDibackup(kunci))
        return store.ambilString(kunci)
    }

    /** Tulis nilai mentah hasil restore. Kunci di luar daftar izin ditolak. */
    fun simpanMentah(kunci: String, nilai: String?) {
        require(bolehDibackup(kunci))
        if (nilai == null) store.hapus(kunci) else store.simpanString(kunci, nilai)
    }

    companion object {
        /** Sama dengan format batch 1 (`pin_hash_<userId>`) agar hash PIN demo tetap terbaca. */
        const val PREFIKS_PIN = "pin_hash_"
        const val PREFIKS_KODE = "kode_pemulihan_hash_"
        private const val PREFIKS_STATUS_PIN = "pin_kunci_"
        private const val KUNCI_STATUS_KODE = "kode_pemulihan_kunci"

        fun kunciPin(userId: String) = PREFIKS_PIN + userId
        fun kunciKode(userId: String) = PREFIKS_KODE + userId
        private fun kunciStatusPin(userId: String) = PREFIKS_STATUS_PIN + userId

        /** Kunci SecureStore yang boleh masuk/keluar lewat backup. */
        fun bolehDibackup(kunci: String): Boolean {
            val id = when {
                kunci.startsWith(PREFIKS_PIN) -> kunci.removePrefix(PREFIKS_PIN)
                kunci.startsWith(PREFIKS_KODE) -> kunci.removePrefix(PREFIKS_KODE)
                else -> return false
            }
            return id.isNotEmpty() && id.length <= 64 && id.all { it.isLetterOrDigit() || it == '-' }
        }

        /** userId dari kunci rahasia backup, atau null bila bukan kunci rahasia. */
        fun userIdDari(kunci: String): String? = when {
            !bolehDibackup(kunci) -> null
            kunci.startsWith(PREFIKS_PIN) -> kunci.removePrefix(PREFIKS_PIN)
            else -> kunci.removePrefix(PREFIKS_KODE)
        }
    }
}
