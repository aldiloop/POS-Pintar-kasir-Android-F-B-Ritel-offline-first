package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.CicilanPiutang
import com.pospintar.app.data.dao.BarisPiutang
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.HitungPiutang
import com.pospintar.app.util.NomorWhatsApp
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Isi chat WhatsApp tagihan; [nomor] null = pilih chat sendiri. */
data class TagihanWa(val nomor: String?, val teks: String)

/**
 * Kelola → Piutang (R47-AC1): total "Uang di Luar", daftar urut jatuh tempo, cicilan, dan
 * "Tagih via WA". Semua dari Room lokal (offline).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PiutangViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val outletId = container.settingsStore.outletAktifId

    private val _aktif = MutableStateFlow(true)
    /** true = tab "Belum lunas", false = "Lunas". */
    val aktif: StateFlow<Boolean> = _aktif.asStateFlow()

    val daftar: StateFlow<List<BarisPiutang>> = combine(outletId, _aktif) { o, a -> o to a }
        .flatMapLatest { (o, a) -> if (o == null) flowOf(emptyList()) else repo.toko.observePiutang(o, a) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val total: StateFlow<Long> = outletId
        .flatMapLatest { o -> if (o == null) flowOf(0L) else repo.toko.observeTotalPiutang(o) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    fun pilihTab(aktif: Boolean) { _aktif.value = aktif }

    fun cicilan(piutangId: String): Flow<List<CicilanPiutang>> = repo.toko.observeCicilan(piutangId)

    fun cicil(piutangId: String, jumlah: Long, tunai: Boolean, catatan: String?) {
        viewModelScope.launch {
            val userId = container.sessionManager.sesi.value?.userId
            val h = runCatching { repo.toko.cicil(piutangId, jumlah, tunai, catatan, userId) }.getOrNull()
            _pesan.value = when (h) {
                is HitungPiutang.HasilCicilan.Berhasil ->
                    if (h.lunas) Pesan(R.string.piutang_lunas_pesan, galat = false)
                    else Pesan(R.string.piutang_cicil_berhasil, RupiahFormatter.format(h.sisaBaru), galat = false)
                HitungPiutang.HasilCicilan.SudahLunas -> Pesan(R.string.piutang_sudah_lunas)
                HitungPiutang.HasilCicilan.TanpaShift -> Pesan(R.string.piutang_cicil_butuh_shift)
                else -> Pesan(R.string.piutang_jumlah_tidak_valid)
            }
        }
    }

    /** Susun pesan tagihan semua kasbon aktif pelanggan ini (R47-AC1). */
    suspend fun tagihan(b: BarisPiutang): TagihanWa {
        val outlet = outletId.first()?.let { repo.outlet.ambil(it) }
        val daftar = repo.toko.piutangAktifPelanggan(b.customerId)
        val teks = HitungPiutang.teksTagihan(
            namaToko = outlet?.nama ?: "",
            namaPelanggan = b.namaPelanggan.orEmpty(),
            baris = daftar.map {
                HitungPiutang.BarisTagihan(it.nomorStruk, TanggalFormatter.tanggal(it.createdAt), it.sisaHutang, it.jatuhTempo?.let { t -> TanggalFormatter.tanggal(t) })
            },
        )
        val nomor = (b.telepon?.let { NomorWhatsApp.normalisasi(it) } as? NomorWhatsApp.Hasil.Valid)?.nomor
        return TagihanWa(nomor, teks)
    }

    companion object {
        val Factory = pabrikVm { PiutangViewModel(it) }
    }
}
