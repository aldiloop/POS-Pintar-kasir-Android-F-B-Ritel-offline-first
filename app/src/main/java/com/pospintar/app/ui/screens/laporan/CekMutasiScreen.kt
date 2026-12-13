package com.pospintar.app.ui.screens.laporan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.data.Order
import com.pospintar.app.data.repository.AlasanTinjauBayar
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.CekMutasiViewModel
import com.pospintar.app.ui.viewmodel.ItemCekMutasi
import com.pospintar.app.data.MetodeBayar
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter

/**
 * Laporan "Perlu Cek Mutasi" (T13A.9, R39-AC11): transaksi lunas lewat konfirmasi manual
 * yang belum dicek di mutasi bank. Owner/Manager menandai hasilnya; setelah ditandai,
 * transaksi hilang dari daftar ini.
 *
 * Bagian atas: "Pembayaran perlu ditinjau" (H-03 opsi B, M-08) — uang QRIS sudah diterima tetapi
 * penjualan belum selesai, atau pembayaran ganda. Setiap aksi wajib dikonfirmasi.
 */

/** Aksi tinjauan yang menunggu konfirmasi. */
private data class AksiTinjau(val orderId: String, val lanjut: Boolean)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CekMutasiScreen(
    onKembali: () -> Unit,
    vm: CekMutasiViewModel = viewModel(factory = CekMutasiViewModel.Factory),
) {
    val kelompok by vm.kelompok.collectAsStateWithLifecycle()
    val perluTinjau by vm.perluTinjau.collectAsStateWithLifecycle()
    val sibuk by vm.sibuk.collectAsStateWithLifecycle()
    val terpilih by vm.terpilih.collectAsStateWithLifecycle()
    val selfOrderKedaluwarsa by vm.selfOrderKedaluwarsa.collectAsStateWithLifecycle()
    val butuhPinSelfOrder by vm.butuhPinSelfOrder.collectAsStateWithLifecycle()
    var konfirmasi by remember { mutableStateOf<AksiTinjau?>(null) }
    var konfirmasiTidakAda by remember { mutableStateOf(false) }
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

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
                title = { Text(stringResource(R.string.cek_mutasi_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            // Konfirmasi banyak sekaligus (bulk confirm) untuk transaksi yang dipilih.
            if (terpilih.isNotEmpty()) {
                Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
                    Row(
                        Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // "Tidak ditemukan" hanya Owner/Manager (kasir tidak menutup sendiri transaksinya).
                        if (vm.bolehMenandai) {
                            OutlinedButton(
                                onClick = { konfirmasiTidakAda = true },
                                enabled = !sibuk,
                                modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                            ) { Text(stringResource(R.string.cek_mutasi_tidak_ditemukan)) }
                        }
                        Button(
                            onClick = { vm.tandaiTerpilih(HasilCekMutasi.SUDAH_DICEK) },
                            enabled = !sibuk,
                            modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                        ) { Text(stringResource(R.string.cek_mutasi_cocok_n, terpilih.size)) }
                    }
                }
            }
        },
    ) { padding ->
        if (kelompok.isEmpty() && perluTinjau.isEmpty() && selfOrderKedaluwarsa.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(stringResource(R.string.cek_mutasi_judul), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.cek_mutasi_kosong),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (perluTinjau.isNotEmpty()) {
                item(key = "judul-tinjau") {
                    JudulBagianMutasi(stringResource(R.string.tinjau_bayar_judul))
                }
                items(perluTinjau, key = { "tinjau-" + it.id }) { order ->
                    KartuTinjau(
                        order = order,
                        boleh = vm.bolehMenandai,
                        sibuk = sibuk,
                        uangDiterima = { vm.uangDiterima(order.id) },
                        onLanjut = { konfirmasi = AksiTinjau(order.id, lanjut = true) },
                        onKembali = { konfirmasi = AksiTinjau(order.id, lanjut = false) },
                    )
                }
            }
            // Bagian 4: pesanan self-order yang kedaluwarsa sebelum dikonfirmasi (jangan dibuang).
            if (selfOrderKedaluwarsa.isNotEmpty()) {
                item(key = "judul-selforder") { JudulBagianMutasi(stringResource(R.string.so_tinjau_judul)) }
                item(key = "petunjuk-selforder") {
                    Text(stringResource(R.string.so_tinjau_petunjuk), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(selfOrderKedaluwarsa, key = { "so-" + it.id }) { o ->
                    KartuPos(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(o.nomorAntrean ?: "-", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                                Text(RupiahFormatter.format(o.total), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(TanggalFormatter.tanggalJam(o.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { vm.selfOrderTidakAda(o.id) }, enabled = !sibuk, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                                    Text(stringResource(R.string.so_tinjau_tidak_ada))
                                }
                                Button(onClick = { vm.selfOrderUangMasuk(o.id) }, enabled = !sibuk, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                                    Text(stringResource(R.string.so_tinjau_masuk))
                                }
                            }
                        }
                    }
                }
            }
            if (kelompok.isNotEmpty()) {
                item(key = "judul-mutasi") {
                    JudulBagianMutasi(stringResource(R.string.cek_mutasi_judul))
                }
                item(key = "petunjuk-mutasi") {
                    Text(
                        stringResource(R.string.cek_mutasi_petunjuk),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            for (k in kelompok) {
                item(key = "shift-" + (k.shiftId ?: "tanpa")) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (k.shift != null) {
                                stringResource(
                                    R.string.cek_mutasi_shift, k.namaKasir ?: "-", TanggalFormatter.tanggalJam(k.shift.mulai),
                                )
                            } else {
                                stringResource(R.string.cek_mutasi_tanpa_shift)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        if (k.item.any { vm.bolehTandai(it) }) {
                            TextButton(onClick = { vm.pilihSemua(k.item) }, enabled = !sibuk) {
                                Text(stringResource(R.string.cek_mutasi_pilih_semua))
                            }
                        }
                    }
                }
                items(k.item, key = { it.order.id }) { item ->
                    KartuCekMutasi(
                        item = item,
                        boleh = vm.bolehTandai(item),
                        dipilih = item.order.id in terpilih,
                        sibuk = sibuk,
                        muatFoto = vm::muatFoto,
                        onPilih = { vm.pilih(item.order.id, it) },
                    )
                }
            }
        }
    }

    if (butuhPinSelfOrder != null) {
        com.pospintar.app.ui.screens.auth.DialogPersetujuanManager(
            alasan = stringResource(R.string.manual_butuh_manager),
            onDisetujui = vm::pinSelfOrderDisetujui,
            onBatal = vm::pinSelfOrderDibatalkan,
        )
    }

    if (konfirmasiTidakAda) {
        AlertDialog(
            onDismissRequest = { konfirmasiTidakAda = false },
            title = { Text(stringResource(R.string.cek_mutasi_tidak_ditemukan)) },
            text = { Text(stringResource(R.string.cek_mutasi_tidak_ditemukan_konfirmasi, terpilih.size)) },
            confirmButton = {
                Button(onClick = {
                    konfirmasiTidakAda = false
                    vm.tandaiTerpilih(HasilCekMutasi.TIDAK_DITEMUKAN)
                }) { Text(stringResource(R.string.cek_mutasi_ya_konfirmasi)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { konfirmasiTidakAda = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }

    konfirmasi?.let { k ->
        AlertDialog(
            onDismissRequest = { konfirmasi = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.cek_mutasi_konfirmasi_tindakan), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(if (k.lanjut) R.string.tinjau_bayar_lanjutkan else R.string.tinjau_bayar_kembalikan),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            },
            text = {
                Text(stringResource(if (k.lanjut) R.string.tinjau_bayar_konfirmasi_lanjut else R.string.tinjau_bayar_konfirmasi_kembali))
            },
            confirmButton = {
                Button(onClick = {
                    konfirmasi = null
                    if (k.lanjut) vm.lanjutkanPenjualan(k.orderId) else vm.uangDikembalikan(k.orderId)
                }) { Text(stringResource(R.string.cek_mutasi_ya_konfirmasi)) }
            },
            dismissButton = {
                OutlinedButton(onClick = { konfirmasi = null }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

@Composable
private fun KartuTinjau(
    order: Order,
    boleh: Boolean,
    sibuk: Boolean,
    uangDiterima: suspend () -> Long,
    onLanjut: () -> Unit,
    onKembali: () -> Unit,
) {
    val diterima by produceState(0L, order.id, order.updatedAt) { value = uangDiterima() }
    val alasan = when (order.alasanTinjauBayar) {
        AlasanTinjauBayar.STOK_KURANG -> R.string.tinjau_bayar_alasan_stok
        AlasanTinjauBayar.BAHAN_KURANG -> R.string.tinjau_bayar_alasan_bahan
        AlasanTinjauBayar.TANPA_SHIFT -> R.string.tinjau_bayar_alasan_shift
        AlasanTinjauBayar.PEMBAYARAN_GANDA -> R.string.tinjau_bayar_alasan_ganda
        else -> R.string.tinjau_bayar_alasan_lain
    }
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    order.nomorStruk ?: order.label ?: order.id,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                stringResource(R.string.tinjau_bayar_dibayar, RupiahFormatter.format(diterima)),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(TanggalFormatter.tanggalJam(order.updatedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.errorContainer) {
                Text(
                    stringResource(alasan),
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (boleh) {
                // Tombol bertumpuk selebar kartu: teks panjang tetap muat di HP 360 dp.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // "Lanjutkan" hanya untuk penjualan yang belum selesai (bukan pembayaran ganda).
                    if (order.alasanTinjauBayar != AlasanTinjauBayar.PEMBAYARAN_GANDA) {
                        Button(onClick = onLanjut, enabled = !sibuk, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.tinjau_bayar_lanjutkan))
                        }
                    }
                    OutlinedButton(onClick = onKembali, enabled = !sibuk, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.tinjau_bayar_kembalikan))
                    }
                }
            }
        }
    }
}

/** Kartu transaksi menunggu dicocokkan: kotak pilih, nominal, waktu, metode, thumbnail foto bukti. */
@Composable
private fun KartuCekMutasi(
    item: ItemCekMutasi,
    boleh: Boolean,
    dipilih: Boolean,
    sibuk: Boolean,
    muatFoto: suspend (String) -> ImageBitmap?,
    onPilih: (Boolean) -> Unit,
) {
    val order = item.order
    val labelMetode = item.metode.map { m -> labelMetodeSingkat(m) }
    val foto by produceState<ImageBitmap?>(null, order.fotoBuktiPath) { value = order.fotoBuktiPath?.let { muatFoto(it) } }
    KartuPos(
        modifier = Modifier.fillMaxWidth().then(
            if (boleh) Modifier.toggleable(value = dipilih, enabled = !sibuk, role = Role.Checkbox, onValueChange = onPilih) else Modifier,
        ),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (boleh) Checkbox(checked = dipilih, onCheckedChange = null)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    RupiahFormatter.format(order.total),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    listOfNotNull(
                        order.nomorStruk,
                        (order.dikonfirmasiPada ?: order.dibayarPada)?.let { TanggalFormatter.jam(it) },
                        labelMetode.joinToString(" + ").ifEmpty { null },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(
                        stringResource(R.string.cek_mutasi_label),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
            foto?.let {
                Image(
                    it, contentDescription = stringResource(R.string.qris_foto_thumbnail),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)),
                )
            }
        }
    }
}

@Composable
private fun labelMetodeSingkat(m: MetodeBayar): String = stringResource(com.pospintar.app.ui.screens.kasir.metodeLabel(m))

@Composable
private fun JudulBagianMutasi(teks: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            teks,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
