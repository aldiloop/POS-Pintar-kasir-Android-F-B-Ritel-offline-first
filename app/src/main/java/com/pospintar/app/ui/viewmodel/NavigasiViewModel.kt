package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Shift
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel untuk shell navigasi utama (bottom nav + lembar Lainnya/Akun).
 * Menggantikan bagian BerandaViewModel yang dipakai navigasi; isi Beranda (grid produk,
 * grid meja, banner) sudah dihapus bersama layarnya.
 */
class NavigasiViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    private val repo = container.repositori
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

    /** Mode Pemula (default aktif): UI disederhanakan + tema putih bersih. */
    val modePemula: StateFlow<Boolean> = settings.modePemula
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** Ubah Mode Pemula dari lembar Akun (hanya Owner, seperti Pengaturan). */
    fun setModePemula(aktif: Boolean) {
        if (sesi.peranAktif.value != Peran.OWNER) return
        viewModelScope.launch { settings.setModePemula(aktif) }
    }

    /** Pengguna yang sedang login (nama + peran untuk lembar Akun di bottom nav). */
    val sesiAktif: StateFlow<com.pospintar.app.ui.navigation.Sesi?> = sesi.sesi
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Shift terbuka kasir yang login; null = belum buka shift. */
    val shiftTerbuka: StateFlow<Shift?> = combine(
        settings.outletAktifId, sesi.sesi,
    ) { outletId, s -> outletId to s?.userId }
        .flatMapLatest { (outletId, userId) ->
            if (outletId == null || userId == null) flowOf(null)
            else repo.shift.observeShiftTerbuka(outletId, userId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Sekali per login: Mode Pemula membuka shift modal Rp0 saat pertama masuk Kasir. */
    private var shiftPemulaDibuka = false

    fun bukaShiftPemulaSekali() {
        if (shiftPemulaDibuka) return
        shiftPemulaDibuka = true
        viewModelScope.launch {
            // Tunggu nilai tersimpan yang asli (first() DataStore), bukan nilai awal
            // stateIn — supaya pengguna yang mematikan Mode Pemula tidak ikut dibuka shift.
            if (!settings.modePemula.first()) return@launch
            val outletId = settings.outletAktifId.first()
            val kasirId = sesi.sesi.value?.userId
            if (outletId != null && kasirId != null) {
                // Bila shift sudah terbuka, bukaShift ditolak dan diabaikan — tetap lanjut.
                runCatching { repo.shift.bukaShift(outletId, kasirId, 0L) }
            }
        }
    }

    fun kunci() = sesi.kunciSekarang()

    fun keluar() {
        shiftPemulaDibuka = false
        sesi.keluar()
    }

    companion object {
        val Factory = pabrikVm { NavigasiViewModel(it) }
    }
}
