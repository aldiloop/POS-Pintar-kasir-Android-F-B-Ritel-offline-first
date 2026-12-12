package com.pospintar.app.ui.screens.inventori

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.Product
import com.pospintar.app.ui.screens.auth.DialogPersetujuanManager
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.AlasanOpname
import com.pospintar.app.ui.viewmodel.IsianOpname
import com.pospintar.app.ui.viewmodel.StockOpnameViewModel
import com.pospintar.app.util.StockOpname

/**
 * Stock Opname (R47-AC3): ketik stok fisik per produk; selisih dihitung otomatis; alasan wajib
 * untuk produk yang berselisih; selisih besar oleh selain Pemilik meminta PIN Pemilik.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockOpnameScreen(onKembali: () -> Unit, vm: StockOpnameViewModel = viewModel(factory = StockOpnameViewModel.Factory)) {
    val produk by vm.produk.collectAsStateWithLifecycle()
    val kata by vm.kata.collectAsStateWithLifecycle()
    val s by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val teksSnack = s.pesan?.let { teksPesan(it) }
    LaunchedEffect(s.pesan) { teksSnack?.let { snackbar.showSnackbar(it); vm.pesanDitampilkan() } }
    val berubah = vm.berubah(produk, s.isian)
    val tanpaAlasan = berubah.any { it.second.alasan == null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.opname_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (tanpaAlasan) Text(stringResource(R.string.opname_alasan_wajib), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    if (vm.perluPin(produk, s.isian)) Text(stringResource(R.string.opname_perlu_pin), style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = { vm.simpan() },
                        enabled = berubah.isNotEmpty() && !tanpaAlasan && !s.sedangProses,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.opname_simpan, berubah.size)) }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(stringResource(R.string.opname_penjelasan), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            OutlinedTextField(
                value = kata,
                onValueChange = vm::ubahKata,
                label = { Text(stringResource(R.string.opname_cari)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
            LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(produk, key = { it.id }) { p ->
                    BarisOpname(p, s.isian[p.id] ?: IsianOpname(), onFisik = { vm.ubahFisik(p, it) }, onAlasan = { vm.pilihAlasan(p, it) })
                }
            }
        }
    }

    if (s.butuhPinPemilik) {
        DialogPersetujuanManager(
            alasan = stringResource(R.string.opname_pin_alasan),
            onDisetujui = { vm.simpan(it) },
            onBatal = vm::batalPin,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarisOpname(p: Product, isian: IsianOpname, onFisik: (String) -> Unit, onAlasan: (AlasanOpname) -> Unit) {
    val selisih = isian.fisik?.let { StockOpname.selisih(p.stok, it) }
    KartuPos(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(p.nama, style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.opname_sistem, p.stok, p.satuan ?: ""), style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = isian.fisik?.toString() ?: "",
                    onValueChange = onFisik,
                    label = { Text(stringResource(R.string.opname_fisik)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(110.dp),
                )
            }
            if (selisih != null && selisih != 0) {
                val besar = StockOpname.besar(selisih, p.hpp)
                Text(
                    stringResource(if (selisih > 0) R.string.opname_selisih_lebih else R.string.opname_selisih_kurang, kotlin.math.abs(selisih)) +
                        if (besar) " • " + stringResource(R.string.opname_selisih_besar) else "",
                    color = if (selisih < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlasanOpname.entries.forEach { a ->
                        ChipPilihan(selected = isian.alasan == a, onClick = { onAlasan(a) }, label = { Text(stringResource(a.label)) })
                    }
                }
            } else if (selisih == 0) {
                Text(stringResource(R.string.opname_cocok), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
