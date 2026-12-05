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

    private val _memproses = MutableStateFlow(false)
    val memproses: StateFlow<Boolean> = _memproses.asStateFlow()

    /** true bila status aktif tersimpan dan Device ID-nya sama dengan HP ini. */
    suspend fun sudahAktif(): Boolean {
        if (BuildConfig.IS_DEMO) return true
        val settings = container.settingsStore
        return settings.aktivasiSelesai.first() &&
            settings.aktivasiDeviceId.first() == deviceId &&
            deviceId.isNotBlank()
    }

    fun ubahKode(baru: String) {
        // Hanya huruf/angka yang dipakai kode; tampilkan huruf besar.
        _kode.value = baru.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(9)
        _galat.value = false
    }

    /**
     * Periksa kode; bila benar, simpan status aktif lalu panggil [onBerhasil].
     * Kode yang salah hanya menyalakan [galat] (tidak ada batas percobaan — kode tidak
     * bisa ditebak: 32^8 kombinasi dan terikat Device ID).
     */
    fun aktifkan(onBerhasil: () -> Unit) {
        if (_memproses.value) return
        viewModelScope.launch {
            _memproses.value = true
            try {
                val benar = deviceId.isNotBlank() &&
                    Aktivasi.kodeBenar(deviceId, BuildConfig.AKTIVASI_SECRET, _kode.value)
                if (!benar) {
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
