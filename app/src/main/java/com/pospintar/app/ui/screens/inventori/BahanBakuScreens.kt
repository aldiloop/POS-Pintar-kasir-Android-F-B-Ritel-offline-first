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
import com.pospintar.app.data.PembelianBahan
import com.pospintar.app.data.faktorKonversiEfektif
import com.pospintar.app.data.satuanBeliEfektif
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.BahanBakuViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.hitungHargaRataRata
import com.pospintar.app.util.parseJumlahDesimal
import kotlin.math.roundToLong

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
    val riwayat by vm.riwayatPembelian.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tambahBaru by remember { mutableStateOf(false) }
    var editBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var beliBahan by remember { mutableStateOf<BahanBaku?>(null) }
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
                                if (b.satuanBeliEfektif != b.satuan) {
                                    Text(
                                        stringResource(
                                            R.string.bahan_konversi_info,
                                            b.satuanBeliEfektif,
                                            formatJumlah(b.faktorKonversiEfektif),
                                            b.satuan,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Text(
                                    stringResource(R.string.bahan_stok) + ": " + formatJumlah(b.stok) + " " + b.satuan +
                                        if (b.stok <= b.stokMinimum) " — " + stringResource(R.string.produk_stok_menipis) else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (b.stok <= b.stokMinimum) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editBahan = b }) { Text(stringResource(R.string.edit)) }
                                    OutlinedButton(onClick = { beliBahan = b }) { Text(stringResource(R.string.bahan_beli)) }
                                    OutlinedButton(onClick = { nonaktifBahan = b }) { Text(stringResource(R.string.bahan_nonaktif)) }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            stringResource(R.string.bahan_riwayat_judul),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    if (riwayat.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.bahan_riwayat_kosong),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        val petaBahan = bahan.associateBy { it.id }
                        items(riwayat, key = { it.id }) { p ->
                            val namaBahan = petaBahan[p.bahanId]?.nama
                                ?: stringResource(R.string.bahan_judul)
                            val satuanPakai = petaBahan[p.bahanId]?.satuan ?: ""
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        namaBahan + " — " + formatJumlah(p.qtyBeli) + " " + p.satuanBeli,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        stringResource(R.string.bahan_riwayat_total) + ": " +
                                            RupiahFormatter.format(p.totalHarga),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        stringResource(R.string.bahan_riwayat_harga_baru) + ": " +
                                            RupiahFormatter.format(p.hargaRataBaru) + " / " + satuanPakai,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        TanggalFormatter.tanggal(p.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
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
            onSimpan = { nama, satuan, satuanBeli, faktor, harga, stok, stokMin ->
                vm.simpanBahan(editBahan, nama, satuan, satuanBeli, faktor, harga, stok, stokMin)
                tambahBaru = false
                editBahan = null
            },
            onBatal = { tambahBaru = false; editBahan = null },
        )
    }
    beliBahan?.let { b ->
        DialogBeliBahan(
            bahan = b,
            onSimpan = { qty, harga ->
                vm.beliBahan(b, qty, harga)
                beliBahan = null
            },
            onBatal = { beliBahan = null },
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

/** Form tambah/ubah bahan baku (termasuk konversi satuan beli → pakai). */
@Composable
private fun DialogBahan(
    ada: BahanBaku?,
    onSimpan: (String, String, String, Double, Long, Double, Double) -> Unit,
    onBatal: () -> Unit,
) {
    var nama by remember { mutableStateOf(ada?.nama ?: "") }
    var satuan by remember { mutableStateOf(ada?.satuan ?: "") }
    var satuanBeli by remember { mutableStateOf(ada?.satuanBeli ?: "") }
    var faktor by remember { mutableStateOf(ada?.faktorKonversi?.let { formatJumlah(it) } ?: "") }
    var harga by remember { mutableStateOf(ada?.hargaPerSatuan?.toString() ?: "") }
    var stok by remember { mutableStateOf(ada?.let { formatJumlah(it.stok) } ?: "") }
    var stokMin by remember { mutableStateOf(ada?.let { formatJumlah(it.stokMinimum) } ?: "") }
    val faktorVal = parseJumlahDesimal(faktor)

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(if (ada == null) R.string.bahan_tambah else R.string.bahan_edit_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.bahan_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = satuan, onValueChange = { satuan = it }, label = { Text(stringResource(R.string.bahan_satuan_pakai)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = satuanBeli, onValueChange = { satuanBeli = it }, label = { Text(stringResource(R.string.bahan_satuan_beli)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = faktor, onValueChange = { faktor = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text(stringResource(R.string.bahan_faktor)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                if (satuanBeli.isNotBlank() && satuan.isNotBlank() && faktorVal != null) {
                    Text(
                        stringResource(
                            R.string.bahan_konversi_info,
                            satuanBeli.trim(),
                            formatJumlah(faktorVal),
                            satuan.trim(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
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
                        satuanBeli,
                        faktorVal ?: 0.0,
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

/**
 * Dialog beli bahan dari supplier: jumlah dalam satuan beli + harga per satuan beli.
 * Menampilkan total bayar dan harga rata-rata baru per satuan pakai sebelum disimpan.
 */
@Composable
private fun DialogBeliBahan(
    bahan: BahanBaku,
    onSimpan: (Double, Long) -> Unit,
    onBatal: () -> Unit,
) {
    var qty by remember { mutableStateOf("") }
    var harga by remember { mutableStateOf("") }
    val qtyVal = parseJumlahDesimal(qty) ?: 0.0
    val hargaVal = harga.toLongOrNull() ?: -1L
    val total = (qtyVal * hargaVal.coerceAtLeast(0)).roundToLong()
    val hargaRataBaru = if (qtyVal > 0 && hargaVal >= 0) {
        hitungHargaRataRata(
            bahan.stok, bahan.hargaPerSatuan,
            qtyVal * bahan.faktorKonversiEfektif,
            hargaVal.toDouble() / bahan.faktorKonversiEfektif,
        )
    } else {
        bahan.hargaPerSatuan
    }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.bahan_beli_judul) + " — " + bahan.nama) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.bahan_stok) + ": " + formatJumlah(bahan.stok) + " " + bahan.satuan +
                        " • " + RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan,
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(value = qty, onValueChange = { qty = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text(stringResource(R.string.bahan_beli_qty, bahan.satuanBeliEfektif)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = harga, onValueChange = { harga = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.bahan_beli_harga, bahan.satuanBeliEfektif)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Text(
                    stringResource(R.string.bahan_beli_total) + ": " + RupiahFormatter.format(total),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.bahan_beli_harga_baru) + ": " +
                        RupiahFormatter.format(hargaRataBaru) + " / " + bahan.satuan,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(qtyVal, hargaVal) },
                enabled = qtyVal > 0 && hargaVal >= 0,
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}
