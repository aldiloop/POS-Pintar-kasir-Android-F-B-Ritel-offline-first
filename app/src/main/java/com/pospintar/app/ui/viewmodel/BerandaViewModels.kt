package com.pospintar.app.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.DemoSeeder
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.Product
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.dao.RingkasanMeja
import com.pospintar.app.backup.AlasanPengingat
import com.pospintar.app.backup.EvaluasiPengingat
import com.pospintar.app.backup.PengingatBackupAndroid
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

/**
 * Layar keamanan setelah onboarding langkah 3 (T2.9, R40-AC6) dan setelah Reset Data Demo.
 * Membuat kode pemulihan untuk Owner (T5A.3, R41-AC1). Lanjut hanya bila kode sudah disimpan
 * (ketik ulang 4 karakter terakhir) dan "Saya mengerti" dicentang.
 */
class KeamananViewModel(private val container: AppContainer) : ViewModel() {
    private val _dimengerti = MutableStateFlow(false)
    val dimengerti: StateFlow<Boolean> = _dimengerti.asStateFlow()

    val kode = PemegangKode()

    private val _kodeDisimpan = MutableStateFlow(false)
    val kodeDisimpan: StateFlow<Boolean> = _kodeDisimpan.asStateFlow()

    private val _galat = MutableStateFlow(false)
    val galat: StateFlow<Boolean> = _galat.asStateFlow()

    init {
        buatKode()
    }

    /** Kode dibuat ulang setiap layar ini tampil sampai pengguna mengonfirmasi (hash lama ditimpa). */
    fun buatKode() {
        _galat.value = false
        viewModelScope.launch {
            try {
                // Hanya selama onboarding/reset demo belum selesai; setelah itu kode dibuat ulang
                // lewat Pengaturan → Keamanan dengan PIN Owner (R41-AC7).
                if (container.settingsStore.onboardingSelesai.first()) {
                    _galat.value = true
                    return@launch
                }
                val auth = container.repositori.auth
                val owner = auth.ownerAktif().firstOrNull()
                if (owner == null) {
                    _galat.value = true
                    return@launch
                }
                kode.pasang(auth.buatKodeAwal(owner.id))
            } catch (e: Exception) {
                _galat.value = true
            }
        }
    }

    fun cocokkanKode(isian: String): Boolean {
        val ok = kode.cocokkan(isian)
        if (ok) _kodeDisimpan.value = true
        return ok
    }

    fun ubahDimengerti(v: Boolean) {
        _dimengerti.value = v
    }

    /** Onboarding dianggap selesai hanya setelah kode disimpan dan "Saya mengerti" dicentang. */
    fun selesai(lanjut: () -> Unit) {
        if (!_dimengerti.value || !_kodeDisimpan.value) return
        viewModelScope.launch {
            container.settingsStore.setOnboardingSelesai(true)
            lanjut()
        }
    }

    override fun onCleared() = kode.bersihkan()

    companion object {
        val Factory = pabrikVm { KeamananViewModel(it) }
    }
}

/**
 * Layar utama mengikuti mode outlet aktif (T2.8, R4-AC2/AC3): Ritel → katalog kasir,
 * F&B → daftar meja. Isi lengkap layar kasir di T6 dan layar meja di T11.
 * Untuk Owner: banner "Ganti PIN demo" (T5.8, R33-AC6) dan banner pengingat backup (T4A.9).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BerandaViewModel(private val container: AppContainer, private val app: Application) : ViewModel() {
    private val settings = container.settingsStore
    private val repo = container.repositori
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    /** Status koneksi untuk indikator online/offline di app bar (T10.5). */
    val online: StateFlow<Boolean> = container.statusKoneksi.online

    val mode: StateFlow<ModeUsaha?> = settings.mode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Mode Pemula (default aktif): UI Beranda disederhanakan + tema putih bersih. */
    val modePemula: StateFlow<Boolean> = settings.modePemula
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** Ubah Mode Pemula dari lembar Akun (hanya Owner, seperti Pengaturan). */
    fun setModePemula(aktif: Boolean) {
        if (sesi.peranAktif.value != Peran.OWNER) return
        viewModelScope.launch { settings.setModePemula(aktif) }
    }

    /** Pengguna yang sedang login (nama + peran untuk lembar Akun di bottom nav). */
    val sesiAktif: StateFlow<com.pospintar.app.ui.navigation.Sesi?> = sesi.sesi
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Mode Pemula: tombol Buka Kasir membuka shift modal Rp0 dulu bila belum ada shift
     * terbuka, lalu lanjut ke kasir — pemula tidak perlu paham shift. Bila shift sudah
     * terbuka, bukaShift ditolak (SUDAH_ADA_SHIFT_TERBUKA) dan tetap lanjut ke kasir.
     */
    fun bukaKasirPemula(lanjut: () -> Unit) {
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first()
            val kasirId = sesi.sesi.value?.userId
            if (outletId != null && kasirId != null) {
                runCatching { repo.shift.bukaShift(outletId, kasirId, 0L) }
            }
            lanjut()
        }
    }

    val outlet: StateFlow<Outlet?> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.outlet.observe(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val produk: StateFlow<List<Product>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.produk.observeProdukAktif(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val meja: StateFlow<List<DiningTable>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.meja.observeMeja(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Ringkasan meja + total bill berjalan + waktu dibuka untuk grid F&B (T11.2). */
    val ringkasanMeja: StateFlow<List<RingkasanMeja>> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.meja.observeRingkasanMeja(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Jumlah transaksi yang perlu dicek mutasinya — banner dashboard Owner (T13A.9). */
    val jumlahPerluCekMutasi: StateFlow<Int> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(0) else repo.laporan.observeJumlahPerluCekMutasi(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Jumlah produk di bawah stok minimum — kartu dashboard (T14.5, R17-AC3). */
    val jumlahStokMenipis: StateFlow<Int> = settings.outletAktifId
        .flatMapLatest { id -> if (id == null) flowOf(0) else repo.produk.observeStokMenipis(id).map { it.size } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Sinkron antar perangkat aktif? Untuk peringatan jujur di dashboard (T18.6, R43-AC4). */
    val syncAktif: StateFlow<Boolean> = settings.syncAktif
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Shift terbuka kasir yang login; null = belum buka shift (T17.2, checkout ditolak). */
    val shiftTerbuka: StateFlow<com.pospintar.app.data.Shift?> = combine(
        settings.outletAktifId, sesi.sesi,
    ) { outletId, s -> outletId to s?.userId }
        .flatMapLatest { (outletId, userId) ->
            if (outletId == null || userId == null) flowOf(null)
            else repo.shift.observeShiftTerbuka(outletId, userId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** true selama Owner yang login masih memakai PIN demo. */
    val bannerGantiPinDemo: StateFlow<Boolean> = sesi.sesi
        .flatMapLatest { s ->
            if (s == null || s.peran != Peran.OWNER) flowOf(false)
            else repo.user.observe(s.userId).map { it?.pinDemo == true }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Pengingat backup untuk banner Owner; hanya ditampilkan bila notifikasi tidak diizinkan. */
    val pengingatBackup: StateFlow<AlasanPengingat?> = combine(
        sesi.peranAktif, settings.aturanPengingat, settings.backupTerakhir,
    ) { p, aturan, terakhir -> Triple(p, aturan, terakhir) }
        .flatMapLatest { (p, aturan, terakhir) ->
            if (!RoleGuard.boleh(p, Permission.BACKUP_RESTORE)) {
                flowOf(null)
            } else {
                repo.db.orderDao().observeJumlahDibayarSejak(terakhir ?: 0L).map { sejak ->
                    val acuan = repo.outlet.ambilPertama()?.createdAt
                    EvaluasiPengingat.periksa(aturan, System.currentTimeMillis(), terakhir, acuan, sejak)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun notifikasiDiizinkan(): Boolean = PengingatBackupAndroid.notifikasiDiizinkan(app)

    fun tundaPengingat() {
        viewModelScope.launch { PengingatBackupAndroid.tunda(app, container) }
    }

    fun kunci() = sesi.kunciSekarang()

    fun keluar() = sesi.keluar()

    companion object {
        val Factory = pabrikVmApp { c, app -> BerandaViewModel(c, app) }
    }
}

data class PengaturanState(
    val modeAktif: ModeUsaha? = null,
    /** Mode yang diminta tetapi menunggu konfirmasi karena ada bill terbuka (R4-AC4). */
    val modeMenunggu: ModeUsaha? = null,
    val jumlahBillTerbuka: Int = 0,
    val adaDataDemo: Boolean = false,
    val sedangProses: Boolean = false,
    @StringRes val pesan: Int? = null,
)

/**
 * Pengaturan dasar: ganti mode (T2.8) dan Reset Data Demo (T4.6).
 * Pembatasan per peran (T5.6): mode Owner/Manager; reset demo, backup, keamanan Owner.
 * Dicek di sini dan di repository, bukan hanya dengan menyembunyikan menu (R25-AC3).
 */
class PengaturanViewModel(private val container: AppContainer) : ViewModel() {
    private val settings = container.settingsStore
    private val repo get() = container.repositori
    private val sesi = container.sessionManager

    val peran: StateFlow<Peran?> = sesi.peranAktif

    /** Jumlah entri antrean sync yang belum terkirim (T10.5). */
    val jumlahPending: StateFlow<Int> = repo.db.syncDao().observeJumlahPending()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Mode Pemula (default aktif); saklar hanya untuk Owner (digate juga di layar). */
    val modePemula: StateFlow<Boolean> = settings.modePemula
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setModePemula(aktif: Boolean) {
        if (sesi.peranAktif.value != Peran.OWNER) return
        viewModelScope.launch { settings.setModePemula(aktif) }
    }

    /** Tema gelap (default mati = terang/putih); saklar boleh dipakai semua peran. */
    val temaGelap: StateFlow<Boolean> = settings.temaGelap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setTemaGelap(aktif: Boolean) {
        viewModelScope.launch { settings.setTemaGelap(aktif) }
    }

    /** Waktu sync sukses terakhir; null bila belum pernah terkirim (T10.5). */
    val syncTerakhir: StateFlow<Long?> = settings.syncTerakhir
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _resetSelesai = MutableStateFlow(false)
    /** true setelah Reset Data Demo: sesi keluar, layar keamanan (kode pemulihan baru) tampil. */
    val resetSelesai: StateFlow<Boolean> = _resetSelesai.asStateFlow()

    fun boleh(izin: Permission): Boolean = RoleGuard.boleh(sesi.peranAktif.value, izin)

    private val _state = MutableStateFlow(PengaturanState())
    val state: StateFlow<PengaturanState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.mode.collect { m -> _state.update { it.copy(modeAktif = m) } }
        }
        viewModelScope.launch {
            val ada = repo.demoSeeder.adaDataDemo()
            _state.update { it.copy(adaDataDemo = ada) }
        }
    }

    fun mintaGantiMode(modeBaru: ModeUsaha) {
        if (modeBaru == _state.value.modeAktif || _state.value.sedangProses) return
        if (!boleh(Permission.GANTI_MODE)) {
            _state.update { it.copy(pesan = R.string.akses_ditolak_pesan) }
            return
        }
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            val terbuka = repo.outlet.jumlahBillTerbuka(outletId)
            if (terbuka > 0) {
                _state.update { it.copy(modeMenunggu = modeBaru, jumlahBillTerbuka = terbuka) }
            } else {
                terapkanMode(outletId, modeBaru)
            }
        }
    }

    fun konfirmasiGantiMode() {
        val mode = _state.value.modeMenunggu ?: return
        _state.update { it.copy(modeMenunggu = null) }
        viewModelScope.launch {
            val outletId = settings.outletAktifId.first() ?: return@launch
            terapkanMode(outletId, mode)
        }
    }

    fun batalGantiMode() = _state.update { it.copy(modeMenunggu = null) }

    private suspend fun terapkanMode(outletId: String, mode: ModeUsaha) {
        val userId = sesi.sesi.value?.userId ?: return
        _state.update { it.copy(sedangProses = true) }
        try {
            repo.outlet.gantiMode(outletId, mode, userId = userId)
            _state.update {
                it.copy(
                    sedangProses = false,
                    pesan = if (mode == ModeUsaha.RETAIL) R.string.pengaturan_mode_diganti_ritel
                    else R.string.pengaturan_mode_diganti_fnb,
                )
            }
        } catch (e: Exception) {
            _state.update { it.copy(sedangProses = false, pesan = R.string.galat_umum) }
        }
    }

    /** Reset Data Demo (R36-AC8). Mengembalikan false bila konfirmasi bukan "RESET". */
    fun resetDataDemo(konfirmasi: String): Boolean {
        if (konfirmasi != DemoSeeder.KONFIRMASI_RESET) return false
        val userId = sesi.sesi.value?.userId ?: return false
        if (!boleh(Permission.RESET_DATA_DEMO)) return false
        _state.update { it.copy(sedangProses = true) }
        viewModelScope.launch {
            try {
                val mode = _state.value.modeAktif ?: ModeUsaha.RETAIL
                val hasil = repo.demoSeeder.resetDataDemo(konfirmasi, mode, userId = userId)
                if (hasil is DemoSeeder.HasilReset.Berhasil) {
                    settings.setOutletAktif(hasil.outletId, mode)
                    // Akun lama ikut terhapus: sesi keluar, Owner demo baru butuh kode pemulihan baru.
                    settings.setOnboardingSelesai(false)
                    _state.update { it.copy(sedangProses = false) }
                    sesi.keluar()
                    _resetSelesai.value = true
                } else {
                    _state.update { it.copy(sedangProses = false) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(sedangProses = false, pesan = R.string.galat_umum) }
            }
        }
        return true
    }

    fun pesanDitampilkan() = _state.update { it.copy(pesan = null) }

    companion object {
        val Factory = pabrikVm { PengaturanViewModel(it) }
    }
}
