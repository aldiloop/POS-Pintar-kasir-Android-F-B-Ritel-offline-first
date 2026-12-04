package com.pospintar.app.ui.screens.scan

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.ui.screens.auth.cariActivity
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.screens.kasir.KartuInfo
import com.pospintar.app.ui.viewmodel.CartViewModel
import com.pospintar.app.ui.viewmodel.HasilScan
import com.pospintar.app.util.Jam
import com.pospintar.app.util.PenyaringScan
import kotlinx.coroutines.launch

private enum class StatusIzin { BELUM_DICEK, DIBERIKAN, PERLU_RASIONAL, DITOLAK }

/**
 * Layar scan kasir (T7.2–T7.4; R6, R32-AC2/AC3): izin CAMERA diminta saat layar ini dibuka
 * (tidak saat onboarding), rasional ditampilkan bila pernah ditolak, dan input barcode manual
 * selalu tersedia sebagai cadangan. Mode scan beruntun: kamera tetap terbuka, kode yang sama
 * diabaikan selama 1,5 detik, bunyi + getar singkat saat produk masuk keranjang.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    onKembali: () -> Unit,
    onTambahProduk: (barcode: String) -> Unit,
    vm: CartViewModel = viewModel(factory = CartViewModel.Factory),
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val peran by vm.peran.collectAsStateWithLifecycle()
    val penyaring = remember { PenyaringScan(Jam { SystemClock.elapsedRealtime() }) }
    var status by remember { mutableStateOf(StatusIzin.BELUM_DICEK) }
    var hasil by remember { mutableStateOf<Pesan?>(null) }
    var tidakDikenal by rememberSaveable { mutableStateOf<String?>(null) }
    var manual by rememberSaveable { mutableStateOf("") }
    val nada = remember { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { nada?.release() } }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        status = when {
            ok -> StatusIzin.DIBERIKAN
            context.cariActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true -> StatusIzin.PERLU_RASIONAL
            else -> StatusIzin.DITOLAK
        }
    }

    LaunchedEffect(Unit) {
        val sudah = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        status = when {
            sudah -> StatusIzin.DIBERIKAN
            !adaKamera(context) -> StatusIzin.DITOLAK
            // R32-AC3: rasional sebelum dialog sistem bila pengguna pernah menolak.
            context.cariActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true -> StatusIzin.PERLU_RASIONAL
            else -> {
                launcher.launch(Manifest.permission.CAMERA)
                StatusIzin.BELUM_DICEK
            }
        }
    }

    fun proses(kode: String) {
        val bersih = kode.trim()
        if (bersih.isEmpty() || tidakDikenal != null || !penyaring.terima(bersih)) return
        scope.launch {
            when (val h = vm.tambahBarcode(bersih)) {
                is HasilScan.Ditambahkan -> {
                    runCatching { nada?.startTone(ToneGenerator.TONE_PROP_BEEP, 120) }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    hasil = Pesan(R.string.scan_ditambahkan, h.nama, galat = false)
                }
                is HasilScan.TidakDikenal -> { tidakDikenal = h.kode }
                is HasilScan.Ditolak -> { hasil = h.pesan }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (status) {
                StatusIzin.DIBERIKAN -> Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f)) {
                    BarcodeScanner(onKode = ::proses, modifier = Modifier.fillMaxSize())
                }
                StatusIzin.PERLU_RASIONAL -> {
                    KartuInfo(stringResource(R.string.scan_rasional))
                    Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.scan_izinkan_kamera))
                    }
                }
                StatusIzin.DITOLAK -> {
                    KartuInfo(stringResource(R.string.scan_izin_ditolak))
                    OutlinedButton(
                        onClick = {
                            val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.scan_buka_pengaturan)) }
                }
                StatusIzin.BELUM_DICEK -> Unit
            }

            hasil?.let { KartuInfo(teksPesan(it), galat = it.galat) }

            // Cadangan input manual (R6-AC5), selalu tersedia.
            Text(stringResource(R.string.scan_manual_judul), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = manual,
                    onValueChange = { v -> manual = v.filter { !it.isWhitespace() }.take(64) },
                    singleLine = true,
                    label = { Text(stringResource(R.string.scan_manual_label)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { proses(manual); manual = "" }),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { proses(manual); manual = "" }, enabled = manual.isNotBlank(), modifier = Modifier.heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.tambah))
                }
            }
        }
    }

    tidakDikenal?.let { kode ->
        // R6-AC4: "Tambah sebagai produk baru" hanya untuk Owner/Manager.
        val bolehTambah = RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)
        AlertDialog(
            onDismissRequest = { tidakDikenal = null },
            title = { Text(stringResource(R.string.scan_tidak_dikenal_judul)) },
            text = { Text(stringResource(R.string.scan_tidak_dikenal_pesan, kode)) },
            confirmButton = {
                if (bolehTambah) {
                    TextButton(onClick = { tidakDikenal = null; onTambahProduk(kode) }) {
                        Text(stringResource(R.string.scan_tambah_produk_baru))
                    }
                }
            },
            dismissButton = { TextButton(onClick = { tidakDikenal = null }) { Text(stringResource(R.string.tutup)) } },
        )
    }
}
