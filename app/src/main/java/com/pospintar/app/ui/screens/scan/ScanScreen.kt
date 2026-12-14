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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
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
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.screens.kasir.KartuInfo
import com.pospintar.app.ui.viewmodel.CartViewModel
import com.pospintar.app.ui.viewmodel.HasilScan
import com.pospintar.app.util.DekoderBarcode
import com.pospintar.app.util.Jam
import com.pospintar.app.util.PenstabilScan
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
    val penstabil = remember { PenstabilScan(Jam { SystemClock.elapsedRealtime() }) }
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

    fun proses(kode: String, dariManual: Boolean = false) {
        val bersih = kode.trim()
        if (bersih.isEmpty() || tidakDikenal != null || !DekoderBarcode.barcodeValid(bersih)) return
        if (!dariManual && !penyaring.bolehCoba(bersih)) return
        scope.launch {
            when (val h = vm.tambahBarcode(bersih)) {
                is HasilScan.Ditambahkan -> {
                    penyaring.catatSukses(bersih)
                    penstabil.reset()
                    runCatching { nada?.startTone(ToneGenerator.TONE_PROP_BEEP, 120) }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    hasil = Pesan(R.string.scan_ditambahkan, h.nama, galat = false)
                }
                is HasilScan.TidakDikenal -> {
                    if (dariManual || penstabil.periksaStabil(bersih)) {
                        tidakDikenal = h.kode
                    }
                }
                is HasilScan.Ditolak -> {
                    penstabil.reset()
                    hasil = h.pesan
                }
            }
        }
    }

    fun prosesManual() {
        proses(manual, dariManual = true)
        manual = ""
    }

    // Stitch terbaru: top bar terang, kamera di kartu gelap mengisi sisa tinggi, input manual sebaris di bawahnya.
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
            Modifier.padding(padding).fillMaxSize().imePadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (status) {
                StatusIzin.DIBERIKAN -> Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    BarcodeScanner(onKode = ::proses, modifier = Modifier.fillMaxSize())
                    Surface(
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            stringResource(R.string.scan_aktif),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1.7f)
                                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                        )
                        Text(
                            stringResource(R.string.scan_arah_kamera),
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                StatusIzin.PERLU_RASIONAL -> KartuIzin(
                    judul = stringResource(R.string.scan_izin_diperlukan),
                    pesan = stringResource(R.string.scan_rasional),
                    tombol = stringResource(R.string.scan_izinkan_kamera),
                    onTombol = { launcher.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.weight(1f),
                )
                StatusIzin.DITOLAK -> KartuIzin(
                    judul = stringResource(R.string.scan_akses_ditolak),
                    pesan = stringResource(R.string.scan_izin_ditolak),
                    tombol = stringResource(R.string.scan_buka_pengaturan),
                    onTombol = {
                        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    },
                    modifier = Modifier.weight(1f),
                )
                StatusIzin.BELUM_DICEK -> Box(Modifier.weight(1f).fillMaxWidth())
            }

            hasil?.let { KartuInfo(teksPesan(it), galat = it.galat) }

            // Input barcode manual selalu tersedia sebagai cadangan (R32-AC2), sebaris dengan tombol cari.
            KartuPos(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.scan_manual_judul), style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manual,
                            onValueChange = { v -> manual = kodeManualBersih(v) },
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.scan_manual_label)) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { if (manual.isNotBlank()) prosesManual() }),
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = ::prosesManual,
                            enabled = manual.isNotBlank(),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.scan_cari_produk)) }
                    }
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

/** Kartu status izin kamera (Stitch terbaru): kartu netral di tengah sisa tinggi, satu tombol utama. */
@Composable
private fun KartuIzin(judul: String, pesan: String, tombol: String, onTombol: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        KartuPos(Modifier.widthIn(max = 440.dp).fillMaxWidth()) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(judul, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(pesan, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                Button(onClick = onTombol, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(tombol, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Isian barcode manual: tanpa spasi, maksimal 64 karakter. */
internal fun kodeManualBersih(teks: String): String = teks.filter { !it.isWhitespace() }.take(64)
