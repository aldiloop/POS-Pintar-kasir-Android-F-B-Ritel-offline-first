package com.pospintar.app.ui.screens.inventori

import kotlinx.coroutines.launch
import com.pospintar.app.ui.screens.KartuPosDefaults
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.data.ModeUsaha
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.pospintar.app.ui.screens.kasir.inisialProduk
import com.pospintar.app.ui.theme.LocalWarnaPos
import androidx.compose.foundation.layout.ColumnScope
import com.pospintar.app.ui.adaptif.DaftarDetail
import com.pospintar.app.ui.adaptif.DetailKosong
import com.pospintar.app.ui.adaptif.LocalUkuranLayar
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.Category
import com.pospintar.app.data.JenisMutasiStok
import com.pospintar.app.ui.theme.GayaUang
import androidx.compose.material3.Surface
import com.pospintar.app.data.Product
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.BahanBakuViewModel
import com.pospintar.app.ui.viewmodel.ProdukViewModel
import com.pospintar.app.ui.screens.kasir.FotoProduk
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.formatPersen
import com.pospintar.app.util.hargaDariMarginBersih
import com.pospintar.app.util.hargaDariMarkup
import com.pospintar.app.util.hitungHppPorsiProduk
import com.pospintar.app.util.overheadPorsi
import com.pospintar.app.util.labaPerPcs
import com.pospintar.app.util.marginBersihDariHarga
import com.pospintar.app.util.marginKotorDariHarga
import com.pospintar.app.util.markupDariHarga
import com.pospintar.app.util.parseJumlahDesimal

/** Label jenis mutasi stok untuk riwayat stok (F1): dari strings.xml, bukan nama enum. */
@Composable
private fun namaJenisMutasi(j: JenisMutasiStok): String = stringResource(
    when (j) {
        JenisMutasiStok.SALE -> R.string.mutasi_jenis_penjualan
        JenisMutasiStok.RETURN -> R.string.mutasi_jenis_retur
        JenisMutasiStok.PURCHASE -> R.string.mutasi_jenis_pembelian
        JenisMutasiStok.ADJUSTMENT -> R.string.mutasi_jenis_penyesuaian
    }
)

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
    /** Buka layar HPP untuk menu ini (resep, tenaga kerja, overhead, harga). */
    onAturResep: (String) -> Unit = {},
    /** Menu ⋮ → "Impor Produk" (R46-AC1); null = menu tidak ditampilkan. */
    onImpor: (() -> Unit)? = null,
    /** Menu ⋮ → "Stock Opname" (R47-AC3); null = tidak ditampilkan. */
    onOpname: (() -> Unit)? = null,
    vm: ProdukViewModel = viewModel(factory = ProdukViewModel.Factory),
    vmBahan: BahanBakuViewModel = viewModel(factory = BahanBakuViewModel.Factory),
) {
    val produk by vm.produk.collectAsStateWithLifecycle()
    val dimuat by vm.dimuat.collectAsStateWithLifecycle()
    val galatProduk by vm.galat.collectAsStateWithLifecycle()
    val kategori by vm.kategori.collectAsStateWithLifecycle()
    val menipis by vm.stokMenipis.collectAsStateWithLifecycle()
    val supplier by vm.supplier.collectAsStateWithLifecycle()
    var pilihSupplierPo by remember { mutableStateOf(false) }
    val riwayatStok by vm.riwayatStok.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var tab by remember { mutableIntStateOf(0) }
    var pencarianProduk by remember { mutableStateOf("") }
    var kategoriTerpilih by remember { mutableStateOf<String?>(null) }
    var editProduk by remember { mutableStateOf<Product?>(null) }
    var tambahBaru by remember { mutableStateOf(false) }
    var arsipProduk by remember { mutableStateOf<Product?>(null) }
    var hapusProduk by remember { mutableStateOf<Product?>(null) }
    var sesuaikanProduk by remember { mutableStateOf<Product?>(null) }
    var riwayatProduk by remember { mutableStateOf<Product?>(null) }
    var namaKategori by remember { mutableStateOf("") }
    var kategoriDihapus by remember { mutableStateOf<Category?>(null) }
    var grosirProduk by remember { mutableStateOf<Product?>(null) }
    var konsinyasiProduk by remember { mutableStateOf<Product?>(null) }
    var modifierProduk by remember { mutableStateOf<Product?>(null) }
    var fotoProduk by remember { mutableStateOf<Product?>(null) }
    val konteks = androidx.compose.ui.platform.LocalContext.current
    val scopeFoto = androidx.compose.runtime.rememberCoroutineScope()
    // Foto produk (R48-AC1): pilih dari galeri, kompres lokal, simpan nama file.
    val pilihFoto = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri ->
        val p = fotoProduk
        fotoProduk = null
        if (uri != null && p != null) {
            scopeFoto.launch {
                val nama = com.pospintar.app.ui.screens.kasir.PenyimpanFoto.simpan(konteks, p.id, uri, p.fotoPath)
                vm.aturFoto(p, nama ?: p.fotoPath)
            }
        }
    }
    val mode by vm.mode.collectAsStateWithLifecycle()
    val duaPanel = LocalUkuranLayar.current.duaPanel
    val produkDitampilkan = produk.filter { p ->
        val kueri = pencarianProduk.trim()
        val cocokKueri = kueri.isBlank() || p.nama.contains(kueri, ignoreCase = true) ||
            p.barcode?.contains(kueri, ignoreCase = true) == true || p.sku?.contains(kueri, ignoreCase = true) == true
        cocokKueri && (kategoriTerpilih == null || p.categoryId == kategoriTerpilih)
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
            ProdukBilahAtas(onKembali = onKembali, onImpor = onImpor, onOpname = onOpname)
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            SegmenTabProduk(tab, pilih = { tab = it })
            when (tab) {
                0 -> {
                    // Tablet landscape (R50-AC4): daftar produk di kiri, form detail di kanan.
                    val isiDaftarProduk: @Composable ColumnScope.() -> Unit = {
                        ProdukDaftarIsi(
                            kata = pencarianProduk,
                            ubahKata = { pencarianProduk = it },
                            kategori = kategori,
                            terpilihKategori = kategoriTerpilih,
                            pilihKategori = { kategoriTerpilih = if (kategoriTerpilih == it) null else it },
                            produkDitampilkan = produkDitampilkan,
                            memuat = !dimuat,
                            galat = galatProduk,
                            onCobaLagi = { vm.cobaLagi() },
                            mode = mode,
                            duaPanel = duaPanel,
                            terpilihId = editProduk?.id,
                            onBuka = { tambahBaru = false; editProduk = it },
                            onFavorit = { p -> vm.aturFavorit(p, !p.isFavorit) },
                            onGrosir = if (mode == ModeUsaha.RETAIL) ({ grosirProduk = it }) else null,
                            onKonsinyasi = { konsinyasiProduk = it },
                            onModifier = if (mode == ModeUsaha.FNB) ({ modifierProduk = it }) else null,
                            onFoto = { fotoProduk = it; pilihFoto.launch("image/*") },
                            onFotoHapus = { p ->
                                com.pospintar.app.ui.screens.kasir.PenyimpanFoto.hapus(konteks, p.fotoPath ?: "")
                                vm.aturFoto(p, null)
                            },
                            onSesuaikan = { sesuaikanProduk = it },
                            onRiwayat = { riwayatProduk = it; vm.muatRiwayatStok(it.id) },
                            onArsip = { arsipProduk = it },
                            onHapus = { hapusProduk = it },
                            onTambahBaru = { editProduk = null; tambahBaru = true },
                        )
                    }
                    if (duaPanel) {
                        DaftarDetail(
                            bobotDaftar = 0.45f,
                            daftar = { m -> Column(m) { isiDaftarProduk() } },
                            detail = { m ->
                                if (tambahBaru || editProduk != null) {
                                    FormProdukTerhubung(
                                        ada = editProduk, kategori = kategori, barcodeAwal = barcodeAwal,
                                        vm = vm, vmBahan = vmBahan, onAturResep = onAturResep,
                                        onSelesai = { tambahBaru = false; editProduk = null },
                                        tertanam = true, modifier = m,
                                    )
                                } else {
                                    DetailKosong(stringResource(R.string.produk_pilih_detail), m)
                                }
                            },
                        )
                    } else {
                        isiDaftarProduk()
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
                                    KartuPos(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            Modifier.padding(12.dp).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(k.nama, style = MaterialTheme.typography.titleMedium)
                                            Row {
                                                IconButton(onClick = { vm.geserKategori(k, true) }) {
                                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.kategori_naikkan, k.nama))
                                                }
                                                IconButton(onClick = { vm.geserKategori(k, false) }) {
                                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.kategori_turunkan, k.nama))
                                                }
                                                OutlinedButton(onClick = { kategoriDihapus = k }) { Text(stringResource(R.string.hapus)) }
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
                                    KartuPos(modifier = Modifier.fillMaxWidth()) {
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

    // HP & tablet potret: form sebagai dialog layar penuh; tablet landscape: panel kanan (di atas).
    if (!duaPanel && (tambahBaru || editProduk != null)) {
        FormProdukTerhubung(
            ada = editProduk, kategori = kategori, barcodeAwal = barcodeAwal,
            vm = vm, vmBahan = vmBahan, onAturResep = onAturResep,
            onSelesai = { tambahBaru = false; editProduk = null },
            tertanam = false,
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
    // F2: hapus kategori wajib dikonfirmasi dulu.
    kategoriDihapus?.let { k ->
        AlertDialog(
            onDismissRequest = { kategoriDihapus = null },
            title = { Text(stringResource(R.string.kategori_hapus_judul)) },
            text = { Text(stringResource(R.string.kategori_hapus_konfirmasi, k.nama)) },
            confirmButton = {
                TextButton(onClick = { vm.hapusKategori(k); kategoriDihapus = null }) {
                    Text(stringResource(R.string.hapus), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { kategoriDihapus = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
    grosirProduk?.let { p ->
        SheetGrosir(
            p = p,
            muatTier = { vm.tierProduk(p.id) },
            onSimpan = { dasar, besar, isi, hargaBesar, tier -> vm.simpanGrosir(p, dasar, besar, isi, hargaBesar, tier); grosirProduk = null },
            onTutup = { grosirProduk = null },
        )
    }
    modifierProduk?.let { p ->
        SheetModifierEditor(
            p = p,
            muat = { vm.isianModifier(p.id) },
            onSimpan = { isian -> vm.simpanModifier(p, isian); modifierProduk = null },
            onTutup = { modifierProduk = null },
        )
    }
    konsinyasiProduk?.let { p ->
        SheetKonsinyasi(
            p = p,
            onSimpan = { aktif, penitip, setor -> vm.simpanKonsinyasi(p, aktif, penitip, setor); konsinyasiProduk = null },
            onTutup = { konsinyasiProduk = null },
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
                                    TanggalFormatter.tanggalJam(m.createdAt) + " — " + namaJenisMutasi(m.jenis) +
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

/**
 * Form produk + modal dari resep. [tertanam] = panel detail tablet (R50-AC4), selain itu dialog
 * layar penuh seperti sebelumnya. Simpan/validasi tetap lewat [ProdukViewModel.simpanProduk].
 */
@Composable
private fun FormProdukTerhubung(
    ada: Product?,
    kategori: List<com.pospintar.app.data.Category>,
    barcodeAwal: String?,
    vm: ProdukViewModel,
    vmBahan: BahanBakuViewModel,
    onAturResep: (String) -> Unit,
    onSelesai: () -> Unit,
    tertanam: Boolean,
    modifier: Modifier = Modifier,
) {
    val barisResep by vmBahan.barisResepTerhitung.collectAsStateWithLifecycle()
    val sedangMenyimpan by vm.sedangMenyimpan.collectAsStateWithLifecycle()
    LaunchedEffect(ada?.id) { ada?.let { vmBahan.muatResep(it.id) } }
    // Modal menu ber-resep = HPP per porsi lengkap (bahan + tenaga kerja + overhead), rumus
    // yang sama dengan layar Hitung HPP dan Product.hpp (Keputusan Owner 1).
    val modalResep = if (ada != null && ada.tipe == TipeProduk.MENU) {
        barisResep?.let {
            hitungHppPorsiProduk(it, ada.caraHitungHpp, ada.hasilBatchPorsi, ada.biayaTenagaKerja, overheadPorsi(ada)).total
        }
    } else null
    val onSimpan: (IsianProduk, Boolean) -> Unit = { i, bukaResep ->
        val diterima = vm.simpanProduk(
            ada, i.nama, i.hargaJual, i.hpp, i.stok, i.stokMinimum, i.barcode, i.sku,
            i.categoryId, i.tipe, i.lacakStok, i.biayaLain,
            setelahTersimpan = if (bukaResep) onAturResep else null,
        )
        // F5: form tetap terbuka bila simpan ditolak (simpan sebelumnya masih berjalan) agar isian tidak hilang.
        if (diterima) onSelesai()
    }
    if (tertanam) {
        // key: isian form direset saat produk lain dipilih.
        androidx.compose.runtime.key(ada?.id ?: "baru") {
            Box(modifier) { IsiFormProduk(ada, kategori, barcodeAwal, modalResep, onSimpan, onSelesai, sedangMenyimpan) }
        }
    } else {
        FormProduk(ada = ada, kategori = kategori, barcodeAwal = barcodeAwal, modalResep = modalResep, onSimpan = onSimpan, onBatal = onSelesai, sedangMenyimpan = sedangMenyimpan)
    }
}

/** Status badge stok di daftar produk (Stitch terbaru). Menipis = stok di bawah/sama dengan minimum. */
internal enum class StatusStokProduk { TIDAK_DILACAK, AMAN, MENIPIS, HABIS }

internal fun statusStokProduk(lacakStok: Boolean, stok: Int, stokMinimum: Int): StatusStokProduk = when {
    !lacakStok -> StatusStokProduk.TIDAK_DILACAK
    stok <= 0 -> StatusStokProduk.HABIS
    stok <= stokMinimum -> StatusStokProduk.MENIPIS
    else -> StatusStokProduk.AMAN
}

/** Segmented control 3 tab (design produk.png): Aktif / Kategori / Stok Menipis. */
@Composable
internal fun SegmenTabProduk(tab: Int, pilih: (Int) -> Unit) {
    val label = listOf(
        stringResource(R.string.inventori_tab_produk),
        stringResource(R.string.inventori_tab_kategori),
        stringResource(R.string.inventori_tab_stok),
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            label.forEachIndexed { i, teks ->
                val aktif = tab == i
                Surface(
                    onClick = { pilih(i) },
                    shape = RoundedCornerShape(50),
                    color = if (aktif) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                    contentColor = if (aktif) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(3.dp).heightIn(min = 36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(teks, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Strip kontrol produk (design produk.png): pil cari + pil filter kategori & stok menipis. */
@Composable
private fun KolomCariFilter(
    kata: String,
    ubahKata: (String) -> Unit,
    kategori: List<Category>,
    terpilih: String?,
    pilih: (String?) -> Unit,
) {
    OutlinedTextField(
        value = kata,
        onValueChange = ubahKata,
        singleLine = true,
        shape = RoundedCornerShape(50),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = LocalWarnaPos.current.kartu,
            unfocusedContainerColor = LocalWarnaPos.current.kartu,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        placeholder = { Text(stringResource(R.string.produk_cari), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 48.dp),
    )
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ChipPilihan(selected = terpilih == null, onClick = { pilih(null) }, label = { Text(stringResource(R.string.produk_semua_kategori)) })
        kategori.forEach { k ->
            ChipPilihan(selected = terpilih == k.id, onClick = { pilih(k.id) }, label = { Text(k.nama) })
        }
        ChipPilihan(selected = false, onClick = { pilih("") }, label = { Text(stringResource(R.string.produk_stok_menipis)) })
    }
}

/** Keadaan kosong daftar produk: ikon + pesan + aksi berikutnya (design produk-kosong.png). */
@Composable
private fun KeadaanProdukKosong(semuaKosong: Boolean, kata: String, onHapusCari: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            stringResource(if (semuaKosong) R.string.produk_kosong else R.string.produk_tidak_ditemukan),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        if (!semuaKosong && kata.isNotBlank()) {
            OutlinedButton(onClick = onHapusCari, shape = RoundedCornerShape(50), modifier = Modifier.heightIn(min = 44.dp)) {
                Text(stringResource(R.string.kasir_hapus_cari))
            }
        }
    }
}

/**
 * Keadaan galat daftar produk (design fresh "produk-error"): kartu bergaris, ikon dalam lingkaran
 * errorContainer, judul, penjelasan, dan tombol "Coba lagi" selebar isi kartu.
 */
@Composable
private fun KeadaanProdukGalat(onCobaLagi: () -> Unit, modifier: Modifier = Modifier) {
    val skema = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(skema.surface)
                .border(1.dp, skema.outlineVariant, RoundedCornerShape(12.dp))
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(64.dp).clip(CircleShape).background(skema.errorContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.CloudOff,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = skema.error,
                )
            }
            Text(
                stringResource(R.string.produk_galat_judul),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                stringResource(R.string.produk_galat_pesan),
                style = MaterialTheme.typography.bodyMedium,
                color = skema.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Button(
                onClick = onCobaLagi,
                shape = RoundedCornerShape(50),
                modifier = Modifier.padding(top = 20.dp).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.coba_lagi), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Baris produk 72 dp (design produk.png): divider antar baris, harga rata kanan sejajar. */
@Composable
private fun BarisProduk(
    p: Product,
    kategoriNama: String?,
    terpilih: Boolean,
    onBuka: () -> Unit,
    onFavorit: () -> Unit,
    onGrosir: (() -> Unit)?,
    onKonsinyasi: () -> Unit,
    onModifier: (() -> Unit)?,
    onFoto: () -> Unit,
    onFotoHapus: () -> Unit,
    onSesuaikan: () -> Unit,
    onRiwayat: () -> Unit,
    onArsip: () -> Unit,
    onHapus: () -> Unit,
) {
    var menuBuka by remember { mutableStateOf(false) }
    val skema = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().background(if (terpilih) skema.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(role = Role.Button, onClick = onBuka)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Kotak tanpa foto satu nada netral (sama dengan kartu kasir), radius 12 dp.
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(skema.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    inisialProduk(p.nama),
                    style = MaterialTheme.typography.labelLarge,
                    color = skema.onSurfaceVariant,
                )
                FotoProduk(p.fotoPath, Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        p.nama,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (p.isFavorit) {
                        // Favorit jadi ikon terpisah, bukan awalan "★ " di nama (design produk.png).
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = stringResource(R.string.produk_favorit_lepas),
                            modifier = Modifier.size(14.dp).padding(start = 2.dp).clickable(onClick = onFavorit),
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Text(
                    kategoriNama ?: (p.sku ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = skema.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(min = 88.dp)) {
                Text(
                    RupiahFormatter.format(p.hargaJual),
                    style = GayaUang.nominal.copy(fontWeight = FontWeight.SemiBold),
                    color = skema.onSurface,
                    maxLines = 1,
                )
                val status = statusStokProduk(p.lacakStok, p.stok, p.stokMinimum)
                if (status == StatusStokProduk.MENIPIS) {
                    Text(
                        stringResource(R.string.produk_stok) + " " + p.stok,
                        style = MaterialTheme.typography.labelSmall,
                        color = skema.onSecondary,
                        modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(50)).background(skema.secondary)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                } else {
                    Text(
                        stringResource(R.string.produk_stok) + " " + p.stok,
                        style = MaterialTheme.typography.bodySmall,
                        color = skema.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Box {
                IconButton(onClick = { menuBuka = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.produk_opsi_untuk, p.nama))
                }
                DropdownMenu(expanded = menuBuka, onDismissRequest = { menuBuka = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.edit)) }, onClick = { menuBuka = false; onBuka() })
                    DropdownMenuItem(
                        text = { Text(stringResource(if (p.isFavorit) R.string.produk_favorit_lepas else R.string.produk_favorit_jadikan)) },
                        onClick = { menuBuka = false; onFavorit() },
                    )
                    if (onGrosir != null) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.grosir_menu)) }, onClick = { menuBuka = false; onGrosir() })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.konsinyasi_menu)) }, onClick = { menuBuka = false; onKonsinyasi() })
                    if (onModifier != null) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.modifier_menu)) }, onClick = { menuBuka = false; onModifier() })
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(if (p.fotoPath == null) R.string.foto_pilih else R.string.foto_ganti)) },
                        onClick = { menuBuka = false; onFoto() },
                    )
                    if (p.fotoPath != null) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.foto_hapus)) }, onClick = { menuBuka = false; onFotoHapus() })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.produk_sesuaikan_stok)) }, onClick = { menuBuka = false; onSesuaikan() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.produk_riwayat_stok)) }, onClick = { menuBuka = false; onRiwayat() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.produk_arsip)) }, onClick = { menuBuka = false; onArsip() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.hapus)) }, onClick = { menuBuka = false; onHapus() })
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = skema.outlineVariant)
    }
}

/**
 * Isi tab daftar Produk tanpa state/ViewModel (param biasa) agar bisa dirender headless di
 * screenshot test: kolom cari + chip kategori, baris produk, keadaan kosong, tombol tambah.
 */
@Composable
internal fun ProdukDaftarIsi(
    kata: String,
    ubahKata: (String) -> Unit,
    kategori: List<Category>,
    terpilihKategori: String?,
    pilihKategori: (String?) -> Unit,
    produkDitampilkan: List<Product>,
    memuat: Boolean = false,
    galat: Boolean = false,
    onCobaLagi: () -> Unit = {},
    mode: ModeUsaha,
    duaPanel: Boolean,
    terpilihId: String?,
    onBuka: (Product) -> Unit,
    onFavorit: (Product) -> Unit,
    onGrosir: ((Product) -> Unit)?,
    onKonsinyasi: (Product) -> Unit,
    onModifier: ((Product) -> Unit)?,
    onFoto: (Product) -> Unit,
    onFotoHapus: (Product) -> Unit,
    onSesuaikan: (Product) -> Unit,
    onRiwayat: (Product) -> Unit,
    onArsip: (Product) -> Unit,
    onHapus: (Product) -> Unit,
    onTambahBaru: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        KolomCariFilter(
            kata = kata,
            ubahKata = ubahKata,
            kategori = kategori,
            terpilih = terpilihKategori,
            pilih = pilihKategori,
        )
        if (galat) {
            KeadaanProdukGalat(onCobaLagi = onCobaLagi, modifier = Modifier.weight(1f))
        } else if (memuat) {
            KeadaanProdukMemuat(modifier = Modifier.weight(1f))
        } else if (produkDitampilkan.isEmpty()) {
            KeadaanProdukKosong(
                semuaKosong = produkDitampilkan.isEmpty() && kategori.isEmpty(),
                kata = kata,
                onHapusCari = { ubahKata("") },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                items(produkDitampilkan, key = { it.id }) { p ->
                    BarisProduk(
                        p,
                        kategoriNama = kategori.firstOrNull { it.id == p.categoryId }?.nama,
                        terpilih = duaPanel && terpilihId == p.id,
                        onBuka = { onBuka(p) },
                        onFavorit = { onFavorit(p) },
                        onGrosir = onGrosir?.let { g -> { g(p) } },
                        onKonsinyasi = { onKonsinyasi(p) },
                        onModifier = onModifier?.let { m -> { m(p) } },
                        onFoto = { onFoto(p) },
                        onFotoHapus = { onFotoHapus(p) },
                        onSesuaikan = { onSesuaikan(p) },
                        onRiwayat = { onRiwayat(p) },
                        onArsip = { onArsip(p) },
                        onHapus = { onHapus(p) },
                    )
                }
            }
        }
        Button(
            onClick = onTambahBaru,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 52.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(stringResource(R.string.produk_tambah), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** Skeleton daftar Produk (design fresh "produk-loading-skeleton"): baris abu tanpa teks. */
@Composable
private fun KeadaanProdukMemuat(modifier: Modifier = Modifier) {
    val skema = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        repeat(6) {
            Row(
                modifier = Modifier.fillMaxWidth().height(72.dp).padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(skema.surfaceContainerHigh),
                )
                Column(
                    modifier = Modifier.weight(1f).padding(start = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.6f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(skema.surfaceContainerHigh),
                    )
                    Box(
                        Modifier
                            .fillMaxWidth(0.35f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(skema.surfaceContainerHigh),
                    )
                }
                Box(
                    Modifier
                        .size(width = 56.dp, height = 14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(skema.surfaceContainerHigh),
                )
            }
            HorizontalDivider(thickness = 1.dp, color = skema.outlineVariant)
        }
    }
}

/** Bilah atas layar Produk (judul + opsi impor/opname). Dipakai juga oleh screenshot test. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProdukBilahAtas(
    onKembali: () -> Unit,
    onImpor: (() -> Unit)? = null,
    onOpname: (() -> Unit)? = null,
) {
    TopAppBar(
        title = { Text(stringResource(R.string.produk_judul)) },
        navigationIcon = {
            IconButton(onClick = onKembali) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
            }
        },
        actions = {
            if (onImpor != null) {
                var opsiBuka by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { opsiBuka = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.produk_opsi))
                    }
                    DropdownMenu(expanded = opsiBuka, onDismissRequest = { opsiBuka = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.impor_judul)) },
                            onClick = { opsiBuka = false; onImpor() },
                        )
                        if (onOpname != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.opname_judul)) },
                                onClick = { opsiBuka = false; onOpname() },
                            )
                        }
                    }
                }
            }
        },
    )
}
