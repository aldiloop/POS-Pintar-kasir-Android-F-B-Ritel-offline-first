package com.pospintar.app.ui.viewmodel

import com.pospintar.app.printer.ReceiptRenderer
import com.pospintar.app.printer.HasilCetak
import com.pospintar.app.printer.CetakRingkasanShift
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.JenisKas
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.Shift
import com.pospintar.app.data.User
import com.pospintar.app.data.repository.HasilShift
import com.pospintar.app.data.repository.RingkasanShift
import com.pospintar.app.shift.PengingatTutupShiftAndroid
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.TanggalFormatter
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

fun pesanHasilShift(hasil: HasilShift): Pesan? = when (hasil) {
    HasilShift.Berhasil -> null
    is HasilShift.Ditolak -> Pesan(
        when (hasil.alasan) {
            HasilShift.Alasan.SUDAH_ADA_SHIFT_TERBUKA -> R.string.shift_sudah_ada
            HasilShift.Alasan.MASIH_ADA_TRANSAKSI_TERBUKA -> R.string.shift_tutup_gagal_transaksi
            HasilShift.Alasan.PIN_TIDAK_VALID -> R.string.karyawan_pin_tidak_valid
            HasilShift.Alasan.OWNER_TERAKHIR -> R.string.karyawan_owner_terakhir
            HasilShift.Alasan.TIDAK_BERWENANG, HasilShift.Alasan.BUKAN_OWNER -> R.string.karyawan_tidak_berwenang
            HasilShift.Alasan.AKUN_SENDIRI -> R.string.karyawan_akun_sendiri
            else -> R.string.produk_gagal
        }
    )
}

/**
 * Shift & kas laci (T17, R26). Guard checkout aktif (GuardShift.AKTIF): kasir wajib buka
 * shift dulu; modal awal dicatat di sini.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ShiftViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore
    private val sesi = container.sessionManager

    val shiftTerbuka: StateFlow<Shift?> = settings.outletAktifId
        .flatMapLatest { outletId ->
            val kasirId = sesi.sesi.value?.userId
            if (outletId == null || kasirId == null) flowOf(null)
            else repo.shift.observeShiftTerbuka(outletId, kasirId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Transaksi shift terbuka yang pembayarannya belum dicocokkan (peringatan tutup shift). */
    val jumlahPerluCekMutasi: StateFlow<Int> = shiftTerbuka
        .flatMapLatest { s -> if (s == null) flowOf(0) else repo.db.orderDao().observeJumlahPerluCekMutasiShift(s.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val riwayat: StateFlow<List<Shift>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.shift.observeRiwayat(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ringkasan = MutableStateFlow<RingkasanShift?>(null)
    val ringkasan: StateFlow<RingkasanShift?> = _ringkasan.asStateFlow()

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    /** Buka shift dengan modal awal (T17.2, R26-AC1). */
    fun bukaShift(modalAwal: Long) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val kasirId = sesi.sesi.value?.userId ?: return@launch
            val hasil = runCatching { repo.shift.bukaShift(outletId, kasirId, modalAwal) }
                .getOrElse { HasilShift.Ditolak(HasilShift.Alasan.MODAL_TIDAK_VALID) }
            _pesan.value = pesanHasilShift(hasil) ?: Pesan(R.string.shift_terbuka, arg = TanggalFormatter.jam(System.currentTimeMillis()), galat = false)
        }
    }

    /** Kas masuk/keluar manual di luar penjualan (T17.3, R26-AC2). */
    fun catatKas(jenis: JenisKas, jumlah: Long, alasan: String) {
        viewModelScope.launch {
            val shift = shiftTerbuka.value ?: return@launch
            val userId = sesi.sesi.value?.userId
            val hasil = runCatching { repo.shift.catatKas(shift.id, jenis, jumlah, alasan, userId) }
                .getOrElse { HasilShift.Ditolak(HasilShift.Alasan.MODAL_TIDAK_VALID) }
            _pesan.value = pesanHasilShift(hasil) ?: Pesan(R.string.produk_stok_tersimpan, galat = false)
        }
    }

    /** Hitung ringkasan tutup shift (kas seharusnya + selisih) sebelum konfirmasi (T17.4). */
    fun muatRingkasan(shiftId: String) {
        viewModelScope.launch {
            _ringkasan.value = repo.shift.ringkasanShift(shiftId)
        }
    }

    /** Tutup shift (T17.4, R26-AC3/AC4). */
    fun tutupShift(kasAkhir: Long) {
        viewModelScope.launch {
            val shift = shiftTerbuka.value ?: return@launch
            val hasil = runCatching { repo.shift.tutupShift(shift.id, kasAkhir) }
                .getOrElse { HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilShift(hasil) ?: Pesan(R.string.shift_tutup_selesai, galat = false)
            if (hasil == HasilShift.Berhasil) {
                _ringkasan.value = repo.shift.ringkasanShift(shift.id)
                // Backup otomatis (R38-AC15) berjalan setelah transaksi tutup shift tersimpan,
                // lewat WorkManager agar tetap selesai walau layar ditutup. Siapa pun yang menutup.
                // Foto bukti transaksi yang langsung terverifikasi dihapus setelah shift ditutup.
                runCatching { container.bersihkanFotoBuktiSekarang() }
                val dijadwalkan = runCatching { container.jadwalkanBackupOtomatisBilaAktif() }.getOrDefault(false)
                if (dijadwalkan) _pesan.value = Pesan(R.string.shift_tutup_selesai_backup, galat = false)
            }
        }
    }

    // --- Tutup kasir: pecahan, cetak, bagikan (R47-AC4) ---

    private val _pecahan = MutableStateFlow<Map<Long, Int>>(emptyMap())
    /** Jumlah lembar/keping per nominal (opsional); total mengisi uang di laci. */
    val pecahan: StateFlow<Map<Long, Int>> = _pecahan.asStateFlow()

    fun ubahPecahan(nominal: Long, jumlah: Int) {
        _pecahan.value = _pecahan.value + (nominal to jumlah.coerceIn(0, 9_999))
    }

    fun resetPecahan() { _pecahan.value = emptyMap() }

    private suspend fun dataCetak(r: RingkasanShift, kasAkhir: Long?): CetakRingkasanShift.Data {
        val outlet = repo.outlet.ambil(r.shift.outletId)
        val kasir = repo.user.observe(r.shift.kasirId).first()?.nama
        return CetakRingkasanShift.Data(
            namaOutlet = outlet?.nama ?: "",
            kasir = kasir,
            mulai = TanggalFormatter.tanggalJam(r.shift.mulai),
            selesai = r.shift.selesai?.let { TanggalFormatter.tanggalJam(it) },
            modalAwal = r.shift.modalAwal,
            penjualanTunai = r.tunaiBersih,
            kasMasuk = r.kasMasuk,
            kasKeluar = r.kasKeluar,
            retur = r.retur,
            seharusnya = r.kasSeharusnya,
            kasAkhir = kasAkhir ?: r.shift.kasAkhirTercatat,
            jumlahTransaksi = r.jumlahTransaksi,
            perMetode = r.penjualanPerMetode.map { it.metode to it.total },
            pecahan = _pecahan.value,
        )
    }

    /** Teks ringkasan untuk dibagikan (sama persis dengan cetakan 32 kolom). */
    suspend fun teksRingkasan(kasAkhir: Long?): String? {
        val r = _ringkasan.value ?: return null
        return ReceiptRenderer.keBaris(CetakRingkasanShift.elemen(dataCetak(r, kasAkhir)), StrukViewModel.KOLOM_LAYAR).joinToString("\n")
    }

    fun cetakRingkasan() {
        viewModelScope.launch {
            val r = _ringkasan.value ?: return@launch
            val h = runCatching { container.layananCetak.cetakElemen(CetakRingkasanShift.elemen(dataCetak(r, null))) }
                .getOrDefault(HasilCetak.Gagal(com.pospintar.app.printer.AlasanGagalCetak.KONEKSI_GAGAL))
            _pesan.value = when (h) {
                HasilCetak.Berhasil -> Pesan(R.string.cetak_berhasil, galat = false)
                is HasilCetak.Gagal -> pesanGagalCetak(h.alasan)
            }
        }
    }

    /** Ubah modal awal shift terbuka (R26-AC7), contoh setelah shift dibuka otomatis. */
    fun ubahModalAwal(modal: Long) {
        viewModelScope.launch {
            val shift = shiftTerbuka.value ?: return@launch
            val hasil = runCatching { repo.shift.ubahModalAwal(shift.id, modal, sesi.sesi.value?.userId) }
                .getOrElse { HasilShift.Ditolak(HasilShift.Alasan.MODAL_TIDAK_VALID) }
            _pesan.value = pesanHasilShift(hasil) ?: Pesan(R.string.shift_modal_diubah, galat = false)
        }
    }

    // --- Pengaturan shift (R26-AC7/AC8): Owner & Manager ---

    val bukaOtomatis: StateFlow<Boolean> = settings.bukaShiftOtomatis
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val jamTutup: StateFlow<Int?> = settings.jamTutupShift
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun bolehAturShift(): Boolean = RoleGuard.boleh(sesi.peranAktif.value, Permission.BUKA_PENGATURAN)

    fun setBukaOtomatis(aktif: Boolean) {
        if (!bolehAturShift()) return
        viewModelScope.launch { settings.setBukaShiftOtomatis(aktif) }
    }

    /** null mematikan pengingat tutup shift. */
    fun setJamTutup(menit: Int?) {
        if (!bolehAturShift()) return
        viewModelScope.launch {
            settings.setJamTutupShift(menit)
            PengingatTutupShiftAndroid.jadwalkan(container.appContext, menit)
        }
    }

    /** Permintaan dari pop-up pengingat: buka dialog tutup shift sekali. */
    val mintaTutup: StateFlow<Boolean> = container.mintaTutupShift

    fun mintaTutupDitangani() {
        container.mintaTutupShift.value = false
    }

    companion object {
        val Factory = pabrikVm { ShiftViewModel(it) }
    }
}

/**
 * Karyawan (T17.1, R25): tambah, nonaktifkan, reset PIN, ubah peran. Hanya Owner
 * (KELOLA_KARYAWAN) dan Manager untuk kasir (KELOLA_KASIR). Otorisasi ditegakkan di
 * [com.pospintar.app.data.repository.KaryawanRepository] dengan pelaku dari sesi login (C-01);
 * [peran] dan [userIdAktif] di sini hanya untuk menyembunyikan tombol.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class KaryawanViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repositori
    private val settings = container.settingsStore

    val peran: StateFlow<Peran?> = container.sessionManager.peranAktif
    val userIdAktif: String? get() = container.sessionManager.sesi.value?.userId

    val karyawan: StateFlow<List<User>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.karyawan.observeAktif(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _pesan = MutableStateFlow<Pesan?>(null)
    val pesan: StateFlow<Pesan?> = _pesan.asStateFlow()
    fun pesanDitampilkan() { _pesan.value = null }

    fun tambah(nama: String, peran: Peran, pin: CharArray) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first()
            val hasil = runCatching { repo.karyawan.tambah(nama, peran, outletId, pin) }
                .getOrElse { HasilShift.Ditolak(HasilShift.Alasan.PIN_TIDAK_VALID) }
            _pesan.value = pesanHasilShift(hasil) ?: Pesan(R.string.karyawan_tersimpan, galat = false)
        }
    }

    fun nonaktifkan(userId: String) {
        viewModelScope.launch {
            val hasil = runCatching { repo.karyawan.nonaktifkan(userId) }
                .getOrElse { HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilShift(hasil) ?: Pesan(R.string.karyawan_tersimpan, galat = false)
        }
    }

    fun resetPin(userId: String, pinBaru: CharArray) {
        viewModelScope.launch {
            val hasil = runCatching { repo.karyawan.resetPin(userId, pinBaru) }
                .getOrElse { HasilShift.Ditolak(HasilShift.Alasan.PIN_TIDAK_VALID) }
            _pesan.value = pesanHasilShift(hasil) ?: Pesan(R.string.karyawan_tersimpan, galat = false)
        }
    }

    fun ubahPeran(userId: String, peranBaru: Peran) {
        viewModelScope.launch {
            val hasil = runCatching { repo.karyawan.ubahPeran(userId, peranBaru) }
                .getOrElse { HasilShift.Ditolak(HasilShift.Alasan.TIDAK_DITEMUKAN) }
            _pesan.value = pesanHasilShift(hasil) ?: Pesan(R.string.karyawan_tersimpan, galat = false)
        }
    }

    companion object {
        val Factory = pabrikVm { KaryawanViewModel(it) }
    }
}
