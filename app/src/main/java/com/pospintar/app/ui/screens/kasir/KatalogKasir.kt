package com.pospintar.app.ui.screens.kasir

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
@Composable
fun KatalogKasir(
    onKeranjang: () -> Unit,
    onScan: () -> Unit,
    onDitahan: () -> Unit,
    onRiwayat: () -> Unit,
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

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = kata,
                onValueChange = katalog::ubahKata,
                singleLine = true,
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
                modifier = Modifier.weight(1f).heightIn(min = 48.dp, max = 56.dp),
            )
            IconButton(onClick = onScan, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = stringResource(R.string.scan_judul))
            }
            IconButton(onClick = onDitahan, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Filled.Pause, contentDescription = stringResource(R.string.ditahan_judul))
            }
            IconButton(onClick = onRiwayat, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Filled.History, contentDescription = stringResource(R.string.riwayat_judul))
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "semua") {
                FilterChip(
                    selected = terpilih == null,
                    onClick = { katalog.pilihKategori(null) },
                    label = { Text(stringResource(R.string.kasir_kategori_semua)) },
                )
            }
            items(kategori, key = { it.id }) { k ->
                FilterChip(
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
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).clickable { cart.pesanDitampilkan() },
            )
        }

        Box(Modifier.weight(1f)) {
            if (produk.isEmpty()) {
                Text(
                    stringResource(if (kata.isBlank()) R.string.beranda_produk_kosong else R.string.kasir_cari_kosong),
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                // Adaptif: ≥ 3 kolom di ponsel potret 360 dp (R5-AC1, T6.1).
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(produk, key = { it.id }) { p ->
                        KartuProduk(p, b1g1 = p.id in b1g1, onTambah = { cart.tambah(p) })
                    }
                }
            }
        }

        val jumlah = item.sumOf { it.qty }
        if (jumlah > 0) {
            BilahKeranjang(jumlah, keranjang?.total ?: 0, onKeranjang)
        }
    }
}

@Composable
private fun KartuProduk(p: Product, b1g1: Boolean, onTambah: () -> Unit) {
    // R5-AC4: stok 0 (lacakStok) tampil redup dengan label "Habis"; tetap dapat diketuk agar
    // pesan sisa stok (R7-AC4) atau "Izinkan stok minus" berlaku.
    val habis = p.lacakStok && p.stok <= 0
    val deskripsi = stringResource(R.string.kasir_tambah_produk, p.nama)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .alpha(if (habis) 0.5f else 1f)
            .clickable(role = Role.Button, onClick = onTambah)
            .semantics { contentDescription = deskripsi },
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    p.nama,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                // Slot badge B1G1 (T6.4); terisi setelah T20.
                if (b1g1) Badge { Text(stringResource(R.string.kasir_badge_b1g1)) }
            }
            Text(RupiahFormatter.format(p.hargaJual), style = MaterialTheme.typography.bodyMedium)
            when {
                !p.lacakStok -> Unit
                habis -> Text(
                    stringResource(R.string.kasir_habis),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                else -> Text(
                    stringResource(R.string.beranda_stok, p.stok),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (p.stokMinimum > 0 && p.stok <= p.stokMinimum) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BilahKeranjang(jumlah: Int, total: Long, onKeranjang: () -> Unit) {
    Surface(tonalElevation = 3.dp) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.kasir_jumlah_item, jumlah), style = MaterialTheme.typography.bodyMedium)
                Text(RupiahFormatter.format(total), style = MaterialTheme.typography.titleMedium)
            }
            Button(onClick = onKeranjang, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.kasir_lihat_keranjang))
            }
        }
    }
}

/** Kartu warna peringatan kecil, dipakai beberapa layar kasir. */
@Composable
internal fun KartuInfo(teks: String, galat: Boolean = false, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (galat) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(teks, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
