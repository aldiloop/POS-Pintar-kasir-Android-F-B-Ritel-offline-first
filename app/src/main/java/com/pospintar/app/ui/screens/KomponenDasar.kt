package com.pospintar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SelectableChipElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.pospintar.app.ui.theme.LocalWarnaPos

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

/** Kartu POS Pintar: putih, sudut 12 dp, garis tepi 1 dp. Pengganti [Card] bawaan. */
@Composable
fun KartuPos(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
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
    shape: Shape = CardDefaults.shape,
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

/** Bentuk chip: bulat penuh (Stitch "rounded-full"). */
private val BentukChip = RoundedCornerShape(50)

/** Nilai bawaan [ChipPilihan]. */
object ChipPilihanDefaults {
    /** Terpilih = wadah hijau (bukan oranye); belum terpilih = putih bergaris tepi. */
    @Composable
    fun warna(): SelectableChipColors {
        val skema = MaterialTheme.colorScheme
        return FilterChipDefaults.filterChipColors(
            containerColor = LocalWarnaPos.current.kartu,
            labelColor = skema.onSurface,
            selectedContainerColor = skema.primaryContainer,
            selectedLabelColor = skema.onPrimaryContainer,
            selectedLeadingIconColor = skema.onPrimaryContainer,
            selectedTrailingIconColor = skema.onPrimaryContainer,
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
        modifier = modifier,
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
