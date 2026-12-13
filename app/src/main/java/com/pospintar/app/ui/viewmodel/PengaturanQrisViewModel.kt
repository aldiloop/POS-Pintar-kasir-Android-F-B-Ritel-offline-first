package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RetensiFotoBukti
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Pengaturan → Konfirmasi QRIS & foto bukti (bagian 1; Owner, [Permission.PENGATURAN_PEMBAYARAN]):
 * ambang checklist, retensi foto bukti, dan fitur lanjutan opt-in (OCR, deteksi notifikasi).
 */
class PengaturanQrisViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore

    val ambang: StateFlow<Long> = settings.ambangChecklistQris
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsStore.AMBANG_CHECKLIST_QRIS_DEFAULT)
    val retensi: StateFlow<RetensiFotoBukti> = settings.retensiFotoBukti
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RetensiFotoBukti.SETELAH_REKONSILIASI)
    val ocr: StateFlow<Boolean> = settings.ocrFotoBuktiAktif
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val deteksiNotifikasi: StateFlow<Boolean> = settings.deteksiNotifikasiAktif
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val sumberTepercaya: StateFlow<Set<String>> = settings.sumberNotifikasiTepercaya
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    val sumberTerlihat: StateFlow<Set<String>> = settings.sumberNotifikasiTerlihat
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun setSumberTepercaya(paket: String, percaya: Boolean) {
        if (!boleh()) return
        viewModelScope.launch { settings.setSumberNotifikasiTepercaya(paket, percaya) }
    }

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    fun pesanDitampilkan() { _pesan.value = null }

    private fun boleh(): Boolean {
        val ok = RoleGuard.boleh(container.sessionManager.peranAktif.value, Permission.PENGATURAN_PEMBAYARAN)
        if (!ok) _pesan.value = Pesan(R.string.akses_ditolak_pesan)
        return ok
    }

    fun simpanAmbang(nilai: Long) {
        if (!boleh()) return
        viewModelScope.launch {
            settings.setAmbangChecklistQris(nilai)
            _pesan.value = Pesan(R.string.pengaturan_qris_tersimpan, galat = false)
        }
    }

    fun pilihRetensi(r: RetensiFotoBukti) {
        if (!boleh()) return
        viewModelScope.launch {
            settings.setRetensiFotoBukti(r)
            // Terapkan segera (mis. dari "jangan hapus" ke "7 hari").
            runCatching { container.bersihkanFotoBuktiSekarang() }
        }
    }

    fun setOcr(aktif: Boolean) {
        if (!boleh()) return
        viewModelScope.launch { settings.setOcrFotoBuktiAktif(aktif) }
    }

    fun setDeteksiNotifikasi(aktif: Boolean) {
        if (!boleh()) return
        viewModelScope.launch { settings.setDeteksiNotifikasiAktif(aktif) }
    }

    companion object {
        val Factory = pabrikVm { PengaturanQrisViewModel(it) }
    }
}
