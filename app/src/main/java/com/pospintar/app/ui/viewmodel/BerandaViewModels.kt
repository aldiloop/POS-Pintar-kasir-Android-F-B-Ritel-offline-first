package com.pospintar.app.ui.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.DemoSeeder
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Layar keamanan setelah onboarding langkah 3 (T2.9, R40-AC6) dan setelah Reset Data Demo.
 * Membuat kode pemulihan untuk Owner (T5A.3, R41-AC1). Lanjut hanya bila kode sudah disimpan
 * (ketik ulang 4 karakter terakhir) dan "Saya mengerti" dicentang.
 */
class KeamananViewModel(private val container: AppContainer) : ViewModel() {
    private val _dimengerti = MutableStateFlow(false)
    val dimengerti: StateFlow<Boolean> = _dimengerti.asStateFlow()

    val kode = PemegangKode()

    private val _kodeDisimpan = MutableStateFlow(false)
    val kodeDisimpan: StateFlow<Boolean> = _kodeDisimpan.asStateFlow()

    private val _galat = MutableStateFlow(false)
    val galat: StateFlow<Boolean> = _galat.asStateFlow()

    init {
        buatKode()
    }

    /** Kode dibuat ulang setiap layar ini tampil sampai pengguna mengonfirmasi (hash lama ditimpa). */
    fun buatKode() {
        _galat.value = false
        viewModelScope.launch {
            try {
                // Hanya selama onboarding/reset demo belum selesai; setelah itu kode dibuat ulang
                // lewat Pengaturan → Keamanan dengan PIN Owner (R41-AC7).
                if (container.settingsStore.onboardingSelesai.first()) {
                    _galat.value = true
                    return@launch
                }
                val auth = container.repositori.auth
                val owner = auth.ownerAktif().firstOrNull()
                if (owner == null) {
                    _galat.value = true
                    return@launch
                }
                kode.pasang(auth.buatKodeAwal(owner.id))
            } catch (e: Exception) {
                _galat.value = true
            }
        }
    }

    fun cocokkanKode(isian: String): Boolean {
        val ok = kode.cocokkan(isian)
        if (ok) _kodeDisimpan.value = true
        return ok
    }

    fun ubahDimengerti(v: Boolean) {
        _dimengerti.value = v
    }

    /** Onboarding dianggap selesai hanya setelah kode disimpan dan "Saya mengerti" dicentang. */
    fun selesai(lanjut: () -> Unit) {
        if (!_dimengerti.value || !_kodeDisimpan.value) return
        viewModelScope.launch {
            container.settingsStore.setOnboardingSelesai(true)
            lanjut()
        }
    }

    override fun onCleared() = kode.bersihkan()

    companion object {
        val Factory = pabrikVm { KeamananViewModel(it) }
    }
}

data class PengaturanState(
    val modeAktif: ModeUsaha? = null,
    /** Mode yang diminta tetapi menunggu konfirmasi karena ada bill terbuka (R4-AC4). */
    val modeMenunggu: ModeUsaha? = null,
    val jumlahBillTerbuka: Int = 0,
    val adaDataDemo: Boolean = false,
    val sedangProses: Boolean = false,
    @StringRes val pesan: Int? = null,
)

/**
 * Pengaturan dasar: ganti mode (T2.8) dan Reset Data Demo (T4.6).
 * Pembatasan per peran (T5.6): mode Owner/Manager; reset demo, backup, keamanan Owner.
 * Dicek di sini dan di repository, bukan hanya dengan menyembunyikan menu (R25-AC3).
 */
class PengaturanViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    private val repo get() = container.repositori
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    /** Jumlah entri antrean sync yang belum terkirim (T10.5). */
    val jumlahPending: StateFlow<Int> = repo.db.syncDao().observeJumlahPending()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Mode Pemula (default aktif); saklar hanya untuk Owner (digate juga di layar). */
    val modePemula: StateFlow<Boolean> = settings.modePemula
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setModePemula(aktif: Boolean) {
        if (sesi.peranAktif.value != Peran.OWNER) return
        viewModelScope.launch { settings.setModePemula(aktif) }
    }

    /** Tema gelap (default mati = terang/putih); saklar boleh dipakai semua peran. */
    val temaGelap: StateFlow<Boolean> = settings.temaGelap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setTemaGelap(aktif: Boolean) {
        viewModelScope.launch { settings.setTemaGelap(aktif) }
    }

    /** Waktu sync sukses terakhir; null bila belum pernah terkirim (T10.5). */
    val syncTerakhir: StateFlow<Long?> = settings.syncTerakhir
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _resetSelesai = MutableStateFlow(false)
    /** true setelah Reset Data Demo: sesi keluar, layar keamanan (kode pemulihan baru) tampil. */
    val resetSelesai: StateFlow<Boolean> = _resetSelesai.asStateFlow()

    fun boleh(izin: Permission): Boolean = RoleGuard.boleh(sesi.peranAktif.value, izin)

    private val _state = MutableStateFlow(PengaturanState())
    val state: StateFlow<PengaturanState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.mode.collect { m -> _state.update { it.copy(modeAktif = m) } }
        }
        viewModelScope.launch {
            val ada = repo.demoSeeder.adaDataDemo()
            _state.update { it.copy(adaDataDemo = ada) }
        }
    }

    fun mintaGantiMode(modeBaru: ModeUsaha) {
        if (modeBaru == _state.value.modeAktif || _state.value.sedangProses) return
        if (!boleh(Permission.GANTI_MODE)) {
            _state.update { it.copy(pesan = R.string.akses_ditolak_pesan) }
            return
        }
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val terbuka = repo.outlet.jumlahBillTerbuka(outletId)
            if (terbuka > 0) {
                _state.update { it.copy(modeMenunggu = modeBaru, jumlahBillTerbuka = terbuka) }
            } else {
                terapkanMode(outletId, modeBaru)
            }
        }
    }

    fun konfirmasiGantiMode() {
        val mode = _state.value.modeMenunggu ?: return
        _state.update { it.copy(modeMenunggu = null) }
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            terapkanMode(outletId, mode)
        }
    }

    fun batalGantiMode() = _state.update { it.copy(modeMenunggu = null) }

    private suspend fun terapkanMode(outletId: String, mode: ModeUsaha) {
        val userId = sesi.sesi.value?.userId ?: return
        _state.update { it.copy(sedangProses = true) }
        try {
            repo.outlet.gantiMode(outletId, mode, userId = userId)
            _state.update {
                it.copy(
                    sedangProses = false,
                    pesan = if (mode == ModeUsaha.RETAIL) R.string.pengaturan_mode_diganti_ritel
                    else R.string.pengaturan_mode_diganti_fnb,
                )
            }
        } catch (e: Exception) {
            _state.update { it.copy(sedangProses = false, pesan = R.string.galat_umum) }
        }
    }

    /** Reset Data Demo (R36-AC8). Mengembalikan false bila konfirmasi bukan "RESET". */
    fun resetDataDemo(konfirmasi: String): Boolean {
        if (konfirmasi != DemoSeeder.KONFIRMASI_RESET) return false
        val userId = sesi.sesi.value?.userId ?: return false
        if (!boleh(Permission.RESET_DATA_DEMO)) return false
        _state.update { it.copy(sedangProses = true) }
        viewModelScope.launch {
            try {
                val mode = _state.value.modeAktif ?: ModeUsaha.RETAIL
                val hasil = repo.demoSeeder.resetDataDemo(konfirmasi, mode, userId = userId)
                if (hasil is DemoSeeder.HasilReset.Berhasil) {
                    settings.setOutletAktif(hasil.outletId, mode)
                    // Akun lama ikut terhapus: sesi keluar, Owner demo baru butuh kode pemulihan baru.
                    settings.setOnboardingSelesai(false)
                    _state.update { it.copy(sedangProses = false) }
                    sesi.keluar()
                    _resetSelesai.value = true
                } else {
                    _state.update { it.copy(sedangProses = false) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(sedangProses = false, pesan = R.string.galat_umum) }
            }
        }
        return true
    }

    fun pesanDitampilkan() = _state.update { it.copy(pesan = null) }

    companion object {
        val Factory = pabrikVm { PengaturanViewModel(it) }
    }
}
