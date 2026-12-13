package com.pospintar.app.ui.screens.laporan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.util.DataGrafik
import com.pospintar.app.util.RupiahFormatter
import com.pospintar.app.util.TitikGrafik

/**
 * Grafik batang omzet (T16.4/T16.6, R24-AC2): Compose Canvas murni, tanpa library chart.
 *
 * - Sumbu X utuh: hari/jam tanpa transaksi tetap ada (nilai 0), jadi data 1 hari tidak menjadi
 *   satu balok selebar grafik. Lebar batang dibatasi maks. 32 dp, jarak antarbatang rata, sudut
 *   atas membulat.
 * - Sumbu Y: garis bantu dari [DataGrafik.skalaY] dengan label ringkas (rb/jt).
 * - Batang tertinggi diberi warna penuh; batang lain warna lebih muda. Ketuk batang untuk melihat
 *   nominal lengkap (Rp24.000) di baris info atas.
 * - Semua 0: empty state "Belum ada transaksi".
 *
 * [judulTotal] = teks ringkasan di bawah grafik (contoh "Total 7 hari: Rp…").
 */
@Composable
fun GrafikBatangOmzet(
    titik: List<TitikGrafik>,
    judulTotal: String,
    modifier: Modifier = Modifier,
) {
    val warnaTeks = MaterialTheme.colorScheme.onSurfaceVariant
    if (DataGrafik.kosong(titik)) {
        Box(modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.laporan_grafik_belum_ada),
                style = MaterialTheme.typography.bodyMedium,
                color = warnaTeks,
            )
        }
        return
    }
    val pengukur = rememberTextMeasurer()
    val skema = MaterialTheme.colorScheme
    val warnaTertinggi = skema.primary
    val warnaBatang = skema.primary.copy(alpha = 0.45f)
    val warnaTerpilih = skema.tertiary
    val warnaKisi = skema.outlineVariant
    // Gaya label dihitung di scope composable: MaterialTheme tidak bisa dipakai di dalam DrawScope.
    val gayaLabel = MaterialTheme.typography.labelSmall.copy(color = warnaTeks)
    val tertinggi = DataGrafik.indeksTertinggi(titik)
    val skala = DataGrafik.skalaY(titik.maxOf { it.nilai })
    val atasSkala = skala.last().coerceAtLeast(1L)
    var terpilih by remember(titik) { mutableStateOf<Int?>(null) }
    val sorot = terpilih ?: tertinggi
    // Deskripsi aksesibilitas (T16.6, R24-AC3): ringkasan angka untuk pembaca layar.
    val deskripsi = judulTotal + (tertinggi?.let { ", " + stringResource(R.string.laporan_grafik_tertinggi, titik[it].labelLengkap + " " + RupiahFormatter.format(titik[it].nilai)) } ?: "")

    Column(modifier.semantics(mergeDescendants = true) { contentDescription = deskripsi }) {
        sorot?.let { i ->
            val t = titik[i]
            Text(
                text = stringResource(
                    if (terpilih == null) R.string.laporan_grafik_info_tertinggi else R.string.laporan_grafik_info,
                    t.labelLengkap,
                    RupiahFormatter.format(t.nilai),
                ),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (terpilih == null) warnaTeks else skema.onSurface,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(top = 8.dp)
                .pointerInput(titik) {
                    detectTapGestures { pos ->
                        val kiri = lebarSumbuY(pengukur, skala, gayaLabel).toFloat() + 8.dp.toPx()
                        val slot = (size.width - kiri) / titik.size
                        if (slot > 0 && pos.x >= kiri) {
                            val i = ((pos.x - kiri) / slot).toInt().coerceIn(0, titik.lastIndex)
                            terpilih = if (terpilih == i) null else i
                        }
                    }
                },
        ) {
            val kiri = lebarSumbuY(pengukur, skala, gayaLabel).toFloat() + 8.dp.toPx()
            val bawah = 22.dp.toPx()
            val atas = 6.dp.toPx()
            val tinggiPlot = size.height - bawah - atas
            val lebarPlot = size.width - kiri
            fun y(v: Long) = atas + tinggiPlot * (1f - v.toFloat() / atasSkala.toFloat())

            // Garis bantu + label nominal ringkas di kiri.
            for (v in skala) {
                val yy = y(v)
                drawLine(warnaKisi, Offset(kiri, yy), Offset(size.width, yy), strokeWidth = 1.dp.toPx())
                val teks = RupiahFormatter.ringkas(v)
                val ukur = pengukur.measure(teks, gayaLabel)
                drawText(ukur, topLeft = Offset(kiri - 8.dp.toPx() - ukur.size.width, yy - ukur.size.height / 2f))
            }

            val slot = lebarPlot / titik.size
            // Label berdempetan di layar sempit ("Kam 10Jum 11"): pakai bagian terakhir saja ("10").
            val jarakLabel = 4.dp.toPx()
            val langkahLabel = titik.indexOfFirst { it.tampilLabel }.let { awal ->
                titik.withIndex().firstOrNull { it.index > awal && it.value.tampilLabel }?.index?.minus(awal) ?: 1
            }.coerceAtLeast(1)
            val labelPendek = titik.filter { it.tampilLabel }
                .any { pengukur.measure(it.label, gayaLabel).size.width + jarakLabel > slot * langkahLabel }
            val lebarBatang = (slot * 0.6f).coerceIn(minOf(20.dp.toPx(), slot * 0.8f), 32.dp.toPx())
            val radius = minOf(6.dp.toPx(), lebarBatang / 2f)
            titik.forEachIndexed { i, t ->
                val tengah = kiri + slot * i + slot / 2f
                if (t.nilai > 0) {
                    // Nilai kecil tetap terlihat (min. 2 dp) tetapi proporsional terhadap skala.
                    val atasBatang = minOf(y(t.nilai), y(0) - 2.dp.toPx())
                    val warna = when (i) {
                        terpilih -> warnaTerpilih
                        tertinggi -> warnaTertinggi
                        else -> warnaBatang
                    }
                    val jalur = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = tengah - lebarBatang / 2f, top = atasBatang,
                                right = tengah + lebarBatang / 2f, bottom = y(0),
                                topLeftCornerRadius = CornerRadius(radius, radius),
                                topRightCornerRadius = CornerRadius(radius, radius),
                                bottomLeftCornerRadius = CornerRadius.Zero,
                                bottomRightCornerRadius = CornerRadius.Zero,
                            ),
                        )
                    }
                    drawPath(jalur, warna)
                }
                if (t.tampilLabel) {
                    val teks = if (labelPendek) t.label.substringAfterLast(' ') else t.label
                    val ukur = pengukur.measure(teks, gayaLabel)
                    val lx = (tengah - ukur.size.width / 2f).coerceIn(kiri, (size.width - ukur.size.width).coerceAtLeast(kiri))
                    drawText(ukur, topLeft = Offset(lx, size.height - bawah + 4.dp.toPx()))
                }
            }
        }
        Text(
            text = judulTotal + " · " + stringResource(R.string.laporan_grafik_ketuk),
            style = MaterialTheme.typography.bodySmall,
            color = warnaTeks,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Lebar kolom label sumbu Y (px) = label skala terlebar. */
private fun lebarSumbuY(
    pengukur: androidx.compose.ui.text.TextMeasurer,
    skala: List<Long>,
    gaya: androidx.compose.ui.text.TextStyle,
): Int = skala.maxOf { pengukur.measure(RupiahFormatter.ringkas(it), gaya).size.width }
