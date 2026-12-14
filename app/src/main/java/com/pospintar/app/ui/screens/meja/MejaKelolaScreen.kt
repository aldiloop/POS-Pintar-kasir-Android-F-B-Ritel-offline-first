package com.pospintar.app.ui.screens.meja

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import com.pospintar.app.ui.theme.LocalWarnaPos
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.DiningTable
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.MejaKelolaViewModel

/**
 * Kelola meja F&B (T11.1, R11-AC1): tambah/ubah nomor & nama, hapus (ditolak bila terisi).
 * Hanya Owner/Manager (Permission.KELOLA_MEJA); kasir melihat daftar tanpa tombol ubah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MejaKelolaScreen(
    onKembali: () -> Unit,
    vm: MejaKelolaViewModel = viewModel(factory = MejaKelolaViewModel.Factory),
) {
    val meja by vm.meja.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var editTarget by remember { mutableStateOf<DiningTable?>(null) }
    var tampilTambah by remember { mutableStateOf(false) }
    var hapusTarget by remember { mutableStateOf<DiningTable?>(null) }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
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
                title = { Text(stringResource(R.string.meja_kelola_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        // Stitch terbaru Kelola meja: satu tombol utama "Tambah Meja" sticky di bawah.
        bottomBar = {
            Surface(color = LocalWarnaPos.current.kartu, shadowElevation = 8.dp) {
                Button(
                    onClick = { tampilTambah = true },
                    modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 56.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.meja_tambah))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(meja, key = { it.id }) { m ->
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(m.nama, style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.meja_nomor_label) + " " + m.nomor,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        // Ikon satu warna (abu), sesuai aturan global checklist.
                        Row {
                            IconButton(onClick = { editTarget = m }) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.meja_nama_label),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { hapusTarget = m }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.hapus),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (tampilTambah || editTarget != null) {
        DialogFormMeja(
            awal = editTarget,
            onKonfirmasi = { nomor, nama ->
                vm.simpan(nomor, nama, editTarget?.id)
                tampilTambah = false
                editTarget = null
            },
            onBatal = {
                tampilTambah = false
                editTarget = null
            },
        )
    }

    hapusTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { hapusTarget = null },
            title = { Text(stringResource(R.string.meja_hapus_judul)) },
            text = { Text(stringResource(R.string.meja_hapus_pesan, target.nama)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.hapus(target.id)
                    hapusTarget = null
                }) { Text(stringResource(R.string.hapus)) }
            },
            dismissButton = {
                TextButton(onClick = { hapusTarget = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

@Composable
private fun DialogFormMeja(
    awal: DiningTable?,
    onKonfirmasi: (Int, String) -> Unit,
    onBatal: () -> Unit,
) {
    var nomor by remember { mutableStateOf(awal?.nomor?.toString() ?: "") }
    var nama by remember { mutableStateOf(awal?.nama ?: "") }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(if (awal == null) R.string.meja_tambah else R.string.meja_kelola_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nomor,
                    onValueChange = { nomor = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.meja_nomor_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it.take(40) },
                    label = { Text(stringResource(R.string.meja_nama_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            val n = nomor.toIntOrNull()
            TextButton(
                onClick = { if (n != null) onKonfirmasi(n, nama.trim().ifEmpty { "Meja $n" }) },
                enabled = nomor.toIntOrNull() != null && nama.isNotBlank(),
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}
