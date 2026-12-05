package com.pospintar.app.ui.screens.hpp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.HitungHppViewModel
import com.pospintar.app.data.faktorKonversiEfektif
import com.pospintar.app.data.satuanBeliEfektif
import com.pospintar.app.util.BahanBelanjaInput
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.hargaDariMarginBersih
import com.pospintar.app.util.hargaDariMarkup
import com.pospintar.app.util.hargaSetelahDiskon
import com.pospintar.app.util.kebutuhanBelanja
import com.pospintar.app.util.labaPerPcs
import com.pospintar.app.util.labaSetelahDiskon
import com.pospintar.app.util.parseJumlahDesimal
import com.pospintar.app.util.porsiUntukTargetLaba
import com.pospintar.app.util.totalBiayaBelanja

/**
 * Hitung HPP ala Kalkuliner: satu layar, alur lurus ke bawah.
 * 1) Pilih menu (yang sudah punya resep) → 2) HPP otomatis + biaya lain →
 * 3) Target margin/markup → harga jual saran → 4) Target laba per hari →
 * 5) Kebutuhan belanja → 6) Simulasi promo. Sesimple mungkin: angka besar,
 * satu aksi utama per bagian, semua hitungan langsung berubah saat input berubah.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HitungHppScreen(
    onKembali: () -> Unit,
    vm: HitungHppViewModel = viewModel(factory = HitungHppViewModel.Factory),
) {
    val menu by vm.menu.collectAsStateWithLifecycle()
    val resep by vm.resep.collectAsStateWithLifecycle()
    val hpp by vm.hppTerhitung.collectAsStateWithLifecycle()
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

    var menuPilihId by remember { mutableStateOf<String?>(null) }
    val menuPilih = menu.firstOrNull { it.id == menuPilihId }
    // Pilih menu pertama otomatis bila belum ada pilihan.
    LaunchedEffect(menu) {
        if (menuPilihId == null) menuPilihId = menu.firstOrNull()?.id
    }
    var biayaLain by remember { mutableStateOf("") }
    var targetMargin by remember { mutableStateOf(true) }
    var targetPersen by remember { mutableStateOf("") }
    var targetLaba by remember { mutableStateOf("") }
    var porsiBelanja by remember { mutableStateOf("") }
    var diskon by remember { mutableStateOf("") }
    var pilihMenu by remember { mutableStateOf(false) }
    // Muat resep + isi biaya lain dari menu setiap ganti menu.
    LaunchedEffect(menuPilih?.id) {
        val pilih = menuPilih
        if (pilih != null) {
            vm.muatResep(pilih.id)
            biayaLain = pilih.biayaLain.takeIf { it > 0 }?.toString() ?: ""
        }
    }

    // Semua hitungan di bawah ini murni dari input; berubah langsung saat diketik.
    val hppVal = hpp ?: 0L
    val biayaLainVal = RupiahFormatter.parse(biayaLain) ?: 0L
    val targetVal = parseJumlahDesimal(targetPersen)
    val hargaSaran = if (menuPilih != null && hpp != null && targetVal != null) {
        if (targetMargin) hargaDariMarginBersih(hppVal, biayaLainVal, targetVal)
        else hargaDariMarkup(hppVal, targetVal)
    } else 0L
    val hargaEfektif = if (hargaSaran > 0) hargaSaran else (menuPilih?.hargaJual ?: 0L)
    val labaPerPorsi = if (hpp != null) labaPerPcs(hppVal, hargaEfektif, biayaLainVal) else 0L
    val targetLabaVal = RupiahFormatter.parse(targetLaba) ?: 0L
    val porsiTarget = porsiUntukTargetLaba(targetLabaVal, labaPerPorsi)
    val porsiBelanjaVal = porsiBelanja.toLongOrNull() ?: 0L
    val barisBelanja = kebutuhanBelanja(
        resep.map {
            BahanBelanjaInput(
                nama = it.bahan.nama,
                qtyPerPorsi = it.resep.qtyPerPorsi,
                faktorKonversi = it.bahan.faktorKonversiEfektif,
                satuanBeli = it.bahan.satuanBeliEfektif,
                hargaPerSatuanPakai = it.bahan.hargaPerSatuan,
            )
        },
        porsiBelanjaVal.toDouble(),
    )
    val diskonVal = diskon.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
    val hargaDiskon = hargaSetelahDiskon(hargaEfektif, diskonVal)
    val labaDiskon = if (hpp != null) labaSetelahDiskon(hargaDiskon, hppVal, biayaLainVal) else 0L

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.hpp_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.kembali),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // 1) Pilih menu.
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    JudulBagian(stringResource(R.string.hpp_pilih_menu))
                    if (menu.isEmpty()) {
                        Text(stringResource(R.string.hpp_menu_kosong), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Box {
                            OutlinedButton(
                                onClick = { pilihMenu = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            ) {
                                Text(menuPilih?.nama ?: stringResource(R.string.hpp_pilih_menu))
                            }
                            DropdownMenu(expanded = pilihMenu, onDismissRequest = { pilihMenu = false }) {
                                menu.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.nama) },
                                        onClick = { menuPilihId = m.id; pilihMenu = false },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // Menu tanpa resep: hanya pesan singkat, tanpa bagian lain.
            if (menuPilih != null && hpp == null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.hpp_tanpa_resep),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            stringResource(R.string.hpp_tanpa_resep_petunjuk),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            if (menuPilih != null && hpp != null) {
                // 2) HPP otomatis + biaya lain.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(RupiahFormatter.format(hppVal), style = MaterialTheme.typography.displaySmall)
                        Text(stringResource(R.string.hpp_per_porsi), style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(
                            value = biayaLain,
                            onValueChange = { biayaLain = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.harga_biaya_lain)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_harga_jual_saat_ini),
                            RupiahFormatter.format(menuPilih.hargaJual),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_laba_per_porsi),
                            RupiahFormatter.format(labaPerPorsi),
                        )
                    }
                }
                // 3) Target margin/markup → harga jual saran.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        JudulBagian(stringResource(R.string.hpp_target_judul))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { targetMargin = true },
                            ) {
                                RadioButton(selected = targetMargin, onClick = { targetMargin = true })
                                Text(stringResource(R.string.harga_margin_bersih))
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { targetMargin = false },
                            ) {
                                RadioButton(selected = !targetMargin, onClick = { targetMargin = false })
                                Text(stringResource(R.string.harga_markup))
                            }
                        }
                        OutlinedTextField(
                            value = targetPersen,
                            onValueChange = { targetPersen = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                            label = { Text(stringResource(R.string.hpp_target_persen)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (hargaSaran > 0) {
                            Text(
                                stringResource(R.string.harga_saran, RupiahFormatter.format(hargaSaran)),
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Button(
                                onClick = { vm.terapkanHargaJual(menuPilih.id, hargaSaran, biayaLainVal) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            ) {
                                Text(stringResource(R.string.harga_pakai_harga))
                            }
                        }
                    }
                }
                // 4) Target penjualan: berapa porsi per hari.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        JudulBagian(stringResource(R.string.hpp_target_laba_judul))
                        OutlinedTextField(
                            value = targetLaba,
                            onValueChange = { targetLaba = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.hpp_target_laba)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (targetLabaVal > 0) {
                            Text(porsiTarget.toString(), style = MaterialTheme.typography.displaySmall)
                            Text(stringResource(R.string.hpp_porsi_per_hari), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                // 5) Kebutuhan belanja untuk sejumlah porsi.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        JudulBagian(stringResource(R.string.hpp_belanja_judul))
                        OutlinedTextField(
                            value = porsiBelanja,
                            onValueChange = { porsiBelanja = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.hpp_belanja_porsi)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (porsiBelanjaVal > 0) {
                            barisBelanja.forEach { b ->
                                BarisAngka(
                                    b.nama + " — " + formatJumlah(b.jumlahBeli) + " " + b.satuanBeli,
                                    RupiahFormatter.format(b.biaya),
                                )
                            }
                            BarisAngka(
                                stringResource(R.string.hpp_belanja_total),
                                RupiahFormatter.format(totalBiayaBelanja(barisBelanja)),
                            )
                        }
                    }
                }
                // 6) Simulasi promo.
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        JudulBagian(stringResource(R.string.hpp_promo_judul))
                        OutlinedTextField(
                            value = diskon,
                            onValueChange = { diskon = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                            label = { Text(stringResource(R.string.hpp_promo_diskon)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_promo_harga),
                            RupiahFormatter.format(hargaDiskon),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_promo_laba),
                            RupiahFormatter.format(labaDiskon),
                            merah = labaDiskon < 0,
                        )
                        if (labaDiskon < 0) {
                            Text(
                                stringResource(R.string.hpp_rugi),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Judul tiap bagian layar. */
@Composable
private fun JudulBagian(teks: String) {
    Text(teks, style = MaterialTheme.typography.titleMedium)
}

/** Satu baris label + angka besar rata kanan; [merah] untuk angka rugi. */
@Composable
private fun BarisAngka(label: String, nilai: String, merah: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(
            nilai,
            style = MaterialTheme.typography.titleLarge,
            color = if (merah) MaterialTheme.colorScheme.error else Color.Unspecified,
        )
    }
}
