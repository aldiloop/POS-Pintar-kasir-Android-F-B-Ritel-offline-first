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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import com.pospintar.app.data.CaraHitungHpp
import com.pospintar.app.data.PembelianBahan
import com.pospintar.app.data.faktorKonversiEfektif
import com.pospintar.app.data.satuanBeliEfektif
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.viewmodel.HitungHppViewModel
import com.pospintar.app.util.BahanBelanjaInput
import com.pospintar.app.util.BarisResep
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TanggalFormatter
import com.pospintar.app.util.formatJumlah
import com.pospintar.app.util.formatPersen
import com.pospintar.app.util.hargaDariMarginBersih
import com.pospintar.app.util.hargaDariMarkup
import com.pospintar.app.util.hargaSetelahDiskon
import com.pospintar.app.util.hitungHargaRataRata
import com.pospintar.app.util.hitungHppMenu
import com.pospintar.app.util.hitungHppPerPorsiBatch
import com.pospintar.app.util.hitungHppTotal
import com.pospintar.app.util.kebutuhanBelanja
import com.pospintar.app.util.labaPerPcs
import com.pospintar.app.util.labaSetelahDiskon
import com.pospintar.app.util.marginBersihDariHarga
import com.pospintar.app.util.markupDariHarga
import com.pospintar.app.util.parseJumlahDesimal
import com.pospintar.app.util.porsiUntukTargetLaba
import com.pospintar.app.util.totalBiayaBelanja
import kotlin.math.roundToLong

/**
 * HPP & Bahan Baku gabungan total, alur bahan dulu (bukan produk dulu):
 * 1) Bahan baku (kelola master bahan + riwayat beli) → 2) Resep & biaya bahan
 * (cara hitung per porsi / per batch, tabel draft bisa diubah langsung) →
 * 3) Biaya tenaga kerja → 4) Biaya overhead → 5) HPP total → 6) Penentuan
 * harga jual → 7) Analisa margin → 8) Ringkasan → 9) Target penjualan →
 * 10) Kebutuhan belanja → 11) Simulasi promo → 12) Simpan ke produk
 * (konfirmasi: menu baru atau menu yang sudah ada). Satu alur lurus ke bawah,
 * kartu putih bersih, angka besar, tanpa grafik.
 *
 * Resep di database SELALU per porsi; mode batch hanya mengubah satuan tampil
 * (jumlah total 1x masak) — saat disimpan dibagi hasil porsi. Harga jual,
 * tenaga kerja, dan overhead baru tersimpan saat "Simpan ke produk" ditekan
 * (tidak ada simpan otomatis lagi).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HitungHppScreen(
    onKembali: () -> Unit,
    vm: HitungHppViewModel = viewModel(factory = HitungHppViewModel.Factory),
) {
    val menu by vm.menu.collectAsStateWithLifecycle()
    val bahan by vm.bahan.collectAsStateWithLifecycle()
    val bahanAktif by vm.bahanAktif.collectAsStateWithLifecycle()
    val riwayat by vm.riwayatPembelian.collectAsStateWithLifecycle()
    val menuTerpilihId by vm.menuTerpilihId.collectAsStateWithLifecycle()
    val produkTerpilih by vm.produkTerpilih.collectAsStateWithLifecycle()
    val draftBaris by vm.draftBaris.collectAsStateWithLifecycle()
    val draftCara by vm.draftCara.collectAsStateWithLifecycle()
    val draftHasilBatch by vm.draftHasilBatch.collectAsStateWithLifecycle()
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

    // Field lokal; diisi ulang dari produk tujuan simpan setiap ganti produk
    // (null = menu baru → kosong). Mengetik tidak mengubah produkTerpilih,
    // jadi tidak ada reset saat mengetik.
    var tenagaKerja by remember { mutableStateOf("") }
    var overhead by remember { mutableStateOf("") }
    var hargaJual by remember { mutableStateOf("") }
    var hasilBatchTeks by remember { mutableStateOf("1") }
    LaunchedEffect(produkTerpilih) {
        val pilih = produkTerpilih
        if (pilih == null) {
            tenagaKerja = ""
            overhead = ""
            hargaJual = ""
            hasilBatchTeks = "1"
        } else {
            tenagaKerja = pilih.biayaTenagaKerja.takeIf { it > 0 }?.toString() ?: ""
            overhead = (pilih.biayaOverhead.takeIf { it > 0 } ?: pilih.biayaLain.takeIf { it > 0 })
                ?.toString() ?: ""
            hargaJual = pilih.hargaJual.takeIf { it > 0 }?.toString() ?: ""
            hasilBatchTeks = pilih.hasilBatchPorsi.coerceAtLeast(1).toString()
        }
    }

    var targetMargin by remember { mutableStateOf(true) }
    var targetPersen by remember { mutableStateOf("") }
    var targetLaba by remember { mutableStateOf("") }
    var porsiBelanja by remember { mutableStateOf("") }
    var diskon by remember { mutableStateOf("") }
    var pilihBahan by remember { mutableStateOf(false) }
    var bahanPilih by remember { mutableStateOf<BahanBaku?>(null) }
    var qtyBaru by remember { mutableStateOf("") }
    var tambahBaru by remember { mutableStateOf(false) }
    var editBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var beliBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var nonaktifBahan by remember { mutableStateOf<BahanBaku?>(null) }
    var pilihMenuSimpan by remember { mutableStateOf(false) }
    var namaMenuBaru by remember { mutableStateOf("") }

    val petaBahan = bahan.associateBy { it.id }
    val caraBatch = draftCara == CaraHitungHpp.PER_BATCH
    val hasilBatch = draftHasilBatch.coerceAtLeast(1)
    // Baris draft beserta data bahannya (bahan nonaktif tetap tampil bila sudah di draft).
    val barisTampil = draftBaris.mapNotNull { d -> petaBahan[d.bahanId]?.let { b -> d to b } }
    // Total biaya batch = Σ qty tampil × harga; HPP per porsi = total ÷ hasil (batch)
    // atau langsung total (per porsi, karena qty tampil sudah per porsi).
    val totalBatch = hitungHppMenu(barisTampil.map { (d, b) -> BarisResep(d.qtyTampil, b.hargaPerSatuan) })
    val biayaBahan = if (caraBatch) hitungHppPerPorsiBatch(totalBatch, hasilBatch.toLong()) else totalBatch
    val tenagaKerjaVal = RupiahFormatter.parse(tenagaKerja) ?: 0L
    val overheadVal = RupiahFormatter.parse(overhead) ?: 0L
    val biayaLainEfektif = tenagaKerjaVal + overheadVal
    val hppTotal = hitungHppTotal(biayaBahan, tenagaKerjaVal, overheadVal)
    val hargaJualVal = RupiahFormatter.parse(hargaJual) ?: 0L
    val targetVal = parseJumlahDesimal(targetPersen)
    val hargaSaran = if (targetVal != null) {
        if (targetMargin) hargaDariMarginBersih(biayaBahan, biayaLainEfektif, targetVal)
        else hargaDariMarkup(hppTotal, targetVal)
    } else 0L
    val hargaEfektif = if (hargaSaran > 0) hargaSaran else hargaJualVal
    val labaPerPorsi = labaPerPcs(biayaBahan, hargaEfektif, biayaLainEfektif)
    val marginBersih = marginBersihDariHarga(biayaBahan, hargaEfektif, biayaLainEfektif)
    val markup = markupDariHarga(hppTotal, hargaEfektif)
    val targetLabaVal = RupiahFormatter.parse(targetLaba) ?: 0L
    val porsiTarget = porsiUntukTargetLaba(targetLabaVal, labaPerPorsi)
    val porsiBelanjaVal = porsiBelanja.toLongOrNull() ?: 0L
    val barisBelanja = kebutuhanBelanja(
        barisTampil.map { (d, b) ->
            BahanBelanjaInput(
                nama = b.nama,
                qtyPerPorsi = if (caraBatch) d.qtyTampil / hasilBatch else d.qtyTampil,
                faktorKonversi = b.faktorKonversiEfektif,
                satuanBeli = b.satuanBeliEfektif,
                hargaPerSatuanPakai = b.hargaPerSatuan,
            )
        },
        porsiBelanjaVal.toDouble(),
    )
    val diskonVal = diskon.trim().replace(',', '.').toDoubleOrNull() ?: 0.0
    val hargaDiskon = hargaSetelahDiskon(hargaEfektif, diskonVal)
    val labaDiskon = labaSetelahDiskon(hargaDiskon, biayaBahan, biayaLainEfektif)

    val menuBaru = menuTerpilihId == null
    val bisaSimpan = draftBaris.isNotEmpty() && (menuTerpilihId != null || namaMenuBaru.isNotBlank())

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
            // 1) Bahan baku (master): tambah/ubah/beli/nonaktifkan + riwayat beli.
            item {
                KartuBagian(stringResource(R.string.bahan_judul)) {
                    Button(
                        onClick = { tambahBaru = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.bahan_tambah)) }
                    if (bahan.isEmpty()) {
                        Text(stringResource(R.string.bahan_kosong), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        bahan.forEach { b ->
                            KartuBahan(
                                bahan = b,
                                onUbah = { editBahan = b },
                                onBeli = { beliBahan = b },
                                onNonaktif = { nonaktifBahan = b },
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.bahan_riwayat_judul),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (riwayat.isEmpty()) {
                        Text(
                            stringResource(R.string.bahan_riwayat_kosong),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        riwayat.forEach { p ->
                            KartuRiwayatBeli(p, bahan.associateBy { it.id })
                        }
                    }
                }
            }
            // 2) Resep & biaya bahan: cara hitung + tabel draft.
            item {
                KartuBagian(stringResource(R.string.hpp_bahan_judul)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { vm.setCara(CaraHitungHpp.PER_PORSI) },
                        ) {
                            RadioButton(
                                selected = !caraBatch,
                                onClick = { vm.setCara(CaraHitungHpp.PER_PORSI) },
                            )
                            Text(stringResource(R.string.hpp_cara_porsi))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { vm.setCara(CaraHitungHpp.PER_BATCH) },
                        ) {
                            RadioButton(
                                selected = caraBatch,
                                onClick = { vm.setCara(CaraHitungHpp.PER_BATCH) },
                            )
                            Text(stringResource(R.string.hpp_cara_batch))
                        }
                    }
                    if (caraBatch) {
                        OutlinedTextField(
                            value = hasilBatchTeks,
                            onValueChange = {
                                hasilBatchTeks = it.filter(Char::isDigit)
                                hasilBatchTeks.toIntOrNull()?.let { n -> vm.setHasilBatch(n) }
                            },
                            label = { Text(stringResource(R.string.hpp_hasil_batch)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (barisTampil.isEmpty()) {
                        Text(stringResource(R.string.resep_kosong), style = MaterialTheme.typography.bodyMedium)
                    } else {
                        barisTampil.forEach { (d, b) ->
                            BarisResepEdit(
                                bahan = b,
                                qtyTampil = d.qtyTampil,
                                caraBatch = caraBatch,
                                hasilBatch = hasilBatch,
                                onQty = { qty -> vm.ubahDraftQty(b.id, qty) },
                                onHapus = { vm.hapusDraftBaris(b.id) },
                            )
                        }
                        if (caraBatch) {
                            BarisAngka(
                                stringResource(R.string.hpp_bahan_total_batch),
                                RupiahFormatter.format(totalBatch),
                            )
                        }
                        BarisAngka(
                            stringResource(R.string.hpp_bahan_total),
                            RupiahFormatter.format(biayaBahan),
                        )
                    }
                    // Tambah bahan ke resep draft (bahan yang sudah ada: qty ditimpa).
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
                            label = {
                                Text(
                                    stringResource(
                                        if (caraBatch) R.string.hpp_resep_qty_batch else R.string.resep_qty,
                                    ),
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            val bahan = bahanPilih
                            val qty = parseJumlahDesimal(qtyBaru)
                            if (bahan != null && qty != null) {
                                vm.tambahDraftBaris(bahan.id, qty)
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
                    OutlinedTextField(
                        value = hargaJual,
                        onValueChange = { hargaJual = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.hpp_harga_jual)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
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
                            onClick = { hargaJual = hargaSaran.toString() },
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
                        RupiahFormatter.format(biayaBahan),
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
                    if (caraBatch) {
                        BarisAngka(
                            stringResource(R.string.hpp_ringkasan_total_produksi, hasilBatch),
                            RupiahFormatter.format(hppTotal * hasilBatch),
                        )
                    }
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
            // 12) Konfirmasi: simpan draft ke produk (menu baru atau menu yang sudah ada).
            // Memilih menu yang sudah ada MEMUAT resep + biayanya ke draft.
            item {
                KartuBagian(stringResource(R.string.hpp_simpan_judul)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { vm.pilihMenu(null) },
                    ) {
                        RadioButton(selected = menuBaru, onClick = { vm.pilihMenu(null) })
                        Text(stringResource(R.string.hpp_simpan_menu_baru))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { pilihMenuSimpan = true },
                    ) {
                        RadioButton(selected = !menuBaru, onClick = { pilihMenuSimpan = true })
                        Text(stringResource(R.string.hpp_simpan_menu_ada))
                    }
                    if (menuBaru) {
                        OutlinedTextField(
                            value = namaMenuBaru,
                            onValueChange = { namaMenuBaru = it },
                            label = { Text(stringResource(R.string.hpp_simpan_nama_menu)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Box {
                            OutlinedButton(
                                onClick = { pilihMenuSimpan = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            ) {
                                Text(produkTerpilih?.nama ?: stringResource(R.string.hpp_pilih_menu))
                            }
                            DropdownMenu(expanded = pilihMenuSimpan, onDismissRequest = { pilihMenuSimpan = false }) {
                                if (menu.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.hpp_menu_kosong)) },
                                        onClick = { pilihMenuSimpan = false },
                                    )
                                } else {
                                    menu.forEach { m ->
                                        DropdownMenuItem(
                                            text = { Text(m.nama) },
                                            onClick = {
                                                vm.pilihMenu(m.id)
                                                pilihMenuSimpan = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            vm.simpanKeProduk(namaMenuBaru, tenagaKerjaVal, overheadVal, hargaJualVal)
                        },
                        enabled = bisaSimpan,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.hpp_simpan)) }
                }
            }
        }
    }

    if (tambahBaru || editBahan != null) {
        DialogBahan(
            ada = editBahan,
            onSimpan = { nama, satuan, satuanBeli, faktor, harga, stok, stokMin ->
                vm.simpanBahan(editBahan, nama, satuan, satuanBeli, faktor, harga, stok, stokMin)
                tambahBaru = false
                editBahan = null
            },
            onBatal = { tambahBaru = false; editBahan = null },
        )
    }
    beliBahan?.let { b ->
        DialogBeliBahan(
            bahan = b,
            onSimpan = { qty, harga ->
                vm.beliBahan(b, qty, harga)
                beliBahan = null
            },
            onBatal = { beliBahan = null },
        )
    }
    nonaktifBahan?.let { b ->
        AlertDialog(
            onDismissRequest = { nonaktifBahan = null },
            title = { Text(stringResource(R.string.bahan_nonaktif_judul)) },
            text = { Text(stringResource(R.string.bahan_nonaktif_pesan, b.nama)) },
            confirmButton = {
                TextButton(onClick = { vm.nonaktifkanBahan(b); nonaktifBahan = null }) {
                    Text(stringResource(R.string.ya))
                }
            },
            dismissButton = {
                TextButton(onClick = { nonaktifBahan = null }) {
                    Text(stringResource(R.string.batal))
                }
            },
        )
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

/** Satu kartu bahan di daftar master: harga, stok, tombol Ubah/Beli/Nonaktifkan. */
@Composable
private fun KartuBahan(
    bahan: BahanBaku,
    onUbah: () -> Unit,
    onBeli: () -> Unit,
    onNonaktif: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(bahan.nama, style = MaterialTheme.typography.titleMedium)
            Text(
                RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (bahan.satuanBeliEfektif != bahan.satuan) {
                Text(
                    stringResource(
                        R.string.bahan_konversi_info,
                        bahan.satuanBeliEfektif,
                        formatJumlah(bahan.faktorKonversiEfektif),
                        bahan.satuan,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                stringResource(R.string.bahan_stok) + ": " + formatJumlah(bahan.stok) + " " + bahan.satuan +
                    if (bahan.stok <= bahan.stokMinimum) " — " + stringResource(R.string.produk_stok_menipis) else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (bahan.stok <= bahan.stokMinimum) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onUbah) { Text(stringResource(R.string.edit)) }
                OutlinedButton(onClick = onBeli) { Text(stringResource(R.string.bahan_beli)) }
                OutlinedButton(onClick = onNonaktif) { Text(stringResource(R.string.bahan_nonaktif)) }
            }
        }
    }
}

/** Satu kartu riwayat pembelian bahan. */
@Composable
private fun KartuRiwayatBeli(
    pembelian: PembelianBahan,
    petaBahan: Map<String, BahanBaku>,
) {
    val namaBahan = petaBahan[pembelian.bahanId]?.nama ?: stringResource(R.string.bahan_judul)
    val satuanPakai = petaBahan[pembelian.bahanId]?.satuan ?: ""
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                namaBahan + " — " + formatJumlah(pembelian.qtyBeli) + " " + pembelian.satuanBeli,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.bahan_riwayat_total) + ": " +
                    RupiahFormatter.format(pembelian.totalHarga),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.bahan_riwayat_harga_baru) + ": " +
                    RupiahFormatter.format(pembelian.hargaRataBaru) + " / " + satuanPakai,
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                TanggalFormatter.tanggal(pembelian.createdAt),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * Satu baris resep draft: nama + subtotal, lalu jumlah yang bisa diubah.
 * Teks jumlah diingat per (bahan, cara, hasil) — ganti cara/hasil me-reset teks
 * ke nilai konversi yang benar, tapi mengetik tidak me-reset teks.
 */
@Composable
private fun BarisResepEdit(
    bahan: BahanBaku,
    qtyTampil: Double,
    caraBatch: Boolean,
    hasilBatch: Int,
    onQty: (Double) -> Unit,
    onHapus: () -> Unit,
) {
    var qtyTeks by remember(bahan.id, caraBatch, hasilBatch) { mutableStateOf(formatJumlah(qtyTampil)) }
    val subtotal = hitungHppMenu(listOf(BarisResep(qtyTampil, bahan.hargaPerSatuan)))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                bahan.nama,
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
                label = {
                    Text(
                        stringResource(
                            if (caraBatch) R.string.hpp_resep_qty_batch else R.string.resep_qty,
                        ),
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.width(140.dp),
            )
            Text(
                bahan.satuan + " × " + RupiahFormatter.format(bahan.hargaPerSatuan),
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

/** Form tambah/ubah bahan baku (termasuk konversi satuan beli → pakai). */
@Composable
private fun DialogBahan(
    ada: BahanBaku?,
    onSimpan: (String, String, String, Double, Long, Double, Double) -> Unit,
    onBatal: () -> Unit,
) {
    var nama by remember { mutableStateOf(ada?.nama ?: "") }
    var satuan by remember { mutableStateOf(ada?.satuan ?: "") }
    var satuanBeli by remember { mutableStateOf(ada?.satuanBeli ?: "") }
    var faktor by remember { mutableStateOf(ada?.faktorKonversi?.let { formatJumlah(it) } ?: "") }
    var harga by remember { mutableStateOf(ada?.hargaPerSatuan?.toString() ?: "") }
    var stok by remember { mutableStateOf(ada?.let { formatJumlah(it.stok) } ?: "") }
    var stokMin by remember { mutableStateOf(ada?.let { formatJumlah(it.stokMinimum) } ?: "") }
    val faktorVal = parseJumlahDesimal(faktor)

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(if (ada == null) R.string.bahan_tambah else R.string.bahan_edit_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text(stringResource(R.string.bahan_nama)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = satuan, onValueChange = { satuan = it }, label = { Text(stringResource(R.string.bahan_satuan_pakai)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = satuanBeli, onValueChange = { satuanBeli = it }, label = { Text(stringResource(R.string.bahan_satuan_beli)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = faktor, onValueChange = { faktor = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text(stringResource(R.string.bahan_faktor)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                if (satuanBeli.isNotBlank() && satuan.isNotBlank() && faktorVal != null) {
                    Text(
                        stringResource(
                            R.string.bahan_konversi_info,
                            satuanBeli.trim(),
                            formatJumlah(faktorVal),
                            satuan.trim(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                OutlinedTextField(value = harga, onValueChange = { harga = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.bahan_harga)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stok, onValueChange = { stok = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text(stringResource(R.string.bahan_stok)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stokMin, onValueChange = { stokMin = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text(stringResource(R.string.bahan_stok_minimum)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSimpan(
                        nama,
                        satuan,
                        satuanBeli,
                        faktorVal ?: 0.0,
                        harga.toLongOrNull() ?: -1,
                        parseJumlahDesimal(stok) ?: 0.0,
                        parseJumlahDesimal(stokMin) ?: 0.0,
                    )
                },
                enabled = nama.isNotBlank(),
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}

/**
 * Dialog beli bahan dari supplier: jumlah dalam satuan beli + harga per satuan beli.
 * Menampilkan total bayar dan harga rata-rata baru per satuan pakai sebelum disimpan.
 */
@Composable
private fun DialogBeliBahan(
    bahan: BahanBaku,
    onSimpan: (Double, Long) -> Unit,
    onBatal: () -> Unit,
) {
    var qty by remember { mutableStateOf("") }
    var harga by remember { mutableStateOf("") }
    val qtyVal = parseJumlahDesimal(qty) ?: 0.0
    val hargaVal = harga.toLongOrNull() ?: -1L
    val total = (qtyVal * hargaVal.coerceAtLeast(0)).roundToLong()
    val hargaRataBaru = if (qtyVal > 0 && hargaVal >= 0) {
        hitungHargaRataRata(
            bahan.stok, bahan.hargaPerSatuan,
            qtyVal * bahan.faktorKonversiEfektif,
            hargaVal.toDouble() / bahan.faktorKonversiEfektif,
        )
    } else {
        bahan.hargaPerSatuan
    }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.bahan_beli_judul) + " — " + bahan.nama) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.bahan_stok) + ": " + formatJumlah(bahan.stok) + " " + bahan.satuan +
                        " • " + RupiahFormatter.format(bahan.hargaPerSatuan) + " / " + bahan.satuan,
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(value = qty, onValueChange = { qty = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text(stringResource(R.string.bahan_beli_qty, bahan.satuanBeliEfektif)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = harga, onValueChange = { harga = it.filter(Char::isDigit) }, label = { Text(stringResource(R.string.bahan_beli_harga, bahan.satuanBeliEfektif)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Text(
                    stringResource(R.string.bahan_beli_total) + ": " + RupiahFormatter.format(total),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    stringResource(R.string.bahan_beli_harga_baru) + ": " +
                        RupiahFormatter.format(hargaRataBaru) + " / " + bahan.satuan,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSimpan(qtyVal, hargaVal) },
                enabled = qtyVal > 0 && hargaVal >= 0,
            ) { Text(stringResource(R.string.simpan)) }
        },
        dismissButton = {
            TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) }
        },
    )
}
