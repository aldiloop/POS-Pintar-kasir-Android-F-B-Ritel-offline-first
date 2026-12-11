package com.pospintar.app.ui.screens.bantuan

import android.content.ActivityNotFoundException
import com.pospintar.app.ui.screens.KartuPos
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.pospintar.app.PosPintarApp
import com.pospintar.app.R
import com.pospintar.app.backup.BackupExporter
import com.pospintar.app.ui.screens.kasir.BagikanStruk
import com.pospintar.app.ui.viewmodel.BackupViewModel
import com.pospintar.app.util.NomorWhatsApp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bantuan (R49-AC4): video tutorial, WhatsApp Support dengan jam layanan, dan "Apa yang Baru".
 * Kontak & link diatur di `res/values/dukungan.xml`; entri kosong disembunyikan. Pesan WA hanya
 * berisi versi aplikasi (tanpa data toko/pelanggan) dan baru terkirim setelah pengguna menekan
 * kirim di WhatsApp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BantuanScreen(onKembali: () -> Unit, onChangelog: () -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val versi = remember { BackupExporter.versiAplikasi(context) }
    val judulVideo = stringArrayResource(R.array.dukungan_tutorial_judul)
    val urlVideo = stringArrayResource(R.array.dukungan_tutorial_url)
    val video = judulVideo.zip(urlVideo).filter { (j, u) -> j.isNotBlank() && u.startsWith("https://") }
    val nomorWa = (NomorWhatsApp.normalisasi(stringResource(R.string.dukungan_wa_nomor)) as? NomorWhatsApp.Hasil.Valid)?.nomor
    val jamLayanan = stringResource(R.string.dukungan_jam_layanan)
    val teksWa = stringResource(R.string.bantuan_wa_pesan, versi)
    val gagalBuka = stringResource(R.string.bantuan_gagal_buka)
    val adaCrash = remember { File(context.filesDir, PosPintarApp.NAMA_BERKAS_CRASH).exists() }
    val judulBagikanCrash = stringResource(R.string.bantuan_crash_bagikan)
    val gagalBagikanCrash = stringResource(R.string.bantuan_crash_gagal)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.bantuan_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.bantuan_tutorial), style = MaterialTheme.typography.titleMedium)
            if (video.isEmpty()) {
                Text(stringResource(R.string.bantuan_tutorial_kosong), style = MaterialTheme.typography.bodyMedium)
            } else {
                video.forEach { (judul, url) ->
                    OutlinedButton(
                        onClick = { if (!bukaLink(context, url)) scope.launch { snackbar.showSnackbar(gagalBuka) } },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(judul) }
                }
            }
            HorizontalDivider()

            Text(stringResource(R.string.bantuan_wa_judul), style = MaterialTheme.typography.titleMedium)
            if (nomorWa == null) {
                Text(stringResource(R.string.bantuan_wa_belum), style = MaterialTheme.typography.bodyMedium)
            } else {
                if (jamLayanan.isNotBlank()) {
                    KartuPos(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.bantuan_jam_layanan), style = MaterialTheme.typography.labelLarge)
                            Text(jamLayanan, style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(R.string.bantuan_jam_catatan), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Button(
                    onClick = {
                        if (!BagikanStruk.whatsappTeks(context, nomorWa, teksWa)) scope.launch { snackbar.showSnackbar(gagalBuka) }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.bantuan_wa_tombol)) }
                Text(stringResource(R.string.bantuan_wa_privasi), style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider()

            OutlinedButton(onClick = onChangelog, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.changelog_judul))
            }
            if (adaCrash) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            if (!bagikanLaporanCrash(context, judulBagikanCrash)) snackbar.showSnackbar(gagalBagikanCrash)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.bantuan_crash_bagikan)) }
                Text(stringResource(R.string.bantuan_crash_catatan), style = MaterialTheme.typography.bodySmall)
            }
            Text(stringResource(R.string.bantuan_versi, versi), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** "Apa yang Baru" per versi (R49-AC4); isi dari `changelog_versi` + `changelog_isi`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangelogScreen(onKembali: () -> Unit) {
    val context = LocalContext.current
    val versiAktif = remember { BackupExporter.versiAplikasi(context) }
    val versi = stringArrayResource(R.array.changelog_versi)
    val isi = stringArrayResource(R.array.changelog_isi)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.changelog_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.bantuan_versi, versiAktif), style = MaterialTheme.typography.bodyMedium)
            versi.zip(isi).forEach { (v, teks) ->
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(v, style = MaterialTheme.typography.titleMedium)
                        Text(teks, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/**
 * Salin log crash dari filesDir ke cache/berbagi (satu-satunya folder FileProvider) lalu buka
 * share sheet. Hanya atas tindakan pengguna. Mengembalikan false bila gagal.
 */
private suspend fun bagikanLaporanCrash(context: Context, judul: String): Boolean {
    val salinan = withContext(Dispatchers.IO) {
        runCatching {
            val sumber = File(context.filesDir, PosPintarApp.NAMA_BERKAS_CRASH)
            val folder = BackupExporter.folderBagikan(context).apply { mkdirs() }
            sumber.copyTo(File(folder, PosPintarApp.NAMA_BERKAS_CRASH), overwrite = true)
        }.getOrNull()
    } ?: return false
    return try {
        val uri = FileProvider.getUriForFile(context, context.packageName + BackupViewModel.OTORITAS_BERKAS, salinan)
        val kirim = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(kirim, judul).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: IllegalArgumentException) {
        false
    }
}

private fun bukaLink(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: ActivityNotFoundException) {
    false
}
