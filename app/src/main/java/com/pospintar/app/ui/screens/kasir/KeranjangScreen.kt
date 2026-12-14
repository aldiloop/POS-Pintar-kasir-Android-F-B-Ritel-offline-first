package com.pospintar.app.ui.screens.kasir

import androidx.compose.material.icons.filled.Restaurant
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.text.font.FontWeight
import com.pospintar.app.ui.theme.GayaUang
import com.pospintar.app.ui.theme.LocalWarnaPos
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import com.pospintar.app.data.JenisPajak
import com.pospintar.app.data.Order
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.OrderItem
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.CartViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.ui.adaptif.batasLebarKonten
import androidx.compose.ui.text.style.TextOverflow

/**
 * Keranjang (T8.2, R7): ubah qty (tambah/kurang/ketik), hapus baris langsung tanpa
 * konfirmasi, catatan per item, ringkasan total, "Tahan" (T8.5) dan "Bayar" (T9.1).
 * Layar penuh untuk HP/tablet potret; di tablet landscape isi yang sama tampil sebagai
 * [PanelKeranjang] di samping katalog (R50-AC3).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeranjangScreen(
    onKembali: () -> Unit,
    onBayar: () -> Unit,
    onDitahan: () -> Unit,
    vm: CartViewModel = viewModel(factory = CartViewModel.Factory),
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.keranjang_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
                actions = { AksiKeranjang(vm, onDitahan) },
            )
        },
    ) { padding ->
        IsiKeranjang(
            onBayar = onBayar,
            vm = vm,
            modifier = Modifier.padding(padding).fillMaxSize().batasLebarKonten(),
        )
    }
}

/**
 * Panel keranjang permanen di split-pane kasir tablet (R50-AC3). Memakai [CartViewModel] yang
 * sama dengan katalog (satu back stack entry), sehingga ketukan produk langsung muncul di sini.
 * Pesan keranjang dan chip Item Cepat sudah tampil di katalog, jadi tidak diulang.
 */
@Composable
fun PanelKeranjang(
    onBayar: () -> Unit,
    onDitahan: () -> Unit,
    modifier: Modifier = Modifier,
    vm: CartViewModel = viewModel(factory = CartViewModel.Factory),
) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp).heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.keranjang_judul),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            AksiKeranjang(vm, onDitahan)
        }
        HorizontalDivider()
        IsiKeranjang(onBayar = onBayar, vm = vm, tampilPesan = false, tampilItemCepat = false, modifier = Modifier.weight(1f))
    }
}

/** Aksi bilah atas keranjang: tiket dapur (F&B) dan daftar ditahan. */
@Composable
private fun AksiKeranjang(vm: CartViewModel, onDitahan: () -> Unit) {
    val item by vm.item.collectAsStateWithLifecycle()
    val mode by vm.mode.collectAsStateWithLifecycle()
    // Konfirmasi pesanan ke dapur (R48-AC1, mode F&B): cetak tiket tanpa harga.
    if (mode == com.pospintar.app.data.ModeUsaha.FNB && item.isNotEmpty()) {
        IconButton(onClick = vm::cetakTiketDapur) {
            Icon(Icons.Filled.Restaurant, contentDescription = stringResource(R.string.tiket_dapur_cetak))
        }
    }
    IconButton(onClick = onDitahan) {
        Icon(Icons.AutoMirrored.Filled.List, contentDescription = stringResource(R.string.ditahan_judul))
    }
}

/** Isi keranjang (daftar item + ringkasan + Tahan/Bayar) beserta dialognya. */
@Composable
private fun IsiKeranjang(
    onBayar: () -> Unit,
    vm: CartViewModel,
    modifier: Modifier = Modifier,
    tampilPesan: Boolean = true,
    tampilItemCepat: Boolean = true,
) {
    val order by vm.keranjang.collectAsStateWithLifecycle()
    val item by vm.item.collectAsStateWithLifecycle()
    val pelangganAktif by vm.pelangganAktif.collectAsStateWithLifecycle()
    val kodeVoucher by vm.kodeVoucherAktif.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    var dialogVoucher by rememberSaveable { mutableStateOf(false) }
    var dialogPoin by rememberSaveable { mutableStateOf(false) }
    var ketikQty by rememberSaveable { mutableStateOf<String?>(null) }
    var ubahCatatan by rememberSaveable { mutableStateOf<String?>(null) }
    var dialogTahan by rememberSaveable { mutableStateOf(false) }
    var pilihPelanggan by rememberSaveable { mutableStateOf(false) }
    var dialogItemCepat by rememberSaveable { mutableStateOf(false) }

    Column(modifier) {
        Column(Modifier.weight(1f).fillMaxWidth()) {
            if (tampilPesan) {
                pesan?.let {
                    LaunchedEffect(it) {
                        kotlinx.coroutines.delay(4_000)
                        vm.pesanDitampilkan()
                    }
                    KartuInfo(teksPesan(it), galat = it.galat, modifier = Modifier.padding(12.dp))
                }
            }
            // Item cepat / non-SKU (R46-AC2): chip kecil, tidak menambah baris tombol baru.
            if (tampilItemCepat) {
                ChipItemCepat(onClick = { dialogItemCepat = true }, modifier = Modifier.padding(horizontal = 12.dp))
            }
            if (item.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Filled.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        stringResource(R.string.kasir_keranjang_kosong),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                // Pemilih pelanggan (T19.1, R28-AC1): member dapat diskon, poin tercatat.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // weight + ellipsis: nama panjang tidak mendorong tombol keluar layar.
                    Text(
                        stringResource(R.string.keranjang_pelanggan) + ": " +
                            (pelangganAktif?.nama ?: "-"),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { pilihPelanggan = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.keranjang_pelanggan), maxLines = 1)
                    }
                    if (pelangganAktif != null) {
                        OutlinedButton(onClick = { vm.aturPelanggan(null) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.keranjang_pelanggan_lepas), maxLines = 1)
                        }
                    }
                }
                // Checklist Stitch Keranjang: Voucher (T20.4) dan Tukar poin (T19.3).
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val kode = kodeVoucher
                    OutlinedButton(
                        onClick = { if (kode == null) dialogVoucher = true else vm.lepasVoucher() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text(
                            if (kode == null) stringResource(R.string.keranjang_voucher)
                            else stringResource(R.string.keranjang_voucher_lepas, kode),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    val poinDitukar = order?.poinDitukar ?: 0L
                    OutlinedButton(
                        onClick = { dialogPoin = true },
                        enabled = (pelangganAktif?.poin ?: 0L) > 0 || poinDitukar > 0,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text(
                            if (poinDitukar > 0) stringResource(R.string.keranjang_poin_ditukar, poinDitukar)
                            else stringResource(R.string.keranjang_tukar_poin),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(item, key = { it.id }) { i ->
                        BarisItem(
                            i,
                            // Hapus langsung tanpa dialog konfirmasi: tap sampah atau
                            // kurang saat qty sudah 1 langsung menghapus baris.
                            onKurang = { if (i.qty <= 1) vm.hapus(i) else vm.ubahQty(i, i.qty - 1) },
                            onTambah = { vm.ubahQty(i, i.qty + 1) },
                            onKetikQty = { ketikQty = i.id },
                            onCatatan = { ubahCatatan = i.id },
                            onHapus = { vm.hapus(i) },
                        )
                    }
                }
            }
        }
        val o = order
        if (o != null && item.isNotEmpty()) {
            // Panel ringkasan putih dengan bayangan lembut (Stitch "Elevation & Depth").
            Surface(color = LocalWarnaPos.current.kartu, shadowElevation = 8.dp) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BarisRingkas(stringResource(R.string.keranjang_subtotal), RupiahFormatter.format(o.subtotal))
                    BarisRingkas(stringResource(R.string.keranjang_total_diskon), RupiahFormatter.format(o.diskon))
                    if (o.diskonVoucher > 0) {
                        BarisRingkas(stringResource(R.string.potongan_voucher), RupiahFormatter.format(o.diskonVoucher))
                    }
                    if (o.potonganPoin > 0) {
                        BarisRingkas(stringResource(R.string.potongan_poin), RupiahFormatter.format(o.potonganPoin))
                    }
                    BarisBiaya(o)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.keranjang_total),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            RupiahFormatter.format(o.total),
                            style = GayaUang.totalBesar,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Button(onClick = onBayar, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(stringResource(R.string.keranjang_bayar), maxLines = 1)
                        Spacer(Modifier.size(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                    OutlinedButton(
                        onClick = { dialogTahan = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.keranjang_tahan), maxLines = 1) }
                }
            }
        }
    }

    if (dialogVoucher) {
        DialogIsian(
            judul = stringResource(R.string.voucher_kode),
            awal = "",
            angka = false,
            onSimpan = { teks ->
                dialogVoucher = false
                vm.pakaiVoucher(teks)
            },
            onBatal = { dialogVoucher = false },
        )
    }

    if (dialogPoin) {
        val saldo = pelangganAktif?.poin ?: 0L
        DialogIsian(
            judul = stringResource(R.string.keranjang_tukar_poin_judul, saldo),
            awal = (order?.poinDitukar ?: 0L).takeIf { it > 0 }?.toString().orEmpty(),
            angka = true,
            onSimpan = { teks ->
                dialogPoin = false
                vm.tukarPoin(CartViewModel.jumlahPoinDariIsian(teks, saldo))
            },
            onBatal = { dialogPoin = false },
        )
    }

    ketikQty?.let { id ->
        val i = item.firstOrNull { it.id == id }
        if (i == null) {
            ketikQty = null
        } else {
            DialogIsian(
                judul = stringResource(R.string.keranjang_ubah_qty),
                awal = i.qty.toString(),
                angka = true,
                onSimpan = { teks ->
                    val q = teks.toIntOrNull() ?: 0
                    ketikQty = null
                    // R7-AC2: qty 0 langsung menghapus baris (tanpa konfirmasi).
                    if (q <= 0) vm.hapus(i) else vm.ubahQty(i, q.coerceAtMost(MAKS_QTY))
                },
                onBatal = { ketikQty = null },
            )
        }
    }

    ubahCatatan?.let { id ->
        val i = item.firstOrNull { it.id == id }
        if (i == null) {
            ubahCatatan = null
        } else {
            DialogIsian(
                judul = stringResource(R.string.keranjang_catatan),
                awal = i.catatan.orEmpty(),
                angka = false,
                petunjuk = stringResource(R.string.keranjang_catatan_petunjuk),
                onSimpan = { vm.ubahCatatan(i, it); ubahCatatan = null },
                onBatal = { ubahCatatan = null },
            )
        }
    }

    if (dialogItemCepat) {
        DialogItemCepat(
            onSimpan = { nama, harga, qty -> vm.tambahItemCepat(nama, harga, qty); dialogItemCepat = false },
            onBatal = { dialogItemCepat = false },
        )
    }
    if (dialogTahan) {
        DialogIsian(
            judul = stringResource(R.string.keranjang_tahan_judul),
            awal = "",
            angka = false,
            petunjuk = stringResource(R.string.keranjang_tahan_label),
            onSimpan = { vm.tahan(it); dialogTahan = false },
            onBatal = { dialogTahan = false },
        )
    }

    // Pemilih pelanggan (T19.1): cari nama/HP, pilih → diskon member dihitung ulang.
    if (pilihPelanggan) {
        var kata by rememberSaveable { mutableStateOf("") }
        // remember biasa (bukan rememberSaveable): Customer bukan Parcelable.
        var hasil by remember { mutableStateOf<List<com.pospintar.app.data.Customer>>(emptyList()) }
        LaunchedEffect(kata) {
            kotlinx.coroutines.delay(300)
            hasil = vm.cariPelanggan(kata)
        }
        AlertDialog(
            onDismissRequest = { pilihPelanggan = false },
            title = { Text(stringResource(R.string.keranjang_pelanggan)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kata,
                        onValueChange = { kata = it },
                        label = { Text(stringResource(R.string.keranjang_pelanggan_cari)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (hasil.isEmpty()) {
                        Text(stringResource(R.string.pelanggan_kosong))
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(hasil, key = { it.id }) { c ->
                                OutlinedButton(
                                    onClick = {
                                        vm.aturPelanggan(c.id)
                                        pilihPelanggan = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(c.nama + (c.telepon?.let { " — $it" } ?: ""))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pilihPelanggan = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

private const val MAKS_QTY = 9_999

@Composable
private fun BarisItem(
    i: OrderItem,
    onKurang: () -> Unit,
    onTambah: () -> Unit,
    onKetikQty: () -> Unit,
    onCatatan: () -> Unit,
    onHapus: () -> Unit,
) {
    KartuPos(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(i.namaSnapshot, style = MaterialTheme.typography.titleMedium)
                    i.modifierTeks?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                    Text(
                        RupiahFormatter.format(i.hargaSnapshot) + (i.satuanSnapshot?.let { " / $it" } ?: "") +
                            (if (i.faktorSatuan > 1) " (${i.faktorSatuan})" else ""),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    RupiahFormatter.format(i.hargaSnapshot * i.qty - i.diskonItem),
                    style = GayaUang.nominal,
                )
            }
            i.catatan?.let { Text(stringResource(R.string.keranjang_catatan_isi, it), style = MaterialTheme.typography.bodySmall) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Stepper bulat (Stitch): kurang = hijau muda, tambah = hijau tua. Area sentuh tetap 48 dp.
                FilledTonalIconButton(
                    onClick = onKurang,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.keranjang_kurangi))
                }
                TextButton(onClick = onKetikQty, modifier = Modifier.widthIn(min = 56.dp)) {
                    Text(i.qty.toString(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
                FilledIconButton(onClick = onTambah) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.keranjang_tambah))
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onCatatan) {
                        Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.keranjang_catatan))
                    }
                    IconButton(onClick = onHapus) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.hapus),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BarisRingkas(kiri: String, kanan: String, tebal: Boolean = false) {
    val gaya = if (tebal) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth()) {
        Text(kiri, style = gaya, modifier = Modifier.weight(1f))
        Text(kanan, style = gaya)
    }
}

@Composable
internal fun DialogIsian(
    judul: String,
    awal: String,
    angka: Boolean,
    onSimpan: (String) -> Unit,
    onBatal: () -> Unit,
    petunjuk: String? = null,
) {
    var isi by rememberSaveable { mutableStateOf(awal) }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul) },
        text = {
            OutlinedTextField(
                value = isi,
                onValueChange = { v -> isi = if (angka) v.filter { it.isDigit() }.take(4) else v.take(120) },
                singleLine = true,
                label = if (petunjuk != null) { { Text(petunjuk) } } else null,
                keyboardOptions = KeyboardOptions(keyboardType = if (angka) KeyboardType.Number else KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSimpan(isi) }) { Text(stringResource(R.string.simpan)) } },
        dismissButton = { TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) } },
    )
}

/** Daftar transaksi ditahan (T8.5, R8-AC2–AC4): label, waktu, jumlah item, total. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DitahanScreen(
    onKembali: () -> Unit,
    onDilanjutkan: () -> Unit,
    vm: CartViewModel = viewModel(factory = CartViewModel.Factory),
) {
    val daftar by vm.ditahan.collectAsStateWithLifecycle()
    val tawar by vm.tawarTahan.collectAsStateWithLifecycle()
    val dilanjutkan by vm.dilanjutkan.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    // Batal 1 ketukan (R46-AC4): pesanan disembunyikan dulu dengan "Urungkan"; benar-benar
    // dibatalkan (VOID + AuditLog) setelah snackbar habis atau layar ditutup.
    var menungguBatal by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val teksDibatalkan = stringResource(R.string.ditahan_dibatalkan)
    val teksUrungkan = stringResource(R.string.ditahan_urungkan)
    LaunchedEffect(menungguBatal) {
        val id = menungguBatal ?: return@LaunchedEffect
        val hasil = snackbar.showSnackbar(teksDibatalkan, actionLabel = teksUrungkan, duration = SnackbarDuration.Short)
        if (hasil != SnackbarResult.ActionPerformed) vm.hapusDitahan(id)
        if (menungguBatal == id) menungguBatal = null
    }
    val batalTertunda by rememberUpdatedState(menungguBatal)
    DisposableEffect(Unit) { onDispose { batalTertunda?.let(vm::hapusDitahan) } }
    LaunchedEffect(dilanjutkan) {
        if (dilanjutkan) {
            vm.dilanjutkanDitangani()
            onDilanjutkan()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ditahan_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val tampil = daftar.filter { it.id != menungguBatal }
        Column(Modifier.padding(padding).fillMaxSize()) {
            pesan?.let { KartuInfo(teksPesan(it), galat = it.galat, modifier = Modifier.padding(12.dp)) }
            if (tampil.isEmpty()) {
                Text(stringResource(R.string.ditahan_kosong), modifier = Modifier.padding(24.dp))
            }
            LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tampil, key = { it.id }) { d ->
                    KartuPos(Modifier.fillMaxWidth()) {
                        // Stitch terbaru Ditahan: label + waktu di kiri, total rata kanan; dua tombol sama lebar.
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        d.label ?: stringResource(R.string.ditahan_tanpa_label),
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        stringResource(R.string.ditahan_ringkas, TanggalFormatter.tanggalJam(d.updatedAt), d.jumlahItem),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    RupiahFormatter.format(d.total),
                                    style = GayaUang.nominal,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        // C3: pesanan yang sudah ada pembayarannya langsung ditolak
                                        // dengan pesan galat, tanpa snackbar "dibatalkan".
                                        vm.mintaHapusDitahan(d.id) {
                                            // Pesanan lain yang masih menunggu langsung dibatalkan.
                                            if (menungguBatal != d.id) menungguBatal?.let(vm::hapusDitahan)
                                            menungguBatal = d.id
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(stringResource(R.string.ditahan_batalkan), color = MaterialTheme.colorScheme.error)
                                }
                                Button(onClick = { vm.lanjutkan(d.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.ditahan_lanjutkan))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    tawar?.let { heldId ->
        AlertDialog(
            onDismissRequest = vm::batalLanjutkan,
            title = { Text(stringResource(R.string.ditahan_tawar_judul)) },
            text = { Text(stringResource(R.string.ditahan_tawar_pesan)) },
            confirmButton = {
                TextButton(onClick = { vm.lanjutkan(heldId, tahanAktif = true) }) {
                    Text(stringResource(R.string.ditahan_tawar_tahan))
                }
            },
            dismissButton = { TextButton(onClick = vm::batalLanjutkan) { Text(stringResource(R.string.batal)) } },
        )
    }

}

/** Baris service charge dan pajak (R45); tidak tampil bila nol. */
@Composable
fun BarisBiaya(o: Order) {
    if (o.service > 0) {
        BarisRingkas(stringResource(R.string.keranjang_service, o.servicePersen), RupiahFormatter.format(o.service))
    }
    if (o.pajak > 0) {
        val nama = stringResource(if (o.jenisPajak == JenisPajak.PPN) R.string.pajak_ppn else R.string.pajak_pb1)
        BarisRingkas(stringResource(R.string.keranjang_pajak, nama, o.pajakPersen), RupiahFormatter.format(o.pajak))
    }
    if (o.pembulatan != 0L) {
        BarisRingkas(stringResource(R.string.struk_pembulatan), RupiahFormatter.format(o.pembulatan))
    }
}
