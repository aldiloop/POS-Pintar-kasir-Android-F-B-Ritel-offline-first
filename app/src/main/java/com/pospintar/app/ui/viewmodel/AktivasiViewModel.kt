package com.pospintar.app.ui.viewmodel

import android.app.Application
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.BuildConfig
import com.pospintar.app.util.Aktivasi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Kode aktivasi (hanya flavor prod; flavor demo tidak pakai aktivasi).
 *
 * Kode aktivasi adalah kode bertanda tangan digital 109 karakter yang dibuat pemilik dengan kunci
 * privat di komputernya (lihat [Aktivasi] dan README bagian "Kode aktivasi (APK prod)").
 * Pembeli bisa mengetik, menempel, atau memindai QR kode itu.
 *
 * Device ID diambil dari `Settings.Secure.ANDROID_ID`, unik per HP (berubah bila factory
 * reset, dan berbeda tiap aplikasi yang ditandatangani beda). Karena itu status aktif juga
 * menyimpan Device ID yang dipakai saat aktivasi, supaya setelah data aplikasi dihapus
 * aktivasi bisa diulang dengan kode yang sama.
 */
class AktivasiViewModel(
    private val container: AppContainer,
    app: Application,
) : ViewModel() {

    /** Device ID HP ini; "" bila tidak bisa dibaca (aktivasi tidak bisa jalan). */
    val deviceId: String = runCatching {
        Settings.Secure.getString(app.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
    }.getOrDefault("")

    /** false bila APK ini belum berisi kunci publik aktivasi (aktivasi pasti gagal). */
    val kunciTersedia: Boolean = Aktivasi.bacaKunciPublik(BuildConfig.AKTIVASI_KUNCI_PUBLIK) != null

    private val _kode = MutableStateFlow("")
    val kode: StateFlow<String> = _kode.asStateFlow()

    /** Hasil pemeriksaan gagal terakhir (null = tidak ada pesan galat); dipakai layar untuk pesan. */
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
        // Teks disimpan apa adanya (hanya dijadikan huruf besar) supaya salah ketik tetap
        // terlihat. Spasi, baris baru, dan '-' dari WhatsApp diabaikan oleh Aktivasi.periksa.
        // Batas 400 hanya penjaga panjang input.
        _kode.value = baru.uppercase().take(BATAS_PANJANG_INPUT)
        _hasil.value = null
    }

    /**
     * Isi kode dari tempel/QR. Bila [langsungAktifkan] true, kode langsung diperiksa
     * (tetap lewat penjaga [memproses], jadi tekan ganda tidak memproses dua kali).
     */
    fun isiKode(teks: String, langsungAktifkan: Boolean, onBerhasil: () -> Unit) {
        if (_memproses.value) return
        ubahKode(teks.trim())
        if (langsungAktifkan) aktifkan(onBerhasil)
    }

    /**
     * Periksa kode; bila benar, simpan status aktif lalu panggil [onBerhasil].
     * Kode yang salah mengisi [hasil] dengan alasannya (tidak ada batas percobaan:
     * kode adalah tanda tangan ECDSA yang hanya bisa dibuat dengan kunci privat pemilik).
     */
    fun aktifkan(onBerhasil: () -> Unit) {
        if (_memproses.value) return
        _memproses.value = true
        viewModelScope.launch {
            try {
                val kodeDiperiksa = _kode.value
                // Pemeriksaan tanda tangan dijalankan di luar main thread.
                val hasilPeriksa = withContext(Dispatchers.Default) {
                    Aktivasi.periksa(deviceId, BuildConfig.AKTIVASI_KUNCI_PUBLIK, kodeDiperiksa)
                }
                if (hasilPeriksa != Aktivasi.HasilPeriksa.BERHASIL) {
                    _hasil.value = hasilPeriksa
                    return@launch
                }
                _hasil.value = null
                container.settingsStore.setAktivasi(deviceId)
                onBerhasil()
            } finally {
                _memproses.value = false
            }
        }
    }

    companion object {
        private const val BATAS_PANJANG_INPUT = 400

        val Factory = pabrikVmApp { container, app -> AktivasiViewModel(container, app) }
    }
}
