package com.pospintar.app.ui.screens.settings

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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.RetensiFotoBukti
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.PengaturanQrisViewModel

/**
 * Pengaturan → Konfirmasi QRIS & foto bukti (bagian 1). OCR foto bukti opsional (default mati).
 * Deteksi dari notifikasi tidak tersedia di APK sideload (Google Play Protect memblokir pemasangan
 * aplikasi di luar Play Store yang membaca notifikasi), jadi hanya ditampilkan keterangannya.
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
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var ambangTeks by remember { mutableStateOf(ambang.toString()) }
    LaunchedEffect(ambang) { ambangTeks = ambang.toString() }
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
            // Deteksi otomatis dari notifikasi tidak tersedia di APK sideload (diblokir Play Protect).
            Text(stringResource(R.string.pengaturan_qris_notif), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.pengaturan_qris_notif_tidak_tersedia),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
