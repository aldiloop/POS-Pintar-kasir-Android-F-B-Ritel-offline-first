package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.util.Aktivasi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel untuk shell navigasi utama (bottom nav + lembar Lainnya/Akun).
 * Menggantikan bagian BerandaViewModel yang dipakai navigasi; isi Beranda (grid produk,
 * grid meja, banner) sudah dihapus bersama layarnya.
 */
class NavigasiViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    /** Mode usaha outlet aktif (Ritel/F&B); menentukan baris Meja di lembar Lainnya. */
    val mode: StateFlow<ModeUsaha?> = settings.mode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Onboarding selesai; dipakai layar aktivasi untuk memilih tujuan setelah aktivasi. */
    val onboardingSelesai: StateFlow<Boolean> = settings.onboardingSelesai
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Outlet sudah dibuat; dipakai layar aktivasi untuk memilih tujuan setelah aktivasi. */
    val outletAktifId: StateFlow<String?> = settings.outletAktifId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Nama outlet aktif untuk chip di top bar Kelola (hanya tampilan). Repositori baru ada setelah
     * database terbuka; bila belum, chip disembunyikan dan dicoba lagi saat layar dibuka ulang.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val namaOutlet: StateFlow<String?> = settings.outletAktifId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else runCatching { container.repositori.outlet.observe(id).map { it?.nama } }.getOrDefault(flowOf(null))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Pengguna yang sedang login (nama + peran untuk lembar Akun di bottom nav). */
    val sesiAktif: StateFlow<com.pospintar.app.ui.navigation.Sesi?> = sesi.sesi
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Status masa berlaku aktivasi (prod); null = belum dihitung. Demo selalu TidakPerlu.
     * Dipakai banner H-7/tenggang dan blokir layar penjualan baru.
     */
    val statusMasa: StateFlow<Aktivasi.StatusMasa?> = container.penjagaAktivasi.status
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), container.penjagaAktivasi.statusAwal)

    fun kunci() = sesi.kunciSekarang()

    fun keluar() {
        sesi.keluar()
    }

    companion object {
        val Factory = pabrikVm { NavigasiViewModel(it) }
    }
}
