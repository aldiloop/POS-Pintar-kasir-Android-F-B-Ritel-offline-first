package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Customer
import com.pospintar.app.data.JenisVoucher
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.Promo
import com.pospintar.app.data.Voucher
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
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

    val pelanggan: StateFlow<List<Customer>> = _kataCari
        .flatMapLatest { kata -> repo.crm.cariPelanggan(kata) }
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

    fun simpanPelanggan(nama: String, telepon: String?, member: Boolean) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            if (nama.isBlank()) {
                _pesan.value = Pesan(R.string.produk_nama_kosong)
                return@launch
            }
            val t = System.currentTimeMillis()
            val hasil = runCatching {
                repo.crm.simpanPelanggan(
                    Customer(
                        id = idBaru(), outletId = outletId, nama = nama.trim(),
                        telepon = telepon?.trim()?.takeIf { it.isNotEmpty() }, member = member,
                        createdAt = t, updatedAt = t,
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

    /** Simpan promo B1G1 (T20.1, R30-AC1/AC2). */
    fun simpanPromo(productId: String, aktif: Boolean) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val t = System.currentTimeMillis()
            val hasil = runCatching {
                repo.crm.simpanPromo(
                    Promo(id = idBaru(), outletId = outletId, productId = productId, aktif = aktif, createdAt = t, updatedAt = t)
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
