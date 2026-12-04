package com.pospintar.app.ui.screens.crm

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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.pospintar.app.data.Customer
import com.pospintar.app.data.JenisVoucher
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.CrmViewModel
import com.pospintar.app.ui.viewmodel.ProdukViewModel
import com.pospintar.app.util.RupiahFormatter

/**
 * Pelanggan, promo B1G1 & voucher (T19–T20, R28–R31). Guard rute: KELOLA_PROMO_PELANGGAN.
 * Pelanggan: cari, tambah (telepon unik), member, riwayat poin. Promo: satu produk satu
 * promo aktif. Voucher: kode unik (tak peka huruf), nominal/persen, kuota.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrmScreen(
    onKembali: () -> Unit,
    vm: CrmViewModel = viewModel(factory = CrmViewModel.Factory),
    produkVm: ProdukViewModel = viewModel(factory = ProdukViewModel.Factory),
) {
    val pelanggan by vm.pelanggan.collectAsStateWithLifecycle()
    val kataCari by vm.kataCari.collectAsStateWithLifecycle()
    val promo by vm.promo.collectAsStateWithLifecycle()
    val voucher by vm.voucher.collectAsStateWithLifecycle()
    val riwayatPoin by vm.riwayatPoin.collectAsStateWithLifecycle()
    val produk by produkVm.produk.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tab by remember { mutableIntStateOf(0) }
    var tambahPelanggan by remember { mutableStateOf(false) }
    var tambahPromo by remember { mutableStateOf(false) }
    var tambahVoucher by remember { mutableStateOf(false) }
    var detailPelanggan by remember { mutableStateOf<Customer?>(null) }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanSnackbar = pesan?.let { teksPesan(it) }

    LaunchedEffect(pesan) {
        teksPesanSnackbar?.let {
            snackbar.showSnackbar(it)
            vm.pesanDitampilkan()
        }
    }
    LaunchedEffect(Unit) { vm.muatVoucher() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.promo_judul)) },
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
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.pelanggan_judul)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.promo_tab_b1g1)) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(stringResource(R.string.promo_tab_voucher)) })
            }
            when (tab) {
                0 -> {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = kataCari,
                            onValueChange = vm::ubahKataCari,
                            label = { Text(stringResource(R.string.pelanggan_cari)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { tambahPelanggan = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.pelanggan_tambah)) }
                        if (pelanggan.isEmpty()) {
                            Text(stringResource(R.string.pelanggan_kosong))
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(pelanggan, key = { it.id }) { c ->
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(c.nama, style = MaterialTheme.typography.titleMedium)
                                            c.telepon?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                            Text(stringResource(R.string.pelanggan_poin) + ": " + c.poin)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = { detailPelanggan = c; vm.muatRiwayatPoin(c.id) }) {
                                                    Text(stringResource(R.string.pelanggan_riwayat_poin))
                                                }
                                                OutlinedButton(onClick = { vm.nonaktifkanPelanggan(c) }) {
                                                    Text(stringResource(R.string.pelanggan_nonaktifkan))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { tambahPromo = true },
                            enabled = produk.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.promo_tambah)) }
                        if (promo.isEmpty()) {
                            Text(stringResource(R.string.promo_kosong))
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(promo, key = { it.id }) { p ->
                                    val namaProduk = produk.firstOrNull { it.id == p.productId }?.nama ?: p.productId
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            Modifier.padding(12.dp).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column {
                                                Text(namaProduk, style = MaterialTheme.typography.titleMedium)
                                                Text(if (p.aktif) stringResource(R.string.promo_aktif) else stringResource(R.string.karyawan_nonaktif))
                                            }
                                            OutlinedButton(onClick = { vm.hapusPromo(p.id) }) {
                                                Text(stringResource(R.string.promo_hapus))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { tambahVoucher = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.voucher_tambah)) }
                        if (voucher.isEmpty()) {
                            Text(stringResource(R.string.voucher_kosong))
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(voucher, key = { it.id }) { v ->
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(v.kode, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                if (v.jenis == JenisVoucher.NOMINAL) RupiahFormatter.format(v.nilai)
                                                else v.nilai.toString() + "%",
                                            )
                                            Text(stringResource(R.string.voucher_terpakai, v.terpakai, v.kuota))
                                            OutlinedButton(onClick = { vm.hapusVoucher(v.id) }) {
                                                Text(stringResource(R.string.voucher_hapus))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (tambahPelanggan) {
        var nama by remember { mutableStateOf("") }
        var telepon by remember { mutableStateOf("") }
        var member by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { tambahPelanggan = false },
            title = { Text(stringResource(R.string.pelanggan_tambah)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.pelanggan_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = telepon, onValueChange = { telepon = it }, label = { Text(stringResource(R.string.pelanggan_telepon)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = member, onCheckedChange = { member = it })
                        Text(stringResource(R.string.pelanggan_member))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.simpanPelanggan(nama, telepon, member); tambahPelanggan = false },
                    enabled = nama.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { tambahPelanggan = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    if (tambahPromo) {
        var produkId by remember { mutableStateOf(produk.firstOrNull()?.id) }
        var mulai by remember { mutableStateOf("") }
        var selesai by remember { mutableStateOf("") }
        var aktif by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { tambahPromo = false },
            title = { Text(stringResource(R.string.promo_tambah)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.promo_produk), style = MaterialTheme.typography.labelMedium)
                    produk.forEach { p ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = produkId == p.id, onCheckedChange = { produkId = p.id })
                            Text(p.nama)
                        }
                    }
                    // Periode promo (T20.1): kosong = tanpa batas; toggle aktif mematikan promo lain.
                    OutlinedTextField(value = mulai, onValueChange = { mulai = it }, label = { Text(stringResource(R.string.promo_mulai)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = selesai, onValueChange = { selesai = it }, label = { Text(stringResource(R.string.promo_selesai)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = aktif, onCheckedChange = { aktif = it })
                        Text(stringResource(R.string.promo_aktif))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        produkId?.let { vm.simpanPromo(it, aktif, mulai, selesai) }
                        tambahPromo = false
                    },
                    enabled = produkId != null,
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { tambahPromo = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    if (tambahVoucher) {
        var kode by remember { mutableStateOf("") }
        var nominal by remember { mutableStateOf(true) }
        var nilai by remember { mutableStateOf("") }
        var minBelanja by remember { mutableStateOf("0") }
        var kuota by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { tambahVoucher = false },
            title = { Text(stringResource(R.string.voucher_tambah)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = kode, onValueChange = { kode = it }, label = { Text(stringResource(R.string.voucher_kode)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = nominal, onCheckedChange = { nominal = true })
                        Text(stringResource(R.string.voucher_jenis_nominal))
                        Checkbox(checked = !nominal, onCheckedChange = { nominal = false })
                        Text(stringResource(R.string.voucher_jenis_persen))
                    }
                    OutlinedTextField(value = nilai, onValueChange = { nilai = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.voucher_nilai)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = minBelanja, onValueChange = { minBelanja = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.voucher_min_belanja)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = kuota, onValueChange = { kuota = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.voucher_kuota)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.simpanVoucher(
                            kode,
                            if (nominal) JenisVoucher.NOMINAL else JenisVoucher.PERSEN,
                            nilai.toLongOrNull() ?: 0,
                            minBelanja.toLongOrNull() ?: 0,
                            null,
                            kuota.toIntOrNull() ?: 0,
                        )
                        tambahVoucher = false
                    },
                    enabled = kode.isNotBlank(),
                ) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = {
                TextButton(onClick = { tambahVoucher = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    detailPelanggan?.let { c ->
        AlertDialog(
            onDismissRequest = { detailPelanggan = null },
            title = { Text(c.nama) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.pelanggan_poin) + ": " + c.poin)
                    if (riwayatPoin.isEmpty()) {
                        Text(stringResource(R.string.pelanggan_kosong))
                    } else {
                        riwayatPoin.forEach { baris ->
                            Text(stringResource(R.string.pelanggan_poin_baris, baris.jenis.name, baris.jumlah))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailPelanggan = null }) { Text(stringResource(R.string.tutup)) }
            },
        )
    }
}
