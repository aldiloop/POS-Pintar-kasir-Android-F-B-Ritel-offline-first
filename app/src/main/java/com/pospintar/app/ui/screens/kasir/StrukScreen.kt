package com.pospintar.app.ui.screens.kasir

import com.pospintar.app.util.NomorWhatsApp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.Keputusan
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.ui.screens.LayarMemuat
import com.pospintar.app.ui.screens.auth.DialogPersetujuanManager
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.RiwayatViewModel
import com.pospintar.app.ui.viewmodel.StatusCetak
import com.pospintar.app.ui.viewmodel.StrukViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import kotlinx.coroutines.launch

private enum class AksiTerbatas { VOID, RETUR }

/**
 * Struk dan detail transaksi (T9.4–T9.6, T9A.6, T9A.7): tampil di layar, bagikan teks/gambar,
 * cetak (opsional), void dan retur. Cetak gagal → dialog "Coba Lagi" / "Bagikan Struk" tanpa
 * mengubah transaksi (R42-AC7).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StrukScreen(
    orderId: String,
    salinan: Boolean,
    baru: Boolean,
    onKembali: () -> Unit,
    onTransaksiBaru: () -> Unit,
    vm: StrukViewModel = viewModel(key = "struk-$orderId-$salinan", factory = StrukViewModel.factory(orderId, salinan, baru)),
) {
    val data by vm.data.collectAsStateWithLifecycle()
    val order by vm.order.collectAsStateWithLifecycle()
    val item by vm.item.collectAsStateWithLifecycle()
    val status by vm.statusCetak.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialogVoid by rememberSaveable { mutableStateOf(false) }
    var dialogRetur by rememberSaveable { mutableStateOf(false) }
    var alasanTertunda by remember { mutableStateOf<String?>(null) }
    var qtyTertunda by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var minta by remember { mutableStateOf<AksiTerbatas?>(null) }
    var dialogWa by rememberSaveable { mutableStateOf(false) }
    var waGagal by remember { mutableStateOf(false) }

    val mintaCetak = rememberIzinCetak { ok -> if (ok) vm.cetak() else vm.izinCetakDitolak() }
    val judulBagikan = stringResource(R.string.struk_bagikan)

    fun bagikanTeks() {
        data?.let { BagikanStruk.teks(context, vm.teks(it), judulBagikan) }
    }

    LaunchedEffect(data != null) {
        if (data != null && vm.perluCetakOtomatis()) mintaCetak()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (salinan) R.string.struk_detail_judul else R.string.struk_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        val d = data
        if (d == null) {
            LayarMemuat()
            return@Scaffold
        }
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            pesan?.let { KartuInfo(teksPesan(it), galat = it.galat) }
            Card(Modifier.fillMaxWidth()) {
                Text(
                    vm.teks(d),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState()),
                )
            }
            // Tombol utama selalu tampil (baru maupun salinan): kembali ke kasir untuk
            // transaksi berikutnya tanpa harus menekan panah kembali di atas.
            Button(onClick = onTransaksiBaru, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(stringResource(R.string.struk_transaksi_baru))
            }
            // Kirim struk ke WhatsApp tanpa menyimpan nomor (R46-AC4).
            FilledTonalButton(onClick = { dialogWa = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.struk_kirim_wa))
            }
            if (waGagal) Text(stringResource(R.string.wa_tidak_terpasang), color = MaterialTheme.colorScheme.error)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = ::bagikanTeks, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.struk_bagikan_teks))
                }
                OutlinedButton(
                    onClick = { scope.launch { BagikanStruk.gambar(context, vm.baris(d), d.nomorStruk, judulBagikan) } },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.struk_bagikan_gambar)) }
                OutlinedButton(
                    onClick = mintaCetak,
                    enabled = status != StatusCetak.Mencetak,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(if (salinan) R.string.struk_cetak_ulang else R.string.struk_cetak)) }
            }
            if (status == StatusCetak.Mencetak) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(Modifier.padding(4.dp))
                    Text(stringResource(R.string.cetak_mencetak))
                }
            }
            if (status == StatusCetak.Berhasil) Text(stringResource(R.string.cetak_berhasil))

            if (order?.status == StatusOrder.PAID) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { dialogRetur = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.retur_judul))
                    }
                    OutlinedButton(onClick = { dialogVoid = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.void_judul), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    (status as? StatusCetak.Gagal)?.let { g ->
        AlertDialog(
            onDismissRequest = vm::tutupStatusCetak,
            title = { Text(stringResource(R.string.cetak_gagal_judul)) },
            text = { Text(teksPesan(g.pesan)) },
            confirmButton = {
                TextButton(onClick = { vm.tutupStatusCetak(); mintaCetak() }) { Text(stringResource(R.string.coba_lagi)) }
            },
            dismissButton = {
                TextButton(onClick = { vm.tutupStatusCetak(); bagikanTeks() }) { Text(stringResource(R.string.struk_bagikan)) }
            },
        )
    }

    if (dialogWa) {
        data?.let { d ->
            DialogKirimWa(
                onTeks = { nomor ->
                    dialogWa = false
                    waGagal = !BagikanStruk.whatsappTeks(context, nomor, NomorWhatsApp.teksStruk(vm.teks(d)))
                },
                onGambar = { nomor ->
                    dialogWa = false
                    scope.launch { waGagal = !BagikanStruk.whatsappGambar(context, nomor, vm.baris(d), d.nomorStruk) }
                },
                onBatal = { dialogWa = false },
            )
        }
    }

    if (dialogVoid) {
        DialogAlasan(
            judul = stringResource(R.string.void_judul),
            pesan = stringResource(R.string.void_pesan),
            onKonfirmasi = { alasan ->
                dialogVoid = false
                if (vm.keputusanVoidRetur() == Keputusan.DIIZINKAN) vm.void(alasan, null)
                else { alasanTertunda = alasan; minta = AksiTerbatas.VOID }
            },
            onBatal = { dialogVoid = false },
        )
    }

    if (dialogRetur) {
        DialogRetur(
            item = item,
            onKonfirmasi = { qty, alasan ->
                dialogRetur = false
                if (vm.keputusanVoidRetur() == Keputusan.DIIZINKAN) vm.retur(qty, alasan, null)
                else { qtyTertunda = qty; alasanTertunda = alasan; minta = AksiTerbatas.RETUR }
            },
            onBatal = { dialogRetur = false },
        )
    }

    minta?.let { aksi ->
        // Kasir: persetujuan PIN Manager/Owner (T5.7, R9-AC6, R25-AC2).
        DialogPersetujuanManager(
            alasan = stringResource(if (aksi == AksiTerbatas.VOID) R.string.void_butuh_manager else R.string.retur_butuh_manager),
            onDisetujui = { penyetuju ->
                val alasan = alasanTertunda.orEmpty()
                if (aksi == AksiTerbatas.VOID) vm.void(alasan, penyetuju.id) else vm.retur(qtyTertunda, alasan, penyetuju.id)
                minta = null
            },
            onBatal = { minta = null },
        )
    }
}

@Composable
private fun DialogAlasan(judul: String, pesan: String, onKonfirmasi: (String) -> Unit, onBatal: () -> Unit) {
    var alasan by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pesan)
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it.take(120) },
                    label = { Text(stringResource(R.string.alasan)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onKonfirmasi(alasan.trim()) }, enabled = alasan.isNotBlank()) {
                Text(judul, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) } },
    )
}

/** Pilih qty retur per item (≤ qty − qtyRetur) dan alasan (T9.6). */
@Composable
private fun DialogRetur(item: List<OrderItem>, onKonfirmasi: (Map<String, Int>, String) -> Unit, onBatal: () -> Unit) {
    val qty = remember { mutableStateMapOf<String, Int>() }
    var alasan by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.retur_judul)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in item) {
                    val sisa = i.qty - i.qtyRetur
                    val q = qty[i.id] ?: 0
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(i.namaSnapshot, style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(R.string.retur_sisa, sisa), style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { qty[i.id] = (q - 1).coerceAtLeast(0) }, enabled = q > 0) {
                            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.keranjang_kurangi))
                        }
                        Text(q.toString())
                        IconButton(onClick = { qty[i.id] = (q + 1).coerceAtMost(sisa) }, enabled = q < sisa) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.keranjang_tambah))
                        }
                    }
                }
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it.take(120) },
                    label = { Text(stringResource(R.string.alasan)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onKonfirmasi(qty.filterValues { it > 0 }, alasan.trim()) },
                enabled = alasan.isNotBlank() && qty.values.any { it > 0 },
            ) { Text(stringResource(R.string.retur_judul)) }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) } },
    )
}

/** Riwayat transaksi (T9A.7): buka struk untuk cetak ulang (SALINAN), void, atau retur. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiwayatScreen(
    onKembali: () -> Unit,
    onBuka: (orderId: String) -> Unit,
    vm: RiwayatViewModel = viewModel(factory = RiwayatViewModel.Factory),
) {
    val daftar by vm.riwayat.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.riwayat_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        if (daftar.isEmpty()) {
            Text(stringResource(R.string.riwayat_kosong), modifier = Modifier.padding(padding).padding(24.dp))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(daftar, key = { it.id }) { o ->
                Card(Modifier.fillMaxWidth().clickable { onBuka(o.id) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(o.nomorStruk.orEmpty(), style = MaterialTheme.typography.titleSmall)
                            Text(TanggalFormatter.tanggalJam(o.dibayarPada ?: o.updatedAt), style = MaterialTheme.typography.bodySmall)
                            if (o.status == StatusOrder.VOID) {
                                Text(stringResource(R.string.riwayat_void), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Text(RupiahFormatter.format(o.total), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

/**
 * Nomor HP opsional untuk kirim struk via WhatsApp (R46-AC4). "08…" otomatis jadi "628…".
 * Nomor hanya dipakai membuka chat; tidak disimpan ke kontak maupun database.
 */
@Composable
private fun DialogKirimWa(onTeks: (String?) -> Unit, onGambar: (String?) -> Unit, onBatal: () -> Unit) {
    var nomor by remember { mutableStateOf("") }
    val hasil = NomorWhatsApp.normalisasi(nomor)
    val tujuan = (hasil as? NomorWhatsApp.Hasil.Valid)?.nomor
    val bolehKirim = hasil !is NomorWhatsApp.Hasil.TidakValid
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.struk_kirim_wa)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nomor,
                    onValueChange = { v -> nomor = v.filter { it.isDigit() || it in " -+" }.take(20) },
                    label = { Text(stringResource(R.string.wa_nomor_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    when (hasil) {
                        NomorWhatsApp.Hasil.Kosong -> stringResource(R.string.wa_tanpa_nomor)
                        is NomorWhatsApp.Hasil.Valid -> stringResource(R.string.wa_tujuan, "+" + hasil.nomor)
                        NomorWhatsApp.Hasil.TidakValid -> stringResource(R.string.wa_nomor_tidak_valid)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bolehKirim) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
                Text(stringResource(R.string.wa_tidak_disimpan), style = MaterialTheme.typography.bodySmall)
                Button(onClick = { onTeks(tujuan) }, enabled = bolehKirim, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.wa_kirim_teks))
                }
                OutlinedButton(onClick = { onGambar(tujuan) }, enabled = bolehKirim, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.wa_kirim_gambar))
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) } },
    )
}
