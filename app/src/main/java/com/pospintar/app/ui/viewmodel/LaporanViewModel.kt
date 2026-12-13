package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Expense
import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.OmzetPerJam
import com.pospintar.app.data.dao.ProdukTerlaris
import com.pospintar.app.data.repository.ArusKas
import com.pospintar.app.data.repository.RingkasanLaporan
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.DataGrafik
import com.pospintar.app.util.EksporCsv
import com.pospintar.app.util.TitikGrafik
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.formatPersen
import com.pospintar.app.util.hitungFoodCostPersen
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

/** Periode laporan (T16.1, R22–R24). KUSTOM memakai [LaporanState.kustomDari]/[kustomSampai]. */
enum class PeriodeLaporan { HARI_INI, MINGGU_INI, BULAN_INI, KUSTOM }

data class LaporanState(
    val periode: PeriodeLaporan = PeriodeLaporan.HARI_INI,
    val semuaOutlet: Boolean = false,
    val ringkasan: RingkasanLaporan? = null,
    /** Food cost % periode ini (HPP / omzet × 100); null bila belum ada omzet. */
    val foodCostPersen: Double? = null,
    val arusKas: ArusKas? = null,
    val topProduk: List<ProdukTerlaris> = emptyList(),
    val omzetHarian: List<OmzetHarian> = emptyList(),
    /** Omzet per jam hari ini; hanya terisi saat periode HARI_INI (T16.6, R24-AC2). */
    val omzetPerJam: List<OmzetPerJam> = emptyList(),
    /** Rentang grafik omzet per hari: [hariGrafik] hari terakhir sampai hari ini (7 atau 30). */
    val hariGrafik: Int = 7,
    /** Batang grafik omzet per hari: selalu [hariGrafik] hari, hari tanpa transaksi = 0. */
    val grafikHarian: List<TitikGrafik> = emptyList(),
    /** Batang grafik omzet per jam hari ini: jam operasional, jam kosong = 0. */
    val grafikPerJam: List<TitikGrafik> = emptyList(),
    /** Omzet per sumber pesanan (kasir / self-order) periode ini (bagian 4). */
    val perSumber: List<com.pospintar.app.data.dao.OmzetPerSumber> = emptyList(),
    val pengeluaran: List<Expense> = emptyList(),
    /** Setoran barang titipan per penitip (R47-AC3). */
    val konsinyasi: List<com.pospintar.app.data.dao.SetoranKonsinyasi> = emptyList(),
    val urutQty: Boolean = true,
    /** Rentang kustom (inklusif) sebagai `yyyy-MM-dd`; dipakai saat periode KUSTOM (T16.4). */
    val kustomDari: String = "",
    val kustomSampai: String = "",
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

    /**
     * Setel rentang kustom (T16.4). Tanggal `yyyy-MM-dd`; tanggal akhir sebelum tanggal awal
     * atau format salah → pesan galat dan periode tidak berubah.
     */
    fun ubahKustom(dari: String, sampai: String) {
        val ok = runCatching {
            val d = LocalDate.parse(dari.trim())
            val s = LocalDate.parse(sampai.trim())
            !s.isBefore(d)
        }.getOrDefault(false)
        if (!ok) {
            _state.value = _state.value.copy(pesan = Pesan(R.string.laporan_kustom_salah))
            return
        }
        _state.value = _state.value.copy(periode = PeriodeLaporan.KUSTOM, kustomDari = dari.trim(), kustomSampai = sampai.trim())
        muatUlang()
    }

    fun ubahSemuaOutlet(v: Boolean) {
        if (v && !bolehSemuaOutlet) return
        _state.value = _state.value.copy(semuaOutlet = v)
        muatUlang()
    }

    /** Rentang grafik omzet per hari (7/30 hari terakhir); ringkasan periode tidak berubah. */
    fun ubahHariGrafik(n: Int) {
        if (n !in DataGrafik.PILIHAN_HARI || n == _state.value.hariGrafik) return
        _state.value = _state.value.copy(hariGrafik = n)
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
            val s = _state.value
            val (dari, sampai) = if (periode == PeriodeLaporan.KUSTOM) {
                rentangKustom(s.kustomDari, s.kustomSampai)
            } else {
                rentang(periode)
            }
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
            var perJam = emptyList<OmzetPerJam>()
            // Grafik omzet per hari: N hari terakhir sampai hari ini, terpisah dari periode ringkasan.
            val zona = ZoneId.systemDefault()
            val hariIni = LocalDate.now(zona)
            val (dariGrafik, sampaiGrafik) = rentangHariTerakhir(s.hariGrafik, hariIni, zona)
            var grafik = emptyList<OmzetHarian>()
            var sumber = emptyList<com.pospintar.app.data.dao.OmzetPerSumber>()
            for (id in ids) {
                sumber = (sumber + repo.laporan.omzetPerSumber(id, dari, sampai)).groupBy { it.sumber }
                    .map { (k, l) -> com.pospintar.app.data.dao.OmzetPerSumber(k, l.sumOf { it.jumlah }, l.sumOf { it.omzet }) }
                grafik = grafik + repo.laporan.omzetPerHari(id, dariGrafik, sampaiGrafik)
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
                if (periode == PeriodeLaporan.HARI_INI) {
                    perJam = (perJam + repo.laporan.omzetPerJam(id, dari, sampai))
                        .groupBy { it.jam }
                        .map { (jam, list) -> OmzetPerJam(jam, list.sumOf { it.omzet }) }
                        .sortedBy { it.jam }
                }
            }
            val pengeluaran = if (ids.size == 1) repo.laporan.observePengeluaran(ids[0], dari, sampai).first() else emptyList()
            val konsinyasi = ids.flatMap { id -> runCatching { repo.toko.setoranKonsinyasi(id, dari, sampai) }.getOrDefault(emptyList()) }
                .groupBy { it.namaPenitip }
                .map { (n, l) -> com.pospintar.app.data.dao.SetoranKonsinyasi(n, l.sumOf { it.qtyTerjual }, l.sumOf { it.totalJual }, l.sumOf { it.totalSetor }) }
            _state.value = _state.value.copy(
                konsinyasi = konsinyasi,
                ringkasan = ringkasan, arusKas = kasMasuk, topProduk = top,
                omzetHarian = harian, omzetPerJam = perJam, pengeluaran = pengeluaran,
                grafikHarian = DataGrafik.harian(grafik, hariIni, s.hariGrafik),
                grafikPerJam = DataGrafik.perJam(perJam),
                perSumber = sumber.sortedBy { it.sumber.ordinal },
                foodCostPersen = hitungFoodCostPersen(ringkasan.omzet, ringkasan.hpp),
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

    /** Ubah pengeluaran (T16.2): kategori/jumlah baru, dibuat ulang lewat repo. */
    fun ubahPengeluaran(id: String, kategori: String, jumlah: Long) {
        viewModelScope.launch {
            val hasil = repo.laporan.ubahPengeluaran(id, kategori, jumlah)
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

    /** Hapus pengeluaran (T16.2); laba bersih periode ikut berubah. */
    fun hapusPengeluaran(id: String) {
        viewModelScope.launch {
            repo.laporan.hapusPengeluaran(id)
            muatUlang()
        }
    }

    /**
     * Teks ringkas laporan untuk dibagikan lewat share sheet (T16.7, R23-AC4). Bukan file —
     * tidak ada peringatan CSV di sini karena teks tidak tersimpan.
     */
    fun teksLaporan(): String {
        val s = _state.value
        val r = s.ringkasan ?: return ""
        val sb = StringBuilder()
        sb.appendLine("Laporan POS Pintar — " + judulPeriode(s))
        sb.appendLine("Omzet: " + RupiahFormatter.format(r.omzet))
        sb.appendLine("Laba kotor: " + RupiahFormatter.format(r.labaKotor))
        sb.appendLine("Laba bersih: " + RupiahFormatter.format(r.labaBersih))
        s.foodCostPersen?.let { persen ->
            sb.appendLine("Food cost: " + formatPersen(persen) + " (HPP " + RupiahFormatter.format(r.hpp) + ")")
        }
        sb.appendLine("Transaksi: " + r.jumlahTransaksi)
        if (r.service != 0L) sb.appendLine("Service charge: " + RupiahFormatter.format(r.service))
        if (r.pajak != 0L) sb.appendLine("Pajak terkumpul: " + RupiahFormatter.format(r.pajak))
        s.arusKas?.let { a ->
            sb.appendLine("Kas masuk: " + RupiahFormatter.format(a.totalMasuk))
            sb.appendLine("Kas keluar: " + RupiahFormatter.format(a.totalKeluar))
            sb.appendLine("Kas bersih: " + RupiahFormatter.format(a.bersih))
        }
        if (s.topProduk.isNotEmpty()) {
            sb.appendLine("Produk terlaris:")
            s.topProduk.forEachIndexed { i, p -> sb.appendLine("${i + 1}. ${p.nama} — ${p.qty} × ${RupiahFormatter.format(p.omzet)}") }
        }
        return sb.toString().trimEnd()
    }

    private fun judulPeriode(s: LaporanState): String = when (s.periode) {
        PeriodeLaporan.HARI_INI -> "hari ini"
        PeriodeLaporan.MINGGU_INI -> "minggu ini"
        PeriodeLaporan.BULAN_INI -> "bulan ini"
        PeriodeLaporan.KUSTOM -> s.kustomDari + " s.d. " + s.kustomSampai
    } + " (" + TanggalFormatter.tanggal(System.currentTimeMillis()) + ")"

    /** Siapkan isi CSV untuk ditulis lewat SAF (T16.5). */
    fun siapkanCsv() {
        val s = _state.value
        val ringkasan = s.ringkasan ?: return
        val arusKas = s.arusKas ?: return
        val judul = judulPeriode(s)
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
                PeriodeLaporan.KUSTOM -> hariIni
            }
            val dari = awal.atStartOfDay(zona).toInstant().toEpochMilli()
            val sampai = hariIni.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli() - 1
            return dari to sampai
        }

        /** [n] hari terakhir sampai akhir [hariIni] (inklusif), epoch millis zona perangkat. */
        fun rentangHariTerakhir(n: Int, hariIni: LocalDate, zona: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
            val dari = hariIni.minusDays((n.coerceAtLeast(1) - 1).toLong()).atStartOfDay(zona).toInstant().toEpochMilli()
            val sampai = hariIni.plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli() - 1
            return dari to sampai
        }

        /** Rentang kustom inklusif dari `yyyy-MM-dd` (T16.4). */
        fun rentangKustom(dariTeks: String, sampaiTeks: String, zona: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
            val dari = LocalDate.parse(dariTeks.trim()).atStartOfDay(zona).toInstant().toEpochMilli()
            val sampai = LocalDate.parse(sampaiTeks.trim()).plusDays(1).atStartOfDay(zona).toInstant().toEpochMilli() - 1
            return dari to sampai
        }

        val Factory = pabrikVm { LaporanViewModel(it) }
    }
}
