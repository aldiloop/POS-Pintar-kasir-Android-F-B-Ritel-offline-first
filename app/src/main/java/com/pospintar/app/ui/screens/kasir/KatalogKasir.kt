package com.pospintar.app.ui.screens.kasir

import com.pospintar.app.util.PenyanggaHid
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
import com.pospintar.app.data.Category
import com.pospintar.app.data.ModeUsaha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.ui.text.style.TextAlign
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
 * Desain fresh (design-fresh-stitch/kasir.html): header 56 dp ikon + nama outlet dengan pill
 * shift di kanan, baris aksi pill (Scan utama, Ditahan & Riwayat outline), Favorit 3 kolom
 * sama tinggi, kartu produk tanpa foto, bilah keranjang putih menetap.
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
        KasirIsi(
            namaOutlet = namaOutlet ?: stringResource(R.string.app_name),
            shiftTerbuka = shiftTerbuka,
            kata = kata,
            ubahKata = katalog::ubahKata,
            kategori = kategori,
            kategoriTerpilih = terpilih,
            pilihKategori = katalog::pilihKategori,
            favorit = favorit,
            produk = produk,
            b1g1 = b1g1,
            qtyDiKeranjang = qtyDiKeranjang,
            ditahanJumlah = ditahan.size,
            deskripsiDitahan = if (ditahan.isEmpty()) stringResource(R.string.ditahan_judul)
            else stringResource(R.string.kasir_ditahan_desc, ditahan.size),
            jumlahItem = item.sumOf { it.qty },
            total = keranjang?.total ?: 0,
            tampilBilahKeranjang = tampilBilahKeranjang,
            pesanTeks = pesan?.let { teksPesan(it) },
            pesanGalat = pesan?.galat == true,
            onPesanTutup = cart::pesanDitampilkan,
            onScan = onScan,
            onDitahan = onDitahan,
            onRiwayat = onRiwayat,
            onKeranjang = onKeranjang,
            onItemCepat = { dialogItemCepat = true },
            onTambah = ketukProduk,
            tambahBesarAktif = { p -> mode == ModeUsaha.RETAIL && p.isiSatuanBesar > 1 },
            onTambahBesar = { p -> cart.tambah(p, satuanBesar = true) },
        )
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

/** Isi layar kasir tanpa ViewModel: dipakai [KatalogKasir] dan test render Roborazzi. */
@Composable
internal fun KasirIsi(
    namaOutlet: String,
    shiftTerbuka: Boolean,
    kata: String,
    ubahKata: (String) -> Unit,
    kategori: List<Category>,
    kategoriTerpilih: String?,
    pilihKategori: (String?) -> Unit,
    favorit: List<Product>,
    produk: List<Product>,
    b1g1: Set<String>,
    qtyDiKeranjang: Map<String, Int>,
    ditahanJumlah: Int,
    deskripsiDitahan: String,
    jumlahItem: Int,
    total: Long,
    tampilBilahKeranjang: Boolean,
    pesanTeks: String?,
    pesanGalat: Boolean,
    onPesanTutup: () -> Unit,
    onScan: () -> Unit,
    onDitahan: () -> Unit,
    onRiwayat: () -> Unit,
    onKeranjang: () -> Unit,
    onItemCepat: () -> Unit,
    onTambah: (Product) -> Unit,
    tambahBesarAktif: (Product) -> Boolean,
    onTambahBesar: (Product) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        // Header 56 dp: ikon toko + nama outlet, pill shift di kanan (design kasir.html).
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                Icons.Filled.Storefront,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                namaOutlet,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            ChipShift(shiftTerbuka)
        }

        // Baris aksi: Scan utama (pill primaryContainer), Ditahan & Riwayat outline (48 dp).
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TombolPill(
                ikon = Icons.Filled.QrCodeScanner,
                label = stringResource(R.string.kasir_aksi_scan),
                deskripsi = stringResource(R.string.scan_judul),
                utama = true,
                onClick = onScan,
                modifier = Modifier.weight(1f),
            )
            TombolPill(
                ikon = Icons.Filled.Pause,
                label = stringResource(R.string.kasir_aksi_ditahan),
                deskripsi = deskripsiDitahan,
                onClick = onDitahan,
                lencana = ditahanJumlah,
            )
            TombolPill(
                ikon = Icons.Filled.History,
                label = stringResource(R.string.kasir_aksi_riwayat),
                deskripsi = stringResource(R.string.riwayat_judul),
                onClick = onRiwayat,
            )
        }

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
            trailingIcon = {
                if (kata.isNotEmpty()) {
                    IconButton(onClick = { ubahKata("") }) {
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 48.dp),
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "item_cepat") { ChipItemCepat(onClick = onItemCepat) }
            item(key = "semua") {
                ChipPilihan(
                    selected = kategoriTerpilih == null,
                    onClick = { pilihKategori(null) },
                    label = { Text(stringResource(R.string.kasir_kategori_semua)) },
                )
            }
            items(kategori, key = { it.id }) { k ->
                ChipPilihan(
                    selected = kategoriTerpilih == k.id,
                    onClick = { pilihKategori(k.id) },
                    label = { Text(k.nama) },
                )
            }
        }

        pesanTeks?.let {
            Text(
                it,
                color = if (pesanGalat) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = onPesanTutup),
            )
        }

        // Baris Favorit (R46-AC3): hanya saat tidak mencari dan kategori "Semua" agar tidak menumpuk.
        if (favorit.isNotEmpty() && kata.isBlank() && kategoriTerpilih == null) {
            Text(
                stringResource(R.string.kasir_favorit),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 16.dp, top = 6.dp),
            )
            // 3 kartu selalu pas di lebar layar: lebar kartu dihitung, bukan angka mati.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val lebar = ((maxWidth - 32.dp - 16.dp) / 3).coerceAtLeast(88.dp)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(favorit, key = { "fav-" + it.id }) { p ->
                        KartuFavorit(p, lebar, onTambah = { onTambah(p) })
                    }
                }
            }
        }

        Box(Modifier.weight(1f)) {
            if (produk.isEmpty()) {
                KeadaanKosongKasir(kata, onHapusCari = { ubahKata("") })
            } else {
                Column(Modifier.fillMaxSize()) {
                    Text(
                        stringResource(R.string.kasir_semua_produk),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(start = 16.dp, top = 4.dp),
                    )
                    LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (LocalUkuranLayar.current.ringkas) 104.dp else 140.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(produk, key = { it.id }) { p ->
                        KartuProduk(
                            p,
                            b1g1 = p.id in b1g1,
                            qtyDiKeranjang = qtyDiKeranjang[p.id] ?: 0,
                            onTambah = { onTambah(p) },
                            // Satuan besar (dus) hanya mode Ritel (R47-AC2).
                            tampilTambahBesar = tambahBesarAktif(p),
                            onTambahBesar = { onTambahBesar(p) },
                        )
                    }
                    }
                }
            }
        }

        if (jumlahItem > 0 && tampilBilahKeranjang) {
            BilahKeranjang(jumlahItem, total, onKeranjang)
        }
    }
}

/** Keadaan kosong kasir (design kasir-pencarian-kosong.png): ikon + pesan + aksi hapus cari. */
@Composable
private fun KeadaanKosongKasir(kata: String, onHapusCari: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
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
            stringResource(if (kata.isBlank()) R.string.beranda_produk_kosong else R.string.kasir_cari_kosong),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 12.dp),
        )
        if (kata.isNotBlank()) {
            OutlinedButton(onClick = onHapusCari, shape = CircleShape, modifier = Modifier.heightIn(min = 44.dp)) {
                Text(stringResource(R.string.kasir_hapus_cari))
            }
        }
    }
}

@Composable
private fun KartuProduk(
    p: Product,
    b1g1: Boolean,
    qtyDiKeranjang: Int,
    onTambah: () -> Unit,
    tampilTambahBesar: Boolean = false,
    onTambahBesar: () -> Unit = {},
) {
    // R5-AC4: stok 0 (lacakStok) tampil redup dengan label "Habis"; tetap dapat diketuk agar
    // pesan sisa stok (R7-AC4) atau "Izinkan stok minus" berlaku.
    val habis = p.lacakStok && p.stok <= 0
    val deskripsi = stringResource(R.string.kasir_tambah_produk, p.nama)
    val skema = MaterialTheme.colorScheme
    KartuPos(
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .alpha(if (habis) 0.6f else 1f)
            .clickable(role = Role.Button, onClick = onTambah)
            .semantics { contentDescription = deskripsi },
        colors = if (habis) CardDefaults.cardColors(containerColor = skema.surfaceContainer) else KartuPosDefaults.warna(),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
            // Zona lencana (design fresh): B1G1 & jumlah keranjang rata kanan di atas nama,
            // tidak menimpa teks sehingga tinggi kartu seragam.
            Row(
                Modifier.fillMaxWidth().heightIn(min = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (b1g1) {
                    Text(
                        stringResource(R.string.kasir_badge_b1g1),
                        style = MaterialTheme.typography.labelSmall,
                        color = skema.onSecondary,
                        modifier = Modifier
                            .clip(CircleShape).background(skema.secondary)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                if (qtyDiKeranjang > 0) {
                    val tulisanQty = stringResource(R.string.kasir_qty_di_keranjang, qtyDiKeranjang)
                    Box(
                        Modifier
                            .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                            .clip(CircleShape).background(skema.secondary)
                            .semantics { contentDescription = tulisanQty },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(qtyDiKeranjang.toString(), style = MaterialTheme.typography.labelSmall, color = skema.onSecondary)
                    }
                }
            }
            Text(
                p.nama,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                RupiahFormatter.format(p.hargaJual),
                style = GayaUang.nominal.copy(fontSize = 14.sp, lineHeight = 20.sp),
                color = skema.secondary,
                maxLines = 1,
            )
            if (tampilTambahBesar) {
                Text(
                    stringResource(R.string.kasir_tambah_besar, p.satuanBesar ?: "", p.isiSatuanBesar),
                    style = MaterialTheme.typography.labelMedium,
                    color = skema.primary,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onTambahBesar).padding(vertical = 2.dp),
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

/** Pill aksi kasir 48 dp: utama (primaryContainer) atau outline tenang, lencana opsional. */
@Composable
private fun TombolPill(
    ikon: ImageVector,
    label: String,
    deskripsi: String,
    onClick: () -> Unit,
    utama: Boolean = false,
    lencana: Int = 0,
    modifier: Modifier = Modifier,
) {
    val skema = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (utama) skema.primary else LocalWarnaPos.current.kartu,
        contentColor = if (utama) skema.onPrimary else skema.onSurfaceVariant,
        border = if (utama) null else androidx.compose.foundation.BorderStroke(1.dp, skema.outlineVariant),
        modifier = modifier.heightIn(min = 48.dp).semantics { contentDescription = deskripsi },
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(ikon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                label,
                style = if (utama) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (lencana > 0) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (utama) skema.onPrimary else skema.secondary)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        lencana.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (utama) skema.primary else skema.onSecondary,
                        maxLines = 1,
                    )
                }
            }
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

/** Bilah keranjang menetap (design kasir.html): putih dengan garis atas, total besar tabular. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BilahKeranjang(jumlah: Int, total: Long, onKeranjang: () -> Unit) {
    Column {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            onClick = onKeranjang,
            color = LocalWarnaPos.current.kartu,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 64.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.kasir_jumlah_item, jumlah),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        RupiahFormatter.format(total),
                        style = GayaUang.nominal.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
                Button(onClick = onKeranjang, shape = CircleShape, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(
                        stringResource(R.string.kasir_lihat_keranjang),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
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

/**
 * Kartu kecil baris Favorit: nama + harga, ketuk = tambah 1 (R46-AC3). Tinggi tetap agar harga
 * sejajar walau nama 1 atau 2 baris; lebar dihitung dari lebar layar agar 3 kartu tak terpotong.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KartuFavorit(p: Product, lebar: Dp, onTambah: () -> Unit) {
    KartuPos(onClick = onTambah, modifier = Modifier.width(lebar).height(88.dp)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                p.nama,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            Text(
                RupiahFormatter.format(p.hargaJual),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
            )
        }
    }
}
