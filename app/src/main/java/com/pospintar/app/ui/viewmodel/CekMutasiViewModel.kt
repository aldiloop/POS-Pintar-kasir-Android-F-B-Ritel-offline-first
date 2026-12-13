package com.pospintar.app.ui.viewmodel

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Order
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.repository.HasilTinjauBayar
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Satu transaksi yang menunggu dicocokkan dengan mutasi. */
data class ItemCekMutasi(
    val order: Order,
    /** Metode pembayaran manual (QRIS, kartu, e-wallet) untuk label. */
    val metode: Set<MetodeBayar>,
    /** true bila semua pembayaran manualnya QRIS → kasir juga boleh mencocokkan. */
    val hanyaQris: Boolean,
)

/** Kelompok per shift (judul: kasir + jam buka). [shift] null = transaksi tanpa shift. */
data class KelompokCekMutasi(val shiftId: String?, val shift: Shift?, val namaKasir: String?, val item: List<ItemCekMutasi>)

/**
 * Kelompokkan transaksi per shift, shift terbaru dulu; transaksi dalam shift urut terlama dulu
 * (yang paling lama menunggu dicocokkan lebih dulu). Murni, diuji di JVM.
 */
fun kelompokkanPerShift(item: List<ItemCekMutasi>, shift: Map<String, Shift>, namaKasir: Map<String, String>): List<KelompokCekMutasi> =
    item.groupBy { it.order.shiftId }
        .map { (id, isi) ->
            val s = id?.let { shift[it] }
            KelompokCekMutasi(id, s, s?.kasirId?.let { namaKasir[it] }, isi.sortedBy { it.order.dibayarPada ?: it.order.updatedAt })
        }
        .sortedByDescending { k -> k.shift?.mulai ?: k.item.maxOf { it.order.dibayarPada ?: it.order.updatedAt } }

/**
 * Cek mutasi & tinjauan bayar (T13A.9, R39-AC11; bagian 1).
 *
 * - Transaksi "Verifikasi nanti" / konfirmasi manual yang belum dicocokkan, dikelompokkan per
 *   shift lengkap dengan thumbnail foto bukti bila ada. Bisa dipilih banyak lalu ditandai sekaligus.
 *   Owner/Manager: semua; kasir: hanya transaksi yang pembayaran manualnya QRIS (dicek ulang di
 *   PaymentUseCase).
 * - "Pembayaran perlu ditinjau" (H-03 opsi B, M-08): hanya Owner/Manager.
 * Setelah rekonsiliasi, penghapusan foto bukti dijalankan (sesuai pengaturan retensi).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CekMutasiViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val kelompok: StateFlow<List<KelompokCekMutasi>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.laporan.observePerluCekMutasi(id) }
        .mapLatest { orders -> susun(orders) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val perluTinjau: StateFlow<List<Order>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null || !bolehMenandai) flowOf(emptyList()) else repo.laporan.observePerluTinjauBayar(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Pesanan self-order kedaluwarsa yang belum ditinjau (pelanggan mungkin sudah membayar). */
    val selfOrderKedaluwarsa: StateFlow<List<Order>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.db.orderDao().observeSelfOrderKedaluwarsa(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _butuhPinSelfOrder = MutableStateFlow<String?>(null)
    /** Pesanan kedaluwarsa di atas batas manual yang menunggu PIN Manager/Owner. */
    val butuhPinSelfOrder: StateFlow<String?> = _butuhPinSelfOrder.asStateFlow()

    /** Tinjauan self-order: uang ternyata masuk → PAID atas nama pengguna ini (stok terpotong). */
    fun selfOrderUangMasuk(orderId: String, penyetujuId: String? = null) {
        val userId = sesi.sesi.value?.userId ?: return
        if (_sibuk.value) return
        _sibuk.value = true
        viewModelScope.launch {
            val h = runCatching {
                repo.selfOrder.konfirmasiKasir(orderId, userId, settings.izinkanStokMinus.first(), settings.batasManual.first(), penyetujuId)
            }.getOrNull()
            if (h == com.pospintar.app.data.repository.HasilKonfirmasiPesanan.ButuhPersetujuanManager && penyetujuId == null) {
                _butuhPinSelfOrder.value = orderId
            } else {
                _pesan.value = pesanKonfirmasiPesanan(h)
            }
            _sibuk.value = false
        }
    }

    fun pinSelfOrderDisetujui(penyetuju: com.pospintar.app.data.User) {
        val id = _butuhPinSelfOrder.value ?: return
        _butuhPinSelfOrder.value = null
        selfOrderUangMasuk(id, penyetuju.id)
    }

    fun pinSelfOrderDibatalkan() { _butuhPinSelfOrder.value = null }

    /** Tinjauan self-order: uang tidak ditemukan di mutasi → tetap EXPIRED, hilang dari daftar. */
    fun selfOrderTidakAda(orderId: String) {
        val userId = sesi.sesi.value?.userId ?: return
        if (_sibuk.value) return
        _sibuk.value = true
        viewModelScope.launch {
            val ok = runCatching { repo.selfOrder.tandaiTidakAdaPembayaran(orderId, userId) }.getOrDefault(false)
            _pesan.value = if (ok) Pesan(R.string.cek_mutasi_tersimpan, galat = false) else Pesan(R.string.cek_mutasi_gagal)
            _sibuk.value = false
        }
    }

    private val _terpilih = MutableStateFlow<Set<String>>(emptySet())
    /** Order yang dipilih untuk konfirmasi banyak sekaligus. */
    val terpilih: StateFlow<Set<String>> = _terpilih.asStateFlow()

    private suspend fun susun(orders: List<Order>): List<KelompokCekMutasi> {
        val db = repo.db
        val item = orders.map { o ->
            val manual = db.orderDao().ambilPayment(o.id).filter {
                it.status == StatusBayar.SUCCESS && (it.verifikasi == Verifikasi.MANUAL || it.verifikasi == Verifikasi.DEMO)
            }
            ItemCekMutasi(o, manual.map { it.metode }.toSet(), manual.isNotEmpty() && manual.all { it.metode == MetodeBayar.QRIS })
        }
        val shiftIds = item.mapNotNull { it.order.shiftId }.distinct()
        val shift = if (shiftIds.isEmpty()) emptyMap() else db.shiftDao().ambilBanyak(shiftIds).associateBy { it.id }
        val nama = shift.values.map { it.kasirId }.distinct().mapNotNull { id -> db.userDao().ambil(id)?.let { id to it.nama } }.toMap()
        // Pilihan yang sudah tidak ada di daftar dibuang.
        val ada = item.map { it.order.id }.toSet()
        _terpilih.update { it intersect ada }
        return kelompokkanPerShift(item, shift, nama)
    }

    /** Boleh menandai transaksi ini? (Tampilan; wewenang tetap diperiksa di PaymentUseCase.) */
    fun bolehTandai(item: ItemCekMutasi): Boolean =
        bolehMenandai || (item.hanyaQris && RoleGuard.boleh(sesi.peranAktif.value, Permission.REKONSILIASI_QRIS))

    fun pilih(orderId: String, dipilih: Boolean) = _terpilih.update { if (dipilih) it + orderId else it - orderId }

    fun pilihSemua(item: List<ItemCekMutasi>) = _terpilih.update { it + item.filter(::bolehTandai).map { i -> i.order.id } }

    fun kosongkanPilihan() { _terpilih.value = emptySet() }

    /** Tandai semua yang dipilih sekaligus (bulk confirm). */
    fun tandaiTerpilih(hasil: HasilCekMutasi) {
        val userId = sesi.sesi.value?.userId ?: return
        val ids = _terpilih.value
        if (ids.isEmpty() || _sibuk.value) return
        _sibuk.value = true
        viewModelScope.launch {
            val n = runCatching { repo.payment.tandaiCekMutasiBanyak(ids, userId, hasil) }.getOrDefault(0)
            _pesan.value = when {
                n == 0 -> Pesan(R.string.cek_mutasi_gagal)
                n < ids.size -> Pesan(R.string.cek_mutasi_sebagian, listOf(n, ids.size))
                else -> Pesan(R.string.cek_mutasi_banyak_tersimpan, n, galat = false)
            }
            if (n > 0) {
                _terpilih.value = emptySet()
                runCatching { container.bersihkanFotoBuktiSekarang() }
            }
            _sibuk.value = false
        }
    }

    /** Thumbnail foto bukti. */
    suspend fun muatFoto(nama: String): ImageBitmap? = container.penyimpanFotoBukti.muat(nama, sisi = 160)

    /** Σ pembayaran SUCCESS yang belum dikembalikan per Order bertanda tinjauan. */
    suspend fun uangDiterima(orderId: String): Long =
        runCatching {
            repo.kasir.observePayment(orderId).first()
                .filter { it.status == StatusBayar.SUCCESS && it.dikembalikanPada == null }
                .sumOf { it.jumlah - it.kembalian }
        }.getOrDefault(0L)

    private val _sibuk = MutableStateFlow(false)
    /** true selama satu aksi diproses (cegah klik ganda). */
    val sibuk: StateFlow<Boolean> = _sibuk.asStateFlow()

    fun lanjutkanPenjualan(orderId: String) = tinjau { userId -> repo.payment.lanjutkanPenjualanTinjauan(orderId, userId) }

    fun uangDikembalikan(orderId: String) = tinjau { userId -> repo.payment.catatUangDikembalikanTinjauan(orderId, userId) }

    private fun tinjau(aksi: suspend (String) -> HasilTinjauBayar) {
        val userId = sesi.sesi.value?.userId ?: return
        if (_sibuk.value) return
        _sibuk.value = true
        viewModelScope.launch {
            val h = runCatching { aksi(userId) }.getOrNull()
            _pesan.value = when (h) {
                is HasilTinjauBayar.Lunas -> Pesan(R.string.tinjau_bayar_lunas, h.nomorStruk, galat = false)
                HasilTinjauBayar.Dikembalikan -> Pesan(R.string.tinjau_bayar_dikembalikan, galat = false)
                HasilTinjauBayar.TanpaShift -> Pesan(R.string.tinjau_bayar_tanpa_shift)
                HasilTinjauBayar.TidakBisaDilanjutkan -> Pesan(R.string.tinjau_bayar_tidak_bisa)
                HasilTinjauBayar.TanpaWewenang -> Pesan(R.string.tinjau_bayar_tanpa_wewenang)
                HasilTinjauBayar.TidakDitemukan, null -> Pesan(R.string.cek_mutasi_gagal)
            }
            _sibuk.value = false
        }
    }

    /** Owner/Manager: boleh menandai semua konfirmasi manual dan meninjau pembayaran. */
    val bolehMenandai: Boolean
        get() = RoleGuard.boleh(sesi.peranAktif.value, Permission.TANDAI_CEK_MUTASI)

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()

    fun pesanDitampilkan() { _pesan.value = null }

    companion object {
        val Factory = pabrikVm { CekMutasiViewModel(it) }
    }
}
