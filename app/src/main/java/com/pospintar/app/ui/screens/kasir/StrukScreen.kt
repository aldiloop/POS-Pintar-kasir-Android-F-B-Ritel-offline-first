package com.pospintar.app.ui.screens.kasir

import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.vector.ImageVector
import com.pospintar.app.ui.theme.GayaUang
import com.pospintar.app.ui.theme.LocalWarnaPos
import com.pospintar.app.ui.screens.KartuPosDefaults
import com.pospintar.app.ui.screens.ChipPilihan
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Box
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
import com.pospintar.app.ui.adaptif.DaftarDetail
import com.pospintar.app.ui.adaptif.DetailKosong
import com.pospintar.app.ui.adaptif.LocalUkuranLayar
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.data.Keputusan
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.RefundManual
import com.pospintar.app.data.StatusOrder
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.pospintar.app.ui.screens.BadgeStatus
import com.pospintar.app.printer.AlasanGagalCetak
import com.pospintar.app.ui.screens.LayarMemuat
import com.pospintar.app.ui.screens.auth.DialogPersetujuanManager
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.RiwayatViewModel
import com.pospintar.app.ui.viewmodel.StatusCetak
import com.pospintar.app.ui.viewmodel.StrukViewModel
import com.pospintar.app.util.RupiahFormatter
import androidx.compose.ui.text.style.TextAlign
import com.pospintar.app.util.TanggalFormatter
import kotlinx.coroutines.launch

private enum class AksiTerbatas { VOID, RETUR, TUKAR }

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
    /** true = panel detail di Riwayat tablet (R50-AC4): tanpa tombol kembali, lebar mengikuti panel. */
    tertanam: Boolean = false,
    onAturPrinter: () -> Unit,
    vm: StrukViewModel = viewModel(key = "struk-$orderId-$salinan", factory = StrukViewModel.factory(orderId, salinan, baru)),
) {
    val data by vm.data.collectAsStateWithLifecycle()
    val logs by vm.auditOrder.collectAsStateWithLifecycle()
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
    val mode by vm.mode.collectAsStateWithLifecycle()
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
                    if (!tertanam) {
                        IconButton(onClick = onKembali) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                        }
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
        Column(Modifier.padding(padding).fillMaxSize().batasLebarKonten()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            pesan?.let { KartuInfo(teksPesan(it), galat = it.galat) }
            val wp = LocalWarnaPos.current
            val o = order
            if (o != null) {
                val nonTunai = RefundManual.totalNonTunai(logs)
                if (o.status == StatusOrder.PAID || nonTunai > 0) {
                    KartuPos(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (o.status == StatusOrder.PAID) {
                                if (o.perluCekMutasi) {
                                    BadgeStatus(
                                        stringResource(R.string.status_belum_terverifikasi),
                                        warnaTeks = wp.peringatan,
                                        warnaWadah = wp.peringatanWadah,
                                        ikon = Icons.Filled.Warning,
                                    )
                                    Text(
                                        stringResource(R.string.status_belum_terverifikasi_info),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    BadgeStatus(
                                        stringResource(R.string.status_lunas_terverifikasi),
                                        warnaTeks = wp.sukses,
                                        warnaWadah = wp.suksesWadah,
                                        ikon = Icons.Filled.CheckCircle,
                                    )
                                }
                            }
                            if (nonTunai > 0) {
                                if (RefundManual.terverifikasi(logs)) {
                                    BadgeStatus(
                                        stringResource(R.string.status_refund_terverifikasi),
                                        warnaTeks = wp.sukses,
                                        warnaWadah = wp.suksesWadah,
                                        ikon = Icons.Filled.CheckCircle,
                                    )
                                } else {
                                    BadgeStatus(
                                        stringResource(R.string.status_refund_manual),
                                        warnaTeks = wp.peringatan,
                                        warnaWadah = wp.peringatanWadah,
                                        ikon = Icons.Filled.Warning,
                                    )
                                    Text(
                                        stringResource(R.string.status_refund_manual_info, RupiahFormatter.format(nonTunai)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (vm.bolehTandaiRefund()) {
                                        OutlinedButton(
                                            onClick = vm::tandaiRefundTerverifikasi,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                        ) { Text(stringResource(R.string.refund_tandai_selesai)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // Kepala sukses hanya untuk transaksi yang baru selesai (bukan salinan/riwayat).
            if (baru && !salinan && !d.dibatalkan) {
                val belumVerifikasi = order?.perluCekMutasi == true
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        if (belumVerifikasi) Icons.Filled.Schedule else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = if (belumVerifikasi) LocalWarnaPos.current.peringatan else LocalWarnaPos.current.sukses,
                    )
                    Text(
                        stringResource(if (belumVerifikasi) R.string.status_belum_terverifikasi else R.string.struk_berhasil),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (belumVerifikasi) {
                        Text(
                            stringResource(R.string.status_belum_terverifikasi_info),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Text(RupiahFormatter.format(d.total), style = GayaUang.totalBesar, color = MaterialTheme.colorScheme.primary)
                    if (d.kembalian > 0) {
                        Text(
                            stringResource(R.string.struk_kembalian_info, RupiahFormatter.format(d.kembalian)),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            KartuPos(Modifier.fillMaxWidth()) {
                // Struk di tengah kartu: di panel/tablet lebar kartu jauh di atas 32 kolom struk.
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Text(
                        vm.teks(d),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState()),
                    )
                }
            }
            // Aksi struk dalam grid 2 kolom berukuran sama (tidak lagi bertumpuk beda lebar).
            val cetakAktif = status != StatusCetak.Mencetak
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TombolAksiStruk(
                    Icons.Filled.Print,
                    stringResource(if (salinan) R.string.struk_cetak_ulang else R.string.struk_cetak),
                    onClick = mintaCetak,
                    enabled = cetakAktif,
                )
                // Kirim struk ke WhatsApp tanpa menyimpan nomor (R46-AC4).
                TombolAksiStruk(Icons.AutoMirrored.Filled.Send, stringResource(R.string.struk_kirim_wa), onClick = { dialogWa = true })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TombolAksiStruk(Icons.Filled.Share, stringResource(R.string.struk_bagikan_teks), onClick = ::bagikanTeks)
                TombolAksiStruk(
                    Icons.Filled.Image,
                    stringResource(R.string.struk_bagikan_gambar),
                    onClick = { scope.launch { BagikanStruk.gambar(context, vm.baris(d), d.nomorStruk, judulBagikan) } },
                )
            }
            if (waGagal) Text(stringResource(R.string.wa_tidak_terpasang), color = MaterialTheme.colorScheme.error)
            // Tiket dapur tanpa harga (R48-AC1): hanya mode Kafe/Resto.
            if (mode == com.pospintar.app.data.ModeUsaha.FNB) {
                OutlinedButton(onClick = vm::cetakTiketDapur, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.tiket_dapur_cetak))
                }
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
        // Tombol utama selalu tampil (baru maupun salinan) di bilah bawah: kembali ke kasir
        // untuk transaksi berikutnya tanpa menggulir atau menekan panah kembali.
        Surface(color = LocalWarnaPos.current.kartu, shadowElevation = 8.dp) {
            Button(
                onClick = onTransaksiBaru,
                modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.struk_transaksi_baru))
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
                // Belum ada printer: "Coba Lagi" pasti gagal lagi, jadi tawarkan Pilih Printer
                // (Owner/Manager). Kasir tetap melihat "Coba Lagi" + pesan agar minta atasan.
                if (g.alasan == AlasanGagalCetak.BELUM_DIPILIH && vm.bolehAturPrinter()) {
                    TextButton(onClick = { vm.tutupStatusCetak(); onAturPrinter() }) {
                        Text(stringResource(R.string.printer_pilih))
                    }
                } else {
                    TextButton(onClick = { vm.tutupStatusCetak(); mintaCetak() }) { Text(stringResource(R.string.coba_lagi)) }
                }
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
        val nomorVoid = order?.nomorStruk.orEmpty()
        val totalVoid = data?.total ?: order?.total ?: 0L
        DialogAlasan(
            judul = stringResource(R.string.void_judul),
            pesan = stringResource(R.string.void_pesan_spesifik, nomorVoid, RupiahFormatter.format(totalVoid)),
            onKonfirmasi = { alasan ->
                dialogVoid = false
                if (vm.keputusanVoidRetur() == Keputusan.DIIZINKAN) vm.void(alasan, null)
                else { alasanTertunda = alasan; minta = AksiTerbatas.VOID }
            },
            onBatal = { dialogVoid = false },
        )
    }

    if (dialogRetur) {
        SheetRetur(
            item = item,
            perkiraan = vm::perkiraanRetur,
            onKonfirmasi = { qty, alasan, tukar ->
                dialogRetur = false
                // Retur/tukar wajib PIN Pemilik bila pelaku bukan Pemilik (R48-AC4).
                when {
                    !vm.pemilik() -> { qtyTertunda = qty; alasanTertunda = alasan; minta = if (tukar) AksiTerbatas.TUKAR else AksiTerbatas.RETUR }
                    tukar -> vm.tukar(qty, alasan, null)
                    else -> vm.retur(qty, alasan, null)
                }
            },
            onBatal = { dialogRetur = false },
        )
    }

    minta?.let { aksi ->
        // Void: PIN Manager/Owner (T5.7, R25-AC2). Retur/tukar: PIN Pemilik (R48-AC4), dicek ulang di repository.
        DialogPersetujuanManager(
            alasan = stringResource(if (aksi == AksiTerbatas.VOID) R.string.void_butuh_manager else R.string.retur_butuh_pemilik),
            onDisetujui = { penyetuju ->
                val alasan = alasanTertunda.orEmpty()
                when (aksi) {
                    AksiTerbatas.VOID -> vm.void(alasan, penyetuju.id)
                    AksiTerbatas.RETUR -> vm.retur(qtyTertunda, alasan, penyetuju.id)
                    AksiTerbatas.TUKAR -> vm.tukar(qtyTertunda, alasan, penyetuju.id)
                }
                minta = null
            },
            onBatal = { minta = null },
        )
    }
}

@Composable
private fun DialogAlasan(judul: String, pesan: String, onKonfirmasi: (String) -> Unit, onBatal: () -> Unit) {
    var alasan by rememberSaveable { mutableStateOf("") }
    val fokus = remember { FocusRequester() }
    LaunchedEffect(Unit) { fokus.requestFocus() }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(judul, color = MaterialTheme.colorScheme.error) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pesan)
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it.take(120) },
                    label = { Text(stringResource(R.string.alasan)) },
                    modifier = Modifier.fillMaxWidth().focusRequester(fokus),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onKonfirmasi(alasan.trim()) }, enabled = alasan.isNotBlank()) {
                Text(stringResource(R.string.lanjut), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onBatal, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.batal))
            }
        },
    )
}

/** Pilih qty retur per item (≤ qty − qtyRetur) dan alasan (T9.6). */
/** Alasan retur cepat (R48-AC4); "Lainnya" membuka isian bebas. */
private val ALASAN_RETUR = listOf(
    R.string.retur_alasan_rusak, R.string.retur_alasan_salah, R.string.retur_alasan_kedaluwarsa, R.string.retur_alasan_batal,
)

/**
 * Bottom sheet retur / tukar barang (R48-AC4): pilih qty per item (sebagian atau "Semua"),
 * alasan, dan jenis: uang kembali (stok kembali, kas keluar) atau tukar barang sejenis.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SheetRetur(
    item: List<OrderItem>,
    perkiraan: (Map<String, Int>) -> Long,
    onKonfirmasi: (Map<String, Int>, String, tukar: Boolean) -> Unit,
    onBatal: () -> Unit,
) {
    val qty = remember { mutableStateMapOf<String, Int>() }
    var alasanPilih by rememberSaveable { mutableStateOf<Int?>(null) }
    var alasanLain by rememberSaveable { mutableStateOf("") }
    var tukar by rememberSaveable { mutableStateOf(false) }
    val alasanTeks = alasanPilih?.let { stringResource(it) } ?: alasanLain.trim()
    val terpilih = qty.filterValues { it > 0 }
    ModalBottomSheet(onDismissRequest = onBatal) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.retur_judul), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipPilihan(selected = !tukar, onClick = { tukar = false }, label = { Text(stringResource(R.string.retur_mode_uang)) })
                ChipPilihan(selected = tukar, onClick = { tukar = true }, label = { Text(stringResource(R.string.retur_mode_tukar)) })
            }
            Text(
                stringResource(if (tukar) R.string.retur_mode_tukar_ket else R.string.retur_mode_uang_ket),
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(onClick = { item.forEach { i -> qty[i.id] = i.qty - i.qtyRetur } }) { Text(stringResource(R.string.retur_semua)) }
            for (i in item) {
                val sisa = i.qty - i.qtyRetur
                if (sisa <= 0) continue
                val q = qty[i.id] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(i.namaSnapshot, style = MaterialTheme.typography.bodyMedium)
                        i.modifierTeks?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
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
            Text(stringResource(R.string.alasan), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ALASAN_RETUR.forEach { a ->
                    ChipPilihan(selected = alasanPilih == a, onClick = { alasanPilih = a }, label = { Text(stringResource(a)) })
                }
                ChipPilihan(selected = alasanPilih == null, onClick = { alasanPilih = null }, label = { Text(stringResource(R.string.retur_alasan_lain)) })
            }
            if (alasanPilih == null) {
                OutlinedTextField(
                    value = alasanLain,
                    onValueChange = { alasanLain = it.take(120) },
                    label = { Text(stringResource(R.string.alasan)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!tukar && terpilih.isNotEmpty()) {
                Text(
                    stringResource(R.string.retur_perkiraan, RupiahFormatter.format(perkiraan(terpilih))),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            Text(stringResource(R.string.retur_butuh_pemilik_ket), style = MaterialTheme.typography.bodySmall)
            if (!tukar) {
                Text(
                    stringResource(R.string.retur_manual_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalWarnaPos.current.peringatan,
                )
            }
            Button(
                onClick = { onKonfirmasi(terpilih, alasanTeks, tukar) },
                enabled = alasanTeks.isNotBlank() && terpilih.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text(stringResource(if (tukar) R.string.retur_simpan_tukar else R.string.retur_simpan_uang)) }
        }
    }
}

/**
 * Riwayat transaksi (T9A.7): buka struk untuk cetak ulang (SALINAN), void, atau retur.
 * Tablet landscape (R50-AC4): daftar di kiri, struk terpilih di kanan (layar & ViewModel struk
 * yang sama, [StrukScreen] dengan `tertanam = true`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiwayatScreen(
    onKembali: () -> Unit,
    onBuka: (orderId: String) -> Unit,
    onTransaksiBaru: () -> Unit = onKembali,
    /** Dialog gagal cetak di struk panel kanan (tablet) → Pengaturan → Printer. */
    onAturPrinter: () -> Unit = {},
    vm: RiwayatViewModel = viewModel(factory = RiwayatViewModel.Factory),
) {
    val daftar by vm.riwayat.collectAsStateWithLifecycle()
    val duaPanel = LocalUkuranLayar.current.duaPanel
    var terpilih by rememberSaveable { mutableStateOf<String?>(null) }
    val isiDaftar: @Composable (Modifier) -> Unit = { m ->
        Scaffold(
            modifier = m,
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
            } else {
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(daftar, key = { it.id }) { o ->
                        val dipilih = duaPanel && o.id == terpilih
                        KartuPos(
                            Modifier.fillMaxWidth().clickable { if (duaPanel) terpilih = o.id else onBuka(o.id) },
                            colors = if (dipilih) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                            else KartuPosDefaults.warna(),
                        ) {
                            // Stitch terbaru Riwayat: nomor + badge status, waktu di bawah, total rata kanan, chevron.
                            val label = labelRiwayat(o.status)
                            Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            o.nomorStruk.orEmpty(),
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (label != LabelRiwayat.LAIN) BadgeRiwayat(label)
                                        if (o.perluCekMutasi) {
                                            val wp = LocalWarnaPos.current
                                            Surface(shape = RoundedCornerShape(12.dp), color = wp.peringatanWadah) {
                                                Row(
                                                    Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(12.dp), tint = wp.peringatan)
                                                    Text(
                                                        stringResource(R.string.status_belum_terverifikasi),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = wp.peringatan,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        TanggalFormatter.tanggalJam(o.dibayarPada ?: o.updatedAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    RupiahFormatter.format(o.total),
                                    style = GayaUang.nominal,
                                    color = if (label == LabelRiwayat.DIBATALKAN) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                                if (!duaPanel) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (!duaPanel) {
        isiDaftar(Modifier.fillMaxSize())
        return
    }
    DaftarDetail(
        daftar = isiDaftar,
        detail = { m ->
            val id = terpilih?.takeIf { t -> daftar.any { it.id == t } }
            if (id == null) {
                DetailKosong(stringResource(R.string.riwayat_pilih), m)
            } else {
                // key: tiap struk punya state layar sendiri (dialog retur/void, status cetak).
                androidx.compose.runtime.key(id) {
                    Box(m) {
                        StrukScreen(
                            orderId = id,
                            salinan = true,
                            baru = false,
                            onKembali = { terpilih = null },
                            onTransaksiBaru = onTransaksiBaru,
                            onAturPrinter = onAturPrinter,
                            tertanam = true,
                        )
                    }
                }
            }
        },
    )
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

/** Badge status baris Riwayat (Stitch terbaru): Lunas hijau, Dibatalkan merah. */
internal enum class LabelRiwayat { LUNAS, DIBATALKAN, LAIN }

internal fun labelRiwayat(status: StatusOrder): LabelRiwayat = when (status) {
    StatusOrder.PAID -> LabelRiwayat.LUNAS
    StatusOrder.VOID -> LabelRiwayat.DIBATALKAN
    else -> LabelRiwayat.LAIN
}

@Composable
private fun BadgeRiwayat(label: LabelRiwayat) {
    val batal = label == LabelRiwayat.DIBATALKAN
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
        color = if (batal) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            stringResource(if (batal) R.string.riwayat_void else R.string.riwayat_lunas),
            style = MaterialTheme.typography.labelSmall,
            color = if (batal) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** Tombol aksi struk berukuran sama (min 48 dp) untuk grid 2 kolom. */
@Composable
private fun RowScope.TombolAksiStruk(ikon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
    ) {
        Icon(ikon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(label, maxLines = 2)
    }
}
