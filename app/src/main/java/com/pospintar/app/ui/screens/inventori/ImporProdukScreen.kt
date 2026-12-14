package com.pospintar.app.ui.screens.inventori

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.pospintar.app.ui.screens.KartuPos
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
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Stitch terbaru: langkah template dan pilih file dalam kartu netral, tanpa kotak berwarna.
            KartuPos(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.impor_penjelasan), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.impor_kolom, ImporProduk.KOLOM.joinToString(", ")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(
                        onClick = { simpanTemplate.launch(namaTemplate) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.impor_unduh_template))
                    }
                }
            }
            KartuPos(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    s.namaFile?.let {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(it, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        }
                    }
                    Button(
                        onClick = { pilihFile.launch(MIME_IMPOR) },
                        enabled = !s.sedangProses,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.impor_pilih_file)) }
                }
            }
            TeksPesan(s.pesan)
            if (s.sedangProses) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                    Text(stringResource(R.string.impor_memproses), style = MaterialTheme.typography.bodyMedium)
                }
            }
            s.tersimpan?.let { n ->
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.impor_selesai, n), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        }
                        OutlinedButton(onClick = vm::ulang, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.impor_lagi))
                        }
                    }
                }
            }

            s.pratinjau?.let { p ->
                if (p.kolomHilang.isNotEmpty()) {
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            stringResource(R.string.impor_kolom_hilang, p.kolomHilang.joinToString(", ")),
                            modifier = Modifier.padding(12.dp),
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
        // Ringkasan pemeriksaan: satu kartu, baris valid (hijau) dan bermasalah (merah bila ada).
        KartuPos(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.impor_ringkas_valid, p.valid.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(R.string.impor_ringkas_galat, p.galat.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (p.galat.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
            }
        }
        if (p.valid.isNotEmpty()) {
            JudulSeksiImpor(stringResource(R.string.impor_contoh))
            KartuPos(Modifier.fillMaxWidth()) {
                p.valid.take(CONTOH_DITAMPILKAN).forEachIndexed { i, b ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        stringResource(
                            R.string.impor_contoh_baris, b.nama, b.kategori, RupiahFormatter.format(b.hargaJual),
                            b.stok?.toString() ?: "-",
                        ),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        if (p.galat.isNotEmpty()) {
            JudulSeksiImpor(stringResource(R.string.impor_daftar_galat))
            KartuPos(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    p.galat.take(GALAT_DITAMPILKAN).forEach { g ->
                        Text(
                            stringResource(R.string.impor_galat_baris, g.nomorBaris, stringResource(teksAlasan(g.alasan))),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    val sisa = galatTersembunyi(p.galat.size)
                    if (sisa > 0) {
                        Text(
                            stringResource(R.string.impor_galat_lainnya, sisa),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun JudulSeksiImpor(teks: String) {
    Text(
        teks,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    )
}

/** Jumlah baris bermasalah yang tidak ditampilkan (hanya [GALAT_DITAMPILKAN] pertama yang dirinci). */
internal fun galatTersembunyi(jumlahGalat: Int): Int = (jumlahGalat - GALAT_DITAMPILKAN).coerceAtLeast(0)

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
