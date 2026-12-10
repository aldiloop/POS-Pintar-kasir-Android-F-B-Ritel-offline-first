package com.pospintar.app.ui.viewmodel

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.BuildConfig
import com.pospintar.app.util.Aktivasi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Kode aktivasi (hanya flavor prod; flavor demo tidak pakai aktivasi).
 *
 * Device ID diambil dari `Settings.Secure.ANDROID_ID` — unik per HP (berubah bila
 * factory reset, dan berbeda tiap aplikasi yang ditandatangani beda; karena itu status
 * aktif juga menyimpan Device ID yang dipakai saat aktivasi, supaya setelah reset
 * aplikasi bisa minta aktivasi ulang dengan kode yang sama).
 */
class AktivasiViewModel(
    private val container: AppContainer,
    app: Application,
) : ViewModel() {

    /** Device ID HP ini; "" bila tidak bisa dibaca (aktivasi tidak bisa jalan). */
    val deviceId: String = runCatching {
        Settings.Secure.getString(app.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
    }.getOrDefault("")

    private val _kode = MutableStateFlow("")
    val kode: StateFlow<String> = _kode.asStateFlow()

    private val _galat = MutableStateFlow(false)
    val galat: StateFlow<Boolean> = _galat.asStateFlow()

    /** Hasil pemeriksaan terakhir (null = belum diperiksa); dipakai layar untuk pesan. */
    private val _hasil = MutableStateFlow<Aktivasi.HasilPeriksa?>(null)
    val hasil: StateFlow<Aktivasi.HasilPeriksa?> = _hasil.asStateFlow()

    private val _memproses = MutableStateFlow(false)
    val memproses: StateFlow<Boolean> = _memproses.asStateFlow()

    /** true bila status aktif tersimpan dan Device ID-nya sama dengan HP ini. */
    suspend fun sudahAktif(): Boolean {
        val settings = container.settingsStore
        return Aktivasi.statusAktifBerlaku(
            isDemo = BuildConfig.IS_DEMO,
            selesai = settings.aktivasiSelesai.first(),
            deviceIdTersimpan = settings.aktivasiDeviceId.first(),
            deviceIdSekarang = deviceId,
        )
    }

    fun ubahKode(baru: String) {
        // Kode tanda tangan 103 karakter (bisa ditempel dengan '-' / spasi / baris baru).
        // Batas 400 hanya penjaga panjang input; pemeriksaan format ada di Aktivasi.periksa.
        _kode.value = baru.uppercase().take(400)
        _galat.value = false
        _hasil.value = null
    }

    /**
     * Periksa kode; bila benar, simpan status aktif lalu panggil [onBerhasil].
     * Kode yang salah menyalakan [galat] dan mengisi [hasil] (tidak ada batas percobaan:
     * kode adalah tanda tangan ECDSA yang hanya bisa dibuat dengan kunci privat pemilik).
     */
    fun aktifkan(onBerhasil: () -> Unit) {
        if (_memproses.value) return
        viewModelScope.launch {
            _memproses.value = true
            try {
                val hasilPeriksa = Aktivasi.periksa(
                    deviceId,
                    BuildConfig.AKTIVASI_KUNCI_PUBLIK,
                    _kode.value,
                )
                _hasil.value = hasilPeriksa
                if (hasilPeriksa != Aktivasi.HasilPeriksa.BERHASIL) {
                    _galat.value = true
                    return@launch
                }
                container.settingsStore.setAktivasi(deviceId)
                onBerhasil()
            } finally {
                _memproses.value = false
            }
        }
    }

    companion object {
        val Factory = pabrikVmApp { container, app -> AktivasiViewModel(container, app) }
    }
}
