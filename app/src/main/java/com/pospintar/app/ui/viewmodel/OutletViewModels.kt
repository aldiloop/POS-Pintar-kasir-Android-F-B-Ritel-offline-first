package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Customer
import com.pospintar.app.data.JenisVoucher
import com.pospintar.app.data.JenisPajak
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.Promo
import com.pospintar.app.data.Voucher
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.RingkasanLaporan
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.idBaru
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Outlet & dashboard Owner (T18, R27): tambah outlet, ganti outlet aktif, dashboard
 * gabungan. Hanya Owner (PENGATURAN_OUTLET).
 */
class OutletViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    val outlet: StateFlow<List<Outlet>> = repo.outlet.observeSemua()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val outletAktifId: StateFlow<String?> = settings.outletAktifId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val syncTerakhir: StateFlow<Long?> = settings.syncTerakhir
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    /** Ringkasan hari ini per outlet (T18.3): omzet, laba kotor, laba bersih, jumlah transaksi. */
    val ringkasanPerOutlet: StateFlow<Map<String, RingkasanLaporan>> = repo.outlet.observeSemua()
        .flatMapLatest { daftar ->
            val (dari, sampai) = LaporanViewModel.rentang(PeriodeLaporan.HARI_INI)
            flow {
                val peta = mutableMapOf<String, RingkasanLaporan>()
                for (o in daftar) peta[o.id] = repo.laporan.ringkasan(o.id, dari, sampai)
                emit(peta)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Stok menipis per outlet untuk dashboard (T18.3, R27-AC2). */
    val stokMenipisPerOutlet: StateFlow<Map<String, Int>> = repo.outlet.observeSemua()
        .flatMapLatest { daftar ->
            flow {
                val peta = mutableMapOf<String, Int>()
                for (o in daftar) peta[o.id] = repo.produk.observeStokMenipis(o.id).first().size
                emit(peta)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun tambahOutlet(nama: String, mode: ModeUsaha) {
        viewModelScope.launch {
            val userId = container.sessionManager.sesi.value?.userId ?: return@launch
            if (nama.isBlank()) {
                _pesan.value = Pesan(R.string.produk_nama_kosong)
                return@launch
            }
            runCatching { repo.outlet.tambahOutlet(nama, mode, userId) }
                .onSuccess { _pesan.value = Pesan(R.string.outlet_tersimpan, galat = false) }
                .onFailure { _pesan.value = Pesan(R.string.produk_gagal) }
        }
    }

    /** Ubah outlet (T18.1, R27-AC1): nama, alamat, kode struk, mode. */
    fun ubahOutlet(
        outletId: String, nama: String, alamat: String?, kodeStruk: String, mode: ModeUsaha,
        servicePersen: Int? = null, pajakPersen: Int? = null, jenisPajak: JenisPajak? = null,
        pembulatan: Int? = null,
    ) {
        viewModelScope.launch {
            val userId = container.sessionManager.sesi.value?.userId ?: return@launch
            val hasil = runCatching {
                repo.outlet.ubahOutlet(outletId, nama, alamat, kodeStruk, mode, userId, servicePersen, pajakPersen, jenisPajak, pembulatan)
            }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.outlet_tersimpan, galat = false)
                is HasilSimpan.Ditolak -> Pesan(R.string.produk_gagal)
            }
        }
    }

    /** Ganti outlet aktif (T18.3): pindah konteks kasir/laporan ke outlet lain. */
    fun gantiOutletAktif(outletId: String) {
        viewModelScope.launch {
            val outlet = repo.outlet.ambil(outletId) ?: return@launch
            settings.setOutletAktif(outletId, outlet.mode)
            _pesan.value = Pesan(R.string.outlet_aktif, galat = false)
        }
    }

    fun nonaktifkanOutlet(outletId: String) {
        viewModelScope.launch {
            val userId = container.sessionManager.sesi.value?.userId ?: return@launch
            val hasil = runCatching { repo.outlet.nonaktifkanOutlet(outletId, userId) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.outlet_tersimpan, galat = false)
                is HasilSimpan.Ditolak -> Pesan(R.string.outlet_satu_sisa)
            }
        }
    }

    companion object {
        val Factory = pabrikVm { OutletViewModel(it) }
    }
}

/**
 * Pelanggan, promo B1G1 & voucher (T19–T20, R28–R31). Guard rute memakai
 * KELOLA_PROMO_PELANGGAN (Owner/Manager).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CrmViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    private val _kataCari = MutableStateFlow("")
    val kataCari: StateFlow<String> = _kataCari.asStateFlow()

    val pelanggan: StateFlow<List<Customer>> = combine(settings.outletAktifId, _kataCari) { id, kata -> id to kata }
        .flatMapLatest { (id, kata) -> if (id == null) flowOf(emptyList()) else repo.crm.cariPelanggan(id, kata) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val promo: StateFlow<List<Promo>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.crm.observePromo(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _voucher = MutableStateFlow<List<Voucher>>(emptyList())
    val voucher: StateFlow<List<Voucher>> = _voucher.asStateFlow()

    private val _riwayatPoin = MutableStateFlow<List<PointLedger>>(emptyList())
    val riwayatPoin: StateFlow<List<PointLedger>> = _riwayatPoin.asStateFlow()

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    fun ubahKataCari(v: String) { _kataCari.value = v }

    fun muatVoucher() {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            _voucher.value = repo.crm.daftarVoucher(outletId)
        }
    }

    fun muatRiwayatPoin(customerId: String) {
        viewModelScope.launch {
            _riwayatPoin.value = repo.crm.riwayatPoin(customerId)
        }
    }

    /**
     * Simpan pelanggan baru. [setuju] = persetujuan pemrosesan data (R49-AC1, UU PDP); tanpa
     * persetujuan data tidak disimpan. Waktu persetujuan dicatat di `persetujuanPada`.
     */
    fun simpanPelanggan(nama: String, telepon: String?, member: Boolean, setuju: Boolean) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            if (nama.isBlank()) {
                _pesan.value = Pesan(R.string.produk_nama_kosong)
                return@launch
            }
            if (!setuju) {
                _pesan.value = Pesan(R.string.pelanggan_persetujuan_wajib)
                return@launch
            }
            val t = System.currentTimeMillis()
            val hasil = runCatching {
                repo.crm.simpanPelanggan(
                    Customer(
                        id = idBaru(), outletId = outletId, nama = nama.trim(),
                        telepon = telepon?.trim()?.takeIf { it.isNotEmpty() }, member = member,
                        persetujuanPada = t, createdAt = t, updatedAt = t,
                    )
                )
            }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TELEPON_DUPLIKAT) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> Pesan(R.string.pelanggan_tersimpan, galat = false)
                is HasilSimpan.Ditolak -> Pesan(
                    if (hasil.alasan == HasilSimpan.Alasan.TELEPON_DUPLIKAT) R.string.pelanggan_telepon_duplikat
                    else R.string.produk_gagal
                )
            }
        }
    }

    fun nonaktifkanPelanggan(customer: Customer) {
        viewModelScope.launch {
            repo.crm.nonaktifkanPelanggan(customer)
        }
    }

    /** Isi file ekspor data satu pelanggan (R49-AC2). Ditulis & dibagikan oleh layar atas tindakan pengguna. */
    class BerkasEkspor(val namaFile: String, val mime: String, val isi: String)

    private val _ekspor = MutableStateFlow<BerkasEkspor?>(null)
    val ekspor: StateFlow<BerkasEkspor?> = _ekspor.asStateFlow()
    fun eksporSelesai() { _ekspor.value = null }

    fun eksporPelanggan(customerId: String, csv: Boolean) {
        viewModelScope.launch {
            val d = runCatching { repo.crm.dataEkspor(customerId) }.getOrNull()
            if (d == null) {
                _pesan.value = Pesan(R.string.pelanggan_ekspor_gagal)
                return@launch
            }
            val dasar = "pelanggan-" + customerId.filter { it.isLetterOrDigit() }.take(8)
            _ekspor.value = if (csv) {
                BerkasEkspor("$dasar.csv", "text/csv", com.pospintar.app.util.EksporPelanggan.csv(d))
            } else {
                BerkasEkspor("$dasar.json", "application/json", com.pospintar.app.util.EksporPelanggan.json(d))
            }
        }
    }

    /** Anonimkan pelanggan (R49-AC2): laporan omzet tidak berubah. */
    fun anonimkanPelanggan(customerId: String, onSelesai: () -> Unit) {
        viewModelScope.launch {
            val hasil = runCatching { repo.crm.anonimkanPelanggan(customerId, container.sessionManager.sesi.value?.userId) }
                .getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> {
                    onSelesai()
                    Pesan(R.string.pelanggan_dianonimkan, galat = false)
                }
                is HasilSimpan.Ditolak -> Pesan(
                    if (hasil.alasan == HasilSimpan.Alasan.PIUTANG_AKTIF) R.string.pelanggan_anonim_piutang
                    else R.string.produk_gagal
                )
            }
        }
    }

    /** Simpan promo B1G1 (T20.1, R30-AC1/AC2). */
    /** Simpan promo B1G1 (T20.1): periode mulai/selesai `yyyy-MM-dd` (kosong = tanpa batas). */
    fun simpanPromo(productId: String, aktif: Boolean, mulaiTeks: String = "", selesaiTeks: String = "") {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val t = System.currentTimeMillis()
            val mulai = mulaiTeks.trim().takeIf { it.isNotEmpty() }?.let {
                runCatching { LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
            }
            val selesai = selesaiTeks.trim().takeIf { it.isNotEmpty() }?.let {
                runCatching {
                    LocalDate.parse(it).plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
                }.getOrNull()
            }
            val hasil = runCatching {
                repo.crm.simpanPromo(
                    Promo(id = idBaru(), outletId = outletId, productId = productId, aktif = aktif, mulai = mulai, selesai = selesai, createdAt = t, updatedAt = t)
                )
            }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilSimpan(hasil) ?: Pesan(R.string.promo_tersimpan, galat = false)
        }
    }

    fun hapusPromo(promoId: String) {
        viewModelScope.launch { repo.crm.hapusPromo(promoId) }
    }

    /** Simpan voucher (T20.3, R31-AC1). */
    fun simpanVoucher(
        kode: String, jenis: JenisVoucher, nilai: Long, minBelanja: Long, maksPotongan: Long?, kuota: Int,
    ) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val t = System.currentTimeMillis()
            val hasil = runCatching {
                repo.crm.simpanVoucher(
                    Voucher(
                        id = idBaru(), outletId = outletId, kode = kode.trim(), jenis = jenis,
                        nilai = nilai, minBelanja = minBelanja, maksPotongan = maksPotongan,
                        kuota = kuota, createdAt = t, updatedAt = t,
                    )
                )
            }.getOrElse { HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID) }
            _pesan.value = when (hasil) {
                HasilSimpan.Berhasil -> {
                    muatVoucher()
                    Pesan(R.string.voucher_tersimpan, galat = false)
                }
                is HasilSimpan.Ditolak -> Pesan(R.string.voucher_tidak_valid)
            }
        }
    }

    fun hapusVoucher(voucherId: String) {
        viewModelScope.launch {
            repo.crm.hapusVoucher(voucherId)
            muatVoucher()
        }
    }

    companion object {
        val Factory = pabrikVm { CrmViewModel(it) }
    }
}
