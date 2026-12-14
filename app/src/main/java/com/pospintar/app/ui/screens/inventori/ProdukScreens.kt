package com.pospintar.app.ui.screens.inventori

import kotlinx.coroutines.launch
import com.pospintar.app.ui.screens.KartuPosDefaults
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.data.ModeUsaha
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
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
                    // Tablet landscape (R50-AC4): daftar produk di kiri, form detail di kanan.
                    val isiDaftarProduk: @Composable ColumnScope.() -> Unit = {
                        OutlinedTextField(
                            value = pencarianProduk,
                            onValueChange = { pencarianProduk = it },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            label = { Text(stringResource(R.string.produk_cari)) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChipPilihan(
                                selected = kategoriTerpilih == null,
                                onClick = { kategoriTerpilih = null },
                                label = { Text(stringResource(R.string.produk_semua_kategori)) },
                            )
                            kategori.forEach { k ->
                                ChipPilihan(
                                    selected = kategoriTerpilih == k.id,
                                    onClick = { kategoriTerpilih = if (kategoriTerpilih == k.id) null else k.id },
                                    label = { Text(k.nama) },
                                )
                            }
                        }
                        if (produkDitampilkan.isEmpty()) {
                            Text(
                                stringResource(if (produk.isEmpty()) R.string.produk_kosong else R.string.produk_tidak_ditemukan),
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(produkDitampilkan, key = { it.id }) { p ->
                                    var menuBuka by remember { mutableStateOf(false) }
                                    val statusStok = statusStokProduk(p.lacakStok, p.stok, p.stokMinimum)
                                    KartuPos(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { tambahBaru = false; editProduk = p },
                                        colors = if (duaPanel && editProduk?.id == p.id) {
                                            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                                        } else {
                                            KartuPosDefaults.warna()
                                        },
                                    ) {
                                        Column(
                                            Modifier.fillMaxWidth().padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier.size(56.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        p.nama.firstOrNull()?.uppercase() ?: "?",
                                                        style = MaterialTheme.typography.titleLarge,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                    FotoProduk(p.fotoPath, Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)))
                                                }
                                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        (if (p.isFavorit) "★ " else "") + p.nama,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    kategori.firstOrNull { it.id == p.categoryId }?.let { k ->
                                                        Text(
                                                            k.nama,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                                Box {
                                                    IconButton(onClick = { menuBuka = true }) {
                                                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.produk_opsi_untuk, p.nama))
                                                    }
                                                    DropdownMenu(expanded = menuBuka, onDismissRequest = { menuBuka = false }) {
                                                        DropdownMenuItem(
                                                            text = { Text(stringResource(R.string.edit)) },
                                                            onClick = { menuBuka = false; editProduk = p },
                                                        )
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(stringResource(if (p.isFavorit) R.string.produk_favorit_lepas else R.string.produk_favorit_jadikan))
                                                            },
                                                            onClick = { menuBuka = false; vm.aturFavorit(p, !p.isFavorit) },
                                                        )
                                                        if (mode == ModeUsaha.RETAIL) {
                                                            DropdownMenuItem(
                                                                text = { Text(stringResource(R.string.grosir_menu)) },
                                                                onClick = { menuBuka = false; grosirProduk = p },
                                                            )
                                                        }
                                                        DropdownMenuItem(
                                                            text = { Text(stringResource(R.string.konsinyasi_menu)) },
                                                            onClick = { menuBuka = false; konsinyasiProduk = p },
                                                        )
                                                        if (mode == ModeUsaha.FNB) {
                                                            DropdownMenuItem(
                                                                text = { Text(stringResource(R.string.modifier_menu)) },
                                                                onClick = { menuBuka = false; modifierProduk = p },
                                                            )
                                                        }
                                                        DropdownMenuItem(
                                                            text = { Text(stringResource(if (p.fotoPath == null) R.string.foto_pilih else R.string.foto_ganti)) },
                                                            onClick = { menuBuka = false; fotoProduk = p; pilihFoto.launch("image/*") },
                                                        )
                                                        if (p.fotoPath != null) {
                                                            DropdownMenuItem(
                                                                text = { Text(stringResource(R.string.foto_hapus)) },
                                                                onClick = {
                                                                    menuBuka = false
                                                                    com.pospintar.app.ui.screens.kasir.PenyimpanFoto.hapus(konteks, p.fotoPath)
                                                                    vm.aturFoto(p, null)
                                                                },
                                                            )
                                                        }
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
                                            // Stitch terbaru: badge stok berwarna sesuai status di kiri, harga tabular rata kanan.
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                val teksStok = stringResource(R.string.produk_stok) + " " + p.stok + (p.satuan?.let { " $it" } ?: "")
                                                val (wadah, isi, teks) = when (statusStok) {
                                                    StatusStokProduk.TIDAK_DILACAK -> Triple(
                                                        MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant,
                                                        stringResource(R.string.produk_stok_tidak_dilacak),
                                                    )
                                                    StatusStokProduk.AMAN -> Triple(
                                                        MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, teksStok,
                                                    )
                                                    StatusStokProduk.MENIPIS -> Triple(
                                                        MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer,
                                                        teksStok + " • " + stringResource(R.string.produk_stok_menipis),
                                                    )
                                                    StatusStokProduk.HABIS -> Triple(
                                                        MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer,
                                                        stringResource(R.string.kasir_habis),
                                                    )
                                                }
                                                Surface(shape = RoundedCornerShape(50), color = wadah, modifier = Modifier.weight(1f, fill = false)) {
                                                    Text(
                                                        teks,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = isi,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Text(
                                                    RupiahFormatter.format(p.hargaJual),
                                                    style = GayaUang.nominal,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { editProduk = null; tambahBaru = true },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 52.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Text(stringResource(R.string.produk_tambah), modifier = Modifier.padding(start = 8.dp))
                        }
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
