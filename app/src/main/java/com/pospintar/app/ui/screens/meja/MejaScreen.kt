package com.pospintar.app.ui.screens.meja

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.pospintar.app.ui.theme.GayaUang
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Permission
import com.pospintar.app.data.repository.PindahItem
import com.pospintar.app.ui.screens.auth.DialogPersetujuanManager
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.MejaViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import kotlinx.coroutines.delay

/**
 * Bill satu meja F&B (T11, R11–R12): status, total berjalan, durasi, item per ronde,
 * Tambah Pesanan (ronde baru), Simpan Ronde, kurangi item belum terkirim (langsung) dan
 * terkirim (PIN Manager untuk Kasir; Owner/Manager langsung, tetap tercatat di audit),
 * Pindah Meja, Bayar (checkout bill ini), Batalkan Bill (void).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MejaScreen(
    tableId: String,
    onKembali: () -> Unit,
    onBayar: (orderId: String) -> Unit,
    vm: MejaViewModel = viewModel(key = "meja-$tableId", factory = MejaViewModel.factory(tableId)),
) {
    val meja by vm.meja.collectAsStateWithLifecycle()
    val order by vm.order.collectAsStateWithLifecycle()
    val item by vm.item.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val kurangiTertunda by vm.kurangiTertunda.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var tampilTambah by remember { mutableStateOf(false) }
    var tampilPindah by remember { mutableStateOf(false) }
    var tampilBatal by remember { mutableStateOf(false) }
    var tampilGabung by remember { mutableStateOf(false) }
    var tampilSplit by remember { mutableStateOf(false) }
    var tampilBagiRata by remember { mutableStateOf(false) }
    var menuAksiTerbuka by remember { mutableStateOf(false) }
    // Alasan void yang menunggu persetujuan PIN Manager (kasir tidak boleh void langsung, R25).
    var alasanBatalTertunda by remember { mutableStateOf<String?>(null) }
    // Jam berjalan untuk durasi (diperbarui tiap 30 detik).
    var sekarang by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            sekarang = System.currentTimeMillis()
        }
    }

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
                // Stitch terbaru: tanpa subjudul di top bar; waktu dibuka pindah ke kepala isi.
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.meja_judul), style = MaterialTheme.typography.titleMedium)
                        meja?.let {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    it.nama,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
                actions = {
                    if (order != null) {
                        Box {
                            IconButton(onClick = { menuAksiTerbuka = true }) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = stringResource(R.string.meja_menu_lainnya),
                                )
                            }
                            DropdownMenu(
                                expanded = menuAksiTerbuka,
                                onDismissRequest = { menuAksiTerbuka = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.split_judul)) },
                                    enabled = item.isNotEmpty(),
                                    onClick = { menuAksiTerbuka = false; tampilSplit = true },
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.meja_batalkan)) },
                                    onClick = { menuAksiTerbuka = false; tampilBatal = true },
                                )
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            order?.let { o ->
                Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.meja_total_berjalan),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    RupiahFormatter.format(o.total),
                                    style = GayaUang.totalSedang,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Button(
                                onClick = { onBayar(o.id) },
                                enabled = item.isNotEmpty(),
                                modifier = Modifier.heightIn(min = 56.dp),
                            ) { Text(stringResource(R.string.meja_bayar)) }
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (order == null) {
                    item { Text(stringResource(R.string.meja_bill_tidak_ditemukan), style = MaterialTheme.typography.bodyMedium) }
                } else {
                    val dibuka = order?.createdAt ?: sekarang
                    item {
                        Text(
                            stringResource(R.string.meja_dibuka_pada, TanggalFormatter.tanggalJam(dibuka)) +
                                " • " + durasi(sekarang - dibuka),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    item {
                        Button(
                            onClick = { tampilTambah = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.meja_tambah_pesanan))
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { tampilBagiRata = true },
                                enabled = item.isNotEmpty(),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            ) { Text(stringResource(R.string.bagi_rata_judul), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                            OutlinedButton(
                                onClick = { tampilPindah = true },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            ) { Text(stringResource(R.string.meja_pindah), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                            OutlinedButton(
                                onClick = { tampilGabung = true },
                                enabled = item.isNotEmpty(),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                            ) { Text(stringResource(R.string.gabung_judul), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                        }
                    }
                    if (item.isEmpty()) {
                        item {
                            KartuPos(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Text(stringResource(R.string.meja_bill_kosong), style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        stringResource(R.string.meja_bill_kosong_bantuan),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        val perRonde = item.groupBy { it.ronde }.toSortedMap()
                        perRonde.forEach { (ronde, daftar) ->
                            item(key = "header-$ronde") {
                                val semuaTerkirim = daftar.all { it.rondeTerkirim }
                                KartuPos(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(stringResource(R.string.meja_ronde, ronde), style = MaterialTheme.typography.titleMedium)
                                            Surface(
                                                shape = CircleShape,
                                                color = if (semuaTerkirim) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (semuaTerkirim) {
                                                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    }
                                                    Text(
                                                        stringResource(if (semuaTerkirim) R.string.meja_ronde_terkirim else R.string.meja_ronde_belum_dikirim),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                        if (!semuaTerkirim) {
                                            OutlinedButton(
                                                onClick = { vm.simpanRonde(ronde) },
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                            ) { Text(stringResource(R.string.meja_simpan_ronde)) }
                                        }
                                    }
                                }
                            }
                            items(daftar, key = { it.id }) { baris ->
                                BarisItemMeja(
                                    baris = baris,
                                    // Belum terkirim: langsung; terkirim: PIN Manager untuk Kasir (R12-AC3).
                                    onKurangi = { vm.kurangiItem(baris) },
                                    onTambah = { vm.ubahQtyItemBelumTerkirim(baris.id, baris.qty + 1) },
                                )
                            }
                        }
                    }
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                stringResource(R.string.void_butuh_manager),
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
    }

    if (tampilGabung) {
        DialogGabungBill(
            vm = vm,
            onKonfirmasi = { ids ->
                vm.gabungBill(ids)
                tampilGabung = false
            },
            onBatal = { tampilGabung = false },
        )
    }

    if (tampilSplit) {
        DialogSplitBill(
            vm = vm,
            onKonfirmasi = { pemindahan ->
                vm.splitPerItem(pemindahan)
                tampilSplit = false
            },
            onBatal = { tampilSplit = false },
        )
    }

    if (tampilBagiRata) {
        DialogBagiRata(
            vm = vm,
            onTutup = { tampilBagiRata = false },
        )
    }

    if (tampilTambah) {
        DialogTambahPesanan(
            vm = vm,
            onKonfirmasi = { pilihan ->
                vm.tambahRonde(pilihan)
                tampilTambah = false
            },
            onBatal = { tampilTambah = false },
        )
    }

    if (tampilPindah) {
        DialogPindahMeja(
            vm = vm,
            onPilih = { tujuan ->
                vm.pindahBill(tujuan)
                tampilPindah = false
            },
            onBatal = { tampilPindah = false },
        )
    }

    if (tampilBatal) {
        DialogBatalkanBill(
            onKonfirmasi = { alasan ->
                tampilBatal = false
                // Kasir void butuh PIN Manager (R25, VOID_RETUR): minta persetujuan dulu.
                if (vm.boleh(Permission.VOID_RETUR)) {
                    vm.batalkanBill(alasan, null)
                } else {
                    alasanBatalTertunda = alasan
                }
            },
            onBatal = { tampilBatal = false },
        )
    }

    alasanBatalTertunda?.let { alasan ->
        DialogPersetujuanManager(
            alasan = stringResource(R.string.void_butuh_manager),
            onDisetujui = { penyetuju ->
                alasanBatalTertunda = null
                vm.batalkanBill(alasan, penyetuju.id)
            },
            onBatal = { alasanBatalTertunda = null },
        )
    }

    kurangiTertunda?.let {
        DialogPersetujuanManager(
            alasan = stringResource(R.string.meja_kurangi_pesan),
            onDisetujui = { penyetuju -> vm.konfirmasiKurangi(penyetuju.id) },
            onBatal = vm::batalKurangi,
        )
    }
}

/** Menit berjalan sejak bill dibuka; tidak pernah negatif (jam perangkat mundur). */
internal fun menitBerjalan(ms: Long): Int = (ms / 60_000).toInt().coerceAtLeast(0)

/** Durasi meja dari strings.xml, dipakai Bill meja dan Daftar meja. */
@Composable
internal fun durasi(ms: Long): String {
    val menit = menitBerjalan(ms)
    return if (menit < 60) {
        stringResource(R.string.meja_durasi_menit, menit)
    } else {
        stringResource(R.string.meja_durasi_jam, menit / 60, menit % 60)
    }
}

@Composable
private fun BarisItemMeja(baris: OrderItem, onKurangi: () -> Unit, onTambah: () -> Unit) {
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(baris.namaSnapshot, style = MaterialTheme.typography.titleSmall)
                    Text(
                        baris.qty.toString() + " × " + RupiahFormatter.format(baris.hargaSnapshot),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    baris.catatan?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onKurangi, enabled = baris.qty > 0) {
                        Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.tombol_kurang))
                    }
                    Text(baris.qty.toString(), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onTambah, enabled = !baris.rondeTerkirim) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.tombol_tambah))
                    }
                }
            }
            if (baris.rondeTerkirim) {
                Text(
                    stringResource(R.string.meja_kurangi_pesan),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DialogTambahPesanan(
    vm: MejaViewModel,
    onKonfirmasi: (Map<String, Int>) -> Unit,
    onBatal: () -> Unit,
) {
    val produk by vm.produk.collectAsStateWithLifecycle()
    val kata by vm.kata.collectAsStateWithLifecycle()
    val pilihan = remember { mutableStateMapOf<String, Int>() }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.meja_tambah_pesanan)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = kata,
                    onValueChange = vm::ubahKata,
                    label = { Text(stringResource(R.string.kasir_cari_petunjuk)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (p in produk) {
                        val qty = pilihan[p.id] ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.nama, style = MaterialTheme.typography.bodyMedium)
                                Text(RupiahFormatter.format(p.hargaJual), style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = {
                                    val baru = (qty - 1).coerceAtLeast(0)
                                    if (baru == 0) pilihan.remove(p.id) else pilihan[p.id] = baru
                                }) { Text(stringResource(R.string.tombol_kurang)) }
                                Text(qty.toString())
                                OutlinedButton(onClick = { pilihan[p.id] = qty + 1 }) { Text(stringResource(R.string.tombol_tambah)) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onKonfirmasi(pilihan.toMap()) },
                enabled = pilihan.isNotEmpty(),
            ) { Text(stringResource(R.string.meja_tambah_ke_ronde)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

@Composable
private fun DialogPindahMeja(
    vm: MejaViewModel,
    onPilih: (String) -> Unit,
    onBatal: () -> Unit,
) {
    val kosong by vm.mejaKosong.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.meja_pindah_pilih)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (kosong.isEmpty()) {
                    Text(stringResource(R.string.beranda_meja_kosong))
                }
                for (m in kosong) {
                    OutlinedButton(onClick = { onPilih(m.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(m.nama)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

@Composable
private fun DialogBatalkanBill(
    onKonfirmasi: (String) -> Unit,
    onBatal: () -> Unit,
) {
    var alasan by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.meja_batalkan)) },
        text = {
            OutlinedTextField(
                value = alasan,
                onValueChange = { alasan = it.take(120) },
                label = { Text(stringResource(R.string.alasan)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onKonfirmasi(alasan.trim()) }, enabled = alasan.isNotBlank()) {
                Text(stringResource(R.string.meja_batalkan))
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/** Dialog gabung bill (T12.1): pilih bill OPEN lain, item-nya pindah ke bill ini. */
@Composable
private fun DialogGabungBill(
    vm: MejaViewModel,
    onKonfirmasi: (List<String>) -> Unit,
    onBatal: () -> Unit,
) {
    val kandidat by vm.billTerbukaLain.collectAsStateWithLifecycle()
    var dipilih by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.gabung_judul)) },
        text = {
            if (kandidat.isEmpty()) {
                Text(stringResource(R.string.gabung_kosong))
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    kandidat.forEach { bill ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = bill.id in dipilih,
                                onCheckedChange = { ya ->
                                    dipilih = if (ya) dipilih + bill.id else dipilih - bill.id
                                },
                            )
                            Text(bill.nomorStruk + " • " + RupiahFormatter.format(bill.total))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onKonfirmasi(dipilih.toList()) }, enabled = dipilih.isNotEmpty()) {
                Text(stringResource(R.string.gabung_judul))
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/** Dialog split per item (T12.2): pilih item + qty yang pindah ke sub-bill baru. */
@Composable
private fun DialogSplitBill(
    vm: MejaViewModel,
    onKonfirmasi: (List<PindahItem>) -> Unit,
    onBatal: () -> Unit,
) {
    val item by vm.item.collectAsStateWithLifecycle()
    var qtyPindah by remember { mutableStateOf(mapOf<String, Int>()) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.split_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                item.forEach { baris ->
                    val pindah = qtyPindah[baris.id] ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(baris.namaSnapshot + " ×" + baris.qty, modifier = Modifier.weight(1f))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { qtyPindah = qtyPindah + (baris.id to (pindah - 1).coerceAtLeast(0)) },
                                enabled = pindah > 0,
                            ) { Text(stringResource(R.string.tombol_kurang)) }
                            Text(pindah.toString())
                            IconButton(
                                onClick = { qtyPindah = qtyPindah + (baris.id to (pindah + 1).coerceAtMost(baris.qty)) },
                                enabled = pindah < baris.qty,
                            ) { Text(stringResource(R.string.tombol_tambah)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val pemindahan = qtyPindah.filterValues { it > 0 }.map { (id, qty) -> PindahItem(id, qty) }
            TextButton(onClick = { onKonfirmasi(pemindahan) }, enabled = pemindahan.isNotEmpty()) {
                Text(stringResource(R.string.split_judul))
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/** Dialog bagi rata (T12.3): tampilkan bagian per orang; dibayar terpisah di checkout. */
@Composable
private fun DialogBagiRata(
    vm: MejaViewModel,
    onTutup: () -> Unit,
) {
    var jumlah by remember { mutableStateOf(2) }
    val bagian = remember(jumlah) { runCatching { vm.bagiRata(jumlah) }.getOrElse { emptyList() } }
    AlertDialog(
        onDismissRequest = onTutup,
        title = { Text(stringResource(R.string.bagi_rata_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.bagi_rata_orang, jumlah))
                    IconButton(onClick = { jumlah = (jumlah - 1).coerceAtLeast(2) }, enabled = jumlah > 2) { Text(stringResource(R.string.tombol_kurang)) }
                    IconButton(onClick = { jumlah = (jumlah + 1).coerceAtMost(20) }, enabled = jumlah < 20) { Text(stringResource(R.string.tombol_tambah)) }
                }
                bagian.forEachIndexed { i, nominal ->
                    Text(stringResource(R.string.bagi_rata_bagian, i + 1, RupiahFormatter.format(nominal)))
                }
                Text(stringResource(R.string.bagi_rata_catatan), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onTutup) { Text(stringResource(R.string.tutup)) }
        },
    )
}
