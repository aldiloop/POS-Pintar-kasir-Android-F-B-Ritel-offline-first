package com.pospintar.app.ui.screens.laporan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.CekMutasiViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter

/**
 * Laporan "Perlu Cek Mutasi" (T13A.9, R39-AC11): transaksi lunas lewat konfirmasi manual
 * yang belum dicek di mutasi bank. Owner/Manager menandai hasilnya; setelah ditandai,
 * transaksi hilang dari daftar ini.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CekMutasiScreen(
    onKembali: () -> Unit,
    vm: CekMutasiViewModel = viewModel(factory = CekMutasiViewModel.Factory),
) {
    val daftar by vm.daftar.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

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
                title = { Text(stringResource(R.string.cek_mutasi_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (daftar.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                Text(stringResource(R.string.cek_mutasi_kosong))
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(daftar, key = { it.id }) { order ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(order.nomorStruk ?: order.id, style = MaterialTheme.typography.titleMedium)
                        Text(RupiahFormatter.format(order.total), style = MaterialTheme.typography.bodyMedium)
                        order.dibayarPada?.let {
                            Text(TanggalFormatter.tanggalJam(it), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            stringResource(R.string.cek_mutasi_label),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        if (vm.bolehMenandai) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { vm.tandai(order.id, HasilCekMutasi.SUDAH_DICEK) }) {
                                    Text(stringResource(R.string.cek_mutasi_sudah_dicek))
                                }
                                OutlinedButton(onClick = { vm.tandai(order.id, HasilCekMutasi.TIDAK_DITEMUKAN) }) {
                                    Text(stringResource(R.string.cek_mutasi_tidak_ditemukan))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
