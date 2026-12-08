package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.User
import com.pospintar.app.data.repository.EntriOpname
import com.pospintar.app.data.repository.HasilOpname
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.StockOpname
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Alasan selisih opname (R47-AC3). Teks disimpan di catatan mutasi. */
enum class AlasanOpname(val teks: String, val label: Int) {
    HILANG("Hilang", R.string.opname_hilang),
    RUSAK("Rusak", R.string.opname_rusak),
    SALAH_CATAT("Salah catat", R.string.opname_salah_catat),
}

/** Isian satu produk; [fisik] null = belum dihitung (tidak diubah). */
data class IsianOpname(val fisik: Int? = null, val alasan: AlasanOpname? = null)

data class OpnameState(
    val isian: Map<String, IsianOpname> = emptyMap(),
    val sedangProses: Boolean = false,
    val butuhPinPemilik: Boolean = false,
    val pesan: Pesan? = null,
)

/**
 * Produk & Stok → Stock Opname (R47-AC3): hitung stok fisik, selisih otomatis, alasan wajib,
 * PIN Pemilik bila selisih besar dan pelaku bukan Pemilik. Simpan = mutasi ADJUSTMENT + AuditLog.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StockOpnameViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val _kata = MutableStateFlow("")
    val kata: StateFlow<String> = _kata.asStateFlow()

    private val semua = container.settingsStore.outletAktifId
        .flatMapLatest { o -> if (o == null) flowOf(emptyList()) else repo.produk.observeProdukAktif(o) }
        .map { l -> l.filter { it.lacakStok } }

    val produk: StateFlow<List<Product>> = combine(semua, _kata) { l, k ->
        val q = k.trim()
        if (q.isEmpty()) l else l.filter { it.nama.contains(q, ignoreCase = true) || it.barcode == q || it.sku?.contains(q, true) == true }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow(OpnameState())
    val state: StateFlow<OpnameState> = _state.asStateFlow()

    fun ubahKata(k: String) { _kata.value = k.take(40) }

    fun ubahFisik(p: Product, teks: String) {
        val n = teks.filter { it.isDigit() }.take(7).toIntOrNull()
        _state.update { s -> s.copy(isian = s.isian + (p.id to (s.isian[p.id] ?: IsianOpname()).copy(fisik = n))) }
    }

    fun pilihAlasan(p: Product, a: AlasanOpname) {
        _state.update { s -> s.copy(isian = s.isian + (p.id to (s.isian[p.id] ?: IsianOpname()).copy(alasan = a))) }
    }

    /** Produk yang dihitung dan selisihnya ≠ 0 (dari daftar produk terbaru). */
    fun berubah(daftar: List<Product>, isian: Map<String, IsianOpname>): List<Pair<Product, IsianOpname>> =
        daftar.mapNotNull { p -> isian[p.id]?.takeIf { it.fisik != null && it.fisik != p.stok }?.let { p to it } }

    fun perluPin(daftar: List<Product>, isian: Map<String, IsianOpname>): Boolean =
        container.sessionManager.peranAktif.value != Peran.OWNER &&
            berubah(daftar, isian).any { (p, i) -> StockOpname.besar(StockOpname.selisih(p.stok, i.fisik!!), p.hpp) }

    fun simpan(penyetuju: User? = null) {
        val s = _state.value
        if (s.sedangProses) return
        if (penyetuju != null && penyetuju.peran != Peran.OWNER) {
            _state.update { it.copy(butuhPinPemilik = false, pesan = Pesan(R.string.opname_harus_pemilik)) }
            return
        }
        _state.update { it.copy(sedangProses = true, butuhPinPemilik = false, pesan = null) }
        viewModelScope.launch {
            val outletId = container.settingsStore.outletAktifId.first()
            val userId = container.sessionManager.sesi.value?.userId
            if (outletId == null || userId == null) {
                _state.update { it.copy(sedangProses = false) }
                return@launch
            }
            val entri = s.isian.mapNotNull { (id, i) -> i.fisik?.let { EntriOpname(id, it, i.alasan?.teks.orEmpty()) } }
            val h = runCatching { repo.toko.simpanOpname(outletId, entri, userId, penyetuju?.id) }.getOrNull()
            _state.update {
                when (h) {
                    is HasilOpname.Berhasil -> OpnameState(pesan = Pesan(R.string.opname_tersimpan, h.jumlahProduk, galat = false))
                    HasilOpname.ButuhPinPemilik -> it.copy(sedangProses = false, butuhPinPemilik = true)
                    HasilOpname.AlasanWajib -> it.copy(sedangProses = false, pesan = Pesan(R.string.opname_alasan_wajib))
                    HasilOpname.TidakAdaPerubahan -> it.copy(sedangProses = false, pesan = Pesan(R.string.opname_tanpa_selisih))
                    else -> it.copy(sedangProses = false, pesan = Pesan(R.string.galat_umum))
                }
            }
        }
    }

    fun batalPin() = _state.update { it.copy(butuhPinPemilik = false) }

    fun pesanDitampilkan() = _state.update { it.copy(pesan = null) }

    companion object {
        val Factory = pabrikVm { StockOpnameViewModel(it) }
    }
}
