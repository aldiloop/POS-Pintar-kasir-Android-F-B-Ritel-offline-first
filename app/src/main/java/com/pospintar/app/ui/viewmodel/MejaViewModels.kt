package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.Product
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.repository.BillMejaUseCase
import com.pospintar.app.data.repository.HasilBukaBill
import com.pospintar.app.data.repository.HasilGabung
import com.pospintar.app.data.repository.HasilKurangiRonde
import com.pospintar.app.data.repository.HasilPindah
import com.pospintar.app.data.repository.HasilRonde
import com.pospintar.app.data.repository.HasilSplit
import com.pospintar.app.data.repository.MergeSplitUseCase
import com.pospintar.app.data.repository.PindahItem
import com.pospintar.app.data.repository.HasilSimpan
import com.pospintar.app.data.repository.HasilVoidRetur
import com.pospintar.app.data.repository.ItemRonde
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.pospintar.app.util.idBaru

private val BERBAGI_MEJA = SharingStarted.WhileSubscribed(5_000)

/** Item + qty baru yang menunggu persetujuan PIN Manager (R12-AC3). */
data class KurangiTertunda(val itemId: String, val qtyBaru: Int)

/**
 * Bill satu meja F&B (T11, R11–R12). Membuka bill otomatis saat layar tampil (R12-AC1):
 * meja kosong → bill baru, meja terisi → bill berjalan.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MejaViewModel(
    private val container: AppContainer,
    private val tableId: String,
) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    val meja: StateFlow<DiningTable?> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.meja.observeMeja(id) }
        .map { daftar -> daftar.firstOrNull { it.id == tableId } }
        .stateIn(viewModelScope, BERBAGI_MEJA, null)

    val order: StateFlow<Order?> = meja.map { it?.billAktifId }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.kasir.observeOrder(id) }
        .stateIn(viewModelScope, BERBAGI_MEJA, null)

    val item: StateFlow<List<OrderItem>> = order.map { it?.id }.distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.kasir.observeItem(id) }
        .stateIn(viewModelScope, BERBAGI_MEJA, emptyList())

    private val _kata = MutableStateFlow("")
    val kata: StateFlow<String> = _kata.asStateFlow()

    /** Produk aktif outlet untuk dialog "Tambah Pesanan" (hanya tipe MENU di mode F&B). */
    val produk: StateFlow<List<Product>> = combine(
        settings.outletAktifId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repo.produk.observeProdukAktif(id)
        },
        _kata,
    ) { daftar, kata ->
        val k = kata.trim().lowercase()
        daftar.filter { it.tipe == com.pospintar.app.data.TipeProduk.MENU }
            .filter { k.isEmpty() || it.nama.lowercase().contains(k) }
    }.stateIn(viewModelScope, BERBAGI_MEJA, emptyList())

    val mejaKosong: StateFlow<List<DiningTable>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.meja.observeMeja(id) }
        .map { daftar -> daftar.filter { it.status == StatusMeja.EMPTY && it.id != tableId } }
        .stateIn(viewModelScope, BERBAGI_MEJA, emptyList())

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    private val _kurangiTertunda = MutableStateFlow<KurangiTertunda?>(null)
    val kurangiTertunda: StateFlow<KurangiTertunda?> = _kurangiTertunda.asStateFlow()

    private var billDibuka = false

    init {
        viewModelScope.launch {
            if (billDibuka) return@launch
            billDibuka = true
            val outletId = settings.outletAktifId.first()
            val kasirId = sesi.sesi.value?.userId
            if (outletId == null || kasirId == null) return@launch
            when (repo.billMeja.bukaBill(outletId, tableId, kasirId)) {
                is HasilBukaBill.Berhasil -> Unit
                HasilBukaBill.MejaTidakDitemukan -> _pesan.value = Pesan(R.string.kasir_tidak_ditemukan)
                HasilBukaBill.BillTidakDitemukan -> _pesan.value = Pesan(R.string.meja_bill_tidak_ditemukan)
            }
        }
    }

    fun ubahKata(v: String) = _kata.update { v }
    fun pesanDitampilkan() = _pesan.update { null }

    /** Tambah satu ronde baru dari pilihan produk (productId → qty). */
    fun tambahRonde(pilihan: Map<String, Int>) {
        val orderId = order.value?.id ?: return
        viewModelScope.launch {
            when (val h = repo.billMeja.tambahRonde(orderId, pilihan.map { ItemRonde(it.key, it.value) })) {
                is HasilRonde.Berhasil -> _pesan.value = Pesan(R.string.meja_ronde_ditambah, h.ronde, galat = false)
                is HasilRonde.StokKurang -> _pesan.value = Pesan(R.string.kasir_stok_kurang, h.sisa)
                HasilRonde.TidakDitemukan -> _pesan.value = Pesan(R.string.kasir_tidak_ditemukan)
                HasilRonde.QtyTidakValid -> _pesan.value = Pesan(R.string.kasir_qty_tidak_valid)
            }
        }
    }

    fun simpanRonde(ronde: Int) {
        val orderId = order.value?.id ?: return
        viewModelScope.launch {
            when (repo.billMeja.simpanRonde(orderId, ronde)) {
                is HasilRonde.Berhasil -> _pesan.value = Pesan(R.string.meja_ronde_tersimpan, galat = false)
                else -> _pesan.value = Pesan(R.string.kasir_tidak_ditemukan)
            }
        }
    }

    /** Pengurangan qty yang sedang diproses; ketukan "-" berikutnya diabaikan sampai selesai. */
    private var jobKurangi: Job? = null

    /**
     * Ubah qty item ronde yang BELUM terkirim (langsung, tanpa PIN — R12-AC3 hanya untuk ronde
     * terkirim). Qty 0 menghapus baris, sama seperti keranjang ritel.
     */
    fun ubahQtyItemBelumTerkirim(itemId: String, qtyBaru: Int) {
        val orderId = order.value?.id ?: return
        viewModelScope.launch { ubahQtyBelumTerkirim(orderId, itemId, qtyBaru) }
    }

    private suspend fun ubahQtyBelumTerkirim(orderId: String, itemId: String, qtyBaru: Int) {
        val h = if (qtyBaru <= 0) {
            repo.kasir.keranjang.hapusItem(itemId, orderId)
        } else {
            repo.kasir.keranjang.ubahQty(itemId, orderId, qtyBaru, settings.izinkanStokMinus.first())
        }
        CartViewModel.pesanKeranjang(h)?.let { _pesan.value = it }
    }

    /**
     * Tombol "-" pada item meja. Item belum terkirim dikurangi langsung; item terkirim lewat
     * [mintaKurangi] (R12-AC3).
     */
    fun kurangiItem(baris: OrderItem) {
        val qtyBaru = (baris.qty - 1).coerceAtLeast(0)
        if (baris.rondeTerkirim) {
            mintaKurangi(baris.id, qtyBaru)
            return
        }
        val orderId = order.value?.id ?: return
        if (jobKurangi?.isActive == true) return
        jobKurangi = viewModelScope.launch { ubahQtyBelumTerkirim(orderId, baris.id, qtyBaru) }
    }

    /**
     * Minta kurangi item terkirim (R12-AC3, HakAkses KURANGI_ITEM_RONDE). Owner/Manager boleh
     * langsung (penyetuju = dirinya sendiri, AuditLog tetap dicatat use case); Kasir harus
     * lewat dialog PIN Manager.
     */
    fun mintaKurangi(itemId: String, qtyBaru: Int) {
        val peranSaatIni = sesi.peranAktif.value
        val pelaku = sesi.sesi.value?.userId
        if (pelaku != null && RoleGuard.boleh(peranSaatIni, Permission.KURANGI_ITEM_RONDE) &&
            RoleGuard.bolehMenyetujui(peranSaatIni)
        ) {
            jalankanKurangiTerkirim(itemId, qtyBaru, pelaku, pelaku)
            return
        }
        _kurangiTertunda.value = KurangiTertunda(itemId, qtyBaru)
    }

    fun batalKurangi() {
        _kurangiTertunda.value = null
    }

    /** Dipanggil setelah DialogPersetujuanManager menyetujui (penyetuju = Manager/Owner). */
    fun konfirmasiKurangi(penyetujuId: String) {
        val tertunda = _kurangiTertunda.value ?: return
        val pelaku = sesi.sesi.value?.userId ?: return
        _kurangiTertunda.value = null
        jalankanKurangiTerkirim(tertunda.itemId, tertunda.qtyBaru, pelaku, penyetujuId)
    }

    /** Use case memeriksa ulang peran penyetuju dari database dan mencatat AuditLog. */
    private fun jalankanKurangiTerkirim(itemId: String, qtyBaru: Int, pelaku: String, penyetujuId: String) {
        val orderId = order.value?.id ?: return
        if (jobKurangi?.isActive == true) return
        jobKurangi = viewModelScope.launch {
            when (repo.billMeja.ubahQtyItemTerkirim(orderId, itemId, qtyBaru, pelaku, penyetujuId)) {
                HasilKurangiRonde.Berhasil -> _pesan.value = Pesan(R.string.meja_kurangi_berhasil, galat = false)
                HasilKurangiRonde.BukanManager -> _pesan.value = Pesan(R.string.meja_kurangi_butuh_manager)
                HasilKurangiRonde.BukanItemTerkirim -> _pesan.value = Pesan(R.string.meja_kurangi_bukan_terkirim)
                HasilKurangiRonde.QtyTidakValid -> _pesan.value = Pesan(R.string.kasir_qty_tidak_valid)
                HasilKurangiRonde.TidakDitemukan -> _pesan.value = Pesan(R.string.kasir_tidak_ditemukan)
            }
        }
    }

    fun pindahBill(mejaTujuanId: String) {
        val orderId = order.value?.id ?: return
        val pelaku = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            when (repo.billMeja.pindahBill(orderId, mejaTujuanId, pelaku)) {
                HasilPindah.Berhasil -> _pesan.value = Pesan(R.string.meja_pindah_berhasil, galat = false)
                HasilPindah.MejaTujuanTerisi -> _pesan.value = Pesan(R.string.meja_pindah_tujuan_terisi)
                else -> _pesan.value = Pesan(R.string.kasir_tidak_ditemukan)
            }
        }
    }

    /**
     * Batalkan bill meja yang belum dibayar; meja dikosongkan bila berhasil (R11-AC3).
     * M-05: bill meja aktif selalu OPEN, jadi memakai batalkanBillTerbuka (bukan void transaksi lunas).
     */
    fun batalkanBill(alasan: String, penyetujuId: String?) {
        val orderId = order.value?.id ?: return
        val pelaku = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val h = runCatching { repo.kasir.checkout.batalkanBillTerbuka(orderId, pelaku, penyetujuId, alasan) }.getOrNull()
            if (h is HasilVoidRetur.Berhasil) {
                repo.billMeja.kosongkanMejaUntukOrder(orderId)
            }
            _pesan.value = when (h) {
                HasilVoidRetur.Berhasil -> Pesan(R.string.meja_bill_dibatalkan, galat = false)
                HasilVoidRetur.ButuhPersetujuanManager -> Pesan(R.string.void_butuh_manager)
                HasilVoidRetur.AlasanWajib -> Pesan(R.string.alasan_wajib)
                HasilVoidRetur.SudahAdaPembayaran -> Pesan(R.string.meja_batal_sudah_dibayar)
                else -> Pesan(R.string.kasir_tidak_ditemukan)
            }
        }
    }

    /** Bill OPEN lain di outlet — kandidat gabung (T12.1), tidak termasuk bill saat ini. */
    val billTerbukaLain: StateFlow<List<Order>> = combine(
        settings.outletAktifId,
        order,
    ) { outletId, orderSaatIni ->
        if (outletId == null) flowOf(emptyList<Order>())
        else repo.order.observeBillTerbuka(outletId)
    }.flatMapLatest { it }.map { daftar ->
        daftar.filter { it.id != order.value?.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** T12.1 — gabung [asalIds] ke bill meja ini. */
    fun gabungBill(asalIds: List<String>) {
        val tujuanId = order.value?.id ?: return
        val pelaku = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val h = runCatching { repo.mergeSplit.gabung(tujuanId, asalIds, pelaku) }.getOrNull()
            _pesan.value = when (h) {
                is HasilGabung.Berhasil -> Pesan(R.string.gabung_berhasil, galat = false)
                HasilGabung.SudahAdaPembayaran -> Pesan(R.string.gabung_sudah_dibayar)
                else -> Pesan(R.string.gabung_gagal)
            }
        }
    }

    /** T12.2 — split per item ke sub-bill baru. */
    fun splitPerItem(pemindahan: List<PindahItem>) {
        val orderId = order.value?.id ?: return
        val pelaku = sesi.sesi.value?.userId ?: return
        viewModelScope.launch {
            val h = runCatching { repo.mergeSplit.splitPerItem(orderId, pemindahan, pelaku) }.getOrNull()
            _pesan.value = when (h) {
                is HasilSplit.Berhasil -> Pesan(R.string.split_berhasil, galat = false)
                HasilSplit.SudahAdaPembayaran -> Pesan(R.string.split_sudah_dibayar)
                else -> Pesan(R.string.split_gagal)
            }
        }
    }

    /** T12.3 — bagi rata total bill ke [jumlahOrang] bagian. */
    fun bagiRata(jumlahOrang: Int): List<Long> {
        val total = order.value?.total ?: return emptyList()
        return MergeSplitUseCase.bagiRata(total, jumlahOrang)
    }

    fun boleh(izin: Permission): Boolean = RoleGuard.boleh(sesi.peranAktif.value, izin)

    companion object {
        fun factory(tableId: String) = pabrikVm { MejaViewModel(it, tableId) }
    }
}

/**
 * Kelola meja F&B (T11.1, R11-AC1): tambah/ubah nomor & nama, hapus (ditolak bila terisi).
 * Hanya Owner/Manager (Permission.KELOLA_MEJA).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MejaKelolaViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    val meja: StateFlow<List<DiningTable>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.meja.observeMeja(id) }
        .stateIn(viewModelScope, BERBAGI_MEJA, emptyList())

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    fun pesanDitampilkan() = _pesan.update { null }

    fun boleh(izin: Permission): Boolean = RoleGuard.boleh(sesi.peranAktif.value, izin)

    /** Simpan meja baru atau ubah yang ada (id null = baru). Nomor unik per outlet (R11-AC4). */
    fun simpan(nomor: Int, nama: String, id: String? = null) {
        if (!boleh(Permission.KELOLA_MEJA)) {
            _pesan.value = Pesan(R.string.akses_ditolak_pesan)
            return
        }
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val lama = if (id != null) repo.db.mejaDao().ambil(id) else null
            val t = System.currentTimeMillis()
            val meja = (lama ?: DiningTable(id = idBaru(), outletId = outletId, nomor = nomor, nama = nama, createdAt = t, updatedAt = t))
                .copy(nomor = nomor, nama = nama)
            when (val h = repo.meja.simpan(meja)) {
                is HasilSimpan.Berhasil -> _pesan.value = Pesan(R.string.meja_simpan_berhasil, galat = false)
                is HasilSimpan.Ditolak -> _pesan.value = when (h.alasan) {
                    HasilSimpan.Alasan.NOMOR_MEJA_DUPLIKAT -> Pesan(R.string.meja_nomor_duplikat)
                    else -> Pesan(R.string.kasir_tidak_ditemukan)
                }
            }
        }
    }

    fun hapus(id: String) {
        if (!boleh(Permission.KELOLA_MEJA)) {
            _pesan.value = Pesan(R.string.akses_ditolak_pesan)
            return
        }
        viewModelScope.launch {
            when (val h = repo.meja.hapus(id)) {
                is HasilSimpan.Berhasil -> _pesan.value = Pesan(R.string.meja_hapus_berhasil, galat = false)
                is HasilSimpan.Ditolak -> _pesan.value = when (h.alasan) {
                    HasilSimpan.Alasan.MEJA_TERISI -> Pesan(R.string.meja_terisi_hapus_ditolak)
                    else -> Pesan(R.string.kasir_tidak_ditemukan)
                }
            }
        }
    }

    companion object {
        val Factory = pabrikVm { MejaKelolaViewModel(it) }
    }
}

/**
 * Daftar meja F&B untuk layar MejaDaftarScreen (pengganti grid meja di Beranda).
 * Ringkasan meja + total bill berjalan dari outlet aktif.
 */
class MejaDaftarViewModel(private val container: AppContainer) : ViewModel() {
    val ringkasanMeja: StateFlow<List<com.pospintar.app.data.dao.RingkasanMeja>> =
        container.settingsStore.outletAktifId
            .flatMapLatest { id ->
                if (id == null) flowOf(emptyList())
                else container.repositori.meja.observeRingkasanMeja(id)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        val Factory = pabrikVm { MejaDaftarViewModel(it) }
    }
}
