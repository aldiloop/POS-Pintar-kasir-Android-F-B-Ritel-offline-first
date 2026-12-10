package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.payment.HasilTesKoneksi
import com.pospintar.app.payment.MidtransGateway
import com.pospintar.app.payment.XenditGateway
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pengaturan → Pembayaran (T13.6, T13A.2; R16-AC6, R17-AC2, AC7). Owner only.
 *
 * - Penyedia (Midtrans/Xendit), sandbox/production, Server/Secret Key tersamar di SecureStore
 *   (tampil hanya 4 karakter terakhir, tombol hapus).
 * - "Tes Koneksi": validasi format dulu, lalu satu panggilan baca nyata ke gateway
 *   (Midtrans: GET status order tak ada → 404 berarti kunci diterima; Xendit: GET qr_codes).
 * - QRIS statis (fallback), batas nominal manual, metode aktif per outlet.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PembayaranViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    private val kunci = container.kunciGateway

    val penyedia: StateFlow<PenyediaGateway?> = settings.gatewayPenyedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val sandbox: StateFlow<Boolean> = settings.gatewaySandbox
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val qrisStatis: StateFlow<String?> = settings.qrisStatis
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val batasManual: StateFlow<Long> = settings.batasManual
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsStore.BATAS_MANUAL_DEFAULT)
    val batasKasbon: StateFlow<Long> = settings.batasKasbon
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsStore.BATAS_KASBON_DEFAULT)
    val metodeAktif: StateFlow<Set<MetodeBayar>> = settings.outletAktifId
        .flatMapLatest { id ->
            if (id == null) flowOf(MetodeBayar.entries.toSet())
            else settings.metodeAktif(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MetodeBayar.entries.toSet())

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    private val _kunciTerakhir = MutableStateFlow<String?>(null)
    val kunciTerakhir: StateFlow<String?> = _kunciTerakhir.asStateFlow()

    private val _sedangTes = MutableStateFlow(false)
    val sedangTes: StateFlow<Boolean> = _sedangTes.asStateFlow()

    init {
        viewModelScope.launch { muatKunciTerakhir() }
    }

    private suspend fun muatKunciTerakhir() {
        val p = settings.gatewayPenyedia.first() ?: return
        _kunciTerakhir.value = kunci.empatTerakhir(p)
    }

    fun pesanDitampilkan() { _pesan.value = null }

    fun pilihPenyedia(p: PenyediaGateway) {
        viewModelScope.launch {
            settings.setGatewayPenyedia(p)
            _kunciTerakhir.value = kunci.empatTerakhir(p)
        }
    }

    fun setSandbox(sandbox: Boolean) {
        viewModelScope.launch { settings.setGatewaySandbox(sandbox) }
    }

    /** Format kunci (T13.6): Midtrans "SB-Mid-server-…"/"Mid-server-…", Xendit "xnd_…". */
    fun formatKunciValid(penyedia: PenyediaGateway, kunciTeks: String): Boolean = when (penyedia) {
        PenyediaGateway.MIDTRANS -> kunciTeks.startsWith("SB-Mid-server-") || kunciTeks.startsWith("Mid-server-")
        PenyediaGateway.XENDIT -> kunciTeks.startsWith("xnd_")
    }

    fun simpanKunci(penyedia: PenyediaGateway, kunciTeks: String) {
        if (!formatKunciValid(penyedia, kunciTeks.trim())) {
            _pesan.value = Pesan(R.string.gateway_kunci_format_salah)
            return
        }
        kunci.simpan(penyedia, kunciTeks.trim())
        _kunciTerakhir.value = kunci.empatTerakhir(penyedia)
        _pesan.value = Pesan(R.string.gateway_kunci_tersimpan, galat = false)
    }

    fun hapusKunci(penyedia: PenyediaGateway) {
        kunci.hapus(penyedia)
        _kunciTerakhir.value = null
        _pesan.value = Pesan(R.string.gateway_kunci_dihapus, galat = false)
    }

    fun simpanQrisStatis(qris: String) {
        viewModelScope.launch {
            val bersih = qris.trim()
            // R48-AC2: payload EMVCo harus diawali 000201 dan CRC16 (tag 63) cocok.
            val validCrc = runCatching { com.pospintar.app.payment.QrisPayloadBuilder.crcValid(bersih) }.getOrDefault(false)
            if (bersih.isNotEmpty() && (!bersih.startsWith("000201") || !validCrc)) {
                _pesan.value = Pesan(R.string.gateway_qris_statis_salah)
                return@launch
            }
            settings.setQrisStatis(bersih.ifEmpty { null })
            _pesan.value = Pesan(R.string.gateway_qris_statis_tersimpan, galat = false)
        }
    }

    fun simpanBatasManual(batas: Long) {
        viewModelScope.launch {
            settings.setBatasManual(batas)
            _pesan.value = Pesan(R.string.gateway_batas_tersimpan, galat = false)
        }
    }

    /** Keputusan Owner 3: batas total kasbon aktif per pelanggan. Hanya Owner (PENGATURAN_PEMBAYARAN). */
    fun simpanBatasKasbon(batas: Long) {
        if (!RoleGuard.boleh(container.sessionManager.peranAktif.value, Permission.PENGATURAN_PEMBAYARAN)) {
            _pesan.value = Pesan(R.string.akses_ditolak_pesan)
            return
        }
        viewModelScope.launch {
            settings.setBatasKasbon(batas)
            _pesan.value = Pesan(R.string.gateway_batas_kasbon_tersimpan, galat = false)
        }
    }

    fun ubahMetode(metode: MetodeBayar, aktif: Boolean) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val saatIni = settings.metodeAktif(outletId).first().toMutableSet()
            if (aktif) saatIni.add(metode) else saatIni.remove(metode)
            if (saatIni.isEmpty()) {
                _pesan.value = Pesan(R.string.gateway_metode_minimal_satu)
                return@launch
            }
            settings.setMetodeAktif(outletId, saatIni)
        }
    }

    /** Tes koneksi nyata dengan kunci yang sedang diketik (T13A.2). */
    fun tesKoneksi(penyedia: PenyediaGateway, kunciTeks: String, sandbox: Boolean) {
        val kunciBersih = kunciTeks.trim()
        if (!formatKunciValid(penyedia, kunciBersih)) {
            _pesan.value = Pesan(R.string.gateway_kunci_format_salah)
            return
        }
        _sedangTes.value = true
        viewModelScope.launch {
            val hasil: HasilTesKoneksi = try {
                when (penyedia) {
                    PenyediaGateway.MIDTRANS -> MidtransGateway(container.httpClient, kunciBersih, sandbox).tesKoneksi()
                    PenyediaGateway.XENDIT -> XenditGateway(container.httpClient, kunciBersih).tesKoneksi()
                }
            } catch (e: Exception) {
                HasilTesKoneksi.GalatJaringan
            }
            _sedangTes.value = false
            _pesan.value = when (hasil) {
                HasilTesKoneksi.Ok -> Pesan(R.string.gateway_tes_ok, galat = false)
                HasilTesKoneksi.KunciSalah -> Pesan(R.string.gateway_tes_kunci_salah)
                HasilTesKoneksi.GalatJaringan -> Pesan(R.string.gateway_tes_gagal)
            }
        }
    }

    companion object {
        val Factory = pabrikVm { PembayaranViewModel(it) }
    }
}
