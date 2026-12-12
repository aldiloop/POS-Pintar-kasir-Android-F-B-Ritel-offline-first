package com.pospintar.app.ui.screens.toko

import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPosDefaults
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.adaptif.AdaptiveSheetOrDialog
import com.pospintar.app.ui.adaptif.DaftarDetail
import com.pospintar.app.ui.adaptif.DetailKosong
import com.pospintar.app.ui.adaptif.LocalUkuranLayar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.saveable.rememberSaveable
import com.pospintar.app.data.dao.BarisPiutang
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.screens.kasir.BagikanStruk
import com.pospintar.app.ui.viewmodel.PiutangViewModel
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import kotlinx.coroutines.launch

/**
 * Kelola → Piutang (R47-AC1): total "Uang di Luar", daftar kasbon urut jatuh tempo,
 * cicilan lewat bottom sheet, dan "Tagih via WA" 1 ketukan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PiutangScreen(onKembali: () -> Unit, vm: PiutangViewModel = viewModel(factory = PiutangViewModel.Factory)) {
    val daftar by vm.daftar.collectAsStateWithLifecycle()
    val total by vm.total.collectAsStateWithLifecycle()
    val aktif by vm.aktif.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var cicil by remember { mutableStateOf<BarisPiutang?>(null) }
    val teksSnack = pesan?.let { teksPesan(it) }
    val teksWaGagal = stringResource(R.string.wa_tidak_terpasang)
    LaunchedEffect(pesan) {
        teksSnack?.let { snackbar.showSnackbar(it); vm.pesanDitampilkan() }
    }

    val duaPanel = LocalUkuranLayar.current.duaPanel
    // Tablet landscape (R50-AC4): kasbon terpilih (id) tampil di panel kanan; HP memakai sheet.
    var terpilihId by rememberSaveable { mutableStateOf<String?>(null) }
    val tagih: (BarisPiutang) -> Unit = { b ->
        scope.launch {
            val t = vm.tagihan(b)
            if (!BagikanStruk.whatsappTeks(context, t.nomor, t.teks)) snackbar.showSnackbar(teksWaGagal)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.piutang_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val isiDaftar: @Composable (Modifier) -> Unit = { m ->
            Column(m) {
                KartuPos(
                    Modifier.fillMaxWidth().padding(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.piutang_uang_di_luar),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            RupiahFormatter.format(total),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                TabRow(selectedTabIndex = if (aktif) 0 else 1) {
                    Tab(selected = aktif, onClick = { vm.pilihTab(true) }, text = { Text(stringResource(R.string.piutang_tab_aktif)) })
                    Tab(selected = !aktif, onClick = { vm.pilihTab(false) }, text = { Text(stringResource(R.string.piutang_tab_lunas)) })
                }
                if (daftar.isEmpty()) {
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Text(
                                stringResource(R.string.piutang_kosong),
                                modifier = Modifier.padding(24.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(daftar, key = { it.id }) { b ->
                            KartuPiutang(
                                b = b,
                                dipilih = duaPanel && b.id == terpilihId,
                                onPilih = if (duaPanel) ({ terpilihId = b.id }) else null,
                                onCicil = { if (duaPanel) terpilihId = b.id else cicil = b },
                                onTagih = { tagih(b) },
                            )
                        }
                    }
                }
            }
        }
        if (!duaPanel) {
            isiDaftar(Modifier.padding(padding).fillMaxSize())
        } else {
            DaftarDetail(
                modifier = Modifier.padding(padding),
                bobotDaftar = 0.45f,
                daftar = isiDaftar,
                detail = { m ->
                    val b = daftar.firstOrNull { it.id == terpilihId }
                    if (b == null) {
                        DetailKosong(stringResource(R.string.piutang_pilih), m)
                    } else {
                        // key: isian direset saat kasbon lain dipilih atau setelah cicilan tersimpan.
                        androidx.compose.runtime.key(b.id, b.sisaHutang) {
                            Column(
                                m.verticalScroll(rememberScrollState()).padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                IsiCicilan(
                                    b = b,
                                    vm = vm,
                                    onSimpan = { jumlah, tunai, catatan -> vm.cicil(b.id, jumlah, tunai, catatan) },
                                )
                                if (b.sisaHutang > 0) {
                                    OutlinedButton(onClick = { tagih(b) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                        Text(stringResource(R.string.piutang_tagih_wa))
                                    }
                                }
                            }
                        }
                    }
                },
            )
        }
    }

    cicil?.let { b ->
        SheetCicilan(
            b = b,
            vm = vm,
            onSimpan = { jumlah, tunai, catatan -> vm.cicil(b.id, jumlah, tunai, catatan); cicil = null },
            onTutup = { cicil = null },
        )
    }
}

@Composable
private fun KartuPiutang(
    b: BarisPiutang,
    onCicil: () -> Unit,
    onTagih: () -> Unit,
    dipilih: Boolean = false,
    onPilih: (() -> Unit)? = null,
) {
    val lewat = b.sisaHutang > 0 && b.jatuhTempo != null && b.jatuhTempo < System.currentTimeMillis()
    KartuPos(
        Modifier.fillMaxWidth().then(if (onPilih != null) Modifier.clickable(onClick = onPilih) else Modifier),
        colors = if (dipilih) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else KartuPosDefaults.warna(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(b.namaPelanggan ?: "-", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(RupiahFormatter.format(b.sisaHutang), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                stringResource(R.string.piutang_ringkas, b.nomorStruk ?: "-", TanggalFormatter.tanggal(b.createdAt), RupiahFormatter.format(b.totalTagihan)),
                style = MaterialTheme.typography.bodySmall,
            )
            when {
                b.sisaHutang == 0L -> Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        stringResource(R.string.piutang_lunas_pada, b.lunasPada?.let { TanggalFormatter.tanggal(it) } ?: "-"),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                b.jatuhTempo != null -> Surface(
                    shape = RoundedCornerShape(50),
                    color = if (lewat) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        stringResource(if (lewat) R.string.piutang_lewat_tempo else R.string.piutang_tempo, TanggalFormatter.tanggal(b.jatuhTempo)),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (lewat) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (b.sisaHutang > 0) {
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onCicil, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.piutang_cicil))
                    }
                    OutlinedButton(onClick = onTagih, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.piutang_tagih_wa))
                    }
                }
            }
        }
    }
}

/** Input cicilan + riwayat (R47-AC1): bottom sheet di HP, dialog di tablet potret (R50-AC4). */
@Composable
private fun SheetCicilan(
    b: BarisPiutang,
    vm: PiutangViewModel,
    onSimpan: (Long, Boolean, String?) -> Unit,
    onTutup: () -> Unit,
) {
    AdaptiveSheetOrDialog(onTutup = onTutup) {
        IsiCicilan(b, vm, onSimpan)
    }
}

/** Isi form cicilan + riwayat cicilan; dipakai sheet/dialog dan panel detail tablet. */
@Composable
private fun ColumnScope.IsiCicilan(
    b: BarisPiutang,
    vm: PiutangViewModel,
    onSimpan: (Long, Boolean, String?) -> Unit,
) {
    val riwayat by remember(b.id) { vm.cicilan(b.id) }.collectAsStateWithLifecycle(emptyList())
    var jumlah by remember { mutableStateOf("") }
    var tunai by remember { mutableStateOf(true) }
    var catatan by remember { mutableStateOf("") }
    val angka = jumlah.toLongOrNull() ?: 0L
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.piutang_cicil_judul, b.namaPelanggan ?: "-"), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.piutang_sisa, RupiahFormatter.format(b.sisaHutang)),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
    // Kasbon lunas (tab Lunas di panel tablet): hanya riwayat, tanpa isian.
    if (b.sisaHutang > 0) {
        OutlinedTextField(
            value = jumlah,
            onValueChange = { v -> jumlah = v.filter { it.isDigit() }.take(12) },
            label = { Text(stringResource(R.string.piutang_jumlah)) },
            prefix = { Text(stringResource(R.string.rp)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { jumlah = b.sisaHutang.toString() }) { Text(stringResource(R.string.piutang_lunasi)) }
            ChipPilihan(selected = tunai, onClick = { tunai = true }, label = { Text(stringResource(R.string.metode_tunai)) })
            ChipPilihan(selected = !tunai, onClick = { tunai = false }, label = { Text(stringResource(R.string.piutang_non_tunai)) })
        }
        OutlinedTextField(
            value = catatan,
            onValueChange = { catatan = it.take(80) },
            label = { Text(stringResource(R.string.piutang_catatan)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (tunai) Text(stringResource(R.string.piutang_tunai_keterangan), style = MaterialTheme.typography.bodySmall)
        Button(
            onClick = { onSimpan(angka, tunai, catatan) },
            enabled = angka in 1..b.sisaHutang,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text(stringResource(R.string.piutang_simpan_cicilan, RupiahFormatter.format(angka))) }
    }
    if (riwayat.isNotEmpty()) {
        HorizontalDivider()
        Text(stringResource(R.string.piutang_riwayat), style = MaterialTheme.typography.titleSmall)
        riwayat.forEach { c ->
            Text(
                stringResource(
                    R.string.piutang_riwayat_baris, TanggalFormatter.tanggalJam(c.createdAt), RupiahFormatter.format(c.jumlah),
                    c.catatan ?: stringResource(if (c.tunai) R.string.metode_tunai else R.string.piutang_non_tunai),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
