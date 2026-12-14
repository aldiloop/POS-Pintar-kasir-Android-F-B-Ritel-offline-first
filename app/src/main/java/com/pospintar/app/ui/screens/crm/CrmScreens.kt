package com.pospintar.app.ui.screens.crm

import android.content.Context
import com.pospintar.app.ui.screens.KartuPos
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.platform.LocalContext
import com.pospintar.app.backup.BackupExporter
import com.pospintar.app.ui.viewmodel.BackupViewModel
import com.pospintar.app.util.TanggalFormatter
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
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
import com.pospintar.app.data.JenisPoin
import com.pospintar.app.data.JenisVoucher
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.screens.inisialNama
import com.pospintar.app.ui.viewmodel.CrmViewModel
import com.pospintar.app.ui.viewmodel.ProdukViewModel
import com.pospintar.app.util.RupiahFormatter

/** Label jenis riwayat poin (F1): dari strings.xml, bukan nama enum. */
@Composable
private fun namaJenisPoin(j: JenisPoin): String = stringResource(
    when (j) {
        JenisPoin.EARN -> R.string.poin_jenis_dapat
        JenisPoin.REDEEM -> R.string.poin_jenis_tukar
        JenisPoin.REVERSAL -> R.string.poin_jenis_batal
    }
)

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
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = kataCari,
                            onValueChange = vm::ubahKataCari,
                            label = { Text(stringResource(R.string.pelanggan_cari)) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (pelanggan.isEmpty()) {
                            Surface(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        stringResource(R.string.pelanggan_kosong),
                                        modifier = Modifier.padding(24.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(pelanggan, key = { it.id }) { c ->
                                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Surface(modifier = Modifier.size(48.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                                                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            inisialNama(c.nama),
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                }
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        c.nama,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        maxLines = 1,
                                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                                    )
                                                    c.telepon?.let {
                                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                                // Stitch terbaru: poin di kanan, angka tabular.
                                                Text(
                                                    stringResource(R.string.pelanggan_poin_jumlah, c.poin),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = { detailPelanggan = c; vm.muatRiwayatPoin(c.id) },
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                                ) {
                                                    Text(stringResource(R.string.pelanggan_detail))
                                                }
                                                OutlinedButton(
                                                    onClick = { vm.nonaktifkanPelanggan(c) },
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                                ) {
                                                    Text(stringResource(R.string.pelanggan_nonaktifkan))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // Stitch terbaru: tombol tambah sticky di bawah tiap tab.
                        Button(
                            onClick = { tambahPelanggan = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text(stringResource(R.string.pelanggan_tambah))
                        }
                    }
                }
                1 -> {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (promo.isEmpty()) {
                            Surface(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        stringResource(R.string.promo_kosong),
                                        modifier = Modifier.padding(24.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(promo, key = { it.id }) { p ->
                                    val namaProduk = produk.firstOrNull { it.id == p.productId }?.nama ?: p.productId
                                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            Modifier.padding(14.dp).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(namaProduk, style = MaterialTheme.typography.titleMedium)
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (p.aktif) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                ) {
                                                    Text(
                                                        stringResource(if (p.aktif) R.string.promo_aktif else R.string.karyawan_nonaktif),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (p.aktif) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            OutlinedButton(
                                                onClick = { vm.hapusPromo(p.id) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            ) {
                                                Text(stringResource(R.string.promo_hapus))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { tambahPromo = true },
                            enabled = produk.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text(stringResource(R.string.promo_tambah))
                        }
                    }
                }
                else -> {
                    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (voucher.isEmpty()) {
                            Surface(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        stringResource(R.string.voucher_kosong),
                                        modifier = Modifier.padding(24.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(voucher, key = { it.id }) { v ->
                                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(v.kode, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
                                                    Text(
                                                        stringResource(if (v.jenis == JenisVoucher.NOMINAL) R.string.voucher_jenis_nominal else R.string.voucher_jenis_persen),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    )
                                                }
                                            }
                                            Text(
                                                if (v.jenis == JenisVoucher.NOMINAL) RupiahFormatter.format(v.nilai)
                                                else v.nilai.toString() + "%",
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(stringResource(R.string.voucher_terpakai, v.terpakai, v.kuota), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            OutlinedButton(
                                                onClick = { vm.hapusVoucher(v.id) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            ) {
                                                Text(stringResource(R.string.voucher_hapus))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { tambahVoucher = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text(stringResource(R.string.voucher_tambah))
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
        var setuju by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { tambahPelanggan = false },
            title = { Text(stringResource(R.string.pelanggan_tambah)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.pelanggan_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = telepon, onValueChange = { telepon = it }, label = { Text(stringResource(R.string.kasbon_telepon_pelanggan)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = member, onCheckedChange = { member = it })
                        Text(stringResource(R.string.pelanggan_member))
                    }
                    PersetujuanDataPelanggan(setuju = setuju, onUbah = { setuju = it })
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.simpanPelanggan(nama, telepon, member, setuju); tambahPelanggan = false },
                    enabled = nama.isNotBlank() && setuju,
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
        SheetDetailPelanggan(
            pelanggan = c,
            riwayatPoin = riwayatPoin,
            onEkspor = { csv -> vm.eksporPelanggan(c.id, csv) },
            onAnonimkan = { vm.anonimkanPelanggan(c.id) { detailPelanggan = null } },
            onTutup = { detailPelanggan = null },
        )
    }
    val ekspor by vm.ekspor.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val judulBagikan = stringResource(R.string.pelanggan_ekspor_bagikan)
    LaunchedEffect(ekspor) {
        val e = ekspor ?: return@LaunchedEffect
        vm.eksporSelesai()
        val ok = bagikanBerkasEkspor(context, e, judulBagikan)
        if (!ok) snackbar.showSnackbar(context.getString(R.string.pelanggan_ekspor_gagal))
    }
}

/**
 * Detail pelanggan (R49-AC2): tanggal persetujuan, riwayat poin, ekspor data (JSON/CSV) dan
 * hapus/anonimkan. Anonimkan meminta konfirmasi; transaksi lama tetap tercatat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetDetailPelanggan(
    pelanggan: Customer,
    riwayatPoin: List<com.pospintar.app.data.PointLedger>,
    onEkspor: (csv: Boolean) -> Unit,
    onAnonimkan: () -> Unit,
    onTutup: () -> Unit,
) {
    var konfirmasi by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onTutup) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(pelanggan.nama, modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onTutup) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.tutup))
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pelanggan.telepon?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                    Text(
                        stringResource(R.string.pelanggan_poin) + ": " + pelanggan.poin,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        pelanggan.persetujuanPada?.let { stringResource(R.string.pelanggan_persetujuan_pada, TanggalFormatter.tanggalJam(it)) }
                            ?: stringResource(R.string.pelanggan_persetujuan_belum),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Text(stringResource(R.string.pelanggan_riwayat_poin), style = MaterialTheme.typography.titleMedium)
            if (riwayatPoin.isEmpty()) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text(
                        stringResource(R.string.pelanggan_poin_kosong),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                riwayatPoin.take(20).forEach { baris ->
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Text(
                            stringResource(R.string.pelanggan_poin_baris, namaJenisPoin(baris.jenis), baris.jumlah),
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.pelanggan_data_pribadi), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.pelanggan_ekspor_info), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onEkspor(false) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.pelanggan_ekspor_json))
                }
                OutlinedButton(onClick = { onEkspor(true) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(stringResource(R.string.pelanggan_ekspor_csv))
                }
            }
            OutlinedButton(
                onClick = { konfirmasi = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text(stringResource(R.string.pelanggan_anonimkan)) }
        }
    }
    if (konfirmasi) {
        AlertDialog(
            onDismissRequest = { konfirmasi = false },
            title = { Text(stringResource(R.string.pelanggan_anonimkan_judul)) },
            text = { Text(stringResource(R.string.pelanggan_anonimkan_isi)) },
            confirmButton = {
                TextButton(onClick = { konfirmasi = false; onAnonimkan() }) {
                    Text(stringResource(R.string.pelanggan_anonimkan_ya), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { konfirmasi = false }) { Text(stringResource(R.string.batal)) } },
        )
    }
}

/** Tulis berkas ekspor ke cache/berbagi lalu buka share sheet (hanya atas tindakan pengguna). */
private suspend fun bagikanBerkasEkspor(context: Context, e: CrmViewModel.BerkasEkspor, judul: String): Boolean {
    val berkas = withContext(Dispatchers.IO) {
        runCatching {
            val folder = BackupExporter.folderBagikan(context).apply { mkdirs() }
            File(folder, e.namaFile).apply { writeText(e.isi, Charsets.UTF_8) }
        }.getOrNull()
    } ?: return false
    return runCatching {
        val uri = FileProvider.getUriForFile(context, context.packageName + BackupViewModel.OTORITAS_BERKAS, berkas)
        val kirim = Intent(Intent.ACTION_SEND).apply {
            type = e.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(kirim, judul).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
        true
    }.getOrDefault(false)
}
