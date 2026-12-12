package com.pospintar.app.ui.screens.inventori

import android.content.Intent
import androidx.compose.foundation.layout.Box
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.PurchaseOrder
import com.pospintar.app.data.StatusPo
import com.pospintar.app.data.Supplier
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.PembelianViewModel
import com.pospintar.app.ui.viewmodel.ProdukViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.ui.adaptif.AdaptiveSheetOrDialog
import kotlinx.coroutines.launch

/**
 * Supplier & Purchase Order (T15, R20–R21). Guard rute: KELOLA_INVENTORI.
 * Buat PO: pilih supplier → tambah item (produk + qty + harga beli) → simpan DRAFT.
 * Terima barang: qty diterima per item, opsional perbarui HPP + bayar (kas keluar).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PembelianScreen(
    onKembali: () -> Unit,
    vm: PembelianViewModel = viewModel(factory = PembelianViewModel.Factory),
    produkVm: ProdukViewModel = viewModel(factory = ProdukViewModel.Factory),
) {
    val supplier by vm.supplier.collectAsStateWithLifecycle()
    val po by vm.po.collectAsStateWithLifecycle()
    val produk by produkVm.produk.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scopeBagikanPo = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var tambahSupplier by remember { mutableStateOf(false) }
    var buatPo by remember { mutableStateOf(false) }
    var terimaPo by remember { mutableStateOf<PurchaseOrder?>(null) }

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
                title = { Text(stringResource(R.string.pembelian_judul)) },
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
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.pembelian_tab_supplier)) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.pembelian_tab_po)) })
            }
            when (tab) {
                0 -> {
                    Button(
                        onClick = { tambahSupplier = true },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 52.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(stringResource(R.string.supplier_tambah))
                    }
                    if (supplier.isEmpty()) {
                        Surface(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    stringResource(R.string.supplier_kosong),
                                    modifier = Modifier.padding(24.dp),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(supplier, key = { it.id }) { s ->
                                KartuPos(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        Modifier.padding(14.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(modifier = Modifier.size(48.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(s.nama.firstOrNull()?.uppercase() ?: "?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(s.nama, style = MaterialTheme.typography.titleMedium)
                                            s.telepon?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                        }
                                        OutlinedButton(onClick = { vm.hapusSupplier(s.id) }) {
                                            Text(stringResource(R.string.hapus))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = { buatPo = true },
                        enabled = supplier.isNotEmpty() && produk.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 52.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text(stringResource(R.string.po_buat))
                    }
                    if (po.isEmpty()) {
                        Surface(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    stringResource(R.string.po_kosong),
                                    modifier = Modifier.padding(24.dp),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(po, key = { it.id }) { p ->
                                val namaSupplier = supplier.firstOrNull { it.id == p.supplierId }?.nama ?: p.supplierId
                                val statusPo = when (p.status) {
                                    StatusPo.DRAFT -> stringResource(R.string.po_status_draft)
                                    StatusPo.ORDERED -> stringResource(R.string.po_status_ordered)
                                    StatusPo.RECEIVED -> stringResource(R.string.po_status_received)
                                    StatusPo.CANCELLED -> stringResource(R.string.po_status_cancelled)
                                }
                                val warnaStatus = when (p.status) {
                                    StatusPo.DRAFT -> MaterialTheme.colorScheme.tertiaryContainer
                                    StatusPo.ORDERED -> MaterialTheme.colorScheme.primaryContainer
                                    StatusPo.RECEIVED -> MaterialTheme.colorScheme.secondaryContainer
                                    StatusPo.CANCELLED -> MaterialTheme.colorScheme.surfaceVariant
                                }
                                val warnaTeksStatus = when (p.status) {
                                    StatusPo.DRAFT -> MaterialTheme.colorScheme.onTertiaryContainer
                                    StatusPo.ORDERED -> MaterialTheme.colorScheme.onPrimaryContainer
                                    StatusPo.RECEIVED -> MaterialTheme.colorScheme.onSecondaryContainer
                                    StatusPo.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                KartuPos(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(namaSupplier, style = MaterialTheme.typography.titleMedium)
                                                Text(TanggalFormatter.tanggal(p.tanggal), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Surface(shape = RoundedCornerShape(50), color = warnaStatus) {
                                                Text(statusPo, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = warnaTeksStatus)
                                            }
                                        }
                                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(stringResource(R.string.po_total), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                Text(RupiahFormatter.format(p.total), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scopeBagikanPo.launch {
                                                    val teks = vm.teksPo(p.id)
                                                    if (teks.isNotEmpty()) {
                                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, teks)
                                                        }
                                                        context.startActivity(Intent.createChooser(intent, context.getString(R.string.po_bagikan)))
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                        ) { Text(stringResource(R.string.po_bagikan)) }
                                        if (p.status == StatusPo.DRAFT) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = { vm.tandaiDipesan(p.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                                    Text(stringResource(R.string.po_tandai_dipesan))
                                                }
                                                OutlinedButton(onClick = { vm.batalkanPo(p.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                                    Text(stringResource(R.string.po_batalkan))
                                                }
                                            }
                                        }
                                        if (p.status == StatusPo.DRAFT || p.status == StatusPo.ORDERED) {
                                            Button(onClick = { terimaPo = p }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                                                Text(stringResource(R.string.po_terima_barang))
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

    if (tambahSupplier) {
        DialogSupplier(
            onSimpan = { nama, tel, alamat ->
                vm.simpanSupplier(nama, tel, alamat)
                tambahSupplier = false
            },
            onBatal = { tambahSupplier = false },
        )
    }
    if (buatPo) {
        DialogBuatPo(
            supplier = supplier,
            produk = produk,
            onSimpan = { supplierId, baris ->
                vm.buatPo(supplierId, baris, null)
                buatPo = false
            },
            onBatal = { buatPo = false },
        )
    }
    terimaPo?.let { p ->
        DialogTerimaBarang(
            po = p,
            onSimpan = { qtyMap, perbaruiHpp, bayar ->
                vm.terimaBarang(p.id, qtyMap, perbaruiHpp, bayar)
                terimaPo = null
            },
            onBatal = { terimaPo = null },
        )
    }
}

@Composable
private fun DialogSupplier(
    onSimpan: (String, String?, String?) -> Unit,
    onBatal: () -> Unit,
) {
    var nama by remember { mutableStateOf("") }
    var telepon by remember { mutableStateOf("") }
    var alamat by remember { mutableStateOf("") }
    AdaptiveSheetOrDialog(onTutup = onBatal, judul = stringResource(R.string.supplier_tambah)) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.supplier_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = telepon, onValueChange = { telepon = it }, label = { Text(stringResource(R.string.supplier_telepon)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = alamat, onValueChange = { alamat = it }, label = { Text(stringResource(R.string.supplier_alamat)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onBatal, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.batal))
                    }
                    Button(onClick = { onSimpan(nama, telepon, alamat) }, enabled = nama.isNotBlank(), modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.simpan))
                    }
                }
            }
        }
    }
}

/** Form buat PO: pilih supplier, lalu satu item (produk + qty + harga beli). */
@Composable
private fun DialogBuatPo(
    supplier: List<Supplier>,
    produk: List<com.pospintar.app.data.Product>,
    onSimpan: (String, List<Triple<String, Int, Long>>) -> Unit,
    onBatal: () -> Unit,
) {
    var supplierId by remember { mutableStateOf(supplier.firstOrNull()?.id) }
    var produkId by remember { mutableStateOf(produk.firstOrNull()?.id) }
    var qty by remember { mutableStateOf("1") }
    var harga by remember { mutableStateOf("") }
    AdaptiveSheetOrDialog(onTutup = onBatal, judul = stringResource(R.string.po_buat), jarak = 12.dp) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.supplier_nama), style = MaterialTheme.typography.labelMedium)
                supplier.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = supplierId == s.id, onCheckedChange = { supplierId = s.id })
                        Text(s.nama)
                    }
                }
                Text(stringResource(R.string.po_tambah_item), style = MaterialTheme.typography.labelMedium)
                produk.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = produkId == p.id, onCheckedChange = { produkId = p.id })
                        Text(p.nama)
                    }
                }
                OutlinedTextField(value = qty, onValueChange = { qty = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.po_qty_pesan)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = harga, onValueChange = { harga = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.po_harga_beli)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onBatal, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.batal))
                    }
                    Button(
                        onClick = {
                            val sid = supplierId ?: return@Button
                            val pid = produkId ?: return@Button
                            onSimpan(sid, listOf(Triple(pid, qty.toIntOrNull() ?: 0, harga.toLongOrNull() ?: 0)))
                        },
                        enabled = supplierId != null && produkId != null,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.simpan)) }
                }
            }
        }
    }
}

/** Terima barang: qty diterima = qty pesan (disederhanakan), opsi HPP + bayar (T15.3). */
@Composable
private fun DialogTerimaBarang(
    po: PurchaseOrder,
    onSimpan: (Map<String, Int>, Boolean, Boolean) -> Unit,
    onBatal: () -> Unit,
) {
    var perbaruiHpp by remember { mutableStateOf(false) }
    var bayar by remember { mutableStateOf(false) }
    AdaptiveSheetOrDialog(onTutup = onBatal, judul = stringResource(R.string.po_terima_barang), jarak = 12.dp) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.po_total), color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(RupiahFormatter.format(po.total), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = perbaruiHpp, onCheckedChange = { perbaruiHpp = it })
                    Text(stringResource(R.string.po_perbarui_hpp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = bayar, onCheckedChange = { bayar = it })
                    Text(stringResource(R.string.po_bayar_sekaligus))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onBatal, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.batal))
                    }
                    Button(onClick = { onSimpan(emptyMap(), perbaruiHpp, bayar) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.po_terima_barang))
                    }
                }
            }
        }
    }
}
