package com.pospintar.app.ui.viewmodel

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.BuildConfig
import com.pospintar.app.R
import com.pospintar.app.data.DataDemo
import com.pospintar.app.data.ModeUsaha
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingState(
    val langkah: Int = 1,
    val mode: ModeUsaha? = null,
    val namaOutlet: String = "",
    val pakaiDemo: Boolean? = null,
    val sedangProses: Boolean = false,
    @StringRes val galat: Int? = null,
    val selesai: Boolean = false,
    /** Pilihan data demo hanya ada di flavor demo; prod selalu "Mulai kosong". */
    val demoTersedia: Boolean = BuildConfig.IS_DEMO,
) {
    val bolehLanjut: Boolean
        get() = when (langkah) {
            1 -> mode != null
            2 -> namaOutlet.trim().length in 1..PANJANG_NAMA_MAKS
            else -> pakaiDemo != null && !sedangProses
        }

    companion object {
        const val JUMLAH_LANGKAH = 3
        const val PANJANG_NAMA_MAKS = 60
    }
}

/**
 * Onboarding 3 langkah (T2.7, R2): jenis usaha → nama outlet → data demo/kosong.
 * Tidak meminta izin apa pun (R2-AC4). Setelah langkah 3 data dibuat, lalu layar keamanan tampil;
 * status "onboarding selesai" baru disimpan setelah peringatan kunci dicentang (T2.9).
 */
class OnboardingViewModel(private val container: AppContainer) : ViewModel() {

    // Prod: langsung "Mulai kosong" (pakaiDemo = false) supaya langkah 3 bisa dilanjut
    // tanpa memilih; pilihan demo tidak pernah ditawarkan di prod.
    private val _state = MutableStateFlow(
        OnboardingState(pakaiDemo = if (BuildConfig.IS_DEMO) null else false)
    )
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    fun pilihMode(mode: ModeUsaha) = _state.update { it.copy(mode = mode) }

    fun ubahNama(nama: String) =
        _state.update { it.copy(namaOutlet = nama.take(OnboardingState.PANJANG_NAMA_MAKS), galat = null) }

    fun pakaiNamaDemo() = ubahNama(DataDemo.NAMA_OUTLET)

    /** Abaikan pilihan demo di flavor prod (tombolnya juga tidak ditampilkan). */
    fun pilihData(pakaiDemo: Boolean) =
        _state.update { it.copy(pakaiDemo = pakaiDemo && BuildConfig.IS_DEMO) }

    fun kembali() = _state.update { if (it.langkah > 1) it.copy(langkah = it.langkah - 1, galat = null) else it }

    fun lanjut() {
        val s = _state.value
        if (!s.bolehLanjut) {
            if (s.langkah == 2) _state.update { it.copy(galat = R.string.onboarding_nama_wajib) }
            return
        }
        if (s.langkah < OnboardingState.JUMLAH_LANGKAH) {
            _state.update { it.copy(langkah = it.langkah + 1, galat = null) }
        } else {
            selesaikan()
        }
    }

    private fun selesaikan() {
        val s = _state.value
        val mode = s.mode ?: return
        // Pertahanan terakhir: prod tidak pernah seed demo walau state sempat berisi true.
        val pakaiDemo = s.pakaiDemo == true && BuildConfig.IS_DEMO
        val nama = s.namaOutlet.trim()
        _state.update { it.copy(sedangProses = true, galat = null) }
        viewModelScope.launch {
            try {
                val repo = container.repositori
                val outletId = if (pakaiDemo) {
                    repo.demoSeeder.seedJikaPerlu(mode, nama)
                } else {
                    // Bila onboarding sempat terhenti setelah data dibuat, pakai outlet yang sudah ada.
                    repo.outlet.ambilPertama()?.id
                        ?: repo.outlet.buatOutletKosong(nama, mode, NAMA_OWNER_AWAL).id
                }
                val outlet = repo.outlet.ambil(outletId)
                if (outlet != null && outlet.mode != mode) {
                    repo.outlet.terapkanModeAwal(outletId, mode)
                } else {
                    container.settingsStore.setOutletAktif(outletId, mode)
                }
                _state.update { it.copy(sedangProses = false, selesai = true) }
            } catch (e: Exception) {
                _state.update { it.copy(sedangProses = false, galat = R.string.onboarding_gagal_simpan) }
            }
        }
    }

    companion object {
        /** Nama awal akun Owner pada "Mulai kosong"; dapat diubah Owner nanti. */
        const val NAMA_OWNER_AWAL = "Pemilik"
        val Factory = pabrikVm { OnboardingViewModel(it) }
    }
}
