package com.pospintar.app.ui.screens.selforder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.selforder.AturanSelfOrder
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.screens.auth.DialogPersetujuanManager
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.PesananMenunggu
import com.pospintar.app.ui.viewmodel.PesananSelfOrderViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter

/**
 * Kasir → Pesanan self-order (bagian 4): pesanan dari tablet yang menunggu konfirmasi, terlama
 * dulu. Kasir menekan "Sudah masuk" setelah melihat notifikasi/mutasi → PAID, tiket dapur.
 * Pesanan bernominal sama ditandai agar kasir mencocokkan dengan jam/nomor antrean.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PesananSelfOrderScreen(
    onKembali: () -> Unit,
    vm: PesananSelfOrderViewModel = viewModel(factory = PesananSelfOrderViewModel.Factory),
) {
    val pesanan by vm.pesanan.collectAsStateWithLifecycle()
    val sekarang by vm.sekarang.collectAsStateWithLifecycle()
    val sibuk by vm.sibuk.collectAsStateWithLifecycle()
    val butuhPin by vm.butuhPin.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val teks = pesan?.let { teksPesan(it) }
    LaunchedEffect(pesan) {
        teks?.let {
            snackbar.showSnackbar(it)
            vm.pesanDitampilkan()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.so_kasir_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (pesanan.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.so_kasir_kosong), style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).batasLebarKonten(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "petunjuk") {
                Text(stringResource(R.string.so_kasir_petunjuk), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(pesanan, key = { it.order.id }) { p ->
                KartuPesanan(p, sekarang, sibuk == p.order.id, sibuk != null, vm::item) { vm.sudahMasuk(p.order.id) }
            }
        }
    }
    if (butuhPin != null) {
        DialogPersetujuanManager(
            alasan = stringResource(R.string.manual_butuh_manager),
            onDisetujui = vm::pinDisetujui,
            onBatal = vm::pinDibatalkan,
        )
    }
}

@Composable
private fun KartuPesanan(
    p: PesananMenunggu,
    sekarang: Long,
    diproses: Boolean,
    adaProses: Boolean,
    muatItem: suspend (String) -> List<OrderItem>,
    onSudahMasuk: () -> Unit,
) {
    val o = p.order
    val item by produceState(emptyList<OrderItem>(), o.id, o.updatedAt) { value = muatItem(o.id) }
    val sisa = AturanSelfOrder.sisaMs(o, sekarang)
    KartuPos(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    o.nomorAntrean ?: "-",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                )
                Text(RupiahFormatter.format(o.total), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                stringResource(
                    R.string.so_kasir_info, TanggalFormatter.jam(o.createdAt),
                    stringResource(if (o.status == StatusOrder.AWAITING_CASHIER_CONFIRM) R.string.so_status_sudah_bayar else R.string.so_status_menunggu_bayar),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.so_sisa_waktu, sisa / 60_000, (sisa / 1_000) % 60),
                style = MaterialTheme.typography.bodySmall,
                color = if (sisa < 60_000) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (p.nominalKembar) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(stringResource(R.string.so_nominal_kembar), color = MaterialTheme.colorScheme.onTertiaryContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (item.isNotEmpty()) {
                Text(
                    item.joinToString(", ") { "${it.qty}× ${it.namaSnapshot}" },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onSudahMasuk, enabled = !adaProses, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                if (diproses) CircularProgressIndicator(Modifier.padding(4.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.so_sudah_masuk))
            }
        }
    }
}
