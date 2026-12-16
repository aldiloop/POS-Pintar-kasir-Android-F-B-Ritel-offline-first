package com.pospintar.app.data.repository

import androidx.room.withTransaction
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.User
import com.pospintar.app.util.HasilVerifikasi
import com.pospintar.app.util.Jam
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananKodePemulihan
import com.pospintar.app.util.LayananPin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Login PIN, ganti PIN, persetujuan PIN Manager, dan kode pemulihan Owner (T5, T5A).
 *
 * Aturan:
 * - PIN dan kode tidak pernah disimpan/ditulis ke log; hanya hash di SecureStore (R33, R41-AC3).
 * - Semua pekerjaan (PBKDF2 + EncryptedSharedPreferences) di [Dispatchers.IO].
 * - Pemeriksaan peran dilakukan di sini juga, bukan hanya di UI (R25-AC3).
 */
class AuthRepository(
    private val db: AppDatabase,
    private val kredensial: KredensialStore,
    private val layananPin: LayananPin,
    private val layananKode: LayananKodePemulihan,
    private val audit: AuditRepository,
    private val settings: SettingsStore,
    private val jam: Jam = Jam.SISTEM,
) {
    sealed interface HasilMasuk {
        data class Berhasil(val user: User, val pinWarisan: Boolean = false) : HasilMasuk
        data class Salah(val sisaPercobaan: Int) : HasilMasuk
        data class Terkunci(val sisaMs: Long) : HasilMasuk
        /** Owner "Mulai kosong" belum punya PIN: buat PIN dulu (T5.9). */
        data object PerluBuatPinOwner : HasilMasuk
        /** Akun non-Owner belum punya PIN: minta Owner mengaturnya. */
        data object BelumAdaPin : HasilMasuk
        data object TidakAktif : HasilMasuk
    }

    enum class GalatPinBaru { FORMAT, PIN_DEMO, TIDAK_SAMA }

    sealed interface HasilUbahPin {
        data object Berhasil : HasilUbahPin
        data class PinBaruDitolak(val galat: GalatPinBaru) : HasilUbahPin
        data class PinLamaSalah(val sisaPercobaan: Int) : HasilUbahPin
        data class Terkunci(val sisaMs: Long) : HasilUbahPin
        data object TidakDiizinkan : HasilUbahPin
    }

    sealed interface HasilKode {
        data object Cocok : HasilKode
        data class Salah(val sisaPercobaan: Int) : HasilKode
        data class Terkunci(val sisaMs: Long) : HasilKode
        data object FormatSalah : HasilKode
        /** Kode pemulihan hanya untuk Owner (R41-AC9). */
        data object BukanOwner : HasilKode
    }

    sealed interface HasilReset {
        /** [kodeBaru] wajib ditampilkan sekali lalu dihapus pemanggil (R41-AC6). */
        class Berhasil(val kodeBaru: CharArray) : HasilReset
        data class PinBaruDitolak(val galat: GalatPinBaru) : HasilReset
        data class KodeDitolak(val hasil: HasilKode) : HasilReset
    }

    sealed interface HasilPersetujuan {
        data class Disetujui(val approver: User) : HasilPersetujuan
        data class Salah(val sisaPercobaan: Int) : HasilPersetujuan
        data class Terkunci(val sisaMs: Long) : HasilPersetujuan
        /** PIN kasir atau akun tidak aktif ditolak (R39-AC8). */
        data object BukanManager : HasilPersetujuan
    }

    // ------------------------------------------------------------------ Login

    private suspend fun penggunaAktif(userId: String): User? =
        db.userDao().ambil(userId)?.takeIf { it.aktif && it.deletedAt == null }

    /** Pengguna Owner/Manager/Kasir aktif untuk layar login. */
    suspend fun ownerAktif(): List<User> = db.userDao().ambilAktifPerPeran(Peran.OWNER)

    fun sisaKunciPinMs(userId: String): Long = layananPin.sisaKunciMs(userId)

    /**
     * Owner boleh membuat PIN pertama tanpa PIN lama hanya bila TIDAK ADA Owner aktif yang
     * sudah punya PIN (kasus "Mulai kosong"). Mencegah pengambilalihan akun bila satu hash hilang.
     */
    suspend fun perluBuatPinOwner(userId: String): Boolean = withContext(Dispatchers.IO) {
        val user = penggunaAktif(userId) ?: return@withContext false
        if (user.peran != Peran.OWNER || kredensial.adaPin(userId)) return@withContext false
        db.userDao().ambilAktifPerPeran(Peran.OWNER).none { kredensial.adaPin(it.id) }
    }

    suspend fun masuk(userId: String, pin: CharArray): HasilMasuk = withContext(Dispatchers.IO) {
        val user = penggunaAktif(userId) ?: return@withContext HasilMasuk.TidakAktif
        when (val h = layananPin.verifikasi(userId, pin)) {
            // PIN warisan 4–5 digit masih diterima untuk masuk, lalu pemanggil wajib
            // mengarahkan pengguna membuat PIN 6 digit (migrasi aman, tanpa mengunci pengguna).
            HasilVerifikasi.Cocok -> HasilMasuk.Berhasil(user, pinWarisan = pin.size != 6)
            is HasilVerifikasi.Salah -> HasilMasuk.Salah(h.sisaPercobaan)
            is HasilVerifikasi.Terkunci -> HasilMasuk.Terkunci(h.sisaMs)
            HasilVerifikasi.BelumAda ->
                if (perluBuatPinOwner(userId)) HasilMasuk.PerluBuatPinOwner else HasilMasuk.BelumAdaPin
            HasilVerifikasi.FormatSalah -> HasilMasuk.Salah(0)
        }
    }

    /** T5.9: buat PIN Owner pertama (akun "Mulai kosong"). Langsung login bila berhasil. */
    suspend fun buatPinOwnerPertama(userId: String, pin: CharArray, ulangi: CharArray): Pair<HasilUbahPin, User?> =
        withContext(Dispatchers.IO) {
            if (!perluBuatPinOwner(userId)) return@withContext HasilUbahPin.TidakDiizinkan to null
            validasiPinBaru(pin, ulangi)?.let { return@withContext HasilUbahPin.PinBaruDitolak(it) to null }
            layananPin.simpanPin(userId, pin)
            HasilUbahPin.Berhasil to penggunaAktif(userId)
        }

    /**
     * Migrasi aman PIN warisan 4–5 digit: dipanggil setelah PIN lama terverifikasi saat login.
     * PIN baru wajib 6 digit dan bukan urutan sederhana.
     */
    suspend fun perbaruiPinWarisan(userId: String, pinBaru: CharArray, ulangi: CharArray): HasilUbahPin =
        withContext(Dispatchers.IO) {
            penggunaAktif(userId) ?: return@withContext HasilUbahPin.TidakDiizinkan
            validasiPinBaru(pinBaru, ulangi)?.let { return@withContext HasilUbahPin.PinBaruDitolak(it) }
            layananPin.simpanPin(userId, pinBaru)
            HasilUbahPin.Berhasil
        }

    /** Ganti PIN sendiri (T5.8): PIN lama wajib benar; PIN baru tepat 6 digit, bukan urutan sederhana. */
    suspend fun gantiPin(userId: String, pinLama: CharArray, pinBaru: CharArray, ulangi: CharArray): HasilUbahPin =
        withContext(Dispatchers.IO) {
            val user = penggunaAktif(userId) ?: return@withContext HasilUbahPin.TidakDiizinkan
            validasiPinBaru(pinBaru, ulangi)?.let { return@withContext HasilUbahPin.PinBaruDitolak(it) }
            when (val h = layananPin.verifikasi(userId, pinLama)) {
                HasilVerifikasi.Cocok -> Unit
                is HasilVerifikasi.Salah -> return@withContext HasilUbahPin.PinLamaSalah(h.sisaPercobaan)
                is HasilVerifikasi.Terkunci -> return@withContext HasilUbahPin.Terkunci(h.sisaMs)
                else -> return@withContext HasilUbahPin.TidakDiizinkan
            }
            layananPin.simpanPin(userId, pinBaru)
            if (user.pinDemo) antrekanPenggunaSetelahPinDiganti(userId)
            HasilUbahPin.Berhasil
        }

    /** Persetujuan PIN Manager (T5.7): hanya PIN Owner/Manager aktif yang diterima. */
    suspend fun setujui(approverId: String, pin: CharArray): HasilPersetujuan = withContext(Dispatchers.IO) {
        val user = penggunaAktif(approverId)
        if (user == null || !RoleGuard.bolehMenyetujui(user.peran)) return@withContext HasilPersetujuan.BukanManager
        when (val h = layananPin.verifikasi(approverId, pin)) {
            HasilVerifikasi.Cocok -> HasilPersetujuan.Disetujui(user)
            is HasilVerifikasi.Salah -> HasilPersetujuan.Salah(h.sisaPercobaan)
            is HasilVerifikasi.Terkunci -> HasilPersetujuan.Terkunci(h.sisaMs)
            else -> HasilPersetujuan.Salah(0)
        }
    }

    /** Daftar penyetuju (Owner + Manager outlet) untuk dialog persetujuan. */
    suspend fun penyetuju(outletId: String?): List<User> = withContext(Dispatchers.IO) {
        val owner = db.userDao().ambilAktifPerPeran(Peran.OWNER)
        val manager = db.userDao().ambilAktifPerPeran(Peran.MANAGER)
            .filter { it.outletId == null || it.outletId == outletId }
        (manager + owner).filter { kredensial.adaPin(it.id) }
    }

    private fun validasiPinBaru(pin: CharArray, ulangi: CharArray): GalatPinBaru? = when {
        !com.pospintar.app.util.Pbkdf2PinHasher.formatValid(pin) -> GalatPinBaru.FORMAT
        !LayananPin.pinBaruValid(pin) -> GalatPinBaru.PIN_DEMO
        !pin.contentEquals(ulangi) -> GalatPinBaru.TIDAK_SAMA
        else -> null
    }

    // ------------------------------------------------------------------ Kode pemulihan

    private suspend fun ownerAktifAtauNull(userId: String): User? =
        penggunaAktif(userId)?.takeIf { it.peran == Peran.OWNER }

    /**
     * Kode awal saat onboarding atau saat akun Owner baru dibuat (R41-AC1). Menimpa kode lama.
     * Melempar bila [ownerId] bukan Owner aktif.
     */
    suspend fun buatKodeAwal(ownerId: String): CharArray = withContext(Dispatchers.IO) {
        requireNotNull(ownerAktifAtauNull(ownerId)) { "bukan Owner aktif" }
        layananKode.buatBaru(ownerId)
    }

    fun sisaKunciKodeMs(): Long = layananKode.sisaKunciMs()

    /** Langkah "masukkan kode" pada alur Lupa PIN Owner (R41-AC4, AC5). */
    suspend fun verifikasiKode(ownerId: String, isian: String): HasilKode = withContext(Dispatchers.IO) {
        if (ownerAktifAtauNull(ownerId) == null) return@withContext HasilKode.BukanOwner
        keHasilKode(layananKode.verifikasi(ownerId, isian))
    }

    /**
     * Reset PIN Owner dengan kode (R41-AC4, AC6, AC8). Kode diverifikasi ulang, PIN baru disimpan,
     * kode lama tidak berlaku dan kode baru dibuat. AuditLog tanpa isi kode.
     */
    suspend fun resetPinDenganKode(ownerId: String, isian: String, pinBaru: CharArray, ulangi: CharArray): HasilReset =
        withContext(Dispatchers.IO) {
            if (ownerAktifAtauNull(ownerId) == null) return@withContext HasilReset.KodeDitolak(HasilKode.BukanOwner)
            validasiPinBaru(pinBaru, ulangi)?.let { return@withContext HasilReset.PinBaruDitolak(it) }
            val (hasil, kodeBaru) = layananKode.pakai(ownerId, isian) {
                layananPin.simpanPin(ownerId, pinBaru)
            }
            if (kodeBaru == null) return@withContext HasilReset.KodeDitolak(keHasilKode(hasil))
            antrekanPenggunaSetelahPinDiganti(ownerId)
            val outletId = outletAudit()
            audit.catat(outletId, ownerId, AksiAudit.RESET_PIN_KODE_PEMULIHAN, refId = ownerId)
            audit.catat(outletId, ownerId, AksiAudit.BUAT_ULANG_KODE_PEMULIHAN, refId = ownerId, detail = DETAIL_OTOMATIS)
            HasilReset.Berhasil(kodeBaru)
        }

    /** Pengaturan → Keamanan "Buat ulang kode" setelah PIN Owner (R41-AC7). */
    suspend fun buatUlangKode(ownerId: String, pin: CharArray): Pair<HasilUbahPin, CharArray?> =
        withContext(Dispatchers.IO) {
            val user = ownerAktifAtauNull(ownerId) ?: return@withContext HasilUbahPin.TidakDiizinkan to null
            RoleGuard.pastikan(user.peran, Permission.KODE_PEMULIHAN)
            when (val h = layananPin.verifikasi(ownerId, pin)) {
                HasilVerifikasi.Cocok -> Unit
                is HasilVerifikasi.Salah -> return@withContext HasilUbahPin.PinLamaSalah(h.sisaPercobaan) to null
                is HasilVerifikasi.Terkunci -> return@withContext HasilUbahPin.Terkunci(h.sisaMs) to null
                else -> return@withContext HasilUbahPin.TidakDiizinkan to null
            }
            val kode = layananKode.buatBaru(ownerId)
            audit.catat(outletAudit(), ownerId, AksiAudit.BUAT_ULANG_KODE_PEMULIHAN, refId = ownerId)
            HasilUbahPin.Berhasil to kode
        }

    /**
     * Tandai `pinDemo` selesai + antrekan perubahan record pengguna, atomik (T10.1).
     * Hash PIN tidak pernah masuk antrean (R43-AC7).
     */
    private suspend fun antrekanPenggunaSetelahPinDiganti(userId: String) = db.withTransaction {
        val t = jam.sekarang()
        db.userDao().tandaiPinDiganti(userId, t)
        db.userDao().ambil(userId)?.let { db.syncDao().antrekan(PayloadSync.pengguna(it, t)) }
    }

    private fun keHasilKode(h: HasilVerifikasi): HasilKode = when (h) {
        HasilVerifikasi.Cocok -> HasilKode.Cocok
        is HasilVerifikasi.Salah -> HasilKode.Salah(h.sisaPercobaan)
        is HasilVerifikasi.Terkunci -> HasilKode.Terkunci(h.sisaMs)
        HasilVerifikasi.FormatSalah -> HasilKode.FormatSalah
        HasilVerifikasi.BelumAda -> HasilKode.Salah(0)
    }

    private suspend fun outletAudit(): String =
        settings.ambilOutletAktifId() ?: db.outletDao().ambilPertama()?.id ?: ""

    companion object {
        private const val DETAIL_OTOMATIS = "otomatis setelah kode dipakai"
    }
}
