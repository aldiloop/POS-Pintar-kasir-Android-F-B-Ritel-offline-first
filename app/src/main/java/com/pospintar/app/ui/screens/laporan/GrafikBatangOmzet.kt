package com.pospintar.app.ui.screens.laporan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.util.RupiahFormatter

/**
 * Grafik batang omzet per hari (T16.4, R24-AC2) — Compose Canvas murni, tanpa library.
 * Menampilkan maksimal 14 hari terakhir; bila data kosong, tampil pesan kosong.
 */
@Composable
fun GrafikBatangOmzet(
    data: List<OmzetHarian>,
    modifier: Modifier = Modifier,
) {
    val pengukur = rememberTextMeasurer()
    val warnaBatang = MaterialTheme.colorScheme.primary
    val warnaTeks = MaterialTheme.colorScheme.onSurfaceVariant
    val tampil = data.takeLast(14)
    if (tampil.isEmpty()) {
        Text(
            text = stringResource(R.string.laporan_grafik_kosong),
            style = MaterialTheme.typography.bodyMedium,
            color = warnaTeks,
            modifier = modifier.padding(8.dp),
        )
        return
    }
    val maks = tampil.maxOf { it.omzet }.coerceAtLeast(1L)
    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(horizontal = 8.dp),
        ) {
            val lebarBatang = size.width / tampil.size * 0.6f
            val jarak = size.width / tampil.size
            val tinggiGrafik = size.height - 28.dp.toPx()
            tampil.forEachIndexed { i, h ->
                val tinggi = (h.omzet.toFloat() / maks.toFloat()) * tinggiGrafik
                val x = i * jarak + (jarak - lebarBatang) / 2f
                drawRoundRect(
                    color = warnaBatang,
                    topLeft = Offset(x, tinggiGrafik - tinggi),
                    size = Size(lebarBatang, tinggi.coerceAtLeast(2.dp.toPx())),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                val label = h.tanggal.substring(5) // "MM-dd"
                val hasil = pengukur.measure(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(color = warnaTeks),
                )
                drawText(
                    textMeasurer = pengukur,
                    text = label,
                    topLeft = Offset(i * jarak + (jarak - hasil.size.width) / 2f, size.height - 20.dp.toPx()),
                    style = MaterialTheme.typography.labelSmall.copy(color = warnaTeks),
                )
            }
        }
        val total = tampil.sumOf { it.omzet }
        Text(
            text = stringResource(R.string.laporan_grafik_total, tampil.size, RupiahFormatter.format(total)),
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
    }
}
