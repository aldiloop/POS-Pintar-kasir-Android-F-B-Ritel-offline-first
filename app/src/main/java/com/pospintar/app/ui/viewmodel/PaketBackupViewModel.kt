package com.pospintar.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.backup.PaketBackupAndroid
import com.pospintar.app.backup.PosbakFormat
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.screens.auth.Pesan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PaketBackupState(
    val dialogPassword: Boolean = false,
    val pesanDialog: Pesan? = null,
    val sedangProses: Boolean = false,
    val pesan: Pesan? = null,
    /** Nama file untuk ACTION_CREATE_DOCUMENT; dibaca sekali. */
    val mintaLokasi: String? = null,
)

/**
 * Kelola → Backup & Pindah HP (R49-AC3): ekspor paket `.posbackup` (database + foto produk +
 * pengaturan printer) terenkripsi password Pemilik. Pulihkan memakai layar Pulihkan yang sama.
 */
class PaketBackupViewModel(private val container: AppContainer, private val app: Application) : ViewModel() {
    private val _state = MutableStateFlow(PaketBackupState())
    val state: StateFlow<PaketBackupState> = _state.asStateFlow()
    private var password: CharArray? = null

    private fun boleh() = RoleGuard.boleh(container.sessionManager.peranAktif.value, Permission.BACKUP_RESTORE)

    fun bukaDialog() {
        if (!boleh()) {
            _state.update { it.copy(pesan = Pesan(R.string.akses_ditolak_pesan)) }
            return
        }
        _state.update { it.copy(dialogPassword = true, pesanDialog = null) }
    }

    fun tutupDialog() = _state.update { it.copy(dialogPassword = false, pesanDialog = null) }

    fun konfirmasiPassword(pw: CharArray, ulangi: CharArray) {
        val galat = PosbakFormat.validasiPassword(pw, ulangi)
        ulangi.fill('\u0000')
        if (galat != null) {
            pw.fill('\u0000')
            _state.update {
                it.copy(
                    pesanDialog = Pesan(
                        when (galat) {
                            PosbakFormat.GalatPassword.TERLALU_PENDEK -> R.string.backup_password_pendek
                            PosbakFormat.GalatPassword.TERLALU_PANJANG -> R.string.backup_password_panjang
                            PosbakFormat.GalatPassword.TIDAK_SAMA -> R.string.backup_password_tidak_sama
                        }
                    )
                )
            }
            return
        }
        password?.fill('\u0000')
        password = pw
        viewModelScope.launch {
            val nama = container.backupExporter.namaFileDefault().removeSuffix(".posbak") + ".posbackup"
            _state.update { it.copy(dialogPassword = false, mintaLokasi = nama) }
        }
    }

    fun lokasiDitangani() = _state.update { it.copy(mintaLokasi = null) }

    fun lokasiDipilih(uri: Uri?) {
        val pw = password
        password = null
        if (uri == null || pw == null || !boleh()) {
            pw?.fill('\u0000')
            return
        }
        _state.update { it.copy(sedangProses = true, pesan = null) }
        viewModelScope.launch {
            val ok = try {
                PaketBackupAndroid.ekspor(app, container, uri, pw)
                true
            } catch (e: Exception) {
                withContext(Dispatchers.IO) { runCatching { DocumentsContract.deleteDocument(app.contentResolver, uri) } }
                false
            } finally {
                pw.fill('\u0000')
            }
            _state.update { it.copy(sedangProses = false, pesan = Pesan(if (ok) R.string.paket_berhasil else R.string.paket_gagal, galat = !ok)) }
        }
    }

    override fun onCleared() {
        password?.fill('\u0000')
        password = null
    }

    companion object {
        val Factory = pabrikVmApp { c, app -> PaketBackupViewModel(c, app) }
    }
}
