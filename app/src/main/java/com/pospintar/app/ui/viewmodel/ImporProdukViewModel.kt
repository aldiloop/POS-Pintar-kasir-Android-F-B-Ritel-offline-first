package com.pospintar.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pospintar.app.AppContainer
import com.pospintar.app.R
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.util.BatasImpor
import com.pospintar.app.util.FileImporTidakValid
import com.pospintar.app.util.HasilValidasiImpor
import com.pospintar.app.util.ImporProduk
import com.pospintar.app.util.PembacaTabel
import java.io.ByteArrayInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ImporState(
    val namaFile: String? = null,
    val sedangProses: Boolean = false,
    /** Hasil pratinjau; null = belum ada file dipilih. */
    val pratinjau: HasilValidasiImpor? = null,
    val pesan: Pesan? = null,
    /** Jumlah produk tersimpan setelah "Simpan"; layar menampilkan ringkasan. */
    val tersimpan: Int? = null,
)

/**
 * Produk & Stok → ⋮ → Impor Produk (R46-AC1). Seluruh proses lokal: file dibaca lewat SAF,
 * divalidasi di memori, ditampilkan pratinjau valid/galat, baru disimpan dalam satu transaksi.
 */
class ImporProdukViewModel(private val container: AppContainer, private val app: Application) : ViewModel() {
    private val _state = MutableStateFlow(ImporState())
    val state: StateFlow<ImporState> = _state.asStateFlow()

    private fun boleh() = RoleGuard.boleh(container.sessionManager.peranAktif.value, Permission.KELOLA_INVENTORI)

    /** Tulis template CSV ke lokasi pilihan pengguna (ACTION_CREATE_DOCUMENT). */
    fun tulisTemplate(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(uri, "wt")?.use { it.write(ImporProduk.templateCsv().toByteArray(Charsets.UTF_8)) }
                        ?: error("stream")
                }.isSuccess
            }
            _state.update { it.copy(pesan = Pesan(if (ok) R.string.impor_template_tersimpan else R.string.impor_template_gagal, galat = !ok)) }
        }
    }

    /** File CSV/XLSX dipilih (ACTION_OPEN_DOCUMENT): baca, validasi, tampilkan pratinjau. */
    fun fileDipilih(uri: Uri?) {
        if (uri == null || !boleh()) return
        _state.value = ImporState(sedangProses = true)
        viewModelScope.launch {
            val hasil = withContext(Dispatchers.IO) { runCatching { baca(uri) } }
            _state.update {
                hasil.fold(
                    onSuccess = { (nama, p) -> it.copy(sedangProses = false, namaFile = nama, pratinjau = p) },
                    onFailure = { e ->
                        it.copy(
                            sedangProses = false,
                            pesan = Pesan(if (e is FileTerlaluBesar) R.string.impor_file_terlalu_besar else R.string.impor_file_tidak_terbaca),
                        )
                    },
                )
            }
        }
    }

    private class FileTerlaluBesar : Exception()

    private suspend fun baca(uri: Uri): Pair<String?, HasilValidasiImpor> {
        val cr = app.contentResolver
        val nama = cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
        val data = cr.openInputStream(uri)?.use { input ->
            val buf = java.io.ByteArrayOutputStream()
            val potong = ByteArray(8192)
            var total = 0L
            while (true) {
                val n = input.read(potong)
                if (n < 0) break
                total += n
                if (total > BatasImpor.UKURAN_FILE_MAKS) throw FileTerlaluBesar()
                buf.write(potong, 0, n)
            }
            buf.toByteArray()
        } ?: throw FileImporTidakValid("stream")
        // XLSX = ZIP (diawali "PK"); selain itu dianggap CSV teks UTF-8.
        val xlsx = data.size >= 2 && data[0] == 'P'.code.toByte() && data[1] == 'K'.code.toByte()
        val tabel = if (xlsx) PembacaTabel.bacaXlsx(ByteArrayInputStream(data)) else PembacaTabel.bacaCsv(String(data, Charsets.UTF_8))
        val outletId = container.settingsStore.outletAktifId.first() ?: throw FileImporTidakValid("outlet")
        val (namaAda, barcodeAda) = container.repositori.produk.kunciDuplikat(outletId)
        return nama to ImporProduk.validasi(tabel, namaAda, barcodeAda)
    }

    fun simpan() {
        val p = _state.value.pratinjau ?: return
        if (p.valid.isEmpty() || _state.value.sedangProses || !boleh()) return
        _state.update { it.copy(sedangProses = true) }
        viewModelScope.launch {
            val jumlah = runCatching {
                val outletId = container.settingsStore.outletAktifId.first() ?: error("outlet")
                container.repositori.produk.imporProduk(outletId, p.valid, container.sessionManager.sesi.value?.userId)
            }
            _state.update {
                jumlah.fold(
                    onSuccess = { n -> it.copy(sedangProses = false, tersimpan = n, pratinjau = null) },
                    onFailure = { _ -> it.copy(sedangProses = false, pesan = Pesan(R.string.impor_gagal_simpan)) },
                )
            }
        }
    }

    fun ulang() {
        _state.value = ImporState()
    }

    fun pesanDitampilkan() = _state.update { it.copy(pesan = null) }

    companion object {
        val Factory = pabrikVmApp { c, app -> ImporProdukViewModel(c, app) }
    }
}
