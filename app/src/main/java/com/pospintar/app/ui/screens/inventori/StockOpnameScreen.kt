package com.pospintar.app.ui.screens.inventori

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.text.style.TextAlign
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
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (tanpaAlasan) {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(
                                stringResource(R.string.opname_alasan_wajib),
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    if (vm.perluPin(produk, s.isian)) {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                            Text(
                                stringResource(R.string.opname_perlu_pin),
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Button(
                        onClick = { vm.simpan() },
                        enabled = berubah.isNotEmpty() && !tanpaAlasan && !s.sedangProses,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.opname_simpan, berubah.size)) }
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    stringResource(R.string.opname_penjelasan),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(16.dp),
                )
            }
            OutlinedTextField(
                value = kata,
                onValueChange = vm::ubahKata,
                label = { Text(stringResource(R.string.opname_cari)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            if (produk.isEmpty()) {
                Surface(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.opname_kosong),
                            modifier = Modifier.padding(24.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(produk, key = { it.id }) { p ->
                        BarisOpname(p, s.isian[p.id] ?: IsianOpname(), onFisik = { vm.ubahFisik(p, it) }, onAlasan = { vm.pilihAlasan(p, it) })
                    }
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BarisOpname(p: Product, isian: IsianOpname, onFisik: (String) -> Unit, onAlasan: (AlasanOpname) -> Unit) {
    val selisih = isian.fisik?.let { StockOpname.selisih(p.stok, it) }
    KartuPos(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.nama, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            stringResource(R.string.opname_sistem, p.stok, p.satuan ?: ""),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // Stitch terbaru Opname: stepper − / stok fisik / +; kolom tetap bisa diketik langsung.
                IconButton(
                    onClick = { onFisik(langkahFisik(isian.fisik, p.stok, -1).toString()) },
                    enabled = (isian.fisik ?: p.stok) > 0,
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.keranjang_kurangi))
                }
                OutlinedTextField(
                    value = isian.fisik?.toString() ?: "",
                    onValueChange = onFisik,
                    label = { Text(stringResource(R.string.opname_fisik)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(88.dp),
                )
                IconButton(onClick = { onFisik(langkahFisik(isian.fisik, p.stok, 1).toString()) }) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.keranjang_tambah))
                }
            }
            if (selisih != null && selisih != 0) {
                val besar = StockOpname.besar(selisih, p.hpp)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selisih < 0 || besar) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(if (selisih > 0) R.string.opname_selisih_lebih else R.string.opname_selisih_kurang, kotlin.math.abs(selisih)),
                            color = if (selisih < 0 || besar) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        if (besar) {
                            Text(
                                stringResource(R.string.opname_selisih_besar),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AlasanOpname.entries.forEach { a ->
                        ChipPilihan(selected = isian.alasan == a, onClick = { onAlasan(a) }, label = { Text(stringResource(a.label)) })
                    }
                }
            } else if (selisih == 0) {
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        stringResource(R.string.opname_cocok),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

/**
 * Stepper stok fisik: mulai dari isian yang ada, atau dari stok sistem bila belum diisi,
 * lalu tambah/kurang [delta]. Tidak pernah negatif.
 */
internal fun langkahFisik(fisik: Int?, stokSistem: Int, delta: Int): Int =
    ((fisik ?: stokSistem.coerceAtLeast(0)) + delta).coerceAtLeast(0)
