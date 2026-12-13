package com.pospintar.app.ui.screens.selforder

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Product
import com.pospintar.app.selforder.AturanSelfOrder
import com.pospintar.app.ui.screens.auth.DialogPersetujuanManager
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.screens.kasir.FotoProduk
import com.pospintar.app.ui.screens.kasir.SheetModifier
import com.pospintar.app.ui.viewmodel.KioskState
import com.pospintar.app.ui.viewmodel.LayarKiosk
import com.pospintar.app.ui.viewmodel.SelfOrderViewModel
import com.pospintar.app.util.RupiahFormatter

/**
 * Tablet self-order (bagian 4): layar pelanggan tanpa login. Tombol dan teks besar, mendukung
 * potret dan lanskap (grid adaptif). Tidak ada data pelanggan yang diminta. Tombol kembali sistem
 * tidak keluar dari mode ini; keluar hanya lewat tekan lama nama toko + PIN supervisor.
 */
@Composable
fun SelfOrderKiosk(vm: SelfOrderViewModel = viewModel(factory = SelfOrderViewModel.Factory)) {
    val s by vm.state.collectAsStateWithLifecycle()
    val namaOutlet by vm.namaOutlet.collectAsStateWithLifecycle()
    var tampilKeluar by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        when (s.layar) {
            LayarKiosk.RINGKASAN -> vm.keMenu()
            LayarKiosk.MENU -> vm.keAwal()
            else -> Unit // QR/menunggu/hasil: tidak bisa ditutup dengan tombol kembali.
        }
    }

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).pointerInput(Unit) {
            // Setiap sentuhan = aktivitas (reset hitungan idle), tanpa mengganggu klik.
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial)
                    vm.catatAktivitas()
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            // Judul toko: tekan lama untuk keluar (PIN supervisor).
            Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    namaOutlet ?: stringResource(R.string.so_judul),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
                        .pointerInput(Unit) { detectTapGestures(onLongPress = { tampilKeluar = true }) },
                )
            }
            s.pesan?.let {
                Surface(color = if (it.galat) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(teksPesan(it), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val masalah = s.masalah
                if (masalah != null) {
                    LayarTengah {
                        Text(stringResource(R.string.so_belum_siap), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Text(teksPesan(masalah), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    }
                } else {
                    when (s.layar) {
                        LayarKiosk.AWAL -> LayarAwal(vm::mulai)
                        LayarKiosk.MENU -> LayarMenu(vm)
                        LayarKiosk.RINGKASAN -> LayarRingkasan(vm)
                        LayarKiosk.BAYAR -> LayarBayar(s, vm::sudahBayar, vm::batalkan)
                        LayarKiosk.MENUNGGU_KASIR -> LayarMenungguKasir(s, vm)
                        LayarKiosk.SELESAI -> LayarSelesai(s, vm::keAwal)
                        LayarKiosk.KEDALUWARSA -> LayarKedaluwarsa(s, vm::mintaQrBaru, vm::keAwal)
                    }
                }
            }
        }
    }

    if (tampilKeluar) {
        DialogPersetujuanManager(
            alasan = stringResource(R.string.so_keluar_alasan),
            onDisetujui = {
                tampilKeluar = false
                vm.keluarMode()
            },
            onBatal = { tampilKeluar = false },
        )
    }
}

@Composable
private fun LayarTengah(isi: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) { isi() }
    }
}

@Composable
private fun TombolBesar(teks: String, onClick: () -> Unit, enabled: Boolean = true, utama: Boolean = true) {
    val m = Modifier.fillMaxWidth().heightIn(min = 64.dp)
    if (utama) {
        Button(onClick = onClick, enabled = enabled, modifier = m) { Text(teks, style = MaterialTheme.typography.titleLarge) }
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled, modifier = m) { Text(teks, style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun NomorAntreanBesar(nomor: String?) {
    Text(stringResource(R.string.so_nomor_antrean), style = MaterialTheme.typography.titleLarge)
    Text(
        nomor ?: "-",
        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun LayarAwal(onMulai: () -> Unit) {
    LayarTengah {
        Text(stringResource(R.string.so_selamat_datang), style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
        Text(stringResource(R.string.so_awal_keterangan), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        TombolBesar(stringResource(R.string.so_mulai), onMulai)
    }
}

@Composable
private fun LayarMenu(vm: SelfOrderViewModel) {
    val kategori by vm.kategori.collectAsStateWithLifecycle()
    val terpilih by vm.kategoriTerpilih.collectAsStateWithLifecycle()
    val produk by vm.produk.collectAsStateWithLifecycle()
    val item by vm.item.collectAsStateWithLifecycle()
    val keranjang by vm.keranjang.collectAsStateWithLifecycle()
    val bermodifier by vm.produkBermodifier.collectAsStateWithLifecycle()
    var modifierUntuk by remember { mutableStateOf<Product?>(null) }
    val qtyPerProduk = item.groupBy { it.productId }.mapValues { e -> e.value.sumOf { it.qty } }

    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "semua") { ChipKategori(stringResource(R.string.so_semua), terpilih == null) { vm.pilihKategori(null) } }
            items(kategori, key = { it.id }) { k -> ChipKategori(k.nama, terpilih == k.id) { vm.pilihKategori(k.id) } }
        }
        if (produk.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.so_menu_kosong), style = MaterialTheme.typography.titleLarge)
            }
        } else LazyVerticalGrid(
            columns = GridCells.Adaptive(180.dp),
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(produk, key = { it.id }) { p ->
                val habis = p.lacakStok && p.stok <= 0
                val qty = qtyPerProduk[p.id] ?: 0
                KartuMenu(
                    p = p, qty = qty, habis = habis,
                    onTambah = { if (p.id in bermodifier) modifierUntuk = p else vm.tambah(p) },
                    onKurang = { item.lastOrNull { it.productId == p.id }?.let(vm::kurang) },
                )
            }
        }
        Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.so_jumlah_item, item.sumOf { it.qty }), style = MaterialTheme.typography.titleMedium)
                    Text(RupiahFormatter.format(keranjang?.total ?: 0), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
                Button(onClick = vm::keRingkasan, enabled = item.isNotEmpty(), modifier = Modifier.heightIn(min = 64.dp)) {
                    Text(stringResource(R.string.so_lihat_pesanan), style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
    modifierUntuk?.let { p ->
        SheetModifier(
            p = p,
            muat = { vm.modifierProduk(p.id) },
            onTambah = { hasil, jumlah ->
                modifierUntuk = null
                vm.tambah(p, hasil, jumlah)
            },
            onTutup = { modifierUntuk = null },
        )
    }
}

@Composable
private fun ChipKategori(teks: String, terpilih: Boolean, onClick: () -> Unit) {
    if (terpilih) {
        Button(onClick = onClick, modifier = Modifier.heightIn(min = 52.dp)) { Text(teks, style = MaterialTheme.typography.titleMedium) }
    } else {
        OutlinedButton(onClick = onClick, modifier = Modifier.heightIn(min = 52.dp)) { Text(teks, style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun KartuMenu(p: Product, qty: Int, habis: Boolean, onTambah: () -> Unit, onKurang: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column {
            Box(Modifier.fillMaxWidth().height(120.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                FotoProduk(p.fotoPath, Modifier.fillMaxSize())
            }
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(p.nama, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.heightIn(min = 48.dp))
                Text(RupiahFormatter.format(p.hargaJual), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                when {
                    habis -> Text(stringResource(R.string.so_habis), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                    qty == 0 -> Button(onClick = onTambah, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.so_tambah), style = MaterialTheme.typography.titleMedium)
                    }
                    else -> PengaturQty(qty, onKurang, onTambah)
                }
            }
        }
    }
}

@Composable
private fun PengaturQty(qty: Int, onKurang: () -> Unit, onTambah: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        FilledTonalIconButton(onClick = onKurang, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.so_kurangi))
        }
        Text(qty.toString(), style = MaterialTheme.typography.headlineSmall)
        FilledTonalIconButton(onClick = onTambah, modifier = Modifier.size(52.dp)) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.so_tambah))
        }
    }
}

@Composable
private fun LayarRingkasan(vm: SelfOrderViewModel) {
    val item by vm.item.collectAsStateWithLifecycle()
    val keranjang by vm.keranjang.collectAsStateWithLifecycle()
    val s by vm.state.collectAsStateWithLifecycle()
    var catatanUntuk by remember { mutableStateOf<OrderItem?>(null) }
    Column(Modifier.fillMaxSize()) {
        Text(stringResource(R.string.so_ringkasan), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(16.dp))
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(item, key = { it.id }) { i ->
                Card {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(i.namaSnapshot, style = MaterialTheme.typography.titleLarge)
                                i.modifierTeks?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                i.catatan?.let { Text(stringResource(R.string.so_catatan_isi, it), style = MaterialTheme.typography.bodyMedium) }
                            }
                            Text(RupiahFormatter.format(i.hargaSnapshot * i.qty - i.diskonItem), style = MaterialTheme.typography.titleLarge)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.widthIn(max = 220.dp)) { PengaturQty(i.qty, { vm.kurang(i) }, { vm.tambahSatu(i) }) }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { catatanUntuk = i }, modifier = Modifier.heightIn(min = 52.dp)) {
                                Text(stringResource(R.string.so_catatan), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
        Surface(tonalElevation = 4.dp, shadowElevation = 8.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row {
                    Text(stringResource(R.string.so_total), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    Text(RupiahFormatter.format(keranjang?.total ?: 0), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
                TombolBesar(stringResource(R.string.so_bayar_qris), vm::bayar, enabled = item.isNotEmpty() && !s.sibuk)
                TombolBesar(stringResource(R.string.so_tambah_menu), vm::keMenu, utama = false)
            }
        }
    }
    catatanUntuk?.let { i ->
        var teks by remember(i.id) { mutableStateOf(i.catatan ?: "") }
        AlertDialog(
            onDismissRequest = { catatanUntuk = null },
            title = { Text(stringResource(R.string.so_catatan_judul, i.namaSnapshot)) },
            text = {
                OutlinedTextField(
                    value = teks, onValueChange = { teks = it.take(120) },
                    label = { Text(stringResource(R.string.so_catatan_contoh)) }, modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.ubahCatatan(i, teks)
                    catatanUntuk = null
                }) { Text(stringResource(R.string.simpan)) }
            },
            dismissButton = { TextButton(onClick = { catatanUntuk = null }) { Text(stringResource(R.string.batal)) } },
        )
    }
}

@Composable
private fun SisaWaktu(s: KioskState) {
    val p = s.pesanan ?: return
    val sisa = AturanSelfOrder.sisaMs(p, s.sekarang)
    Text(
        stringResource(R.string.so_sisa_waktu, sisa / 60_000, (sisa / 1_000) % 60),
        style = MaterialTheme.typography.titleLarge,
        color = if (sisa < 60_000) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun LayarBayar(s: KioskState, onSudahBayar: () -> Unit, onBatal: () -> Unit) {
    var konfirmasiBatal by remember { mutableStateOf(false) }
    val p = s.pesanan
    LayarTengah {
        NomorAntreanBesar(p?.nomorAntrean)
        Text(RupiahFormatter.format(p?.total ?: 0), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        s.qr?.let { bmp ->
            // Latar putih selalu (juga tema gelap) agar QR terbaca pemindai.
            Box(Modifier.clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp)) {
                Image(bmp.asImageBitmap(), contentDescription = stringResource(R.string.qris_judul), modifier = Modifier.size(300.dp))
            }
        } ?: CircularProgressIndicator()
        Text(stringResource(R.string.so_scan_petunjuk), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        SisaWaktu(s)
        TombolBesar(stringResource(R.string.so_sudah_bayar), onSudahBayar, enabled = !s.sibuk)
        TombolBesar(stringResource(R.string.so_batal_pesanan), { konfirmasiBatal = true }, enabled = !s.sibuk, utama = false)
    }
    if (konfirmasiBatal) {
        AlertDialog(
            onDismissRequest = { konfirmasiBatal = false },
            title = { Text(stringResource(R.string.so_batal_judul)) },
            text = { Text(stringResource(R.string.so_batal_pesan)) },
            confirmButton = {
                Button(onClick = {
                    konfirmasiBatal = false
                    onBatal()
                }) { Text(stringResource(R.string.so_batal_ya)) }
            },
            dismissButton = { OutlinedButton(onClick = { konfirmasiBatal = false }) { Text(stringResource(R.string.so_batal_tidak)) } },
        )
    }
}

@Composable
private fun LayarMenungguKasir(s: KioskState, vm: SelfOrderViewModel) {
    var tampilPetugas by remember { mutableStateOf(false) }
    LayarTengah {
        Icon(Icons.Filled.HourglassTop, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.so_menunggu_kasir), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        NomorAntreanBesar(s.pesanan?.nomorAntrean)
        Text(RupiahFormatter.format(s.pesanan?.total ?: 0), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.so_menunggu_keterangan), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        SisaWaktu(s)
        TextButton(onClick = { tampilPetugas = true }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.so_konfirmasi_petugas))
        }
    }
    if (tampilPetugas) {
        DialogPersetujuanManager(
            alasan = stringResource(R.string.so_konfirmasi_petugas_alasan),
            onDisetujui = { u ->
                tampilPetugas = false
                vm.konfirmasiPetugas(u)
            },
            onBatal = { tampilPetugas = false },
        )
    }
}

@Composable
private fun LayarSelesai(s: KioskState, onSelesai: () -> Unit) {
    LayarTengah {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(96.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.so_terkonfirmasi), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        NomorAntreanBesar(s.pesanan?.nomorAntrean)
        Text(stringResource(R.string.so_tunggu_dipanggil), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        TombolBesar(stringResource(R.string.so_selesai), onSelesai, utama = false)
    }
}

@Composable
private fun LayarKedaluwarsa(s: KioskState, onQrBaru: () -> Unit, onAwal: () -> Unit) {
    LayarTengah {
        Icon(Icons.Filled.TimerOff, contentDescription = null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.so_kedaluwarsa), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Text(
            stringResource(R.string.so_kedaluwarsa_keterangan, s.pesanan?.nomorAntrean ?: "-"),
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        TombolBesar(stringResource(R.string.so_minta_qr_baru), onQrBaru, enabled = !s.sibuk)
        TombolBesar(stringResource(R.string.so_kembali_awal), onAwal, utama = false)
    }
}
