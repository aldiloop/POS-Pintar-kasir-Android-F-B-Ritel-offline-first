package com.pospintar.app.ui.screens.laporan

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import com.pospintar.app.ui.theme.GayaUang
import com.pospintar.app.ui.viewmodel.CekMutasiViewModel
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
    val daftar by vm.daftar.collectAsStateWithLifecycle()
    val perluTinjau by vm.perluTinjau.collectAsStateWithLifecycle()
    val sibuk by vm.sibuk.collectAsStateWithLifecycle()
    var konfirmasi by remember { mutableStateOf<AksiTinjau?>(null) }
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
    ) { padding ->
        if (daftar.isEmpty() && perluTinjau.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Stitch terbaru: state kosong polos tanpa kotak dan tanpa judul ganda.
                Column(
                    Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(R.string.cek_mutasi_kosong),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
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
            if (tampilkanJudulMutasi(adaTinjau = perluTinjau.isNotEmpty(), adaMutasi = daftar.isNotEmpty())) {
                item(key = "judul-mutasi") {
                    JudulBagianMutasi(stringResource(R.string.cek_mutasi_judul))
                }
            }
            items(daftar, key = { it.id }) { order ->
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Stitch terbaru: nomor + jam kiri, nominal rata kanan tabular.
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(order.nomorStruk ?: order.id, style = MaterialTheme.typography.titleMedium)
                                order.dibayarPada?.let {
                                    Text(
                                        TanggalFormatter.tanggalJam(it),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                RupiahFormatter.format(order.total),
                                style = GayaUang.nominal,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            stringResource(R.string.cek_mutasi_label),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        if (vm.bolehMenandai) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { vm.tandai(order.id, HasilCekMutasi.TIDAK_DITEMUKAN) },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(stringResource(R.string.cek_mutasi_tidak_ditemukan), textAlign = TextAlign.Center)
                                }
                                FilledTonalButton(
                                    onClick = { vm.tandai(order.id, HasilCekMutasi.SUDAH_DICEK) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(stringResource(R.string.cek_mutasi_sudah_dicek), textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }
                }
            }
        }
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
            Text(TanggalFormatter.tanggalJam(order.updatedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(R.string.tinjau_bayar_dibayar, RupiahFormatter.format(diterima)),
                style = GayaUang.nominal,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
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

/** Judul bagian Stitch terbaru: label abu polos, pengelompokan dengan jarak (bukan kotak hijau). */
@Composable
private fun JudulBagianMutasi(teks: String) {
    Text(
        teks,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Judul "Perlu Cek Mutasi" hanya perlu bila daftar tinjauan juga tampil (top bar sudah berjudul sama). */
internal fun tampilkanJudulMutasi(adaTinjau: Boolean, adaMutasi: Boolean): Boolean = adaTinjau && adaMutasi
