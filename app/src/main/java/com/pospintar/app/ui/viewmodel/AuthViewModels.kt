package com.pospintar.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.data.User
import com.pospintar.app.data.repository.AuthRepository
import com.pospintar.app.data.repository.AuthRepository.GalatPinBaru
import com.pospintar.app.data.repository.AuthRepository.HasilKode
import com.pospintar.app.data.repository.AuthRepository.HasilUbahPin
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.ui.screens.auth.pesanTerkunci
import com.pospintar.app.util.RecoveryCodeGenerator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Penampung digit PIN di memori ([CharArray], bukan String) agar dapat dihapus setelah dipakai.
 * UI hanya menerima panjangnya.
 */
class BufferPin(private val maks: Int = 6) {
    private val isi = CharArray(maks)
    var panjang = 0
        private set

    fun tambah(c: Char): Boolean {
        if (panjang >= maks || c !in '0'..'9') return false
        isi[panjang++] = c
        return true
    }

    fun hapus() {
        if (panjang > 0) isi[--panjang] = '\u0000'
    }

    /** Salinan isi lalu kosongkan buffer. Pemanggil wajib menghapus salinan. */
    fun ambilDanBersihkan(): CharArray = isi.copyOf(panjang).also { bersihkan() }

    fun bersihkan() {
        isi.fill('\u0000')
        panjang = 0
    }
}

internal fun pesanPinBaru(g: GalatPinBaru): Pesan = when (g) {
    GalatPinBaru.FORMAT -> Pesan(R.string.pin_format_salah)
    GalatPinBaru.PIN_DEMO -> Pesan(R.string.pin_demo_dilarang)
    GalatPinBaru.TIDAK_SAMA -> Pesan(R.string.pin_tidak_sama)
}

internal fun pesanPinSalah(sisa: Int): Pesan =
    if (sisa > 0) Pesan(R.string.pin_salah_sisa, sisa) else Pesan(R.string.pin_salah)

// ============================================================================ Login (T5.3, T5.4, T5.9)

enum class TahapLogin { PIN, BUAT_PIN, ULANGI_PIN }

data class LoginState(
    val pengguna: List<User> = emptyList(),
    val terpilih: User? = null,
    val tahap: TahapLogin = TahapLogin.PIN,
    val panjangPin: Int = 0,
    val pesan: Pesan? = null,
    val terkunci: Boolean = false,
    val sedangProses: Boolean = false,
    val berhasil: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModel(private val container: AppContainer) : ViewModel() {
    private val auth get() = container.repositori.auth
    private val buffer = BufferPin()
    private var pinPertama: CharArray? = null
    private var modeMigrasi = false
    private var hitungMundur: Job? = null

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    /** Pengguna aktif outlet aktif + Owner (outletId null) (R25-AC1). */
    private val pengguna: StateFlow<List<User>> = container.settingsStore.outletAktifId
        .flatMapLatest { id -> container.repositori.user.observeAktif(id ?: "") }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            pengguna.collect { daftar ->
                _state.update { s ->
                    val masih = s.terpilih?.let { t -> daftar.firstOrNull { it.id == t.id } }
                    s.copy(pengguna = daftar, terpilih = masih ?: daftar.singleOrNull())
                }
                _state.value.terpilih?.let { periksaTahap(it) }
            }
        }
    }

    fun pilih(user: User) {
        modeMigrasi = false
        resetInput()
        _state.update { it.copy(terpilih = user, tahap = TahapLogin.PIN, pesan = null, terkunci = false) }
        periksaTahap(user)
    }

    private fun periksaTahap(user: User) {
        viewModelScope.launch {
            val perluBuat = auth.perluBuatPinOwner(user.id)
            if (_state.value.terpilih?.id != user.id) return@launch
            if (perluBuat && _state.value.tahap == TahapLogin.PIN) {
                _state.update { it.copy(tahap = TahapLogin.BUAT_PIN, pesan = Pesan(R.string.login_buat_pin_owner_info, galat = false)) }
            }
            mulaiHitungMundur(user.id)
        }
    }

    fun tekan(c: Char) {
        if (_state.value.terkunci || _state.value.sedangProses) return
        if (buffer.tambah(c)) {
            _state.update { it.copy(panjangPin = buffer.panjang, pesan = null) }
            // PIN 6 digit penuh langsung diproses (auto-submit) tanpa menekan tombol Masuk.
            if (buffer.panjang == 6) ok()
        }
    }

    fun hapus() {
        buffer.hapus()
        _state.update { it.copy(panjangPin = buffer.panjang) }
    }

    /** Hapus semua digit PIN (tombol "Clear" di keypad). Logika PIN tidak berubah. */
    fun bersihkan() {
        buffer.bersihkan()
        _state.update { it.copy(panjangPin = 0) }
    }

    fun ok() {
        val s = _state.value
        val user = s.terpilih ?: return
        // Tahap PIN menerima PIN warisan 4–5 digit; tahap buat/ulangi PIN wajib 6 digit.
        val minimal = if (s.tahap == TahapLogin.PIN) 4 else 6
        if (s.sedangProses || s.terkunci || buffer.panjang < minimal) return
        when (s.tahap) {
            TahapLogin.PIN -> masuk(user)
            TahapLogin.BUAT_PIN -> {
                val p = buffer.ambilDanBersihkan()
                if (!com.pospintar.app.util.LayananPin.pinBaruValid(p)) {
                    p.fill('\u0000')
                    _state.update { it.copy(panjangPin = 0, pesan = Pesan(R.string.pin_demo_dilarang)) }
                    return
                }
                pinPertama?.fill('\u0000')
                pinPertama = p
                _state.update { it.copy(tahap = TahapLogin.ULANGI_PIN, panjangPin = 0, pesan = null) }
            }
            TahapLogin.ULANGI_PIN -> buatPinOwner(user)
        }
    }

    private fun masuk(user: User) {
        val pin = buffer.ambilDanBersihkan()
        _state.update { it.copy(sedangProses = true, panjangPin = 0) }
        viewModelScope.launch {
            val hasil = try {
                auth.masuk(user.id, pin)
            } finally {
                pin.fill('\u0000')
            }
            when (hasil) {
                is AuthRepository.HasilMasuk.Berhasil -> {
                    if (hasil.pinWarisan) {
                        // Migrasi aman: PIN lama 4–5 digit diterima, lalu wajib buat PIN 6 digit.
                        modeMigrasi = true
                        _state.update {
                            it.copy(
                                sedangProses = false,
                                tahap = TahapLogin.BUAT_PIN,
                                panjangPin = 0,
                                pesan = Pesan(R.string.login_pin_warisan_ganti, galat = false),
                            )
                        }
                    } else {
                        container.sessionManager.masuk(hasil.user)
                        _state.update { it.copy(sedangProses = false, berhasil = true) }
                    }
                }
                is AuthRepository.HasilMasuk.Salah ->
                    _state.update { it.copy(sedangProses = false, pesan = pesanPinSalah(hasil.sisaPercobaan)) }
                is AuthRepository.HasilMasuk.Terkunci -> {
                    _state.update { it.copy(sedangProses = false) }
                    mulaiHitungMundur(user.id)
                }
                AuthRepository.HasilMasuk.PerluBuatPinOwner -> _state.update {
                    it.copy(sedangProses = false, tahap = TahapLogin.BUAT_PIN, pesan = Pesan(R.string.login_buat_pin_owner_info, galat = false))
                }
                AuthRepository.HasilMasuk.BelumAdaPin ->
                    _state.update { it.copy(sedangProses = false, pesan = Pesan(R.string.login_belum_ada_pin)) }
                AuthRepository.HasilMasuk.TidakAktif ->
                    _state.update { it.copy(sedangProses = false, pesan = Pesan(R.string.login_tidak_aktif)) }
            }
        }
    }

    private fun buatPinOwner(user: User) {
        val ulangi = buffer.ambilDanBersihkan()
        val pertama = pinPertama ?: return
        pinPertama = null
        _state.update { it.copy(sedangProses = true, panjangPin = 0) }
        viewModelScope.launch {
            val (hasil, akun) = try {
                if (modeMigrasi) {
                    val h = auth.perbaruiPinWarisan(user.id, pertama, ulangi)
                    h to if (h == HasilUbahPin.Berhasil) user else null
                } else {
                    auth.buatPinOwnerPertama(user.id, pertama, ulangi)
                }
            } finally {
                pertama.fill('\u0000')
                ulangi.fill('\u0000')
            }
            when {
                hasil == HasilUbahPin.Berhasil && akun != null -> {
                    container.sessionManager.masuk(akun)
                    _state.update { it.copy(sedangProses = false, berhasil = true) }
                }
                hasil is HasilUbahPin.PinBaruDitolak -> _state.update {
                    it.copy(sedangProses = false, tahap = TahapLogin.BUAT_PIN, pesan = pesanPinBaru(hasil.galat))
                }
                else -> _state.update {
                    it.copy(sedangProses = false, tahap = TahapLogin.PIN, pesan = Pesan(R.string.galat_umum))
                }
            }
        }
    }

    /** Hitung mundur kunci PIN (R25-AC4); tombol nonaktif selama terkunci. */
    private fun mulaiHitungMundur(userId: String) {
        hitungMundur?.cancel()
        hitungMundur = viewModelScope.launch {
            while (true) {
                val sisa = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { auth.sisaKunciPinMs(userId) }
                if (sisa <= 0) {
                    _state.update { if (it.terkunci) it.copy(terkunci = false, pesan = null) else it }
                    break
                }
                _state.update { it.copy(terkunci = true, pesan = pesanTerkunci(sisa)) }
                delay(1_000)
            }
        }
    }

    private fun resetInput() {
        buffer.bersihkan()
        pinPertama?.fill('\u0000')
        pinPertama = null
        hitungMundur?.cancel()
        _state.update { it.copy(panjangPin = 0) }
    }

    fun berhasilDitangani() = _state.update { it.copy(berhasil = false) }

    override fun onCleared() {
        resetInput()
    }

    companion object {
        val Factory = pabrikVm { LoginViewModel(it) }
    }
}

// ============================================================================ Kunci sesi (T5.5)

data class KunciSesiState(val panjangPin: Int = 0, val pesan: Pesan? = null, val sedangProses: Boolean = false)

/** Layar PIN di atas NavHost saat sesi terkunci otomatis. Keranjang dan layar di bawah tetap ada. */
class KunciSesiViewModel(private val container: AppContainer) : ViewModel() {
    private val buffer = BufferPin()
    private val _state = MutableStateFlow(KunciSesiState())
    val state: StateFlow<KunciSesiState> = _state.asStateFlow()

    fun tekan(c: Char) {
        if (buffer.tambah(c)) {
            _state.update { it.copy(panjangPin = buffer.panjang, pesan = null) }
            if (buffer.panjang == 6) ok()
        }
    }

    fun hapus() {
        buffer.hapus()
        _state.update { it.copy(panjangPin = buffer.panjang) }
    }

    /** Hapus semua digit PIN (tombol "Clear" di keypad). Logika PIN tidak berubah. */
    fun bersihkan() {
        buffer.bersihkan()
        _state.update { it.copy(panjangPin = 0) }
    }

    fun ok() {
        val sesi = container.sessionManager.sesi.value ?: return
        if (buffer.panjang < 4 || _state.value.sedangProses) return
        val pin = buffer.ambilDanBersihkan()
        _state.update { it.copy(sedangProses = true, panjangPin = 0) }
        viewModelScope.launch {
            val hasil = try {
                container.repositori.auth.masuk(sesi.userId, pin)
            } finally {
                pin.fill('\u0000')
            }
            when (hasil) {
                is AuthRepository.HasilMasuk.Berhasil -> {
                    container.sessionManager.bukaKunci()
                    _state.value = KunciSesiState()
                }
                is AuthRepository.HasilMasuk.Salah ->
                    _state.update { it.copy(sedangProses = false, pesan = pesanPinSalah(hasil.sisaPercobaan)) }
                is AuthRepository.HasilMasuk.Terkunci ->
                    _state.update { it.copy(sedangProses = false, pesan = pesanTerkunci(hasil.sisaMs)) }
                else -> {
                    // Akun dinonaktifkan/PIN hilang selama sesi: keluar ke layar login.
                    container.sessionManager.keluar()
                    _state.value = KunciSesiState()
                }
            }
        }
    }

    fun gantiPengguna() {
        buffer.bersihkan()
        _state.value = KunciSesiState()
        container.sessionManager.keluar()
    }

    override fun onCleared() = buffer.bersihkan()

    companion object {
        val Factory = pabrikVm { KunciSesiViewModel(it) }
    }
}

// ============================================================================ Ganti PIN (T5.8)

enum class TahapGantiPin { LAMA, BARU, ULANGI, SELESAI }

data class GantiPinState(
    val tahap: TahapGantiPin = TahapGantiPin.LAMA,
    val panjangPin: Int = 0,
    val pesan: Pesan? = null,
    val sedangProses: Boolean = false,
)

class GantiPinViewModel(private val container: AppContainer) : ViewModel() {
    private val buffer = BufferPin()
    private var lama: CharArray? = null
    private var baru: CharArray? = null
    private val _state = MutableStateFlow(GantiPinState())
    val state: StateFlow<GantiPinState> = _state.asStateFlow()

    fun tekan(c: Char) {
        if (buffer.tambah(c)) {
            _state.update { it.copy(panjangPin = buffer.panjang, pesan = null) }
            if (buffer.panjang == 6) ok()
        }
    }

    fun hapus() {
        buffer.hapus()
        _state.update { it.copy(panjangPin = buffer.panjang) }
    }

    /** Hapus semua digit PIN (tombol "Clear" di keypad). Logika PIN tidak berubah. */
    fun bersihkan() {
        buffer.bersihkan()
        _state.update { it.copy(panjangPin = 0) }
    }

    fun ok() {
        val s = _state.value
        // PIN lama boleh 4–5 digit (warisan); PIN baru dan ulangi wajib 6 digit.
        val minimal = if (s.tahap == TahapGantiPin.LAMA) 4 else 6
        if (s.sedangProses || buffer.panjang < minimal) return
        when (s.tahap) {
            TahapGantiPin.LAMA -> {
                lama = buffer.ambilDanBersihkan()
                _state.update { it.copy(tahap = TahapGantiPin.BARU, panjangPin = 0) }
            }
            TahapGantiPin.BARU -> {
                val p = buffer.ambilDanBersihkan()
                if (!com.pospintar.app.util.LayananPin.pinBaruValid(p)) {
                    p.fill('\u0000')
                    _state.update { it.copy(panjangPin = 0, pesan = Pesan(R.string.pin_demo_dilarang)) }
                    return
                }
                baru = p
                _state.update { it.copy(tahap = TahapGantiPin.ULANGI, panjangPin = 0) }
            }
            TahapGantiPin.ULANGI -> simpan()
            TahapGantiPin.SELESAI -> Unit
        }
    }

    private fun simpan() {
        val sesi = container.sessionManager.sesi.value ?: return
        val ulangi = buffer.ambilDanBersihkan()
        val pLama = lama ?: return
        val pBaru = baru ?: return
        lama = null
        baru = null
        _state.update { it.copy(sedangProses = true, panjangPin = 0) }
        viewModelScope.launch {
            val hasil = try {
                container.repositori.auth.gantiPin(sesi.userId, pLama, pBaru, ulangi)
            } finally {
                pLama.fill('\u0000'); pBaru.fill('\u0000'); ulangi.fill('\u0000')
            }
            _state.update {
                when (hasil) {
                    HasilUbahPin.Berhasil -> GantiPinState(tahap = TahapGantiPin.SELESAI, pesan = Pesan(R.string.pin_berhasil_diganti, galat = false))
                    is HasilUbahPin.PinBaruDitolak -> GantiPinState(tahap = TahapGantiPin.BARU, pesan = pesanPinBaru(hasil.galat))
                    is HasilUbahPin.PinLamaSalah -> GantiPinState(pesan = pesanPinSalah(hasil.sisaPercobaan))
                    is HasilUbahPin.Terkunci -> GantiPinState(pesan = pesanTerkunci(hasil.sisaMs))
                    HasilUbahPin.TidakDiizinkan -> GantiPinState(pesan = Pesan(R.string.galat_umum))
                }
            }
        }
    }

    override fun onCleared() {
        buffer.bersihkan()
        lama?.fill('\u0000')
        baru?.fill('\u0000')
    }

    companion object {
        val Factory = pabrikVm { GantiPinViewModel(it) }
    }
}

// ============================================================================ Lupa PIN Owner (T5A.4)

enum class TahapLupaPin { PILIH_OWNER, KODE, PIN_BARU, ULANGI_PIN, KONFIRMASI, KODE_BARU, SELESAI }

data class LupaPinState(
    val owner: List<User> = emptyList(),
    val terpilih: User? = null,
    val tahap: TahapLupaPin = TahapLupaPin.PILIH_OWNER,
    val isianKode: String = "",
    val panjangPin: Int = 0,
    /** Kode baru berformat XXXX-XXXX-XXXX; tampil sekali lalu dihapus. */
    val kodeBaru: String? = null,
    val pesan: Pesan? = null,
    val terkunci: Boolean = false,
    val sedangProses: Boolean = false,
)

/**
 * Alur "Lupa PIN Owner?" (R41-AC4..AC9): pilih Owner → kode → PIN baru dua kali → konfirmasi
 * "Reset PIN Owner [nama]?" → kode baru ditampilkan (kode lama tidak berlaku).
 */
class LupaPinViewModel(private val container: AppContainer) : ViewModel() {
    private val auth get() = container.repositori.auth
    private val buffer = BufferPin()
    private var pinBaru: CharArray? = null
    private var pinUlangi: CharArray? = null
    private var kodeBaru: CharArray? = null
    private var hitungMundur: Job? = null

    private val _state = MutableStateFlow(LupaPinState())
    val state: StateFlow<LupaPinState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val owner = auth.ownerAktif()
            _state.update { it.copy(owner = owner) }
            if (owner.size == 1) pilih(owner.first())
        }
    }

    fun pilih(owner: User) {
        _state.update { it.copy(terpilih = owner, tahap = TahapLupaPin.KODE, pesan = null) }
        mulaiHitungMundur()
    }

    fun ubahKode(isian: String) {
        _state.update { it.copy(isianKode = isian.take(20), pesan = null) }
    }

    fun periksaKode() {
        val s = _state.value
        val owner = s.terpilih ?: return
        if (s.sedangProses || s.terkunci) return
        _state.update { it.copy(sedangProses = true) }
        viewModelScope.launch {
            val hasil = auth.verifikasiKode(owner.id, s.isianKode)
            _state.update { it.copy(sedangProses = false) }
            when (hasil) {
                HasilKode.Cocok -> _state.update { it.copy(tahap = TahapLupaPin.PIN_BARU, pesan = null) }
                is HasilKode.Salah -> _state.update {
                    it.copy(pesan = if (hasil.sisaPercobaan > 0) Pesan(R.string.kode_salah_sisa, hasil.sisaPercobaan) else Pesan(R.string.kode_salah))
                }
                is HasilKode.Terkunci -> mulaiHitungMundur()
                HasilKode.FormatSalah -> _state.update { it.copy(pesan = Pesan(R.string.kode_format_salah)) }
                HasilKode.BukanOwner -> _state.update { it.copy(pesan = Pesan(R.string.kode_hanya_owner)) }
            }
        }
    }

    fun tekan(c: Char) {
        if (buffer.tambah(c)) {
            _state.update { it.copy(panjangPin = buffer.panjang, pesan = null) }
            if (buffer.panjang == 6) okPin()
        }
    }

    fun hapus() {
        buffer.hapus()
        _state.update { it.copy(panjangPin = buffer.panjang) }
    }

    /** Hapus semua digit PIN (tombol "Clear" di keypad). Logika PIN tidak berubah. */
    fun bersihkan() {
        buffer.bersihkan()
        _state.update { it.copy(panjangPin = 0) }
    }

    fun okPin() {
        if (buffer.panjang < 6) return
        when (_state.value.tahap) {
            TahapLupaPin.PIN_BARU -> {
                val p = buffer.ambilDanBersihkan()
                if (!com.pospintar.app.util.LayananPin.pinBaruValid(p)) {
                    p.fill('\u0000')
                    _state.update { it.copy(panjangPin = 0, pesan = Pesan(R.string.pin_demo_dilarang)) }
                    return
                }
                pinBaru?.fill('\u0000')
                pinBaru = p
                _state.update { it.copy(tahap = TahapLupaPin.ULANGI_PIN, panjangPin = 0) }
            }
            TahapLupaPin.ULANGI_PIN -> {
                val p = buffer.ambilDanBersihkan()
                if (!p.contentEquals(pinBaru)) {
                    p.fill('\u0000')
                    _state.update { it.copy(tahap = TahapLupaPin.PIN_BARU, panjangPin = 0, pesan = Pesan(R.string.pin_tidak_sama)) }
                    return
                }
                pinUlangi?.fill('\u0000')
                pinUlangi = p
                _state.update { it.copy(tahap = TahapLupaPin.KONFIRMASI, panjangPin = 0) }
            }
            else -> Unit
        }
    }

    fun batalKonfirmasi() {
        bersihkanPin()
        _state.update { it.copy(tahap = TahapLupaPin.PIN_BARU) }
    }

    /** Konfirmasi "Reset PIN Owner [nama]?" → reset + kode baru. */
    fun konfirmasiReset() {
        val s = _state.value
        val owner = s.terpilih ?: return
        val p1 = pinBaru ?: return
        val p2 = pinUlangi ?: return
        _state.update { it.copy(sedangProses = true) }
        viewModelScope.launch {
            val hasil = try {
                auth.resetPinDenganKode(owner.id, s.isianKode, p1, p2)
            } finally {
                bersihkanPin()
            }
            when (hasil) {
                is AuthRepository.HasilReset.Berhasil -> {
                    kodeBaru = hasil.kodeBaru
                    _state.update {
                        it.copy(
                            sedangProses = false, tahap = TahapLupaPin.KODE_BARU, isianKode = "",
                            kodeBaru = RecoveryCodeGenerator.format(hasil.kodeBaru), pesan = null,
                        )
                    }
                }
                is AuthRepository.HasilReset.PinBaruDitolak -> _state.update {
                    it.copy(sedangProses = false, tahap = TahapLupaPin.PIN_BARU, pesan = pesanPinBaru(hasil.galat))
                }
                is AuthRepository.HasilReset.KodeDitolak -> _state.update {
                    it.copy(sedangProses = false, tahap = TahapLupaPin.KODE, isianKode = "", pesan = Pesan(R.string.kode_salah))
                }
            }
        }
    }

    /** Ketik ulang 4 karakter terakhir kode baru (R41-AC2, AC6). */
    fun cocokkanKodeBaru(isian: String): Boolean {
        val kode = kodeBaru ?: return false
        if (!RecoveryCodeGenerator.cocokEmpatTerakhir(kode, isian)) return false
        kode.fill('\u0000')
        kodeBaru = null
        _state.update { it.copy(kodeBaru = null, tahap = TahapLupaPin.SELESAI) }
        return true
    }

    private fun mulaiHitungMundur() {
        hitungMundur?.cancel()
        hitungMundur = viewModelScope.launch {
            while (true) {
                val sisa = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { auth.sisaKunciKodeMs() }
                if (sisa <= 0) {
                    _state.update { if (it.terkunci) it.copy(terkunci = false, pesan = null) else it }
                    break
                }
                _state.update { it.copy(terkunci = true, pesan = pesanTerkunci(sisa)) }
                delay(1_000)
            }
        }
    }

    private fun bersihkanPin() {
        buffer.bersihkan()
        pinBaru?.fill('\u0000')
        pinUlangi?.fill('\u0000')
        pinBaru = null
        pinUlangi = null
    }

    override fun onCleared() {
        bersihkanPin()
        kodeBaru?.fill('\u0000')
        kodeBaru = null
    }

    companion object {
        val Factory = pabrikVm { LupaPinViewModel(it) }
    }
}

// ============================================================================ Kode pemulihan onboarding & keamanan

/**
 * Status kode pemulihan yang sedang ditampilkan sekali (T5A.3). Buffer kode dihapus begitu
 * pengguna mengetik ulang 4 karakter terakhir atau ViewModel dibersihkan (R41-AC3).
 */
class PemegangKode {
    private var kode: CharArray? = null
    private val _tampil = MutableStateFlow<String?>(null)
    val tampil: StateFlow<String?> = _tampil.asStateFlow()

    fun pasang(baru: CharArray) {
        kode?.fill('\u0000')
        kode = baru
        _tampil.value = RecoveryCodeGenerator.format(baru)
    }

    fun cocokkan(isian: String): Boolean {
        val k = kode ?: return false
        if (!RecoveryCodeGenerator.cocokEmpatTerakhir(k, isian)) return false
        bersihkan()
        return true
    }

    fun bersihkan() {
        kode?.fill('\u0000')
        kode = null
        _tampil.value = null
    }
}

data class KeamananAkunState(
    val tampilDialogPin: Boolean = false,
    val panjangPin: Int = 0,
    val pesan: Pesan? = null,
    val sedangProses: Boolean = false,
    val kodeDisimpan: Boolean = false,
)

/** Pengaturan → Keamanan: buat ulang kode pemulihan setelah PIN Owner (T5A.6, R41-AC7). */
class KeamananAkunViewModel(private val container: AppContainer) : ViewModel() {
    private val buffer = BufferPin()
    val kode = PemegangKode()
    private val _state = MutableStateFlow(KeamananAkunState())
    val state: StateFlow<KeamananAkunState> = _state.asStateFlow()

    fun mulaiBuatUlang() {
        if (!RoleGuard.boleh(container.sessionManager.peranAktif.value, Permission.KODE_PEMULIHAN)) return
        buffer.bersihkan()
        _state.update { it.copy(tampilDialogPin = true, panjangPin = 0, pesan = null, kodeDisimpan = false) }
    }

    fun batal() {
        buffer.bersihkan()
        _state.update { it.copy(tampilDialogPin = false, panjangPin = 0, pesan = null) }
    }

    fun tekan(c: Char) {
        if (buffer.tambah(c)) _state.update { it.copy(panjangPin = buffer.panjang, pesan = null) }
    }

    fun hapus() {
        buffer.hapus()
        _state.update { it.copy(panjangPin = buffer.panjang) }
    }

    /** Hapus semua digit PIN (tombol "Clear" di keypad). Logika PIN tidak berubah. */
    fun bersihkan() {
        buffer.bersihkan()
        _state.update { it.copy(panjangPin = 0) }
    }

    fun ok() {
        val sesi = container.sessionManager.sesi.value ?: return
        if (sesi.peran != Peran.OWNER || buffer.panjang < 4 || _state.value.sedangProses) return
        val pin = buffer.ambilDanBersihkan()
        _state.update { it.copy(sedangProses = true, panjangPin = 0) }
        viewModelScope.launch {
            val (hasil, kodeBaru) = try {
                container.repositori.auth.buatUlangKode(sesi.userId, pin)
            } catch (e: Exception) {
                HasilUbahPin.TidakDiizinkan to null
            } finally {
                pin.fill('\u0000')
            }
            if (kodeBaru != null) {
                kode.pasang(kodeBaru)
                _state.update { it.copy(sedangProses = false, tampilDialogPin = false) }
                return@launch
            }
            _state.update {
                it.copy(
                    sedangProses = false,
                    pesan = when (hasil) {
                        is HasilUbahPin.PinLamaSalah -> pesanPinSalah(hasil.sisaPercobaan)
                        is HasilUbahPin.Terkunci -> pesanTerkunci(hasil.sisaMs)
                        else -> Pesan(R.string.galat_umum)
                    },
                )
            }
        }
    }

    fun cocokkanKode(isian: String): Boolean {
        val ok = kode.cocokkan(isian)
        if (ok) _state.update { it.copy(kodeDisimpan = true) }
        return ok
    }

    override fun onCleared() {
        buffer.bersihkan()
        kode.bersihkan()
    }

    companion object {
        val Factory = pabrikVm { KeamananAkunViewModel(it) }
    }
}

// ============================================================================ Persetujuan PIN Manager (T5.7)

data class PersetujuanState(
    val penyetuju: List<User> = emptyList(),
    val terpilih: User? = null,
    val panjangPin: Int = 0,
    val pesan: Pesan? = null,
    val sedangProses: Boolean = false,
    /** Diisi saat disetujui; dibaca sekali oleh dialog lalu direset. */
    val disetujuiOleh: User? = null,
)

/**
 * Persetujuan PIN Manager/Owner untuk aksi terbatas kasir (void, kurangi item ronde, konfirmasi
 * manual di atas batas). PIN kasir tidak pernah diterima (R39-AC8).
 */
class PersetujuanViewModel(private val container: AppContainer) : ViewModel() {
    private val buffer = BufferPin()
    private val _state = MutableStateFlow(PersetujuanState())
    val state: StateFlow<PersetujuanState> = _state.asStateFlow()

    fun muat() {
        viewModelScope.launch {
            val outletId = container.settingsStore.ambilOutletAktifId()
            val daftar = container.repositori.auth.penyetuju(outletId)
            _state.value = PersetujuanState(penyetuju = daftar, terpilih = daftar.singleOrNull())
        }
    }

    fun pilih(u: User) {
        buffer.bersihkan()
        _state.update { it.copy(terpilih = u, panjangPin = 0, pesan = null) }
    }

    fun tekan(c: Char) {
        if (buffer.tambah(c)) {
            _state.update { it.copy(panjangPin = buffer.panjang, pesan = null) }
            // PIN manajer wajib 6 digit: digit ke-6 langsung diverifikasi.
            if (buffer.panjang == 6) ok()
        }
    }

    fun hapus() {
        buffer.hapus()
        _state.update { it.copy(panjangPin = buffer.panjang) }
    }

    /** Hapus semua digit PIN (tombol "Clear" di keypad). Logika PIN tidak berubah. */
    fun bersihkan() {
        buffer.bersihkan()
        _state.update { it.copy(panjangPin = 0) }
    }

    fun ok() {
        val u = _state.value.terpilih ?: return
        if (buffer.panjang < 6 || _state.value.sedangProses) return
        val pin = buffer.ambilDanBersihkan()
        _state.update { it.copy(sedangProses = true, panjangPin = 0) }
        viewModelScope.launch {
            val hasil = try {
                container.repositori.auth.setujui(u.id, pin)
            } finally {
                pin.fill('\u0000')
            }
            _state.update {
                when (hasil) {
                    is AuthRepository.HasilPersetujuan.Disetujui -> it.copy(sedangProses = false, disetujuiOleh = hasil.approver)
                    is AuthRepository.HasilPersetujuan.Salah -> it.copy(sedangProses = false, pesan = pesanPinSalah(hasil.sisaPercobaan))
                    is AuthRepository.HasilPersetujuan.Terkunci -> it.copy(sedangProses = false, pesan = pesanTerkunci(hasil.sisaMs))
                    AuthRepository.HasilPersetujuan.BukanManager -> it.copy(sedangProses = false, pesan = Pesan(R.string.persetujuan_bukan_manager))
                }
            }
        }
    }

    fun reset() {
        buffer.bersihkan()
        _state.value = PersetujuanState()
    }

    override fun onCleared() = buffer.bersihkan()

    companion object {
        val Factory = pabrikVm { PersetujuanViewModel(it) }
    }
}
