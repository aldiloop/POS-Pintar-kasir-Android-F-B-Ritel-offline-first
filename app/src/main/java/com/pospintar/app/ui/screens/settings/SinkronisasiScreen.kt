package com.pospintar.app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.sync.RestSyncApi
import com.pospintar.app.ui.viewmodel.SinkronisasiViewModel
import com.pospintar.app.util.TanggalFormatter

/**
 * Pengaturan → Sinkronisasi antar perangkat (T10A.10–T10A.11, R44). Hanya Owner.
 *
 * Alur: isi URL https + token + kode perangkat 2 karakter → "Tes Koneksi" → bila terhubung,
 * "Aktifkan Sinkronisasi" (semua data didaftarkan ke antrean, lalu SyncWorker jalan).
 * Token tidak pernah ditampilkan utuh (hanya 4 karakter terakhir) dan tidak pernah masuk
 * pesan/log. Bila belum dikonfigurasi, layar jujur menyatakan data hanya ada di HP ini
 * (R44-AC4) dengan tombol "Buat Backup".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SinkronisasiScreen(
    onKembali: () -> Unit,
    onBackup: () -> Unit,
    vm: SinkronisasiViewModel = viewModel(factory = SinkronisasiViewModel.Factory),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            snackbar.showSnackbar(context.getString(it))
            vm.pesanDitampilkan()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sync_layar_judul)) },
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
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!state.aktif) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.sync_belum_aktif), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(stringResource(R.string.sync_buat_backup))
                        }
                    }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.sync_status_judul), style = MaterialTheme.typography.titleLarge)
                    Text(
                        status.statusTerakhir ?: stringResource(R.string.sync_belum_pernah_label),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            stringResource(R.string.sync_menunggu, status.jumlahPending),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    if (status.jumlahDitolak > 0) {
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    stringResource(R.string.sync_ditolak_label) + ": " + status.jumlahDitolak,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                status.alasanDitolak?.let { alasan ->
                                    Text(stringResource(R.string.sync_ditolak_alasan, alasan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                                Text(stringResource(R.string.sync_ditolak_petunjuk), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                                OutlinedButton(
                                    onClick = vm::kirimUlangDitolak,
                                    enabled = !state.sedangKirimUlang && status.jumlahDitolak > 0,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                ) {
                                    if (state.sedangKirimUlang) CircularProgressIndicator() else Text(stringResource(R.string.sync_kirim_ulang_ditolak))
                                }
                            }
                        }
                    }
                    Text(
                        status.syncTerakhir?.let { stringResource(R.string.sync_terakhir, TanggalFormatter.tanggalJam(it)) }
                            ?: stringResource(R.string.sync_belum_pernah),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.sync_konfigurasi_judul), style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = state.url,
                        onValueChange = vm::ubahUrl,
                        label = { Text(stringResource(R.string.sync_url_label)) },
                        supportingText = { Text(stringResource(R.string.sync_url_petunjuk)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.tokenTersimpan?.let {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(stringResource(R.string.sync_token_tersimpan, it), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    OutlinedTextField(
                        value = state.tokenInput,
                        onValueChange = vm::ubahToken,
                        label = { Text(stringResource(R.string.sync_token_label)) },
                        supportingText = { Text(stringResource(R.string.sync_token_petunjuk)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.kode,
                        onValueChange = vm::ubahKode,
                        label = { Text(stringResource(R.string.sync_kode_label)) },
                        supportingText = { Text(stringResource(R.string.sync_kode_petunjuk)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Button(
                onClick = vm::tesKoneksi,
                enabled = !state.sedangTes && !state.sedangAktifkan,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                if (state.sedangTes) CircularProgressIndicator() else Text(stringResource(R.string.sync_tes_koneksi))
            }

            state.selisihJamMs?.let { selisih ->
                if (kotlin.math.abs(selisih) > RestSyncApi.BATAS_SELISIH_JAM_MS) {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            stringResource(R.string.sync_jam_tidak_tepat),
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            if (!state.aktif) {
                Button(
                    onClick = vm::aktifkan,
                    enabled = state.tesOk && !state.sedangAktifkan,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    if (state.sedangAktifkan) CircularProgressIndicator() else Text(stringResource(R.string.sync_aktifkan))
                }
                // T10A.10: indikator progres push awal — proses berjalan dalam satu transaksi,
                // jadi tampilkan progres tak tentu + jumlah entri yang didaftarkan setelah selesai.
                if (state.sedangAktifkan) {
                    Text(
                        stringResource(R.string.sync_push_awal_berjalan),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                state.jumlahDidaftarkan?.let { jumlah ->
                    Text(
                        stringResource(R.string.sync_push_awal_selesai, jumlah),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                Button(
                    onClick = vm::sinkronkanSekarang,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.sync_sinkronkan)) }
                OutlinedButton(
                    onClick = { vm.tampilHapus(true) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.sync_nonaktifkan)) }
            }
        }
    }

    if (state.tampilHapus) {
        AlertDialog(
            onDismissRequest = { vm.tampilHapus(false) },
            title = { Text(stringResource(R.string.sync_hapus_judul)) },
            text = { Text(stringResource(R.string.sync_hapus_pesan)) },
            confirmButton = {
                TextButton(onClick = vm::hapusKonfigurasi) { Text(stringResource(R.string.sync_nonaktifkan)) }
            },
            dismissButton = {
                TextButton(onClick = { vm.tampilHapus(false) }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}
