package com.pospintar.app.ui.screens.inventori

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.screens.auth.KerangkaLayar
import com.pospintar.app.ui.screens.auth.TeksPesan
import com.pospintar.app.ui.viewmodel.ImporProdukViewModel
import com.pospintar.app.util.AlasanGalatImpor
import com.pospintar.app.util.HasilValidasiImpor
import com.pospintar.app.util.ImporProduk
import com.pospintar.app.util.RupiahFormatter

/** Jenis file yang ditawarkan pemilih file. CSV sering berlabel text/plain atau octet-stream. */
private val MIME_IMPOR = arrayOf(
    "text/csv", "text/comma-separated-values", "text/plain", "application/csv",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream",
)

private const val GALAT_DITAMPILKAN = 30
private const val CONTOH_DITAMPILKAN = 5

/**
 * Produk & Stok → ⋮ → Impor Produk (R46-AC1): unduh template, pilih CSV/XLSX, pratinjau
 * jumlah baris valid/galat, lalu simpan. Tanpa internet.
 */
@Composable
fun ImporProdukScreen(
    onKembali: () -> Unit,
    vm: ImporProdukViewModel = viewModel(factory = ImporProdukViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val simpanTemplate = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { vm.tulisTemplate(it) }
    val pilihFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vm.fileDipilih(it) }
    val namaTemplate = stringResource(R.string.impor_nama_template)

    KerangkaLayar(stringResource(R.string.impor_judul), onKembali) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.impor_penjelasan), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        stringResource(R.string.impor_kolom, ImporProduk.KOLOM.joinToString(", ")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { simpanTemplate.launch(namaTemplate) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.impor_unduh_template)) }
                    Button(
                        onClick = { pilihFile.launch(MIME_IMPOR) },
                        enabled = !s.sedangProses,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.impor_pilih_file)) }
                }
            }
            TeksPesan(s.pesan)
            if (s.sedangProses) {
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(Modifier.padding(4.dp))
                        Text(stringResource(R.string.impor_memproses), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            s.tersimpan?.let { n ->
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.impor_selesai, n), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        OutlinedButton(onClick = vm::ulang, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(stringResource(R.string.impor_lagi))
                        }
                    }
                }
            }

            s.pratinjau?.let { p ->
                s.namaFile?.let {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(it, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.titleSmall)
                    }
                }
                if (p.kolomHilang.isNotEmpty()) {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            stringResource(R.string.impor_kolom_hilang, p.kolomHilang.joinToString(", ")),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                } else {
                    PratinjauImpor(p, sedangProses = s.sedangProses, onSimpan = vm::simpan)
                }
            }
        }
    }
}

@Composable
private fun PratinjauImpor(p: HasilValidasiImpor, sedangProses: Boolean, onSimpan: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        stringResource(R.string.impor_ringkas_valid, p.valid.size),
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), color = if (p.galat.isEmpty()) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        stringResource(R.string.impor_ringkas_galat, p.galat.size),
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (p.galat.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
        if (p.valid.isNotEmpty()) {
            Text(stringResource(R.string.impor_contoh), style = MaterialTheme.typography.titleSmall)
            p.valid.take(CONTOH_DITAMPILKAN).forEach { b ->
                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Text(
                        stringResource(
                            R.string.impor_contoh_baris, b.nama, b.kategori, RupiahFormatter.format(b.hargaJual),
                            b.stok?.toString() ?: "-",
                        ),
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        if (p.galat.isNotEmpty()) {
            Text(stringResource(R.string.impor_daftar_galat), style = MaterialTheme.typography.titleSmall)
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.errorContainer) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    p.galat.take(GALAT_DITAMPILKAN).forEach { g ->
                        Text(
                            stringResource(R.string.impor_galat_baris, g.nomorBaris, stringResource(teksAlasan(g.alasan))),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                    if (p.galat.size > GALAT_DITAMPILKAN) {
                        Text(
                            stringResource(R.string.impor_galat_lainnya, p.galat.size - GALAT_DITAMPILKAN),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }
        Button(
            onClick = onSimpan,
            enabled = p.valid.isNotEmpty() && !sedangProses,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.impor_simpan, p.valid.size)) }
    }
}

private fun teksAlasan(a: AlasanGalatImpor): Int = when (a) {
    AlasanGalatImpor.NAMA_KOSONG -> R.string.impor_galat_nama_kosong
    AlasanGalatImpor.NAMA_TERLALU_PANJANG -> R.string.impor_galat_nama_panjang
    AlasanGalatImpor.HARGA_JUAL_TIDAK_VALID -> R.string.impor_galat_harga_jual
    AlasanGalatImpor.HARGA_MODAL_TIDAK_VALID -> R.string.impor_galat_harga_modal
    AlasanGalatImpor.STOK_TIDAK_VALID -> R.string.impor_galat_stok
    AlasanGalatImpor.BARCODE_TIDAK_VALID -> R.string.impor_galat_barcode
    AlasanGalatImpor.BARCODE_GANDA_DI_FILE -> R.string.impor_galat_barcode_ganda
    AlasanGalatImpor.BARCODE_SUDAH_ADA -> R.string.impor_galat_barcode_ada
    AlasanGalatImpor.NAMA_SUDAH_ADA -> R.string.impor_galat_nama_ada
    AlasanGalatImpor.FAVORIT_TIDAK_VALID -> R.string.impor_galat_favorit
}
