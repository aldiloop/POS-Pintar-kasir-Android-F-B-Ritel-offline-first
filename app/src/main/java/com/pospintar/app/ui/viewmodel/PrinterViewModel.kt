package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.printer.HasilCetak
import com.pospintar.app.printer.PengaturanPrinter
import com.pospintar.app.printer.PerangkatBluetooth
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pengaturan → Printer (T9A.4, R42-AC1/AC2, R32-AC5/AC6). Hanya Owner/Manager (ATUR_PRINTER);
 * dicek di sini selain di guard rute (R25-AC3). Izin runtime diminta oleh layar, bukan di sini.
 */
class PrinterViewModel(private val container: AppContainer) : ViewModel() {
    private val store = container.printerStore
    private val manager = container.printerManager
    private val sesi = container.sessionManager

    val pengaturan: StateFlow<PengaturanPrinter> = store.pengaturan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PengaturanPrinter())

    private val _terpasang = MutableStateFlow<List<PerangkatBluetooth>>(emptyList())
    val terpasang: StateFlow<List<PerangkatBluetooth>> = _terpasang.asStateFlow()

    /** Perangkat terdekat hasil pencarian (Android 12+ saja). */
    private val _ditemukan = MutableStateFlow<List<PerangkatBluetooth>>(emptyList())
    val ditemukan: StateFlow<List<PerangkatBluetooth>> = _ditemukan.asStateFlow()

    private val _mencari = MutableStateFlow(false)
    val mencari: StateFlow<Boolean> = _mencari.asStateFlow()

    private val _status = MutableStateFlow<StatusCetak>(StatusCetak.Diam)
    val status: StateFlow<StatusCetak> = _status.asStateFlow()

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    private fun boleh() = RoleGuard.boleh(sesi.peranAktif.value, Permission.ATUR_PRINTER)

    fun adaBluetooth() = manager.adaBluetooth()
    fun bluetoothAktif() = manager.bluetoothAktif()
    fun izinConnect() = manager.izinConnect()

    fun muatTerpasang() {
        _terpasang.value = manager.perangkatTerpasang()
    }

    fun mulaiCari() {
        if (!boleh()) return
        _ditemukan.value = emptyList()
        _mencari.value = manager.mulaiCari()
    }

    fun berhentiCari() {
        manager.hentikanCari()
        _mencari.value = false
    }

    fun ditemukan(p: PerangkatBluetooth) {
        if (_terpasang.value.any { it.alamat == p.alamat }) return
        _ditemukan.update { l -> if (l.any { it.alamat == p.alamat }) l else l + p }
    }

    fun pilih(p: PerangkatBluetooth) = ubah { store.pilihPrinter(p.nama, p.alamat) }
    fun lupakan() = ubah { store.lupakanPrinter() }
    fun setKolom(k: Int) = ubah { store.setKolom(k) }
    fun setPotong(v: Boolean) = ubah { store.setPotong(v) }
    fun setCetakOtomatis(v: Boolean) = ubah { store.setCetakOtomatis(v) }
    fun setQrRaster(v: Boolean) = ubah { store.setQrRaster(v) }
    fun setQrNomorStruk(v: Boolean) = ubah { store.setQrNomorStruk(v) }

    private fun ubah(blok: suspend () -> Unit) {
        if (!boleh()) {
            _pesan.value = Pesan(R.string.akses_ditolak_pesan)
            return
        }
        viewModelScope.launch { blok() }
    }

    fun tesCetak() {
        if (!boleh() || _status.value == StatusCetak.Mencetak) return
        _status.value = StatusCetak.Mencetak
        viewModelScope.launch {
            _status.value = when (val h = container.layananCetak.tesCetak()) {
                HasilCetak.Berhasil -> StatusCetak.Berhasil
                is HasilCetak.Gagal -> StatusCetak.Gagal(pesanGagalCetak(h.alasan))
            }
        }
    }

    /** Cetak struk contoh (R46-AC5) untuk memeriksa tata letak 58/80 mm. */
    fun tesCetakStruk() {
        if (!boleh() || _status.value == StatusCetak.Mencetak) return
        _status.value = StatusCetak.Mencetak
        viewModelScope.launch {
            val waktu = com.pospintar.app.util.TanggalFormatter.tanggalJam(System.currentTimeMillis())
            _status.value = when (val h = container.layananCetak.tesCetakStruk(waktu)) {
                HasilCetak.Berhasil -> StatusCetak.Berhasil
                is HasilCetak.Gagal -> StatusCetak.Gagal(pesanGagalCetak(h.alasan))
            }
        }
    }

    fun tutupStatus() {
        _status.value = StatusCetak.Diam
    }

    fun pesanDitampilkan() {
        _pesan.value = null
    }

    override fun onCleared() {
        manager.hentikanCari()
    }

    companion object {
        val Factory = pabrikVm { PrinterViewModel(it) }
    }
}
