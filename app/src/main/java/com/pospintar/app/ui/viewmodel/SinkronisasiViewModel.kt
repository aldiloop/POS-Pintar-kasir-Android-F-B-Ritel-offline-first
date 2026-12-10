package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.sync.HasilTesKoneksi
import com.pospintar.app.sync.PemrosesAntrean
import com.pospintar.app.sync.PendaftaranAwal
import com.pospintar.app.sync.RestSyncApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SinkronisasiState(
    val url: String = "",
    val tokenInput: String = "",
    val tokenTersimpan: String? = null,
    val kode: String = "",
    val aktif: Boolean = false,
    val sedangTes: Boolean = false,
    val tesOk: Boolean = false,
    val selisihJamMs: Long? = null,
    val sedangAktifkan: Boolean = false,
    /** Jumlah entri yang didaftarkan push awal (T10A.10); null = belum pernah diaktifkan. */
    val jumlahDidaftarkan: Int? = null,
    val tampilHapus: Boolean = false,
    val sedangKirimUlang: Boolean = false,
    val pesan: Int? = null,
)

data class SinkronisasiStatus(
    val statusTerakhir: String?,
    val syncTerakhir: Long?,
    val jumlahPending: Int,
    val jumlahDitolak: Int,
    /** Alasan penolakan terbaru dari server (tanpa awalan "DITOLAK: "), null bila tidak ada. */
    val alasanDitolak: String? = null,
)

/**
 * Pengaturan → Sinkronisasi (T10A.10–T10A.11, R44). Hanya Owner (R44-AC1, RoleGuard
 * PENGATURAN_SINKRONISASI; guard navigasi juga memeriksa).
 *
 * Alur: isi URL + token + kode → "Tes Koneksi" (GET /v1/health) → bila berhasil, tombol
 * "Aktifkan" menyala → aktivasi menyimpan konfigurasi, mendaftarkan semua data ke antrean
 * (initial push, T10A.10), lalu menjadwalkan SyncWorker. Token tidak pernah ditampilkan utuh
 * dan tidak pernah masuk pesan/log (R44-AC6).
 */
class SinkronisasiViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    private val konfigurasiSync = container.konfigurasiSync
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    fun boleh(izin: Permission): Boolean = RoleGuard.boleh(sesi.peranAktif.value, izin)

    private val _state = MutableStateFlow(SinkronisasiState())
    val state: StateFlow<SinkronisasiState> = _state.asStateFlow()

    // Jumlah ditolak + alasan dibaca langsung dari antrean (entri diparkir, R44-AC5).
    val status: StateFlow<SinkronisasiStatus> = kotlinx.coroutines.flow.combine(
        settings.syncStatusTerakhir,
        settings.syncTerakhir,
        container.repositori.db.syncDao().observeJumlahPending(),
        container.repositori.db.syncDao().observeJumlahDitolak(),
        container.repositori.db.syncDao().observeAlasanDitolakTerakhir(),
    ) { statusTerakhir, syncTerakhir, pending, ditolak, alasan ->
        SinkronisasiStatus(
            statusTerakhir, syncTerakhir, pending, ditolak,
            alasan?.removePrefix(PemrosesAntrean.AWALAN_DITOLAK)?.trim()?.takeIf { it.isNotEmpty() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SinkronisasiStatus(null, null, 0, 0))

    init {
        viewModelScope.launch {
            val url = settings.syncUrl.first() ?: ""
            val kode = settings.syncKodePerangkat.first() ?: ""
            val aktif = settings.syncAktif.first()
            _state.update {
                it.copy(
                    url = url, kode = kode, aktif = aktif,
                    tokenTersimpan = konfigurasiSync.empatTerakhirToken(),
                )
            }
        }
    }

    fun ubahUrl(v: String) = _state.update { it.copy(url = v, tesOk = false) }
    fun ubahToken(v: String) = _state.update { it.copy(tokenInput = v, tesOk = false) }
    fun ubahKode(v: String) = _state.update { it.copy(kode = v.uppercase().filter { c -> c.isLetterOrDigit() }.take(2), tesOk = false) }
    fun pesanDitampilkan() = _state.update { it.copy(pesan = null) }
    fun tampilHapus(v: Boolean) = _state.update { it.copy(tampilHapus = v) }

    private fun validasi(): Int? {
        val s = _state.value
        if (s.url.isBlank()) return R.string.sync_url_kosong
        if (!s.url.trim().startsWith("https://")) return R.string.sync_url_harus_https
        if (s.tokenInput.isBlank() && s.tokenTersimpan == null) return R.string.sync_token_kosong
        if (s.kode.length != 2) return R.string.sync_kode_tidak_valid
        return null
    }

    /** Simpan URL/kode/token (tanpa mengaktifkan), lalu GET /v1/health (R44-AC1). */
    fun tesKoneksi() {
        val galat = validasi()
        if (galat != null) {
            _state.update { it.copy(pesan = galat) }
            return
        }
        if (_state.value.sedangTes) return
        _state.update { it.copy(sedangTes = true, selisihJamMs = null) }
        viewModelScope.launch {
            try {
                val s = _state.value
                konfigurasiSync.simpanUrl(s.url.trim().removeSuffix("/"))
                konfigurasiSync.simpanKode(s.kode)
                if (s.tokenInput.isNotBlank()) konfigurasiSync.simpanToken(s.tokenInput.trim())
                val konfigurasi = konfigurasiSync.baca()
                if (konfigurasi == null) {
                    _state.update { it.copy(sedangTes = false, pesan = R.string.sync_tes_gagal) }
                    return@launch
                }
                val api = RestSyncApi(container.httpClient, konfigurasi)
                when (val hasil = api.tesKoneksi()) {
                    is HasilTesKoneksi.Ok -> {
                        val selisih = kotlin.math.abs(hasil.selisihJamMs)
                        _state.update {
                            it.copy(
                                sedangTes = false, tesOk = true,
                                selisihJamMs = hasil.selisihJamMs,
                                tokenTersimpan = konfigurasiSync.empatTerakhirToken(),
                                tokenInput = "",
                                pesan = if (selisih > RestSyncApi.BATAS_SELISIH_JAM_MS) R.string.sync_jam_tidak_tepat else R.string.sync_tes_berhasil,
                            )
                        }
                    }
                    HasilTesKoneksi.TokenDitolak -> _state.update { it.copy(sedangTes = false, pesan = R.string.sync_tes_token_ditolak) }
                    is HasilTesKoneksi.Gagal -> _state.update { it.copy(sedangTes = false, pesan = R.string.sync_tes_gagal) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(sedangTes = false, pesan = R.string.sync_tes_gagal) }
            }
        }
    }

    /** Aktivasi hanya setelah tes berhasil (R44-AC2): initial push + jadwalkan worker. */
    fun aktifkan() {
        if (!_state.value.tesOk) {
            _state.update { it.copy(pesan = R.string.sync_tes_dulu) }
            return
        }
        if (_state.value.sedangAktifkan) return
        _state.update { it.copy(sedangAktifkan = true) }
        viewModelScope.launch {
            try {
                val db = container.repositori.db
                val jumlah = PendaftaranAwal(db).daftarkanSemua(System.currentTimeMillis())
                settings.setSyncAktif(true)
                settings.setSyncDitolak(0)
                container.perbaruiSync()
                container.jadwalkanSyncSekali()
                _state.update { it.copy(sedangAktifkan = false, aktif = true, jumlahDidaftarkan = jumlah, pesan = R.string.sync_aktifkan_selesai) }
            } catch (e: Exception) {
                _state.update { it.copy(sedangAktifkan = false, pesan = R.string.sync_tes_gagal) }
            }
        }
    }

    fun sinkronkanSekarang() {
        container.jadwalkanSyncSekali()
    }

    /**
     * Kembalikan entri yang ditolak server ke antrean kirim, lalu jalankan sync (R43-AC2).
     * Hanya Owner (RoleGuard PENGATURAN_SINKRONISASI).
     */
    fun kirimUlangDitolak() {
        if (!boleh(Permission.PENGATURAN_SINKRONISASI)) {
            _state.update { it.copy(pesan = R.string.sync_kirim_ulang_tidak_boleh) }
            return
        }
        if (_state.value.sedangKirimUlang) return
        _state.update { it.copy(sedangKirimUlang = true) }
        viewModelScope.launch {
            try {
                container.repositori.db.syncDao().kirimUlangDitolak()
                container.jadwalkanSyncSekali()
                _state.update { it.copy(sedangKirimUlang = false, pesan = R.string.sync_kirim_ulang_selesai) }
            } catch (e: Exception) {
                _state.update { it.copy(sedangKirimUlang = false, pesan = R.string.sync_kirim_ulang_gagal) }
            }
        }
    }

    /** Hapus konfigurasi → kembali ke NoOp tanpa menghapus data lokal (R44-AC3). */
    fun hapusKonfigurasi() {
        viewModelScope.launch {
            konfigurasiSync.hapus()
            container.perbaruiSync()
            _state.update {
                it.copy(
                    tampilHapus = false, aktif = false, tesOk = false,
                    url = "", tokenInput = "", tokenTersimpan = null, kode = "",
                )
            }
        }
    }

    companion object {
        val Factory = pabrikVm { SinkronisasiViewModel(it) }
    }
}
