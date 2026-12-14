package com.pospintar.app.ui.screens.kasir

import com.pospintar.app.util.PenyanggaHid
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pospintar.app.ui.theme.GayaUang
import com.pospintar.app.ui.theme.LocalWarnaPos
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.screens.KartuPosDefaults
import com.pospintar.app.ui.adaptif.LocalUkuranLayar
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import com.pospintar.app.data.ModeUsaha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.Product
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.CartViewModel
import com.pospintar.app.ui.viewmodel.KatalogViewModel
import com.pospintar.app.util.RupiahFormatter

/**
 * Katalog kasir mode Ritel (T6, R5, R4-AC2): kotak cari, chip kategori, grid produk adaptif,
 * tombol scan, dan bilah keranjang di bawah. Mengetuk produk menambah 1 unit (R5-AC5).
 * Kasir adalah layar utama aplikasi: ikon Ditahan + Riwayat ada di baris atas
 * (pengganti tombol di Beranda yang dihapus).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KatalogKasir(
    onKeranjang: () -> Unit,
    onScan: () -> Unit,
    onDitahan: () -> Unit,
    onRiwayat: () -> Unit,
    /** false di split-pane tablet: keranjang sudah selalu terlihat di panel kanan (R50-AC3). */
    tampilBilahKeranjang: Boolean = true,
    modifier: Modifier = Modifier,
    katalog: KatalogViewModel = viewModel(factory = KatalogViewModel.Factory),
    cart: CartViewModel = viewModel(factory = CartViewModel.Factory),
) {
    val kata by katalog.kata.collectAsStateWithLifecycle()
    val kategori by katalog.kategori.collectAsStateWithLifecycle()
    val terpilih by katalog.kategoriTerpilih.collectAsStateWithLifecycle()
    val produk by katalog.produk.collectAsStateWithLifecycle()
    val b1g1 by katalog.produkB1g1.collectAsStateWithLifecycle()
    val keranjang by cart.keranjang.collectAsStateWithLifecycle()
    val item by cart.item.collectAsStateWithLifecycle()
    val pesan by cart.pesan.collectAsStateWithLifecycle()
    val favorit by katalog.favorit.collectAsStateWithLifecycle()
    val ditahan by cart.ditahan.collectAsStateWithLifecycle()
    val mode by katalog.mode.collectAsStateWithLifecycle()
    val namaOutlet by katalog.namaOutlet.collectAsStateWithLifecycle()
    val shiftTerbuka by katalog.shiftTerbuka.collectAsStateWithLifecycle()
    // Jumlah tiap produk di keranjang, untuk lencana di kartu (hanya tampilan).
    val qtyDiKeranjang = remember(item) { item.groupBy { it.productId }.mapValues { (_, v) -> v.sumOf { it.qty } } }
    val bermodifier by cart.produkBermodifier.collectAsStateWithLifecycle()
    var sheetModifier by remember { mutableStateOf<Product?>(null) }
    // Barcode gun HID (R48-AC4): root fokus agar ketikan pemindai tertangkap walau kolom cari tidak aktif.
    val fokusRoot = remember { FocusRequester() }
    val hid = remember { PenyanggaHid() }
    LaunchedEffect(Unit) { runCatching { fokusRoot.requestFocus() } }
    // Mode F&B: produk bermodifier membuka bottom sheet; mode lain langsung tambah (R48-AC1).
    val ketukProduk: (Product) -> Unit = { p ->
        if (mode == ModeUsaha.FNB && p.id in bermodifier) sheetModifier = p else cart.tambah(p)
    }
    var dialogItemCepat by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier.fillMaxSize()
            .focusRequester(fokusRoot)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val waktu = e.nativeKeyEvent.eventTime
                if (e.key == Key.Enter || e.key == Key.NumPadEnter) {
                    val kode = hid.enter(waktu) ?: return@onPreviewKeyEvent false
                    // Pemindai mungkin mengetik ke kolom cari: buang kodenya dari kolom itu.
                    if (kata.endsWith(kode)) katalog.ubahKata(kata.removeSuffix(kode))
                    cart.tambahBarcodeHid(kode)
                    true
                } else {
                    val c = e.nativeKeyEvent.unicodeChar
                    if (c > 0) hid.karakter(c.toChar(), waktu)
                    false
                }
            },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        namaOutlet ?: stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ChipShift(shiftTerbuka)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TombolAksiKasir(
                        Icons.Filled.QrCodeScanner,
                        stringResource(R.string.kasir_aksi_scan),
                        stringResource(R.string.scan_judul),
                        onScan,
                    )
                    // Lencana jumlah pesanan ditahan (R46-AC4) agar tidak terlupa.
                    TombolAksiKasir(
                        Icons.Filled.Pause,
                        stringResource(R.string.kasir_aksi_ditahan),
                        if (ditahan.isEmpty()) stringResource(R.string.ditahan_judul)
                        else stringResource(R.string.kasir_ditahan_desc, ditahan.size),
                        onDitahan,
                        lencana = ditahan.size,
                    )
                    TombolAksiKasir(
                        Icons.Filled.History,
                        stringResource(R.string.kasir_aksi_riwayat),
                        stringResource(R.string.riwayat_judul),
                        onRiwayat,
                    )
                }
            }
            OutlinedTextField(
                value = kata,
                onValueChange = katalog::ubahKata,
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = LocalWarnaPos.current.kartu,
                    unfocusedContainerColor = LocalWarnaPos.current.kartu,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (kata.isNotEmpty()) {
                        IconButton(onClick = { katalog.ubahKata("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.kasir_hapus_cari))
                        }
                    }
                },
                placeholder = {
                    Text(
                        stringResource(R.string.kasir_cari_petunjuk),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "item_cepat") { ChipItemCepat(onClick = { dialogItemCepat = true }) }
            item(key = "semua") {
                ChipPilihan(
                    selected = terpilih == null,
                    onClick = { katalog.pilihKategori(null) },
                    label = { Text(stringResource(R.string.kasir_kategori_semua)) },
                )
            }
            items(kategori, key = { it.id }) { k ->
                ChipPilihan(
                    selected = terpilih == k.id,
                    onClick = { katalog.pilihKategori(k.id) },
                    label = { Text(k.nama) },
                )
            }
        }

        pesan?.let {
            Text(
                teksPesan(it),
                color = if (it.galat) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clickable { cart.pesanDitampilkan() },
            )
        }

        // Baris Favorit (R46-AC3): hanya saat tidak mencari dan kategori "Semua" agar tidak menumpuk.
        if (favorit.isNotEmpty() && kata.isBlank() && terpilih == null) {
            Text(
                stringResource(R.string.kasir_favorit),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(favorit, key = { "fav-" + it.id }) { p ->
                    KartuFavorit(p, onTambah = { ketukProduk(p) })
                }
            }
        }

        Box(Modifier.weight(1f)) {
            if (produk.isEmpty()) {
                Text(
                    stringResource(if (kata.isBlank()) R.string.beranda_produk_kosong else R.string.kasir_cari_kosong),
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                // Adaptif: ≥ 3 kolom di ponsel potret 360 dp (R5-AC1, T6.1); tablet memakai
                // kartu min. 140 dp agar nama produk tidak terpotong (R50-AC3).
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (LocalUkuranLayar.current.ringkas) 104.dp else 140.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(produk, key = { it.id }) { p ->
                        KartuProduk(
                            p, b1g1 = p.id in b1g1, qtyDiKeranjang = qtyDiKeranjang[p.id] ?: 0, onTambah = { ketukProduk(p) },
                            // Satuan besar (dus) hanya mode Ritel (R47-AC2).
                            onTambahBesar = if (mode == ModeUsaha.RETAIL && p.isiSatuanBesar > 1) ({ cart.tambah(p, satuanBesar = true) }) else null,
                        )
                    }
                }
            }
        }

        val jumlah = item.sumOf { it.qty }
        if (jumlah > 0 && tampilBilahKeranjang) {
            BilahKeranjang(jumlah, keranjang?.total ?: 0, onKeranjang)
        }
    }

    sheetModifier?.let { p ->
        SheetModifier(
            p = p,
            muat = { cart.modifierProduk(p.id) },
            onTambah = { hasil, qty -> cart.tambahDenganModifier(p, hasil, qty); sheetModifier = null },
            onTutup = { sheetModifier = null },
        )
    }

    if (dialogItemCepat) {
        DialogItemCepat(
            onSimpan = { nama, harga, qty -> cart.tambahItemCepat(nama, harga, qty); dialogItemCepat = false },
            onBatal = { dialogItemCepat = false },
        )
    }
}

@Composable
private fun KartuProduk(
    p: Product,
    b1g1: Boolean,
    qtyDiKeranjang: Int,
    onTambah: () -> Unit,
    onTambahBesar: (() -> Unit)? = null,
) {
    // R5-AC4: stok 0 (lacakStok) tampil redup dengan label "Habis"; tetap dapat diketuk agar
    // pesan sisa stok (R7-AC4) atau "Izinkan stok minus" berlaku.
    val habis = p.lacakStok && p.stok <= 0
    val deskripsi = stringResource(R.string.kasir_tambah_produk, p.nama)
    val skema = MaterialTheme.colorScheme
    KartuPos(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .alpha(if (habis) 0.6f else 1f)
            .clickable(role = Role.Button, onClick = onTambah)
            .semantics { contentDescription = deskripsi },
        colors = if (habis) CardDefaults.cardColors(containerColor = skema.surfaceContainer) else KartuPosDefaults.warna(),
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Kotak gambar persegi: foto produk lokal (R48-AC1), atau inisial bila belum ada foto.
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.small)) {
                Box(
                    // Stitch terbaru: kotak tanpa foto satu nada netral (tanpa pastel beda warna).
                    Modifier.fillMaxSize().background(skema.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(inisialProduk(p.nama), style = MaterialTheme.typography.headlineSmall, color = skema.onSurfaceVariant)
                }
                FotoProduk(p.fotoPath, Modifier.fillMaxSize())
                // Slot badge B1G1 (T6.4).
                if (b1g1) {
                    Text(
                        stringResource(R.string.kasir_badge_b1g1),
                        style = MaterialTheme.typography.labelSmall,
                        color = skema.onSecondary,
                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                            .clip(CircleShape).background(skema.secondary)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (qtyDiKeranjang > 0) {
                    val tulisanQty = stringResource(R.string.kasir_qty_di_keranjang, qtyDiKeranjang)
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(4.dp)
                            .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                            .clip(CircleShape).background(skema.primary)
                            .semantics { contentDescription = tulisanQty },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(qtyDiKeranjang.toString(), style = MaterialTheme.typography.labelMedium, color = skema.onPrimary)
                    }
                }
                if (habis) {
                    Text(
                        stringResource(R.string.kasir_habis),
                        style = MaterialTheme.typography.labelSmall,
                        color = skema.onErrorContainer,
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                            .clip(CircleShape).background(skema.errorContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                p.nama,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                RupiahFormatter.format(p.hargaJual),
                style = GayaUang.nominal.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = if (habis) skema.onSurfaceVariant else skema.primary,
                maxLines = 1,
            )
            if (onTambahBesar != null) {
                Text(
                    stringResource(R.string.kasir_tambah_besar, p.satuanBesar ?: "", p.isiSatuanBesar),
                    style = MaterialTheme.typography.labelMedium,
                    color = skema.primary,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onTambahBesar).padding(vertical = 4.dp),
                )
            }
            val teksStok = when {
                habis -> stringResource(R.string.kasir_habis)
                p.lacakStok -> stringResource(R.string.beranda_stok, p.stok)
                else -> ""
            }
            Text(
                text = teksStok.ifEmpty { " " },
                style = MaterialTheme.typography.labelSmall,
                color = if (stokPerluPerhatian(p.lacakStok, p.stok, p.stokMinimum)) skema.error else skema.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** Teks stok merah: habis, atau di bawah/sama dengan stok minimum (hanya bila stok dilacak). */
internal fun stokPerluPerhatian(lacakStok: Boolean, stok: Int, stokMinimum: Int): Boolean =
    lacakStok && (stok <= 0 || (stokMinimum > 0 && stok <= stokMinimum))

/** Dua huruf awal nama produk, untuk kotak gambar tanpa foto. */
internal fun inisialProduk(nama: String): String {
    val kata = nama.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when (kata.size) {
        0 -> "?"
        1 -> kata[0].take(2)
        else -> "" + kata[0].first() + kata[1].first()
    }.uppercase()
}

/** Tombol aksi kecil berlabel di header kasir (min 56 dp), dengan lencana opsional. */
@Composable
private fun TombolAksiKasir(
    ikon: ImageVector,
    label: String,
    deskripsi: String,
    onClick: () -> Unit,
    lencana: Int = 0,
) {
    Box {
        KartuPos(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.defaultMinSize(minWidth = 56.dp, minHeight = 56.dp).semantics { contentDescription = deskripsi },
        ) {
            Column(
                Modifier.padding(horizontal = 6.dp, vertical = 6.dp).defaultMinSize(minWidth = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(ikon, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
        if (lencana > 0) {
            Badge(Modifier.align(Alignment.TopEnd)) { Text(lencana.toString()) }
        }
    }
}

/** Chip status shift kasir yang login (hanya info; tidak memblokir transaksi). */
@Composable
private fun ChipShift(terbuka: Boolean) {
    val warna = if (terbuka) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    Row(
        Modifier
            .clip(CircleShape)
            .background(LocalWarnaPos.current.kartu)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(warna))
        Text(
            stringResource(if (terbuka) R.string.kasir_shift_terbuka else R.string.kasir_shift_belum),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/**
 * Bilah keranjang melayang (Stitch 048): kartu netral bergaris, jumlah item + total tabular di
 * kiri, tombol pill "Lihat keranjang" di kanan. Seluruh bilah tetap dapat diketuk.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BilahKeranjang(jumlah: Int, total: Long, onKeranjang: () -> Unit) {
    Surface(
        onClick = onKeranjang,
        shape = MaterialTheme.shapes.medium,
        color = LocalWarnaPos.current.kartu,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 64.dp),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.kasir_jumlah_item, jumlah),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(RupiahFormatter.format(total), style = GayaUang.nominal, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            }
            Button(onClick = onKeranjang, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.kasir_lihat_keranjang), fontWeight = FontWeight.Bold, maxLines = 1)
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 4.dp).size(18.dp),
                )
            }
        }
    }
}

/** Kartu warna peringatan kecil, dipakai beberapa layar kasir. */
@Composable
internal fun KartuInfo(teks: String, galat: Boolean = false, modifier: Modifier = Modifier) {
    KartuPos(
        colors = CardDefaults.cardColors(
            containerColor = if (galat) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(teks, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Kartu kecil baris Favorit: nama + harga, ketuk = tambah 1 (R46-AC3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KartuFavorit(p: Product, onTambah: () -> Unit) {
    KartuPos(onClick = onTambah, modifier = Modifier.width(120.dp).heightIn(min = 56.dp)) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(p.nama, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(RupiahFormatter.format(p.hargaJual), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}
