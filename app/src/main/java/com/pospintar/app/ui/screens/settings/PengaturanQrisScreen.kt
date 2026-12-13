package com.pospintar.app.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.RetensiFotoBukti
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.PengaturanQrisViewModel

/**
 * Pengaturan → Konfirmasi QRIS & foto bukti (bagian 1). Fitur lanjutan (OCR, deteksi notifikasi)
 * default mati dan hanya aktif bila Owner menyalakannya; deteksi notifikasi juga butuh izin
 * "Akses notifikasi" yang diminta lewat layar penjelasan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengaturanQrisScreen(
    onKembali: () -> Unit,
    vm: PengaturanQrisViewModel = viewModel(factory = PengaturanQrisViewModel.Factory),
) {
    val ambang by vm.ambang.collectAsStateWithLifecycle()
    val retensi by vm.retensi.collectAsStateWithLifecycle()
    val ocr by vm.ocr.collectAsStateWithLifecycle()
    val deteksi by vm.deteksiNotifikasi.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val tepercaya by vm.sumberTepercaya.collectAsStateWithLifecycle()
    val terlihat by vm.sumberTerlihat.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var ambangTeks by remember { mutableStateOf(ambang.toString()) }
    var tampilPenjelasan by remember { mutableStateOf(false) }
    var aksesNotifikasi by remember { mutableStateOf(punyaAksesNotifikasi(context)) }
    LaunchedEffect(ambang) { ambangTeks = ambang.toString() }
    // Status akses dibaca ulang saat kembali dari pengaturan Android.
    val pemilikSiklus = LocalLifecycleOwner.current
    DisposableEffect(pemilikSiklus) {
        val pengamat = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) aksesNotifikasi = punyaAksesNotifikasi(context) }
        pemilikSiklus.lifecycle.addObserver(pengamat)
        onDispose { pemilikSiklus.lifecycle.removeObserver(pengamat) }
    }
    val teksPesanSnackbar = pesan?.let { teksPesan(it) }
    LaunchedEffect(pesan) {
        teksPesanSnackbar?.let {
            snackbar.showSnackbar(it)
            vm.pesanDitampilkan()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pengaturan_qris_judul)) },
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
            Modifier.padding(padding).fillMaxSize().batasLebarKonten().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.pengaturan_qris_ambang), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.pengaturan_qris_ambang_jelasan), style = MaterialTheme.typography.bodyMedium)
            val ambangBaru = ambangTeks.toLongOrNull()
            OutlinedTextField(
                value = ambangTeks,
                onValueChange = { ambangTeks = it.filter { c -> c.isDigit() }.take(9) },
                label = { Text(stringResource(R.string.rp)) },
                singleLine = true,
                isError = ambangBaru == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { ambangBaru?.let(vm::simpanAmbang) },
                enabled = ambangBaru != null,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.simpan)) }
            HorizontalDivider()

            Text(stringResource(R.string.pengaturan_qris_retensi), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.pengaturan_qris_retensi_jelasan), style = MaterialTheme.typography.bodyMedium)
            for (r in RetensiFotoBukti.entries) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = retensi == r, role = Role.RadioButton, onClick = { vm.pilihRetensi(r) }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = retensi == r, onClick = null)
                    Text(stringResource(labelRetensi(r)), modifier = Modifier.padding(start = 8.dp))
                }
            }
            HorizontalDivider()

            Text(stringResource(R.string.pengaturan_qris_lanjutan), style = MaterialTheme.typography.titleMedium)
            BarisSakelar(
                judul = stringResource(R.string.pengaturan_qris_ocr),
                jelasan = stringResource(R.string.pengaturan_qris_ocr_jelasan),
                aktif = ocr,
                onUbah = vm::setOcr,
            )
            BarisSakelar(
                judul = stringResource(R.string.pengaturan_qris_notif),
                jelasan = stringResource(R.string.pengaturan_qris_notif_jelasan),
                aktif = deteksi,
                onUbah = { if (it) tampilPenjelasan = true else vm.setDeteksiNotifikasi(false) },
            )
            if (deteksi) {
                Text(
                    stringResource(if (aksesNotifikasi) R.string.pengaturan_qris_notif_akses_ada else R.string.pengaturan_qris_notif_akses_belum),
                    color = if (aksesNotifikasi) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(
                    onClick = { bukaAksesNotifikasi(context) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.pengaturan_qris_notif_buka)) }
                // Hanya aplikasi yang dicentang Owner yang dipakai (cegah notifikasi palsu dari chat/SMS).
                Text(stringResource(R.string.pengaturan_qris_sumber_judul), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.pengaturan_qris_sumber_jelasan), style = MaterialTheme.typography.bodySmall)
                val semua = (terlihat + tepercaya).sorted()
                if (semua.isEmpty()) {
                    Text(stringResource(R.string.pengaturan_qris_sumber_kosong), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                for (paket in semua) {
                    BarisSakelar(
                        judul = namaAplikasi(context, paket),
                        jelasan = paket,
                        aktif = paket in tepercaya,
                        onUbah = { vm.setSumberTepercaya(paket, it) },
                    )
                }
            }
        }
    }

    if (tampilPenjelasan) {
        AlertDialog(
            onDismissRequest = { tampilPenjelasan = false },
            title = { Text(stringResource(R.string.pengaturan_qris_notif_judul_izin)) },
            text = { Text(stringResource(R.string.pengaturan_qris_notif_penjelasan)) },
            confirmButton = {
                Button(onClick = {
                    tampilPenjelasan = false
                    vm.setDeteksiNotifikasi(true)
                    if (!punyaAksesNotifikasi(context)) bukaAksesNotifikasi(context)
                }) { Text(stringResource(R.string.pengaturan_qris_notif_setuju)) }
            },
            dismissButton = {
                TextButton(onClick = { tampilPenjelasan = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

@Composable
private fun BarisSakelar(judul: String, jelasan: String, aktif: Boolean, onUbah: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(judul, style = MaterialTheme.typography.bodyLarge)
            Text(jelasan, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = aktif, onCheckedChange = onUbah)
    }
}

private fun labelRetensi(r: RetensiFotoBukti): Int = when (r) {
    RetensiFotoBukti.SETELAH_REKONSILIASI -> R.string.retensi_setelah_rekonsiliasi
    RetensiFotoBukti.HARI_7 -> R.string.retensi_7_hari
    RetensiFotoBukti.HARI_30 -> R.string.retensi_30_hari
    RetensiFotoBukti.JANGAN_HAPUS -> R.string.retensi_jangan_hapus
}

private fun namaAplikasi(context: android.content.Context, paket: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(paket, 0)).toString()
}.getOrDefault(paket)

private fun punyaAksesNotifikasi(context: android.content.Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

private fun bukaAksesNotifikasi(context: android.content.Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
