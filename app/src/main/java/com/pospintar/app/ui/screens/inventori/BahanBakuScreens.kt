package com.pospintar.app.ui.screens.inventori

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.BahanBakuViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.parseJumlahDesimal

/**
 * Bahan baku (HPP otomatis menu): daftar + tambah/ubah + nonaktifkan.
 * Guard rute: KELOLA_INVENTORI (Owner/Manager); disembunyikan saat Mode Pemula.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BahanBakuScreen(
    onKembali: () -> Unit,
    vm: BahanBakuViewModel = viewModel(factory = BahanBakuViewModel.Factory),
) {
    val bahan by vm.bahan.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tambahBaru by remember { mutableStateOf(false) }
    var editBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var nonaktifBahan by remember { mutableStateOf<BahanBaku?>(null) }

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
                title = { Text(stringResource(R.string.bahan_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Button(
                onClick = { tambahBaru = true },
                modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.bahan_tambah)) }
            if (bahan.isEmpty()) {
                Text(stringResource(R.string.bahan_kosong), modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(bahan, key = { it.id }) { b ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(b.nama, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    RupiahFormatter.format(b.hargaPerSatuan) + " / " + b.satuan,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    stringResource(R.string.bahan_stok) + ": " + formatJumlah(b.stok) + " " + b.satuan +
                                        if (b.stok <= b.stokMinimum) " — " + stringResource(R.string.produk_stok_menipis) else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (b.stok <= b.stokMinimum) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editBahan = b }) { Text(stringResource(R.string.edit)) }
                                    OutlinedButton(onClick = { nonaktifBahan = b }) { Text(stringResource(R.string.bahan_nonaktif)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (tambahBaru || editBahan != null) {
        DialogBahan(
            ada = editBahan,
            onSimpan = { nama, satuan, harga, stok, stokMin ->
                vm.simpanBahan(editBahan, nama, satuan, harga, stok, stokMin)
                tambahBaru = false
                editBahan = null
            },
            onBatal = { tambahBaru = false; editBahan = null },
        )
    }
    nonaktifBahan?.let { b ->
        AlertDialog(
            onDismissRequest = { nonaktifBahan = null },
            title = { Text(stringResource(R.string.bahan_nonaktif_judul)) },
            text = { Text(stringResource(R.string.bahan_nonaktif_pesan, b.nama)) },
            confirmButton = {
                TextButton(onClick = { vm.nonaktifkanBahan(b); nonaktifBahan = null }) {
                    Text(stringResource(R.string.ya))
                }
            },
            dismissButton = {
                TextButton(onClick = { nonaktifBahan = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

/** Form tambah/ubah bahan baku. */
@Composable
private fun DialogBahan(
    ada: BahanBaku?,
    onSimpan: (String, String, Long, Double, Double) -> Unit,
    onBatal: () -> Unit,
) {
    var nama by remember { mutableStateOf(ada?.nama ?: "") }
    var satuan by remember { mutableStateOf(ada?.satuan ?: "") }
    var harga by remember { mutableStateOf(ada?.hargaPerSatuan?.toString() ?: "") }
    var stok by remember { mutableStateOf(ada?.let { formatJumlah(it.stok) } ?: "") }
    var stokMin by remember { mutableStateOf(ada?.let { formatJumlah(it.stokMinimum) } ?: "") }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(if (ada == null) R.string.bahan_tambah else R.string.bahan_edit_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.bahan_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = satuan, onValueChange = { satuan = it }, label = { Text(stringResource(R.string.bahan_satuan)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = harga, onValueChange = { harga = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.bahan_harga)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stok, onValueChange = { stok = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text(stringResource(R.string.bahan_stok)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stokMin, onValueChange = { stokMin = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text(stringResource(R.string.bahan_stok_minimum)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSimpan(
                        nama,
                        satuan,
                        harga.toLongOrNull() ?: -1,
                        parseJumlahDesimal(stok) ?: 0.0,
                        parseJumlahDesimal(stokMin) ?: 0.0,
                    )
                },
                enabled = nama.isNotBlank(),
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}
