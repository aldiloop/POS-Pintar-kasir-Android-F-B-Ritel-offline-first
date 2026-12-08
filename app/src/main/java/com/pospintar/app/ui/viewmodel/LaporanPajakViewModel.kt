package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.util.SimulasiPph
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Kelola → Laporan Pajak (R49-AC1): simulasi PPh Final 0,5% dari omzet lunas sejak 1 Januari
 * tahun berjalan (semua outlet di HP ini) + omzet usaha lain. Perhitungan lokal, tidak dikirim.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LaporanPajakViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val zona = ZoneId.systemDefault()
    val tahun: Int = LocalDate.now(zona).year

    private val _omzetBulan = MutableStateFlow<List<Long>?>(null)

    val jenis: StateFlow<SimulasiPph.JenisWp> = settings.jenisWp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SimulasiPph.JenisWp.ORANG_PRIBADI)

    val omzetLain: StateFlow<Long> = settings.omzetLain(tahun)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    /** null = masih memuat. */
    val hasil: StateFlow<SimulasiPph.Hasil?> = combine(_omzetBulan, jenis, omzetLain) { b, j, lain ->
        b?.let { SimulasiPph.hitung(it, lain, j) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init { muat() }

    /** Omzet bersih (tanpa PPN/PB1, dikurangi retur) per bulan, Januari s.d. bulan berjalan. */
    fun muat() {
        viewModelScope.launch {
            val kini = LocalDate.now(zona)
            val ids = runCatching { repo.outlet.ambilSemua().map { it.id } }.getOrDefault(emptyList())
            val daftar = (1..kini.monthValue).map { m ->
                val awal = LocalDate.of(tahun, m, 1)
                val dari = awal.atStartOfDay(zona).toInstant().toEpochMilli()
                val sampai = awal.plusMonths(1).atStartOfDay(zona).toInstant().toEpochMilli() - 1
                runCatching { repo.laporan.ringkasanSemua(ids, dari, sampai).omzet }.getOrDefault(0L).coerceAtLeast(0)
            }
            _omzetBulan.value = daftar
        }
    }

    fun setJenis(j: SimulasiPph.JenisWp) { viewModelScope.launch { settings.setJenisWp(j) } }

    fun setOmzetLain(jumlah: Long) { viewModelScope.launch { settings.setOmzetLain(tahun, jumlah) } }

    companion object {
        val Factory = pabrikVm { LaporanPajakViewModel(it) }
    }
}
