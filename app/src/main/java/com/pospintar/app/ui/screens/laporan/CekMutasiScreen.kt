package com.pospintar.app.ui.screens.laporan

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.data.Order
import com.pospintar.app.data.repository.AlasanTinjauBayar
import com.pospintar.app.ui.screens.auth.teksPesan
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
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                Text(stringResource(R.string.cek_mutasi_kosong))
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (perluTinjau.isNotEmpty()) {
                item(key = "judul-tinjau") {
                    Text(stringResource(R.string.tinjau_bayar_judul), style = MaterialTheme.typography.titleMedium)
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
            if (daftar.isNotEmpty() && perluTinjau.isNotEmpty()) {
                item(key = "judul-mutasi") {
                    Text(stringResource(R.string.cek_mutasi_judul), style = MaterialTheme.typography.titleMedium)
                }
            }
            items(daftar, key = { it.id }) { order ->
                KartuPos(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(order.nomorStruk ?: order.id, style = MaterialTheme.typography.titleMedium)
                        Text(RupiahFormatter.format(order.total), style = MaterialTheme.typography.bodyMedium)
                        order.dibayarPada?.let {
                            Text(TanggalFormatter.tanggalJam(it), style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            stringResource(R.string.cek_mutasi_label),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        if (vm.bolehMenandai) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { vm.tandai(order.id, HasilCekMutasi.SUDAH_DICEK) }) {
                                    Text(stringResource(R.string.cek_mutasi_sudah_dicek))
                                }
                                OutlinedButton(onClick = { vm.tandai(order.id, HasilCekMutasi.TIDAK_DITEMUKAN) }) {
                                    Text(stringResource(R.string.cek_mutasi_tidak_ditemukan))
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
                Text(stringResource(if (k.lanjut) R.string.tinjau_bayar_lanjutkan else R.string.tinjau_bayar_kembalikan))
            },
            text = {
                Text(stringResource(if (k.lanjut) R.string.tinjau_bayar_konfirmasi_lanjut else R.string.tinjau_bayar_konfirmasi_kembali))
            },
            confirmButton = {
                TextButton(onClick = {
                    konfirmasi = null
                    if (k.lanjut) vm.lanjutkanPenjualan(k.orderId) else vm.uangDikembalikan(k.orderId)
                }) { Text(stringResource(R.string.ya)) }
            },
            dismissButton = {
                TextButton(onClick = { konfirmasi = null }) { Text(stringResource(R.string.batal)) }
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
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(order.nomorStruk ?: order.label ?: order.id, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.tinjau_bayar_dibayar, RupiahFormatter.format(diterima)), style = MaterialTheme.typography.bodyMedium)
            Text(TanggalFormatter.tanggalJam(order.updatedAt), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(alasan), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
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
