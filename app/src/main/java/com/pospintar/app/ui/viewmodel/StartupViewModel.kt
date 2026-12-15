package com.pospintar.app.ui.viewmodel

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pospintar.app.AppContainer
import com.pospintar.app.BuildConfig
import com.pospintar.app.PosPintarApp
import com.pospintar.app.backup.BackupExporter
import com.pospintar.app.backup.PengingatBackupAndroid
import com.pospintar.app.backup.PengingatStokMenipisWorker
import com.pospintar.app.shift.PengingatTutupShiftAndroid
import com.pospintar.app.data.crypto.DatabaseManager
import com.pospintar.app.diagnosa.PerekamCrash
import com.pospintar.app.ui.navigation.Rute
import com.pospintar.app.util.Aktivasi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Factory ViewModel yang mengambil [AppContainer] dari [PosPintarApp] (DI manual). */
inline fun <reified VM : ViewModel> pabrikVm(crossinline buat: (AppContainer) -> VM): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PosPintarApp
            buat(app.container)
        }
    }

/** Seperti [pabrikVm], untuk ViewModel yang juga butuh context aplikasi (SAF, WorkManager). */
inline fun <reified VM : ViewModel> pabrikVmApp(crossinline buat: (AppContainer, PosPintarApp) -> VM): ViewModelProvider.Factory =
    viewModelFactory {
        initializer {
            val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PosPintarApp
            buat(app.container, app)
        }
    }

sealed interface StatusAwal {
    data object Memuat : StatusAwal
    data object KunciTidakTerbaca : StatusAwal
    data object MigrasiGagal : StatusAwal
    /** Gagal teknis; [detail] = rantai galat (class + pesan + caused by) untuk layar gagal (vc6). */
    data class Gagal(val detail: String? = null) : StatusAwal
    data class Siap(val ruteAwal: Rute) : StatusAwal
}

/**
 * Membuka database terenkripsi di luar main thread lalu menentukan layar awal:
 * onboarding (belum pernah), layar keamanan (data sudah dibuat tetapi peringatan belum dicentang),
 * atau login (R2-AC3).
 */
class StartupViewModel(private val container: AppContainer, private val app: Application) : ViewModel() {

    private val _status = MutableStateFlow<StatusAwal>(StatusAwal.Memuat)
    val status: StateFlow<StatusAwal> = _status.asStateFlow()

    init {
        buka()
    }

    private var sisaDibersihkan = false

    fun buka() {
        viewModelScope.launch {
            _status.value = StatusAwal.Memuat
            try {
                jalankanStartup()
            } catch (e: Throwable) {
                // Startup tidak boleh mematikan proses: layar gagal + jejak tersimpan.
                PerekamCrash.catat(e, "startup")
                _status.value = StatusAwal.Gagal(PerekamCrash.rantaiGalat(e))
            }
        }
    }

    private suspend fun jalankanStartup() {
        if (!sisaDibersihkan) {
            sisaDibersihkan = true
            // Sisa restore yang terhenti + file bagikan backup lama (keduanya terenkripsi).
            withContext(Dispatchers.IO) {
                try {
                    container.backupRestorer.bersihkanSisa()
                    BackupExporter.bersihkanFolderBagikan(app)
                } catch (diabaikan: Exception) {
                }
            }
        }
        val hasil = container.databaseManager.buka()
        // Masa aktivasi (prod): catat jam tertinggi untuk deteksi jam mundur. Masa habis
        // TIDAK mengubah rute awal: login, laporan, dan backup tetap bisa dibuka.
        if (hasil is DatabaseManager.Status.Siap) container.penjagaAktivasi.catatWaktuTertinggi()
        _status.value = keStatusAwal(hasil)
        // Keputusan Owner 1: HPP menu ber-resep lama (hanya bahan) → HPP lengkap, sekali saja.
        if (hasil is DatabaseManager.Status.Siap) container.hitungUlangHppSekali()
        if (hasil is DatabaseManager.Status.Siap && container.settingsStore.onboardingSelesai.first()) {
            try {
                PengingatBackupAndroid.jadwalkanHarian(app)
                PengingatStokMenipisWorker.jadwalkanHarian(app)
                PengingatTutupShiftAndroid.jadwalkan(app, container.settingsStore.jamTutupShift.first())
            } catch (diabaikan: Exception) {
            }
        }
    }

    /** "Mulai dari kosong" (R40-AC5). Hanya berjalan bila [konfirmasi] persis "HAPUS". */
    fun mulaiDariKosong(konfirmasi: String): Boolean {
        if (konfirmasi != KONFIRMASI_HAPUS) return false
        viewModelScope.launch {
            _status.value = StatusAwal.Memuat
            val hasil = try {
                container.databaseManager.mulaiDariKosong()
            } catch (e: Throwable) {
                PerekamCrash.catat(e, "mulaiDariKosong")
                DatabaseManager.Status.Gagal(PerekamCrash.rantaiGalat(e))
            }
            if (hasil is DatabaseManager.Status.Siap) container.settingsStore.resetSemua()
            _status.value = keStatusAwal(hasil)
        }
        return true
    }

    private suspend fun keStatusAwal(s: DatabaseManager.Status): StatusAwal = when (s) {
        is DatabaseManager.Status.Siap -> StatusAwal.Siap(ruteAwal())
        DatabaseManager.Status.KunciTidakTerbaca -> StatusAwal.KunciTidakTerbaca
        DatabaseManager.Status.MigrasiGagal -> StatusAwal.MigrasiGagal
        is DatabaseManager.Status.Gagal -> StatusAwal.Gagal(s.detail)
    }

    private suspend fun ruteAwal(): Rute {
        val settings = container.settingsStore
        return when {
            // Flavor prod yang belum aktivasi: layar aktivasi dulu, sebelum apa pun.
            // Flavor demo tidak pakai aktivasi.
            !aktivasiValid() -> Rute.AKTIVASI
            settings.onboardingSelesai.first() -> Rute.LOGIN
            settings.outletAktifId.first() != null -> Rute.KEAMANAN
            else -> Rute.ONBOARDING
        }
    }

    /** true bila aktivasi tidak diperlukan (demo) atau sudah aktif di HP ini. */
    private suspend fun aktivasiValid(): Boolean {
        if (BuildConfig.IS_DEMO) return true
        val deviceId = runCatching {
            Settings.Secure.getString(app.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        }.getOrDefault("")
        val settings = container.settingsStore
        return Aktivasi.statusAktifBerlaku(
            isDemo = BuildConfig.IS_DEMO,
            selesai = settings.aktivasiSelesai.first(),
            deviceIdTersimpan = settings.aktivasiDeviceId.first(),
            deviceIdSekarang = deviceId,
        )
    }

    companion object {
        const val KONFIRMASI_HAPUS = "HAPUS"
        val Factory = pabrikVmApp { c, app -> StartupViewModel(c, app) }
    }
}
