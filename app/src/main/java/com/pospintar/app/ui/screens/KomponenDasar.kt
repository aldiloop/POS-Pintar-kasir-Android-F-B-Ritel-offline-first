package com.pospintar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.pospintar.app.ui.theme.LocalWarnaPos
import com.pospintar.app.ui.theme.RadiusPos

/*
 * Komponen dasar design system Stitch (docs/desain-stitch-pos-pintar.md, "Elevation & Depth",
 * "Shapes"). Parameternya sama persis dengan Card/FilterChip Material 3, hanya nilai bawaannya
 * yang berbeda, sehingga perilaku (klik, aksesibilitas, status nonaktif) tidak berubah.
 */

/** Nilai bawaan [KartuPos]. */
object KartuPosDefaults {
    /** Kartu putih (gelap: satu tingkat di atas latar). */
    @Composable
    fun warna(): CardColors = CardDefaults.cardColors(containerColor = LocalWarnaPos.current.kartu)

    /** Garis tepi 1 dp lembut pengganti isian abu-abu datar. */
    @Composable
    fun garis(): BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
}

/** Kartu POS Pintar: putih, sudut 16 dp, garis tepi 1 dp. Pengganti [Card] bawaan. */
@Composable
fun KartuPos(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(RadiusPos.kartu),
    colors: CardColors = KartuPosDefaults.warna(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = KartuPosDefaults.garis(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        content = content,
    )
}

/** Varian [KartuPos] yang bisa diketuk. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KartuPos(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(RadiusPos.kartu),
    colors: CardColors = KartuPosDefaults.warna(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = KartuPosDefaults.garis(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
        content = content,
    )
}

/** Bentuk chip: radius 12 dp (bukan pill) dan tinggi sentuh 48 dp. */
private val BentukChip = RoundedCornerShape(RadiusPos.chip)

/** Nilai bawaan [ChipPilihan]. */
object ChipPilihanDefaults {
    /** Terpilih = wadah hijau (bukan oranye); belum terpilih = putih bergaris tepi. */
    @Composable
    fun warna(): SelectableChipColors {
        val skema = MaterialTheme.colorScheme
        return FilterChipDefaults.filterChipColors(
            containerColor = LocalWarnaPos.current.kartu,
            labelColor = skema.onSurface,
            selectedContainerColor = skema.primary,
            selectedLabelColor = skema.onPrimary,
            selectedLeadingIconColor = skema.onPrimary,
            selectedTrailingIconColor = skema.onPrimary,
        )
    }

    @Composable
    fun garis(enabled: Boolean, selected: Boolean): BorderStroke =
        FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
        )
}

/** Chip pilihan POS Pintar (kategori, metode, filter). Pengganti [FilterChip] bawaan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChipPilihan(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    shape: Shape = BentukChip,
    colors: SelectableChipColors = ChipPilihanDefaults.warna(),
    elevation: SelectableChipElevation? = FilterChipDefaults.filterChipElevation(),
    border: BorderStroke? = ChipPilihanDefaults.garis(enabled, selected),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier.height(48.dp),
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border,
        interactionSource = interactionSource,
    )
}

/** Tombol utama POS Pintar: tinta hitam, tinggi ≥ 52 dp, radius 14 dp, teks tebal. */
@Composable
fun TombolUtama(
    teks: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
    ikon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        enabled = enabled,
        shape = RoundedCornerShape(RadiusPos.tombol),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        if (ikon != null) {
            Icon(ikon, contentDescription = null, modifier = Modifier.height(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(teks, style = MaterialTheme.typography.titleMedium)
    }
}

/** Tombol garis tepi (aksi sekunder): putih, garis tepi, tinggi ≥ 48 dp, radius 14 dp. */
@Composable
fun TombolGaris(
    teks: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    warnaTeks: Color = MaterialTheme.colorScheme.onSurface,
    warnaGaris: Color = MaterialTheme.colorScheme.outlineVariant,
    ikon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(RadiusPos.tombol),
        colors = ButtonDefaults.buttonColors(
            containerColor = LocalWarnaPos.current.kartu,
            contentColor = warnaTeks,
            disabledContainerColor = LocalWarnaPos.current.kartu,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = BorderStroke(1.dp, warnaGaris),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (ikon != null) {
            Icon(ikon, contentDescription = null, modifier = Modifier.height(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(teks, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * Badge status kecil (boleh pill): selalu ikon + label, bukan warna saja. Warna mengikuti makna
 * fungsional: hijau sukses, kuning perlu tindakan, merah galat, biru terpilih.
 */
@Composable
fun BadgeStatus(
    teks: String,
    modifier: Modifier = Modifier,
    warnaTeks: Color = MaterialTheme.colorScheme.onSurface,
    warnaWadah: Color = MaterialTheme.colorScheme.primaryContainer,
    ikon: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = warnaWadah,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (ikon != null) {
                Icon(ikon, contentDescription = null, tint = warnaTeks, modifier = Modifier.height(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(teks, style = MaterialTheme.typography.labelMedium, color = warnaTeks)
        }
    }
}
