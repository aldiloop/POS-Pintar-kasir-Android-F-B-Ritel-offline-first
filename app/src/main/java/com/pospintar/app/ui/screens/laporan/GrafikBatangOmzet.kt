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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import com.pospintar.app.R
import com.pospintar.app.data.dao.OmzetHarian
import com.pospintar.app.data.dao.OmzetPerJam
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
    // Gaya label dihitung di scope composable: MaterialTheme tidak bisa dipakai di dalam Canvas (DrawScope).
    val gayaLabel = MaterialTheme.typography.labelSmall.copy(color = warnaTeks)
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
    val total = tampil.sumOf { it.omzet }
    // Deskripsi aksesibilitas (T16.6, R24-AC3): ringkasan angka untuk pembaca layar.
    val deskripsi = "Grafik omzet ${tampil.size} hari, total ${RupiahFormatter.format(total)}, " +
        "tertinggi ${RupiahFormatter.ringkas(maks)}"
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = deskripsi },
    ) {
        Text(
            text = stringResource(R.string.laporan_grafik_tertinggi, RupiahFormatter.ringkas(maks)),
            style = MaterialTheme.typography.labelSmall,
            color = warnaTeks,
            modifier = Modifier.padding(start = 8.dp),
        )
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
                    style = gayaLabel,
                )
                drawText(
                    textMeasurer = pengukur,
                    text = label,
                    topLeft = Offset(i * jarak + (jarak - hasil.size.width) / 2f, size.height - 20.dp.toPx()),
                    style = gayaLabel,
                )
            }
        }
        Text(
            text = stringResource(R.string.laporan_grafik_total, tampil.size, RupiahFormatter.format(total)),
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
    }
}

/**
 * Grafik batang omzet per jam hari ini (T16.6, R24-AC2): dipakai saat periode HARI_INI.
 * Label jam "07" dst.; kosong bila belum ada transaksi hari ini.
 */
@Composable
fun GrafikBatangPerJam(
    data: List<OmzetPerJam>,
    modifier: Modifier = Modifier,
) {
    val warnaBatang = MaterialTheme.colorScheme.primary
    val warnaTeks = MaterialTheme.colorScheme.onSurfaceVariant
    val tampil = data.filter { it.omzet > 0 }.sortedBy { it.jam }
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
    val total = tampil.sumOf { it.omzet }
    val deskripsi = "Grafik omzet per jam hari ini, total ${RupiahFormatter.format(total)}, " +
        "tertinggi ${RupiahFormatter.ringkas(maks)}"
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = deskripsi },
    ) {
        Text(
            text = stringResource(R.string.laporan_grafik_tertinggi, RupiahFormatter.ringkas(maks)),
            style = MaterialTheme.typography.labelSmall,
            color = warnaTeks,
            modifier = Modifier.padding(start = 8.dp),
        )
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
            }
        }
        Text(
            text = tampil.joinToString("  ") { "%02d".format(it.jam) },
            style = MaterialTheme.typography.labelSmall,
            color = warnaTeks,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
        Text(
            text = stringResource(R.string.laporan_grafik_total, tampil.size, RupiahFormatter.format(total)),
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
        )
    }
}


/**
 * Grafik garis + area omzet per hari (desain Stitch "Penjualan Harian"). Data sama dengan
 * [GrafikBatangOmzet]; ≤ 7 titik berlabel nama hari, lebih dari itu berlabel tanggal.
 */
@Composable
fun GrafikGarisOmzet(
    data: List<OmzetHarian>,
    modifier: Modifier = Modifier,
) {
    val pengukur = rememberTextMeasurer()
    val warnaGaris = MaterialTheme.colorScheme.primary
    val warnaArea = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    val warnaKisi = MaterialTheme.colorScheme.outlineVariant
    val warnaTeks = MaterialTheme.colorScheme.onSurfaceVariant
    val gayaLabel = MaterialTheme.typography.labelMedium.copy(color = warnaTeks)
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
    val total = tampil.sumOf { it.omzet }
    val lokal = Locale("id", "ID")
    val label = tampil.map { h ->
        runCatching {
            val t = LocalDate.parse(h.tanggal)
            if (tampil.size <= 7) t.dayOfWeek.getDisplayName(TextStyle.SHORT, lokal) else t.dayOfMonth.toString()
        }.getOrDefault(h.tanggal.takeLast(2))
    }
    val deskripsi = stringResource(R.string.laporan_grafik_total, tampil.size, RupiahFormatter.format(total))
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = deskripsi }) {
        Text(
            text = stringResource(R.string.laporan_grafik_tertinggi, RupiahFormatter.ringkas(maks)),
            style = MaterialTheme.typography.labelSmall,
            color = warnaTeks,
        )
        Canvas(Modifier.fillMaxWidth().height(180.dp).padding(horizontal = 8.dp)) {
            val bawahLabel = 24.dp.toPx()
            val tinggi = size.height - bawahLabel
            val atas = 8.dp.toPx()
            val n = tampil.size
            val jarak = if (n > 1) size.width / (n - 1) else 0f
            fun x(i: Int) = if (n > 1) i * jarak else size.width / 2f
            fun y(v: Long) = atas + (tinggi - atas) * (1f - v.toFloat() / maks.toFloat())
            for (k in 0..2) {
                val yy = atas + (tinggi - atas) * k / 2f
                drawLine(warnaKisi, Offset(0f, yy), Offset(size.width, yy), strokeWidth = 1.dp.toPx())
            }
            val garis = Path()
            tampil.forEachIndexed { i, h -> if (i == 0) garis.moveTo(x(i), y(h.omzet)) else garis.lineTo(x(i), y(h.omzet)) }
            val area = Path().apply {
                addPath(garis)
                lineTo(x(n - 1), tinggi)
                lineTo(x(0), tinggi)
                close()
            }
            drawPath(area, warnaArea)
            drawPath(garis, warnaGaris, style = Stroke(width = 3.dp.toPx()))
            val langkahLabel = if (n <= 7) 1 else (n + 6) / 7
            tampil.forEachIndexed { i, h ->
                drawCircle(warnaGaris, radius = 4.dp.toPx(), center = Offset(x(i), y(h.omzet)))
                if (i % langkahLabel == 0 || i == n - 1) {
                    val hasil = pengukur.measure(label[i], style = gayaLabel)
                    val lx = (x(i) - hasil.size.width / 2f).coerceIn(0f, (size.width - hasil.size.width).coerceAtLeast(0f))
                    drawText(textMeasurer = pengukur, text = label[i], topLeft = Offset(lx, size.height - 18.dp.toPx()), style = gayaLabel)
                }
            }
        }
    }
}
