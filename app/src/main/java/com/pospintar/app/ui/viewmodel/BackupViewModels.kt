package com.pospintar.app.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.backup.AlasanGagalOtomatis
import com.pospintar.app.backup.AturanPengingat
import com.pospintar.app.backup.BackupOtomatis
import com.pospintar.app.backup.BackupRestorer
import com.pospintar.app.backup.StatusBackupOtomatis
import com.pospintar.app.backup.PengingatBackupAndroid
import com.pospintar.app.backup.PosbakFormat
import com.pospintar.app.backup.RingkasanData
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class TujuanBackup { SIMPAN, BAGIKAN }

/** Permintaan ke UI untuk membuka pemilih SAF atau share sheet. Dibaca sekali. */
sealed interface PermintaanBackup {
    data class PilihLokasi(val namaDefault: String) : PermintaanBackup
    data class Bagikan(val uri: Uri) : PermintaanBackup
    /** `ACTION_OPEN_DOCUMENT_TREE` untuk folder backup otomatis (R38-AC15). */
    data object PilihFolder : PermintaanBackup
}

data class BackupState(
    val dialogPassword: Boolean = false,
    val pesanDialog: Pesan? = null,
    val dialogOtomatis: Boolean = false,
    val pesanDialogOtomatis: Pesan? = null,
    val sedangProses: Boolean = false,
    val progres: Float = 0f,
    val pesan: Pesan? = null,
    val permintaan: PermintaanBackup? = null,
)

/**
 * Pengaturan → Backup & Pulihkan (T4A.4, T4A.8, T4A.9, T4A.11). Hanya Owner: dicek di sini
 * (setiap aksi) dan oleh guard navigasi (R25-AC3, R38-AC1).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModel(private val container: AppContainer, private val app: Application) : ViewModel() {
    private val settings = container.settingsStore
    private var password: CharArray? = null

    private val _state = MutableStateFlow(BackupState())
    val state: StateFlow<BackupState> = _state.asStateFlow()

    val backupTerakhir: StateFlow<Long?> = settings.backupTerakhir
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Jumlah transaksi PAID sejak backup terakhir (R38-AC11). */
    val transaksiSejak: StateFlow<Int> = settings.backupTerakhir
        .flatMapLatest { t -> container.repositori.db.orderDao().observeJumlahDibayarSejak(t ?: 0L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val aturan: StateFlow<AturanPengingat> = settings.aturanPengingat
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AturanPengingat())

    private fun bolehBackup(): Boolean = RoleGuard.boleh(container.sessionManager.peranAktif.value, Permission.BACKUP_RESTORE)

    fun bukaDialog() {
        if (!bolehBackup()) {
            _state.update { it.copy(pesan = Pesan(R.string.akses_ditolak_pesan)) }
            return
        }
        _state.update { it.copy(dialogPassword = true, pesanDialog = null) }
    }

    fun tutupDialog() {
        _state.update { it.copy(dialogPassword = false, pesanDialog = null) }
    }

    /** Validasi password dua kali (R38-AC1) lalu lanjut ke SAF atau share sheet. */
    fun konfirmasiPassword(pw: CharArray, ulangi: CharArray, tujuan: TujuanBackup) {
        val galat = PosbakFormat.validasiPassword(pw, ulangi)
        ulangi.fill('\u0000')
        if (galat != null) {
            pw.fill('\u0000')
            _state.update { it.copy(pesanDialog = pesanGalatPassword(galat)) }
            return
        }
        if (!bolehBackup()) {
            pw.fill('\u0000')
            return
        }
        password?.fill('\u0000')
        password = pw
        _state.update { it.copy(dialogPassword = false, pesanDialog = null) }
        viewModelScope.launch {
            val nama = container.backupExporter.namaFileDefault()
            when (tujuan) {
                TujuanBackup.SIMPAN -> _state.update { it.copy(permintaan = PermintaanBackup.PilihLokasi(nama)) }
                TujuanBackup.BAGIKAN -> eksporUntukBagikan(nama)
            }
        }
    }

    fun permintaanDitangani() = _state.update { it.copy(permintaan = null) }

    /** Hasil `ACTION_CREATE_DOCUMENT` (R38-AC5). null = pengguna membatalkan. */
    fun lokasiDipilih(uri: Uri?) {
        val pw = password
        password = null
        if (uri == null || pw == null) {
            pw?.fill('\u0000')
            return
        }
        _state.update { it.copy(sedangProses = true, progres = 0f) }
        viewModelScope.launch {
            val ok = try {
                val out = withContext(Dispatchers.IO) { bukaKeluaran(uri) } ?: error("stream")
                val m = container.backupExporter.ekspor(out, pw) { p -> _state.update { it.copy(progres = p) } }
                container.backupExporter.catatBerhasil(m)
                true
            } catch (e: Exception) {
                withContext(Dispatchers.IO) {
                    try {
                        DocumentsContract.deleteDocument(app.contentResolver, uri)
                    } catch (diabaikan: Exception) {
                    }
                }
                false
            } finally {
                pw.fill('\u0000')
            }
            _state.update {
                it.copy(sedangProses = false, pesan = Pesan(if (ok) R.string.backup_berhasil else R.string.backup_gagal, galat = !ok))
            }
        }
    }

    private fun bukaKeluaran(uri: Uri) = try {
        app.contentResolver.openOutputStream(uri, "wt")
    } catch (e: Exception) {
        app.contentResolver.openOutputStream(uri, "w")
    }

    private suspend fun eksporUntukBagikan(nama: String) {
        val pw = password ?: return
        password = null
        _state.update { it.copy(sedangProses = true, progres = 0f) }
        val uri = try {
            val file = withContext(Dispatchers.IO) { container.backupExporter.fileBagikanBaru(nama) }
            val m = container.backupExporter.ekspor(withContext(Dispatchers.IO) { file.outputStream() }, pw) { p ->
                _state.update { it.copy(progres = p) }
            }
            container.backupExporter.catatBerhasil(m)
            FileProvider.getUriForFile(app, app.packageName + OTORITAS_BERKAS, file)
        } catch (e: Exception) {
            null
        } finally {
            pw.fill('\u0000')
        }
        _state.update {
            if (uri != null) it.copy(sedangProses = false, permintaan = PermintaanBackup.Bagikan(uri))
            else it.copy(sedangProses = false, pesan = Pesan(R.string.backup_gagal))
        }
    }

    // --- Pengingat (T4A.9) ---

    fun setHari(hari: Int) {
        if (!bolehBackup()) return
        viewModelScope.launch { settings.setPengingatHari(hari) }
    }

    fun setTransaksi(jumlah: Int) {
        if (!bolehBackup() || jumlah !in AturanPengingat.TRANSAKSI_MIN..AturanPengingat.TRANSAKSI_MAKS) return
        viewModelScope.launch { settings.setPengingatTransaksi(jumlah) }
    }

    /** Mengaktifkan langsung; mematikan hanya lewat [matikanPengingatDikonfirmasi] (R38-AC10). */
    fun aktifkanPengingat() {
        if (!bolehBackup()) return
        viewModelScope.launch {
            settings.setPengingatAktif(true)
            PengingatBackupAndroid.jadwalkanHarian(app)
        }
    }

    fun matikanPengingatDikonfirmasi() {
        if (!bolehBackup()) return
        viewModelScope.launch {
            settings.setPengingatAktif(false)
            PengingatBackupAndroid.batalkanNotifikasi(app)
        }
    }

    fun tunda() {
        if (!bolehBackup()) return
        viewModelScope.launch {
            PengingatBackupAndroid.tunda(app, container)
            _state.update { it.copy(pesan = Pesan(R.string.pengingat_ditunda, galat = false)) }
        }
    }

    fun notifikasiDiizinkan(): Boolean = PengingatBackupAndroid.notifikasiDiizinkan(app)

    // --- Backup otomatis saat tutup shift (R38-AC15) ---

    private val otomatis = container.backupOtomatis
    private var passwordOtomatis: CharArray? = null

    val folderOtomatis: StateFlow<String?> = otomatis.folder
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Nama folder untuk ditampilkan; "" bila aktif tapi nama tidak terbaca. */
    val namaFolderOtomatis: StateFlow<String?> = otomatis.folder
        .map { f -> f?.let { BackupOtomatis.namaFolder(app.contentResolver, Uri.parse(it)) ?: "" } }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val statusOtomatis: StateFlow<StatusBackupOtomatis?> = otomatis.status
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun teksAlasanOtomatis(a: AlasanGagalOtomatis): String = BackupOtomatis.teksAlasan(app, a)

    fun mulaiAturOtomatis() {
        if (!bolehBackup()) {
            _state.update { it.copy(pesan = Pesan(R.string.akses_ditolak_pesan)) }
            return
        }
        _state.update { it.copy(dialogOtomatis = true, pesanDialogOtomatis = null) }
    }

    fun tutupDialogOtomatis() = _state.update { it.copy(dialogOtomatis = false, pesanDialogOtomatis = null) }

    /** Password dua kali (aturan sama dengan R38-AC1), lalu pilih folder tujuan. */
    fun konfirmasiPasswordOtomatis(pw: CharArray, ulangi: CharArray) {
        val galat = PosbakFormat.validasiPassword(pw, ulangi)
        ulangi.fill('\u0000')
        if (galat != null) {
            pw.fill('\u0000')
            _state.update { it.copy(pesanDialogOtomatis = pesanGalatPassword(galat)) }
            return
        }
        if (!bolehBackup()) {
            pw.fill('\u0000')
            return
        }
        passwordOtomatis?.fill('\u0000')
        passwordOtomatis = pw
        _state.update { it.copy(dialogOtomatis = false, pesanDialogOtomatis = null, permintaan = PermintaanBackup.PilihFolder) }
    }

    /** Hasil `ACTION_OPEN_DOCUMENT_TREE`. null = dibatalkan. */
    fun folderDipilih(uri: Uri?) {
        val pw = passwordOtomatis
        passwordOtomatis = null
        if (uri == null || pw == null || !bolehBackup()) {
            pw?.fill('\u0000')
            return
        }
        viewModelScope.launch {
            val ok = try {
                withContext(Dispatchers.IO) {
                    val bendera = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    app.contentResolver.takePersistableUriPermission(uri, bendera)
                    lepasIzinFolderLama(kecuali = uri)
                }
                otomatis.simpan(uri, pw)
                true
            } catch (e: Exception) {
                false
            } finally {
                pw.fill('\u0000')
            }
            if (ok) BackupOtomatis.jadwalkan(app)
            _state.update {
                it.copy(pesan = Pesan(if (ok) R.string.backup_otomatis_aktif_pesan else R.string.backup_otomatis_folder_gagal, galat = !ok))
            }
        }
    }

    fun backupOtomatisSekarang() {
        if (!bolehBackup()) return
        viewModelScope.launch {
            if (container.jadwalkanBackupOtomatisBilaAktif()) {
                _state.update { it.copy(pesan = Pesan(R.string.backup_otomatis_dijadwalkan, galat = false)) }
            }
        }
    }

    fun matikanOtomatisDikonfirmasi() {
        if (!bolehBackup()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { lepasIzinFolderLama(kecuali = null) }
            otomatis.matikan()
        }
    }

    /** Lepas izin SAF folder otomatis lama agar aplikasi tidak memegang akses yang tidak dipakai. */
    private suspend fun lepasIzinFolderLama(kecuali: Uri?) {
        val lama = otomatis.folder.first()?.let(Uri::parse) ?: return
        if (lama == kecuali) return
        runCatching {
            app.contentResolver.releasePersistableUriPermission(
                lama, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    private fun pesanGalatPassword(galat: PosbakFormat.GalatPassword) = Pesan(
        when (galat) {
            PosbakFormat.GalatPassword.TERLALU_PENDEK -> R.string.backup_password_pendek
            PosbakFormat.GalatPassword.TERLALU_PANJANG -> R.string.backup_password_panjang
            PosbakFormat.GalatPassword.TIDAK_SAMA -> R.string.backup_password_tidak_sama
        }
    )

    fun pesanDitampilkan() = _state.update { it.copy(pesan = null) }

    override fun onCleared() {
        password?.fill('\u0000')
        password = null
        passwordOtomatis?.fill('\u0000')
        passwordOtomatis = null
    }

    companion object {
        /** Harus sama dengan `android:authorities` FileProvider di AndroidManifest. */
        const val OTORITAS_BERKAS = ".berkas"
        val Factory = pabrikVmApp { c, app -> BackupViewModel(c, app) }
    }
}

// ============================================================================ Restore

enum class TahapPulihkan { PILIH_FILE, PASSWORD, MEMERIKSA, KONFIRMASI, MENERAPKAN, BERHASIL }

data class PulihkanState(
    val tahap: TahapPulihkan = TahapPulihkan.PILIH_FILE,
    val namaFile: String? = null,
    val progres: Float = 0f,
    val pesan: Pesan? = null,
    val dibuatPada: Long? = null,
    val ringkasanBackup: RingkasanData? = null,
    val ringkasanSaatIni: RingkasanData? = null,
    val dataSaatIniTerbaca: Boolean = true,
    val adaTransaksiLebihBaru: Boolean = false,
    val bolehBackupDulu: Boolean = false,
    val diizinkan: Boolean = true,
)

/**
 * Alur restore `.posbak` (T4A.5–T4A.7, T4A.10). Dipakai dari Pengaturan (Owner), onboarding
 * (R2-AC5), dan layar "Database tidak dapat dibuka" (R40-AC5). Konteks diperiksa di ViewModel:
 * Owner yang login, ATAU onboarding belum selesai, ATAU database terkunci.
 */
class PulihkanViewModel(private val container: AppContainer, private val app: Application) : ViewModel() {
    private val restorer = container.backupRestorer
    private var uri: Uri? = null
    private var ukuran: Long? = null
    private var pratinjau: BackupRestorer.Pratinjau? = null
    /** Paket pindah HP `.posbackup` (R49-AC3): foto + printer dipasang setelah DB dipulihkan. */
    private var tambahanPaket: com.pospintar.app.backup.PaketBackup.Tambahan? = null

    private val _state = MutableStateFlow(PulihkanState())
    val state: StateFlow<PulihkanState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            _state.update { it.copy(diizinkan = bolehPulihkan()) }
        }
    }

    private suspend fun bolehPulihkan(): Boolean {
        if (container.databaseManager.database == null) return true
        if (container.sessionManager.peranAktif.value == Peran.OWNER) return true
        return !container.settingsStore.onboardingSelesai.first()
    }

    /** Hasil `ACTION_OPEN_DOCUMENT` (R38-AC6). */
    fun fileDipilih(dipilih: Uri?) {
        if (dipilih == null) return
        viewModelScope.launch {
            val (nama, besar) = withContext(Dispatchers.IO) { infoFile(dipilih) }
            uri = dipilih
            ukuran = besar
            _state.update { it.copy(tahap = TahapPulihkan.PASSWORD, namaFile = nama, pesan = null) }
        }
    }

    private fun infoFile(u: Uri): Pair<String?, Long?> = try {
        app.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { c ->
                if (!c.moveToFirst()) null to null
                else {
                    val iNama = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val iUkuran = c.getColumnIndex(OpenableColumns.SIZE)
                    val nama = if (iNama >= 0 && !c.isNull(iNama)) c.getString(iNama) else null
                    val besar = if (iUkuran >= 0 && !c.isNull(iUkuran)) c.getLong(iUkuran) else null
                    nama to besar
                }
            } ?: (null to null)
    } catch (e: Exception) {
        null to null
    }

    /** Periksa file dengan password (tahap 1, tidak mengubah data). [pw] dihapus setelah dipakai. */
    fun periksa(pw: CharArray) {
        val u = uri
        if (u == null) {
            pw.fill('\u0000')
            return
        }
        _state.update { it.copy(tahap = TahapPulihkan.MEMERIKSA, progres = 0f, pesan = null) }
        viewModelScope.launch {
            if (!bolehPulihkan()) {
                pw.fill('\u0000')
                _state.update { it.copy(tahap = TahapPulihkan.PILIH_FILE, diizinkan = false) }
                return@launch
            }
            // NonCancellable: bila layar ditutup di tengah pemeriksaan, DB sementara tetap dihapus.
            val hasil = withContext(NonCancellable) {
                val h = try {
                    // R49-AC3: wadah .posbackup (ZIP) → cek SHA-256 tiap entri + dekripsi foto/printer
                    // dulu; gagal di sini = data lama tidak disentuh sama sekali.
                    // null = file .posbak biasa; Result.failure = paket rusak / password salah.
                    val paket: Result<java.io.File?> = withContext(Dispatchers.IO) {
                        val awal = ByteArray(2)
                        runCatching { app.contentResolver.openInputStream(u)?.use { it.read(awal) } }
                        if (!com.pospintar.app.backup.PaketBackup.apakahPaket(awal)) {
                            Result.success(null)
                        } else {
                            runCatching {
                                val f = com.pospintar.app.backup.PaketBackupAndroid.salinKeSementara(app, u)
                                com.pospintar.app.backup.PaketBackup.validasi(f)
                                tambahanPaket = com.pospintar.app.backup.PaketBackup.bacaTambahan(f, pw)
                                f
                            }
                        }
                    }
                    val filePaket = paket.getOrNull()
                    if (paket.isFailure) {
                        BackupRestorer.HasilSiapkan.PasswordSalahAtauRusak
                    } else restorer.siapkan(
                        bukaInput = {
                            filePaket?.let { com.pospintar.app.backup.PaketBackup.bukaData(it) }
                                ?: app.contentResolver.openInputStream(u) ?: error("stream")
                        },
                        ukuran = if (filePaket != null) null else ukuran,
                        password = pw,
                        namaFile = _state.value.namaFile,
                        progres = { p -> _state.update { it.copy(progres = p) } },
                    )
                } finally {
                    pw.fill('\u0000')
                }
                if (dibersihkan && h is BackupRestorer.HasilSiapkan.Siap) restorer.batalkan(h.pratinjau)
                h
            }
            when (hasil) {
                is BackupRestorer.HasilSiapkan.Siap -> {
                    val p = hasil.pratinjau
                    pratinjau = p
                    val peran = container.sessionManager.peranAktif.value
                    _state.update {
                        it.copy(
                            tahap = TahapPulihkan.KONFIRMASI,
                            dibuatPada = p.manifest.dibuatPada,
                            ringkasanBackup = p.ringkasanBackup,
                            ringkasanSaatIni = p.ringkasanSaatIni,
                            dataSaatIniTerbaca = p.ringkasanSaatIni != null,
                            adaTransaksiLebihBaru = p.adaTransaksiLebihBaru,
                            bolehBackupDulu = p.adaTransaksiLebihBaru && RoleGuard.boleh(peran, Permission.BACKUP_RESTORE),
                        )
                    }
                }
                BackupRestorer.HasilSiapkan.PasswordSalahAtauRusak ->
                    _state.update { it.copy(tahap = TahapPulihkan.PASSWORD, pesan = Pesan(R.string.pulihkan_password_salah_atau_rusak)) }
                BackupRestorer.HasilSiapkan.PerbaruiAplikasi ->
                    _state.update { it.copy(tahap = TahapPulihkan.PASSWORD, pesan = Pesan(R.string.pulihkan_perbarui_aplikasi)) }
            }
        }
    }

    /** Tahap 2: hanya bila [konfirmasi] persis `PULIHKAN` (R38-AC7). */
    fun terapkan(konfirmasi: String) {
        val p = pratinjau ?: return
        if (konfirmasi != BackupRestorer.KONFIRMASI) return
        _state.update { it.copy(tahap = TahapPulihkan.MENERAPKAN) }
        viewModelScope.launch {
            if (!bolehPulihkan()) {
                _state.update { it.copy(tahap = TahapPulihkan.KONFIRMASI, diizinkan = false) }
                return@launch
            }
            val sesi = container.sessionManager.sesi.value
            val hasil = try {
                restorer.terapkan(p, konfirmasi, sesi?.userId, sesi?.nama)
            } catch (e: Exception) {
                BackupRestorer.HasilTerapkan.Gagal
            }
            when (hasil) {
                BackupRestorer.HasilTerapkan.Berhasil -> {
                    pratinjau = null
                    tambahanPaket?.let { t -> runCatching { com.pospintar.app.backup.PaketBackupAndroid.pasangTambahan(app, container, t) } }
                    tambahanPaket = null
                    com.pospintar.app.backup.PaketBackupAndroid.hapusSementara(app)
                    // Keputusan Owner 1: backup bisa dari versi lama (HPP menu hanya bahan). Hitung ulang
                    // HPP lengkap sekarang, jangan tunggu start berikutnya, supaya penjualan setelah
                    // restore langsung memakai HPP lengkap. Gagal = dicoba lagi saat start berikutnya.
                    container.hitungUlangHppSekali()
                    // Semua sesi keluar; login memakai PIN dari backup (R38-AC9).
                    container.sessionManager.keluar()
                    _state.update { it.copy(tahap = TahapPulihkan.BERHASIL, pesan = null) }
                }
                BackupRestorer.HasilTerapkan.KonfirmasiSalah ->
                    _state.update { it.copy(tahap = TahapPulihkan.KONFIRMASI) }
                BackupRestorer.HasilTerapkan.Gagal -> {
                    pratinjau = null
                    _state.update { it.copy(tahap = TahapPulihkan.PILIH_FILE, pesan = Pesan(R.string.pulihkan_gagal_data_utuh)) }
                }
            }
        }
    }

    /** Batal di layar konfirmasi: DB sementara dihapus, data tidak berubah. */
    fun batal() {
        val p = pratinjau
        pratinjau = null
        tambahanPaket = null
        com.pospintar.app.backup.PaketBackupAndroid.hapusSementara(app)
        viewModelScope.launch { restorer.batalkan(p) }
        _state.update { PulihkanState(diizinkan = it.diizinkan) }
    }

    fun pilihUlang() {
        uri = null
        _state.update { it.copy(tahap = TahapPulihkan.PILIH_FILE, pesan = null) }
    }

    @Volatile
    private var dibersihkan = false

    override fun onCleared() {
        dibersihkan = true
        val p = pratinjau ?: return
        pratinjau = null
        // Scope proses: penghapusan file sementara tidak boleh ikut batal.
        container.appScope.launch { restorer.batalkan(p) }
    }

    companion object {
        val Factory = pabrikVmApp { c, app -> PulihkanViewModel(c, app) }
    }
}
