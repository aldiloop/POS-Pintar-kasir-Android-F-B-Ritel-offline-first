package com.pospintar.app.ui.screens.hpp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.ResepDenganBahan
import com.pospintar.app.data.faktorKonversiEfektif
import com.pospintar.app.data.satuanBeliEfektif
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.HitungHppViewModel
import com.pospintar.app.util.BahanBelanjaInput
import com.pospintar.app.util.BarisResep
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.formatPersen
import com.pospintar.app.util.hargaDariMarginBersih
import com.pospintar.app.util.hargaDariMarkup
import com.pospintar.app.util.hargaSetelahDiskon
import com.pospintar.app.util.hitungHppMenu
import com.pospintar.app.util.hitungHppTotal
import com.pospintar.app.util.kebutuhanBelanja
import com.pospintar.app.util.labaPerPcs
import com.pospintar.app.util.labaSetelahDiskon
import com.pospintar.app.util.marginBersihDariHarga
import com.pospintar.app.util.markupDariHarga
import com.pospintar.app.util.parseJumlahDesimal
import com.pospintar.app.util.porsiUntukTargetLaba
import com.pospintar.app.util.totalBiayaBelanja
import kotlinx.coroutines.delay

/**
 * Hitung HPP gabungan Bahan Baku + HPP ala Kalkuliner: satu layar, alur lurus
 * ke bawah, kartu putih bersih, angka besar, tanpa grafik.
 * 1) Data produk → 2) Biaya bahan baku (tabel resep, bisa diubah langsung) →
 * 3) Biaya tenaga kerja → 4) Biaya overhead → 5) HPP total → 6) Penentuan
 * harga jual → 7) Analisa margin → 8) Ringkasan → 9) Target penjualan →
 * 10) Kebutuhan belanja → 11) Simulasi promo. Semua hitungan langsung berubah
 * saat input berubah; tenaga kerja/overhead tersimpan otomatis per produk.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HitungHppScreen(
    onKembali: () -> Unit,
    vm: HitungHppViewModel = viewModel(factory = HitungHppViewModel.Factory),
) {
    val menu by vm.menu.collectAsStateWithLifecycle()
    val resep by vm.resep.collectAsStateWithLifecycle()
    val biayaBahan by vm.biayaBahan.collectAsStateWithLifecycle()
    val bahanAktif by vm.bahanAktif.collectAsStateWithLifecycle()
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
    var jumlahProduksi by remember { mutableStateOf("1") }
    var tenagaKerja by remember { mutableStateOf("") }
    var overhead by remember { mutableStateOf("") }
    var targetMargin by remember { mutableStateOf(true) }
    var targetPersen by remember { mutableStateOf("") }
    var targetLaba by remember { mutableStateOf("") }
    var porsiBelanja by remember { mutableStateOf("") }
    var diskon by remember { mutableStateOf("") }
    var pilihMenu by remember { mutableStateOf(false) }
    var pilihBahan by remember { mutableStateOf(false) }
    var bahanPilih by remember { mutableStateOf<BahanBaku?>(null) }
    var qtyBaru by remember { mutableStateOf("") }
    // Muat resep + isi tenaga kerja/overhead dari menu setiap ganti menu.
    // Overhead lama: bila kolom baru masih 0, pakai nilai lama biayaLain.
    LaunchedEffect(menuPilih?.id) {
        val pilih = menuPilih
        if (pilih != null) {
            vm.muatResep(pilih.id)
            tenagaKerja = pilih.biayaTenagaKerja.takeIf { it > 0 }?.toString() ?: ""
            overhead = (pilih.biayaOverhead.takeIf { it > 0 } ?: pilih.biayaLain.takeIf { it > 0 })
                ?.toString() ?: ""
        }
    }

    // Semua hitungan di bawah ini murni dari input; berubah langsung saat diketik.
    val biayaBahanVal = biayaBahan
    val tenagaKerjaVal = RupiahFormatter.parse(tenagaKerja) ?: 0L
    val overheadVal = RupiahFormatter.parse(overhead) ?: 0L
    val biayaLainEfektif = tenagaKerjaVal + overheadVal
    val hppTotal = hitungHppTotal(biayaBahanVal, tenagaKerjaVal, overheadVal)
    val targetVal = parseJumlahDesimal(targetPersen)
    val hargaSaran = if (menuPilih != null && targetVal != null) {
        if (targetMargin) hargaDariMarginBersih(biayaBahanVal, biayaLainEfektif, targetVal)
        else hargaDariMarkup(hppTotal, targetVal)
    } else 0L
    val hargaEfektif = if (hargaSaran > 0) hargaSaran else (menuPilih?.hargaJual ?: 0L)
    val labaPerPorsi = labaPerPcs(biayaBahanVal, hargaEfektif, biayaLainEfektif)
    val marginBersih = marginBersihDariHarga(biayaBahanVal, hargaEfektif, biayaLainEfektif)
    val markup = markupDariHarga(hppTotal, hargaEfektif)
    val jumlahProduksiVal = jumlahProduksi.toLongOrNull()?.coerceAtLeast(1) ?: 1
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
    val labaDiskon = labaSetelahDiskon(hargaDiskon, biayaBahanVal, biayaLainEfektif)

    // Simpan otomatis (tunda 600 mdtk) bila tenaga kerja/overhead berubah dari
    // nilai tersimpan; dibatalkan bila ganti menu atau terus mengetik.
    LaunchedEffect(menuPilih?.id, tenagaKerjaVal, overheadVal) {
        val produk = menuPilih ?: return@LaunchedEffect
        val overheadTersimpan = produk.biayaOverhead.takeIf { it > 0 } ?: produk.biayaLain
        if (tenagaKerjaVal == produk.biayaTenagaKerja && overheadVal == overheadTersimpan) {
            return@LaunchedEffect
        }
        delay(600)
        vm.simpanBiayaProduk(produk.id, tenagaKerjaVal, overheadVal)
    }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1) Data produk: pilih menu + jumlah produksi.
            item {
                KartuBagian(stringResource(R.string.hpp_data_produk_judul)) {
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
                        OutlinedTextField(
                            value = jumlahProduksi,
                            onValueChange = { jumlahProduksi = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.hpp_jumlah_produksi)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (menuPilih != null) {
                // 2) Biaya bahan baku: tabel resep, bisa diubah langsung.
                item {
                    KartuBagian(stringResource(R.string.hpp_bahan_judul)) {
                        if (resep.isEmpty()) {
                            Text(stringResource(R.string.resep_kosong), style = MaterialTheme.typography.bodyMedium)
                        } else {
                            resep.forEach { baris ->
                                BarisResepEdit(
                                    baris = baris,
                                    onQty = { qty -> vm.ubahQtyResep(baris.resep.id, qty) },
                                    onHapus = { vm.hapusResep(baris.resep.id) },
                                )
                            }
                            BarisAngka(
                                stringResource(R.string.hpp_bahan_total),
                                RupiahFormatter.format(biayaBahanVal),
                            )
                        }
                        // Tambah bahan ke resep (bahan yang sudah ada: qty ditimpa).
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box {
                                OutlinedButton(
                                    onClick = { pilihBahan = true },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(bahanPilih?.nama ?: stringResource(R.string.resep_pilih_bahan))
                                }
                                DropdownMenu(expanded = pilihBahan, onDismissRequest = { pilihBahan = false }) {
                                    if (bahanAktif.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.bahan_kosong)) },
                                            onClick = { pilihBahan = false },
                                        )
                                    } else {
                                        bahanAktif.forEach { b ->
                                            DropdownMenuItem(
                                                text = { Text(b.nama + " (" + b.satuan + ")") },
                                                onClick = { bahanPilih = b; pilihBahan = false },
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = qtyBaru,
                                onValueChange = { qtyBaru = it.filter { c -> c.isDigit() || c == ',' || c == '.' } },
                                label = { Text(stringResource(R.string.resep_qty)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Button(
                            onClick = {
                                val produk = menuPilih
                                val bahan = bahanPilih
                                val qty = parseJumlahDesimal(qtyBaru)
                                if (produk != null && bahan != null && qty != null) {
                                    val sudahAda = resep.firstOrNull { it.bahan.id == bahan.id }
                                    if (sudahAda != null) vm.ubahQtyResep(sudahAda.resep.id, qty)
                                    else vm.tambahResep(produk.id, bahan.id, qty)
                                    bahanPilih = null
                                    qtyBaru = ""
                                }
                            },
                            enabled = bahanPilih != null && parseJumlahDesimal(qtyBaru) != null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.resep_tambah)) }
                    }
                }
                // 3) Biaya tenaga kerja per porsi.
                item {
                    KartuBagian(stringResource(R.string.hpp_tenaga_kerja_judul)) {
                        OutlinedTextField(
                            value = tenagaKerja,
                            onValueChange = { tenagaKerja = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.hpp_tenaga_kerja)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                // 4) Biaya overhead per porsi.
                item {
                    KartuBagian(stringResource(R.string.hpp_overhead_judul)) {
                        OutlinedTextField(
                            value = overhead,
                            onValueChange = { overhead = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.hpp_overhead)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(stringResource(R.string.hpp_overhead_info), style = MaterialTheme.typography.bodySmall)
                    }
                }
                // 5) HPP total per porsi.
                item {
                    KartuBagian(stringResource(R.string.hpp_hpp_judul)) {
                        Text(RupiahFormatter.format(hppTotal), style = MaterialTheme.typography.displaySmall)
                        Text(stringResource(R.string.hpp_per_porsi), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                // 6) Penentuan harga jual.
                item {
                    KartuBagian(stringResource(R.string.hpp_target_judul)) {
                        BarisAngka(
                            stringResource(R.string.hpp_harga_jual_saat_ini),
                            RupiahFormatter.format(menuPilih.hargaJual),
                        )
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
                                onClick = {
                                    vm.terapkanHargaJual(
                                        menuPilih.id, hargaSaran, tenagaKerjaVal, overheadVal,
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            ) {
                                Text(stringResource(R.string.harga_pakai_harga))
                            }
                        }
                    }
                }
                // 7) Analisa margin.
                item {
                    KartuBagian(stringResource(R.string.hpp_margin_judul)) {
                        Text(RupiahFormatter.format(labaPerPorsi), style = MaterialTheme.typography.displaySmall)
                        Text(stringResource(R.string.hpp_laba_per_porsi), style = MaterialTheme.typography.bodyMedium)
                        marginBersih?.let {
                            BarisAngka(
                                stringResource(R.string.harga_margin_bersih),
                                formatPersen(it),
                            )
                        }
                        markup?.let {
                            BarisAngka(stringResource(R.string.harga_markup), formatPersen(it))
                        }
                    }
                }
                // 8) Ringkasan.
                item {
                    KartuBagian(stringResource(R.string.hpp_ringkasan_judul)) {
                        BarisAngka(
                            stringResource(R.string.hpp_bahan_total),
                            RupiahFormatter.format(biayaBahanVal),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_tenaga_kerja_judul),
                            RupiahFormatter.format(tenagaKerjaVal),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_overhead_judul),
                            RupiahFormatter.format(overheadVal),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_hpp_judul),
                            RupiahFormatter.format(hppTotal),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_ringkasan_harga_jual),
                            RupiahFormatter.format(hargaEfektif),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_laba_per_porsi),
                            RupiahFormatter.format(labaPerPorsi),
                        )
                        BarisAngka(
                            stringResource(R.string.hpp_ringkasan_total_produksi, jumlahProduksiVal),
                            RupiahFormatter.format(hppTotal * jumlahProduksiVal),
                        )
                    }
                }
                // 9) Target penjualan: berapa porsi per hari.
                item {
                    KartuBagian(stringResource(R.string.hpp_target_laba_judul)) {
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
                // 10) Kebutuhan belanja untuk sejumlah porsi.
                item {
                    KartuBagian(stringResource(R.string.hpp_belanja_judul)) {
                        OutlinedTextField(
                            value = porsiBelanja,
                            onValueChange = { porsiBelanja = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.hpp_belanja_porsi)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (porsiBelanjaVal > 0 && barisBelanja.isNotEmpty()) {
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
                // 11) Simulasi promo.
                item {
                    KartuBagian(stringResource(R.string.hpp_promo_judul)) {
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

/** Satu kartu bagian layar: judul + isi, padding rapi. */
@Composable
private fun KartuBagian(
    judul: String,
    isi: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            JudulBagian(judul)
            isi()
        }
    }
}

/** Judul tiap bagian layar. */
@Composable
private fun JudulBagian(teks: String) {
    Text(teks, style = MaterialTheme.typography.titleMedium)
}

/** Satu baris resep: nama + subtotal, lalu jumlah per porsi yang bisa diubah. */
@Composable
private fun BarisResepEdit(
    baris: ResepDenganBahan,
    onQty: (Double) -> Unit,
    onHapus: () -> Unit,
) {
    var qtyTeks by remember(baris.resep.id) { mutableStateOf(formatJumlah(baris.resep.qtyPerPorsi)) }
    val subtotal = hitungHppMenu(listOf(BarisResep(baris.resep.qtyPerPorsi, baris.bahan.hargaPerSatuan)))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                baris.bahan.nama,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(RupiahFormatter.format(subtotal), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onHapus) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.hapus))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = qtyTeks,
                onValueChange = {
                    qtyTeks = it.filter { c -> c.isDigit() || c == ',' || c == '.' }
                    parseJumlahDesimal(qtyTeks)?.let { qty -> onQty(qty) }
                },
                label = { Text(stringResource(R.string.resep_qty)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(140.dp),
            )
            Text(
                baris.bahan.satuan + " × " + RupiahFormatter.format(baris.bahan.hargaPerSatuan),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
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
