package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Expense
import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.ProdukTerlaris
import com.pospintar.app.data.repository.ArusKas
import com.pospintar.app.data.repository.RingkasanLaporan
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.EksporCsv
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.idBaru
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Periode laporan (T16.1, R22–R24). */
enum class PeriodeLaporan { HARI_INI, MINGGU_INI, BULAN_INI }

data class LaporanState(
    val periode: PeriodeLaporan = PeriodeLaporan.HARI_INI,
    val semuaOutlet: Boolean = false,
    val ringkasan: RingkasanLaporan? = null,
    val arusKas: ArusKas? = null,
    val topProduk: List<ProdukTerlaris> = emptyList(),
    val omzetHarian: List<OmzetHarian> = emptyList(),
    val pengeluaran: List<Expense> = emptyList(),
    val urutQty: Boolean = true,
    /** Isi CSV siap ditulis ke SAF (T16.5); null = belum diekspor. */
    val csvSiap: String? = null,
    val pesan: Pesan? = null,
)

/**
 * Laporan & analitik (T16, R22–R24). Manager hanya melihat outlet sendiri;
 * Owner boleh gabungan semua outlet (R24-AC4, T18.5).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LaporanViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val bolehSemuaOutlet: Boolean
        get() = com.pospintar.app.data.RoleGuard.boleh(
            sesi.peranAktif.value, com.pospintar.app.data.Permission.LAPORAN_SEMUA_OUTLET,
        )

    /** true bila sinkronisasi aktif — hanya dari situ data outlet lain bisa ada (T18.5). */
    val syncAktif: StateFlow<Boolean> = settings.syncAktif
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _state = MutableStateFlow(LaporanState())
    val state: StateFlow<LaporanState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.outletAktifId.collect { outletId ->
                if (outletId != null) {
                    val s = _state.value
                    muat(outletId, s.periode, s.semuaOutlet, s.urutQty)
                }
            }
        }
    }

    fun ubahPeriode(p: PeriodeLaporan) {
        _state.value = _state.value.copy(periode = p)
        muatUlang()
    }

    fun ubahSemuaOutlet(v: Boolean) {
        if (v && !bolehSemuaOutlet) return
        _state.value = _state.value.copy(semuaOutlet = v)
        muatUlang()
    }

    fun ubahUrutQty(v: Boolean) {
        _state.value = _state.value.copy(urutQty = v)
        muatUlang()
    }

    fun pesanDitampilkan() { _state.value = _state.value.copy(pesan = null) }
    fun csvDitulis() { _state.value = _state.value.copy(csvSiap = null) }

    private fun muatUlang() {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val s = _state.value
            muat(outletId, s.periode, s.semuaOutlet, s.urutQty)
        }
    }

    private fun muat(outletId: String, periode: PeriodeLaporan, semuaOutlet: Boolean, urutQty: Boolean) {
        viewModelScope.launch {
            val (dari, sampai) = rentang(periode)
            val ids = if (semuaOutlet && bolehSemuaOutlet) {
                repo.outlet.ambilSemua().map { it.id }
            } else {
                listOf(outletId)
            }
            val ringkasan = repo.laporan.ringkasanSemua(ids, dari, sampai)
            // Arus kas/top/grafik diambil dari outlet aktif saja bila gabungan belum disinkronkan
            // penuh; bila semua outlet lokal, gabungkan per outlet.
            var kasMasuk = ArusKas(emptyList(), 0, 0, 0)
            var top = emptyList<ProdukTerlaris>()
            var harian = emptyList<OmzetHarian>()
            for (id in ids) {
                val a = repo.laporan.arusKas(id, dari, sampai)
                kasMasuk = ArusKas(
                    perMetode = (kasMasuk.perMetode + a.perMetode).groupBy { it.metode }
                        .map { (m, list) -> com.pospintar.app.data.dao.KasPerMetode(m, list.sumOf { it.total }) },
                    totalMasuk = kasMasuk.totalMasuk + a.totalMasuk,
                    totalKeluar = kasMasuk.totalKeluar + a.totalKeluar,
                    bersih = kasMasuk.bersih + a.bersih,
                )
                top = (top + repo.laporan.topProduk(id, dari, sampai, urutQty))
                    .groupBy { it.productId }
                    .map { (pid, list) ->
                        ProdukTerlaris(pid, list.first().nama, list.sumOf { it.qty }, list.sumOf { it.omzet })
                    }
                    .sortedByDescending { if (urutQty) it.qty else it.omzet }
                    .take(10)
                harian = (harian + repo.laporan.omzetPerHari(id, dari, sampai))
                    .groupBy { it.tanggal }
                    .map { (tgl, list) -> OmzetHarian(tgl, list.sumOf { it.omzet }) }
                    .sortedBy { it.tanggal }
            }
            val pengeluaran = if (ids.size == 1) repo.laporan.observePengeluaran(ids[0], dari, sampai).first() else emptyList()
            _state.value = _state.value.copy(
                ringkasan = ringkasan, arusKas = kasMasuk, topProduk = top,
                omzetHarian = harian, pengeluaran = pengeluaran,
            )
        }
    }

    /** Catat pengeluaran operasional (T16.1, R22-AC2). */
    fun catatPengeluaran(kategori: String, jumlah: Long) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val t = System.currentTimeMillis()
            val hasil = runCatching {
                repo.laporan.catatPengeluaran(
                    Expense(
                        id = idBaru(), outletId = outletId, kategori = kategori.trim(),
                        jumlah = jumlah, tanggal = t, userId = sesi.sesi.value?.userId,
                        createdAt = t, updatedAt = t,
                    )
                )
            }.getOrElse { com.pospintar.app.data.repository.HasilSimpan.Ditolak(com.pospintar.app.data.repository.HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            _state.value = _state.value.copy(
                pesan = if (hasil == com.pospintar.app.data.repository.HasilSimpan.Berhasil) {
                    Pesan(R.string.laporan_pengeluaran_tersimpan, galat = false)
                } else {
                    Pesan(R.string.produk_harga_tidak_valid)
                }
            )
            muatUlang()
        }
    }

    /** Siapkan isi CSV untuk ditulis lewat SAF (T16.5). */
    fun siapkanCsv() {
        val s = _state.value
        val ringkasan = s.ringkasan ?: return
        val arusKas = s.arusKas ?: return
        val judul = when (s.periode) {
            PeriodeLaporan.HARI_INI -> "hari ini"
            PeriodeLaporan.MINGGU_INI -> "minggu ini"
            PeriodeLaporan.BULAN_INI -> "bulan ini"
        } + " (" + TanggalFormatter.tanggal(System.currentTimeMillis()) + ")"
        _state.value = s.copy(
            csvSiap = EksporCsv.laporan(judul, ringkasan, arusKas, s.topProduk, s.omzetHarian),
            pesan = Pesan(R.string.laporan_csv_tersimpan, galat = false),
        )
    }

    companion object {
        /** Rentang [dari, sampai] epoch millis untuk periode (zona perangkat). */
        fun rentang(periode: PeriodeLaporan, zona: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
            val hariIni = LocalDate.now(zona)
            val awal = when (periode) {
                PeriodeLaporan.HARI_INI -> hariIni
                PeriodeLaporan.MINGGU_INI -> hariIni.minusDays((hariIni.dayOfWeek.value - 1).toLong())
                PeriodeLaporan.BULAN_INI -> hariIni.withDayOfMonth(1)
            }
            val dari = awal.atStartOfDay(zona).toInstant().toEpochMilli()
            val sampai = hariIni.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli() - 1
            return dari to sampai
        }

        val Factory = pabrikVm { LaporanViewModel(it) }
    }
}
