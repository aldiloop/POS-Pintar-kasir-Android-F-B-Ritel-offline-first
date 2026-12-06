package com.pospintar.app.ui.screens.inventori

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.Category
import com.pospintar.app.data.Product
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.BahanBakuViewModel
import com.pospintar.app.ui.viewmodel.ProdukViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.formatPersen
import com.pospintar.app.util.hargaDariMarginBersih
import com.pospintar.app.util.hargaDariMarkup
import com.pospintar.app.util.labaPerPcs
import com.pospintar.app.util.marginBersihDariHarga
import com.pospintar.app.util.marginKotorDariHarga
import com.pospintar.app.util.markupDariHarga
import com.pospintar.app.util.parseJumlahDesimal

/**
 * Inventori (T14, R18–R20): produk (CRUD, arsip/hapus), kategori (CRUD, urutan),
 * stok menipis + sesuaikan stok + buat PO. Guard rute: KELOLA_INVENTORI.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProdukScreen(
    onKembali: () -> Unit,
    onBuatPo: () -> Unit,
    barcodeAwal: String? = null,
    vm: ProdukViewModel = viewModel(factory = ProdukViewModel.Factory),
    vmBahan: BahanBakuViewModel = viewModel(factory = BahanBakuViewModel.Factory),
) {
    val produk by vm.produk.collectAsStateWithLifecycle()
    val kategori by vm.kategori.collectAsStateWithLifecycle()
    val menipis by vm.stokMenipis.collectAsStateWithLifecycle()
    val supplier by vm.supplier.collectAsStateWithLifecycle()
    var pilihSupplierPo by remember { mutableStateOf(false) }
    val riwayatStok by vm.riwayatStok.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tab by remember { mutableIntStateOf(0) }
    var editProduk by remember { mutableStateOf<Product?>(null) }
    var tambahBaru by remember { mutableStateOf(false) }
    var arsipProduk by remember { mutableStateOf<Product?>(null) }
    var hapusProduk by remember { mutableStateOf<Product?>(null) }
    var sesuaikanProduk by remember { mutableStateOf<Product?>(null) }
    var riwayatProduk by remember { mutableStateOf<Product?>(null) }
    var namaKategori by remember { mutableStateOf("") }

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
                title = { Text(stringResource(R.string.produk_judul)) },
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
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.inventori_tab_produk)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.inventori_tab_kategori)) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(stringResource(R.string.inventori_tab_stok)) })
            }
            when (tab) {
                0 -> {
                    Button(
                        onClick = { tambahBaru = true },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.produk_tambah)) }
                    if (produk.isEmpty()) {
                        Text(stringResource(R.string.produk_kosong), modifier = Modifier.padding(12.dp))
                    } else {
                        // Daftar padat: 1 baris per produk (nama + stok di kiri, harga di
                        // kanan, menu titik-tiga untuk aksi) — muat ~11 produk per layar.
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(produk, key = { it.id }) { p ->
                                var menuBuka by remember { mutableStateOf(false) }
                                val menipis = p.lacakStok && p.stok <= p.stokMinimum
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { editProduk = p },
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).heightIn(min = 48.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                p.nama,
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                stringResource(R.string.produk_stok) + ": " + p.stok +
                                                    if (menipis) " — " + stringResource(R.string.produk_stok_menipis) else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (menipis) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            RupiahFormatter.format(p.hargaJual),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(start = 8.dp),
                                            maxLines = 1,
                                        )
                                        Box {
                                            IconButton(onClick = { menuBuka = true }) {
                                                Icon(Icons.Filled.MoreVert, contentDescription = null)
                                            }
                                            DropdownMenu(expanded = menuBuka, onDismissRequest = { menuBuka = false }) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.edit)) },
                                                    onClick = { menuBuka = false; editProduk = p },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.produk_sesuaikan_stok)) },
                                                    onClick = { menuBuka = false; sesuaikanProduk = p },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.produk_riwayat_stok)) },
                                                    onClick = { menuBuka = false; riwayatProduk = p; vm.muatRiwayatStok(p.id) },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.produk_arsip)) },
                                                    onClick = { menuBuka = false; arsipProduk = p },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.hapus)) },
                                                    onClick = { menuBuka = false; hapusProduk = p },
                                                )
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = namaKategori,
                                onValueChange = { namaKategori = it },
                                label = { Text(stringResource(R.string.kategori_nama)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Button(onClick = { vm.simpanKategori(namaKategori); namaKategori = "" }) {
                                Text(stringResource(R.string.kategori_tambah))
                            }
                        }
                        if (kategori.isEmpty()) {
                            Text(stringResource(R.string.kategori_kosong))
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(kategori, key = { it.id }) { k ->
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            Modifier.padding(12.dp).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(k.nama, style = MaterialTheme.typography.titleMedium)
                                            Row {
                                                IconButton(onClick = { vm.geserKategori(k, true) }) {
                                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null)
                                                }
                                                IconButton(onClick = { vm.geserKategori(k, false) }) {
                                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                                                }
                                                OutlinedButton(onClick = { vm.hapusKategori(k) }) { Text(stringResource(R.string.hapus)) }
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
                        if (menipis.isEmpty()) {
                            Text(stringResource(R.string.inventori_stok_kosong))
                        } else {
                            // Buat PO dari stok menipis (T15.4, R20-AC3): pilih supplier dulu,
                            // PO DRAFT dibuat, lalu pindah ke layar Pembelian.
                            OutlinedButton(onClick = { pilihSupplierPo = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.inventori_buat_po))
                            }
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(menipis, key = { it.id }) { p ->
                                    Card(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).heightIn(min = 48.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(p.nama, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    stringResource(R.string.produk_stok) + ": " + p.stok +
                                                        " (min. " + p.stokMinimum + ")",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.error,
                                                    maxLines = 1,
                                                )
                                            }
                                            OutlinedButton(onClick = { sesuaikanProduk = p }) {
                                                Text(stringResource(R.string.produk_sesuaikan_stok))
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

    if (tambahBaru || editProduk != null) {
        DialogProduk(
            ada = editProduk,
            kategori = kategori,
            barcodeAwal = barcodeAwal,
            vmBahan = vmBahan,
            onSimpan = { nama, hargaJual, hpp, stok, stokMin, barcode, sku, katId, tipe, lacak, biayaLain ->
                vm.simpanProduk(editProduk, nama, hargaJual, hpp, stok, stokMin, barcode, sku, katId, tipe, lacak, biayaLain)
                tambahBaru = false
                editProduk = null
            },
            onBatal = { tambahBaru = false; editProduk = null },
        )
    }
    arsipProduk?.let { p ->
        AlertDialog(
            onDismissRequest = { arsipProduk = null },
            title = { Text(stringResource(R.string.produk_arsip_judul)) },
            text = { Text(stringResource(R.string.produk_arsip_pesan)) },
            confirmButton = {
                TextButton(onClick = { vm.arsipkanProduk(p); arsipProduk = null }) { Text(stringResource(R.string.ya)) }
            },
            dismissButton = {
                TextButton(onClick = { arsipProduk = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    hapusProduk?.let { p ->
        AlertDialog(
            onDismissRequest = { hapusProduk = null },
            title = { Text(stringResource(R.string.produk_hapus_judul)) },
            text = { Text(stringResource(R.string.produk_hapus_pesan)) },
            confirmButton = {
                TextButton(onClick = { vm.hapusProduk(p); hapusProduk = null }) { Text(stringResource(R.string.ya)) }
            },
            dismissButton = {
                TextButton(onClick = { hapusProduk = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    sesuaikanProduk?.let { p ->
        DialogSesuaikanStok(
            produk = p,
            onSimpan = { stokBaru, alasan ->
                vm.sesuaikanStok(p.id, stokBaru, alasan, null)
                sesuaikanProduk = null
            },
            onBatal = { sesuaikanProduk = null },
        )
    }
    // Pemilih supplier untuk "Buat PO" dari stok menipis (T15.4, R20-AC3).
    if (pilihSupplierPo) {
        AlertDialog(
            onDismissRequest = { pilihSupplierPo = false },
            title = { Text(stringResource(R.string.inventori_po_supplier_pilih)) },
            text = {
                if (supplier.isEmpty()) {
                    Text(stringResource(R.string.supplier_kosong))
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(supplier, key = { it.id }) { s ->
                            OutlinedButton(
                                onClick = {
                                    vm.buatPoDariStokMenipis(s.id)
                                    pilihSupplierPo = false
                                    onBuatPo()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(s.nama) }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pilihSupplierPo = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    riwayatProduk?.let { p ->
        AlertDialog(
            onDismissRequest = { riwayatProduk = null },
            title = { Text(stringResource(R.string.produk_riwayat_stok)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.nama, style = MaterialTheme.typography.titleMedium)
                    if (riwayatStok.isEmpty()) {
                        Text(stringResource(R.string.produk_kosong))
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(riwayatStok, key = { it.id }) { m ->
                                Text(
                                    TanggalFormatter.tanggalJam(m.createdAt) + " — " + m.jenis.name +
                                        " " + (if (m.qty >= 0) "+" else "") + m.qty +
                                        (m.catatan?.let { " (" + it + ")" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { riwayatProduk = null }) { Text(stringResource(R.string.tutup)) }
            },
        )
    }
}

/** Form tambah/ubah produk (T14.2, R18-AC2/AC3). Menu yang sudah tersimpan bisa diisi resep. */
@Composable
private fun DialogProduk(
    ada: Product?,
    kategori: List<Category>,
    barcodeAwal: String? = null,
    vmBahan: BahanBakuViewModel,
    onSimpan: (String, Long, Long, Int, Int, String?, String?, String?, TipeProduk, Boolean, Long) -> Unit,
    onBatal: () -> Unit,
) {
    var nama by remember { mutableStateOf(ada?.nama ?: "") }
    var hargaJual by remember { mutableStateOf(ada?.hargaJual?.toString() ?: "") }
    var hpp by remember { mutableStateOf(ada?.hpp?.toString() ?: "") }
    var biayaLain by remember { mutableStateOf(ada?.biayaLain?.toString() ?: "") }
    var stok by remember { mutableStateOf(ada?.stok?.toString() ?: "0") }
    var stokMin by remember { mutableStateOf(ada?.stokMinimum?.toString() ?: "0") }
    var barcode by remember { mutableStateOf(ada?.barcode ?: barcodeAwal ?: "") }
    var sku by remember { mutableStateOf(ada?.sku ?: "") }
    var katId by remember { mutableStateOf(ada?.categoryId) }
    var tipeRetail by remember { mutableStateOf(ada?.tipe != TipeProduk.MENU) }
    var lacak by remember { mutableStateOf(ada?.lacakStok ?: true) }
    // Baris tambah resep (hanya dipakai bila menu sudah tersimpan).
    var pilihBahan by remember { mutableStateOf(false) }
    var bahanPilih by remember { mutableStateOf<BahanBaku?>(null) }
    var qtyBaru by remember { mutableStateOf("") }
    // Kalkulator Harga: target margin bersih (default) atau markup + harga saran.
    var targetMargin by remember { mutableStateOf(true) }
    var targetPersen by remember { mutableStateOf("") }
    var hargaSaran by remember { mutableStateOf<Long?>(null) }

    val resep by vmBahan.resep.collectAsStateWithLifecycle()
    val hppTerhitung by vmBahan.hppTerhitung.collectAsStateWithLifecycle()
    // HPP efektif: HPP resep menang atas isian manual bila menu punya resep.
    val hppEfektif = hppTerhitung ?: hpp.toLongOrNull() ?: 0
    val hargaEfektif = hargaJual.toLongOrNull() ?: 0
    val biayaEfektif = biayaLain.toLongOrNull()?.coerceAtLeast(0) ?: 0
    val bahanAktif by vmBahan.bahanAktif.collectAsStateWithLifecycle()
    LaunchedEffect(ada?.id) {
        ada?.let { vmBahan.muatResep(it.id) }
    }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(if (ada == null) R.string.produk_tambah else R.string.produk_edit_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.produk_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hargaJual, onValueChange = { hargaJual = it.filter(Char::isDigit); hargaSaran = null }, label = { Text(stringResource(R.string.produk_harga_jual)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hpp, onValueChange = { hpp = it.filter(Char::isDigit); hargaSaran = null }, label = { Text(stringResource(R.string.produk_hpp)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(), readOnly = hppTerhitung != null)
                // Kartu Kalkulator Harga: margin, markup, dan harga saran (update otomatis).
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.harga_kalkulator_judul), style = MaterialTheme.typography.labelMedium)
                        Text(stringResource(R.string.harga_rumus_info), style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = biayaLain,
                            onValueChange = { biayaLain = it.filter(Char::isDigit); hargaSaran = null },
                            label = { Text(stringResource(R.string.harga_biaya_lain)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (hppEfektif > 0 && hargaEfektif > 0) {
                            Text(
                                stringResource(R.string.harga_laba_per_pcs) + ": " +
                                    RupiahFormatter.format(labaPerPcs(hppEfektif, hargaEfektif, biayaEfektif)),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            marginKotorDariHarga(hppEfektif, hargaEfektif)?.let {
                                Text(
                                    stringResource(R.string.harga_margin_kotor) + ": " + formatPersen(it),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            markupDariHarga(hppEfektif, hargaEfektif)?.let {
                                Text(
                                    stringResource(R.string.harga_markup) + ": " + formatPersen(it),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            marginBersihDariHarga(hppEfektif, hargaEfektif, biayaEfektif)?.let {
                                Text(
                                    stringResource(R.string.harga_margin_bersih) + ": " + formatPersen(it),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        } else {
                            Text(stringResource(R.string.harga_belum_bisa), style = MaterialTheme.typography.bodySmall)
                        }
                        // Dua pilihan target disusun vertikal (satu per baris, lebar penuh)
                        // supaya label tidak terpotong di dialog yang sempit.
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Checkbox(checked = targetMargin, onCheckedChange = { targetMargin = true; hargaSaran = null })
                                Text(
                                    stringResource(R.string.harga_target_margin),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Checkbox(checked = !targetMargin, onCheckedChange = { targetMargin = false; hargaSaran = null })
                                Text(
                                    stringResource(R.string.harga_target_markup),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = targetPersen,
                            onValueChange = { targetPersen = it.filter { c -> c.isDigit() || c == ',' || c == '.' }; hargaSaran = null },
                            label = { Text(stringResource(R.string.harga_target_persen)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        // Target 0% boleh (harga = modal, dibulatkan ke 500); margin harus < 100%.
                        val pctTarget = targetPersen.trim().replace(',', '.').toDoubleOrNull()
                        val targetValid = pctTarget != null && pctTarget.isFinite() && pctTarget >= 0 &&
                            (!targetMargin || pctTarget < 100)
                        Button(
                            onClick = {
                                val pct = pctTarget ?: return@Button
                                hargaSaran = if (targetMargin) {
                                    hargaDariMarginBersih(hppEfektif, biayaEfektif, pct)
                                } else {
                                    hargaDariMarkup(hppEfektif, pct)
                                }
                            },
                            enabled = hppEfektif > 0 && targetValid,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.harga_hitung_saran)) }
                        hargaSaran?.let { saran ->
                            if (saran > 0) {
                                Text(
                                    stringResource(R.string.harga_saran, RupiahFormatter.format(saran)),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                OutlinedButton(
                                    onClick = { hargaJual = saran.toString() },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) { Text(stringResource(R.string.harga_pakai_harga)) }
                            }
                        }
                    }
                }
                OutlinedTextField(value = stok, onValueChange = { stok = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.produk_stok)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stokMin, onValueChange = { stokMin = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.produk_stok_minimum)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text(stringResource(R.string.produk_barcode)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text(stringResource(R.string.produk_sku)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = tipeRetail, onCheckedChange = { tipeRetail = it })
                    Text(stringResource(R.string.produk_tipe_retail))
                    Checkbox(checked = !tipeRetail, onCheckedChange = { tipeRetail = !it })
                    Text(stringResource(R.string.produk_tipe_menu))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = lacak, onCheckedChange = { lacak = it })
                    Text(stringResource(R.string.produk_lacak_stok))
                }
                if (kategori.isNotEmpty()) {
                    Text(stringResource(R.string.produk_kategori), style = MaterialTheme.typography.labelMedium)
                    kategori.forEach { k ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = katId == k.id, onCheckedChange = { katId = if (it) k.id else null })
                            Text(k.nama)
                        }
                    }
                }
                // Seksi resep: hanya untuk menu yang sudah tersimpan (butuh id produk).
                if (ada != null && !tipeRetail) {
                    Text(stringResource(R.string.resep_judul), style = MaterialTheme.typography.labelMedium)
                    hppTerhitung?.let {
                        Text(
                            stringResource(R.string.resep_hpp_terhitung, RupiahFormatter.format(it)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Text(stringResource(R.string.resep_hpp_info), style = MaterialTheme.typography.bodySmall)
                    if (resep.isEmpty()) {
                        Text(stringResource(R.string.resep_kosong), style = MaterialTheme.typography.bodySmall)
                    } else {
                        Column(
                            Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            resep.forEach { row ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        row.bahan.nama + " — " + formatJumlah(row.resep.qtyPerPorsi) + " " + row.bahan.satuan,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    IconButton(onClick = { vmBahan.hapusResep(row.resep.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.hapus))
                                    }
                                }
                            }
                        }
                    }
                    // Tambah bahan ke resep (bahan yang sudah ada: qty ditimpa).
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box {
                            OutlinedButton(onClick = { pilihBahan = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(bahanPilih?.nama ?: stringResource(R.string.resep_pilih_bahan))
                            }
                            DropdownMenu(expanded = pilihBahan, onDismissRequest = { pilihBahan = false }) {
                                if (bahanAktif.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.bahan_kosong)) },
                                        onClick = { pilihBahan = false },
                                    )
                                } else {
                                    bahanAktif.forEach { b ->
                                        DropdownMenuItem(
                                            text = { Text(b.nama + " (" + b.satuan + ")") },
                                            onClick = { bahanPilih = b; pilihBahan = false },
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = qtyBaru,
                            onValueChange = { qtyBaru = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                            label = { Text(stringResource(R.string.resep_qty)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            val produk = ada
                            val bahan = bahanPilih
                            val qty = parseJumlahDesimal(qtyBaru)
                            if (produk != null && bahan != null && qty != null) {
                                val sudahAda = resep.firstOrNull { it.bahan.id == bahan.id }
                                if (sudahAda != null) vmBahan.ubahQtyResep(sudahAda.resep.id, qty)
                                else vmBahan.tambahResep(produk.id, bahan.id, qty)
                                bahanPilih = null
                                qtyBaru = ""
                            }
                        },
                        enabled = bahanPilih != null && parseJumlahDesimal(qtyBaru) != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.resep_tambah)) }
                } else if (ada == null && !tipeRetail) {
                    Text(stringResource(R.string.resep_belum_tersimpan), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSimpan(
                        nama,
                        hargaJual.toLongOrNull() ?: -1,
                        hpp.toLongOrNull() ?: -1,
                        stok.toIntOrNull() ?: 0,
                        stokMin.toIntOrNull() ?: 0,
                        barcode, sku, katId,
                        if (tipeRetail) TipeProduk.RETAIL else TipeProduk.MENU,
                        lacak,
                        biayaLain.toLongOrNull()?.coerceAtLeast(0) ?: 0,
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

/** Dialog sesuaikan stok: stok baru + alasan wajib (T14.5, R19-AC4). */
@Composable
private fun DialogSesuaikanStok(
    produk: Product,
    onSimpan: (Int, String) -> Unit,
    onBatal: () -> Unit,
) {
    var stokBaru by remember { mutableStateOf(produk.stok.toString()) }
    var alasan by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.produk_sesuaikan_stok)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(produk.nama, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = stokBaru,
                    onValueChange = { stokBaru = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.produk_stok_baru)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it },
                    label = { Text(stringResource(R.string.produk_alasan)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(stokBaru.toIntOrNull() ?: produk.stok, alasan) },
                enabled = alasan.isNotBlank(),
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}
