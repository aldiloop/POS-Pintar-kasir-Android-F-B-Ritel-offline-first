package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.payment.HasilOcrBukti
import com.pospintar.app.ui.screens.auth.DialogPersetujuanManager
import com.pospintar.app.ui.viewmodel.PoinCekQris
import com.pospintar.app.ui.viewmodel.bolehSudahCekQris
import com.pospintar.app.util.RupiahFormatter

/**
 * Konfirmasi QRIS statis yang ramah kasir (bagian 1), pengganti form nomor referensi / 4 digit /
 * alasan. Metode bayar sudah dipilih di langkah sebelumnya.
 * - Nominal ≤ ambang: satu tap "Sudah cek, uang masuk".
 * - Nominal > ambang: checklist 3 poin (nama merchant, nominal, status Berhasil) + "Centang semua".
 * - "Foto bukti" opsional (disarankan di atas ambang), "Verifikasi nanti" agar antrean jalan.
 * - Total manual di atas batas: PIN Manager/Owner diminta dulu (aturan lama tetap berlaku).
 */
@Composable
fun PanelKonfirmasiQris(
    jumlah: Long,
    namaMerchant: String?,
    perluChecklist: Boolean,
    butuhPin: Boolean,
    batasManual: Long,
    sibuk: Boolean,
    foto: ImageBitmap?,
    adaFoto: Boolean,
    ocr: HasilOcrBukti?,
    onSudahCek: (checklistLengkap: Boolean, penyetujuId: String?) -> Unit,
    onVerifikasiNanti: (penyetujuId: String?) -> Unit,
    onFoto: () -> Unit,
    onHapusFoto: () -> Unit,
) {
    var dicentang by remember { mutableStateOf(emptySet<PoinCekQris>()) }
    // Aksi yang menunggu PIN Manager: true = sudah cek, false = verifikasi nanti.
    var menungguPin by remember { mutableStateOf<Boolean?>(null) }
    val lengkap = dicentang.containsAll(PoinCekQris.entries)
    val bolehSudahCek = bolehSudahCekQris(perluChecklist, dicentang, sibuk)
    val skema = MaterialTheme.colorScheme

    menungguPin?.let { sudahCek ->
        DialogPersetujuanManager(
            alasan = stringResource(R.string.manual_butuh_manager),
            onDisetujui = { penyetuju ->
                menungguPin = null
                if (sudahCek) onSudahCek(lengkap, penyetuju.id) else onVerifikasiNanti(penyetuju.id)
            },
            onBatal = { menungguPin = null },
        )
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (perluChecklist) {
            Surface(shape = RoundedCornerShape(16.dp), color = skema.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.qris_cek_judul),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { dicentang = PoinCekQris.entries.toSet() }, enabled = !lengkap) {
                            Text(stringResource(R.string.qris_centang_semua))
                        }
                    }
                    for (poin in PoinCekQris.entries) {
                        val teks = when (poin) {
                            PoinCekQris.NAMA_MERCHANT -> if (namaMerchant != null) {
                                stringResource(R.string.qris_cek_merchant_nama, namaMerchant)
                            } else {
                                stringResource(R.string.qris_cek_merchant)
                            }
                            PoinCekQris.NOMINAL -> stringResource(R.string.qris_cek_nominal, RupiahFormatter.format(jumlah))
                            PoinCekQris.STATUS_BERHASIL -> stringResource(R.string.qris_cek_berhasil)
                        }
                        val centang = poin in dicentang
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                                value = centang, role = Role.Checkbox,
                                onValueChange = { dicentang = if (it) dicentang + poin else dicentang - poin },
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = centang, onCheckedChange = null)
                            Text(teks, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        } else {
            Text(stringResource(R.string.qris_satu_tap_info), style = MaterialTheme.typography.bodyMedium, color = skema.onSurfaceVariant)
        }

        // Foto bukti: opsional, satu tap, tersimpan privat & dihapus otomatis.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (adaFoto && foto != null) {
                Image(
                    foto, contentDescription = stringResource(R.string.qris_foto_thumbnail),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)),
                )
            }
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onFoto, enabled = !sibuk, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            stringResource(if (adaFoto) R.string.qris_foto_ulang else R.string.qris_foto_bukti),
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    if (adaFoto) {
                        TextButton(onClick = onHapusFoto, enabled = !sibuk, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.qris_foto_hapus))
                        }
                    }
                }
                Text(stringResource(R.string.qris_foto_keterangan), style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant)
                if (perluChecklist && !adaFoto) {
                    Text(stringResource(R.string.qris_foto_disarankan), style = MaterialTheme.typography.bodySmall, color = skema.tertiary)
                }
            }
        }
        when (ocr) {
            HasilOcrBukti.Cocok -> Text(stringResource(R.string.qris_ocr_cocok), color = skema.primary, style = MaterialTheme.typography.bodyMedium)
            is HasilOcrBukti.TidakCocok -> KartuInfo(
                stringResource(R.string.qris_ocr_beda, RupiahFormatter.format(ocr.terbaca), RupiahFormatter.format(jumlah)),
                galat = true,
            )
            HasilOcrBukti.TidakTerbaca -> Text(stringResource(R.string.qris_ocr_tidak_terbaca), style = MaterialTheme.typography.bodySmall)
            null -> Unit
        }
        if (butuhPin) {
            Text(
                stringResource(R.string.manual_pinjaman_pin, RupiahFormatter.format(batasManual)),
                style = MaterialTheme.typography.bodySmall, color = skema.error,
            )
        }
        Button(
            onClick = { if (butuhPin) menungguPin = true else onSudahCek(lengkap, null) },
            enabled = bolehSudahCek,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            if (sibuk) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = skema.onPrimary)
            } else {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Text(stringResource(R.string.qris_sudah_cek), modifier = Modifier.padding(start = 8.dp))
            }
        }
        OutlinedButton(
            onClick = { if (butuhPin) menungguPin = false else onVerifikasiNanti(null) },
            enabled = !sibuk,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.qris_verifikasi_nanti), modifier = Modifier.padding(start = 8.dp))
        }
        Text(stringResource(R.string.qris_verifikasi_nanti_info), style = MaterialTheme.typography.bodySmall, color = skema.onSurfaceVariant)
    }
}
