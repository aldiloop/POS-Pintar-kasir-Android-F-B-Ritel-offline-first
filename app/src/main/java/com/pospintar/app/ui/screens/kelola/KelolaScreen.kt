package com.pospintar.app.ui.screens.kelola

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.pospintar.app.R
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Permission
import com.pospintar.app.data.RoleGuard
import com.pospintar.app.ui.theme.LocalWarnaPos

private data class ItemMenuKelola(
    val ikon: ImageVector,
    val judul: String,
    val aksi: () -> Unit,
    val warnaIkon: Color,
    val warnaWadah: Color,
)

/** Satu seksi fungsi di grid Kelola (judul + item). Seksi tanpa item tidak ditampilkan. */
private data class SeksiMenuKelola(val judul: String, val item: List<ItemMenuKelola>)

/**
 * Jumlah kolom grid Kelola: tetap 3 di semua ukuran layar dan ukuran huruf, supaya label 2 baris
 * selalu muat di HP 360 dp dan kartu tetap sama lebar.
 */
internal const val KOLOM_KELOLA = 3

/**
 * Layar Kelola utama (Stitch Screen 9: 9-kelola_pos_pintar).
 * Grid 3 kolom per seksi fungsi, dengan guard peran & mode usaha per item. Semua kartu sama lebar
 * (bobot kolom) dan sama tinggi (tinggi tetap dari ukuran huruf sistem), label maks. 2 baris.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KelolaScreen(
    mode: ModeUsaha?,
    peran: Peran?,
    onLaporan: () -> Unit,
    onPembelian: () -> Unit,
    onShift: () -> Unit,
    onPiutang: () -> Unit,
    onOutlet: () -> Unit,
    onSinkronisasi: () -> Unit,
    onCrm: () -> Unit,
    onMeja: () -> Unit,
    onKelolaMeja: () -> Unit,
    onLaporanPajak: () -> Unit,
    onPaketBackup: () -> Unit,
    onCekMutasi: () -> Unit,
    /** Pesanan self-order menunggu konfirmasi (bagian 4). */
    onSelfOrder: () -> Unit = {},
    /** Atur + mulai mode self-order di tablet ini (bagian 4). */
    onModeSelfOrder: () -> Unit = {},
) {
    val skema = MaterialTheme.colorScheme
    val penjualan = buildList {
        add(ItemMenuKelola(Icons.Filled.TabletAndroid, stringResource(R.string.kelola_self_order), onSelfOrder, skema.primary, skema.primaryContainer))
        if (RoleGuard.boleh(peran, Permission.REKONSILIASI_QRIS)) {
            add(ItemMenuKelola(Icons.Filled.Verified, stringResource(R.string.kelola_cek_mutasi), onCekMutasi, skema.tertiary, skema.tertiaryContainer))
        }
        add(ItemMenuKelola(Icons.Filled.AccountBalanceWallet, stringResource(R.string.piutang_judul), onPiutang, skema.secondary, skema.secondaryContainer))
        if (mode == ModeUsaha.FNB) {
            add(ItemMenuKelola(Icons.Filled.TableRestaurant, stringResource(R.string.meja_judul), onMeja, skema.tertiary, skema.tertiaryContainer))
            if (RoleGuard.boleh(peran, Permission.KELOLA_MEJA)) {
                add(ItemMenuKelola(Icons.Filled.Edit, stringResource(R.string.meja_kelola_judul), onKelolaMeja, skema.primary, skema.primaryContainer))
            }
        }
    }
    val laporan = buildList {
        if (RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI)) {
            add(ItemMenuKelola(Icons.Filled.Assessment, stringResource(R.string.menu_laporan), onLaporan, skema.primary, skema.primaryContainer))
        }
        if (RoleGuard.boleh(peran, Permission.LAPORAN_SEMUA_OUTLET)) {
            add(ItemMenuKelola(Icons.Filled.RequestQuote, stringResource(R.string.pajak_judul), onLaporanPajak, skema.secondary, skema.secondaryContainer))
        }
    }
    val operasional = buildList {
        // Ikon kartu karyawan (Badge), beda dari ikon Pelanggan (Group).
        add(ItemMenuKelola(Icons.Filled.Badge, stringResource(R.string.menu_shift), onShift, skema.tertiary, skema.tertiaryContainer))
        if (RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)) {
            add(ItemMenuKelola(Icons.Filled.ShoppingBag, stringResource(R.string.menu_pembelian), onPembelian, skema.primary, skema.primaryContainer))
        }
        if (RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)) {
            add(ItemMenuKelola(Icons.Filled.Store, stringResource(R.string.menu_outlet), onOutlet, skema.secondary, skema.secondaryContainer))
        }
    }
    val pelanggan = buildList {
        if (RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN)) {
            add(ItemMenuKelola(Icons.Filled.Group, stringResource(R.string.menu_pelanggan), onCrm, skema.primary, skema.primaryContainer))
            add(ItemMenuKelola(Icons.Filled.LocalOffer, stringResource(R.string.menu_promo), onCrm, skema.secondary, skema.secondaryContainer))
        }
    }
    val sistem = buildList {
        add(ItemMenuKelola(Icons.Filled.Sync, stringResource(R.string.kelola_sinkronisasi), onSinkronisasi, skema.tertiary, skema.tertiaryContainer))
        if (RoleGuard.boleh(peran, Permission.BACKUP_RESTORE)) {
            add(ItemMenuKelola(Icons.Filled.Backup, stringResource(R.string.paket_judul), onPaketBackup, skema.primary, skema.primaryContainer))
        }
        if (RoleGuard.boleh(peran, Permission.MODE_SELF_ORDER)) {
            add(ItemMenuKelola(Icons.Filled.Lock, stringResource(R.string.kelola_mode_self_order), onModeSelfOrder, skema.secondary, skema.secondaryContainer))
        }
    }
    val seksi = listOf(
        SeksiMenuKelola(stringResource(R.string.kelola_seksi_penjualan), penjualan),
        SeksiMenuKelola(stringResource(R.string.kelola_seksi_laporan), laporan),
        SeksiMenuKelola(stringResource(R.string.kelola_seksi_operasional), operasional),
        SeksiMenuKelola(stringResource(R.string.kelola_seksi_pelanggan), pelanggan),
        SeksiMenuKelola(stringResource(R.string.kelola_seksi_sistem), sistem),
    ).filter { it.item.isNotEmpty() }
    val tinggiKartu = tinggiKartuKelola()

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(stringResource(R.string.nav_lainnya), style = MaterialTheme.typography.headlineSmall)
                            Text(
                                stringResource(R.string.kelola_subjudul),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(KOLOM_KELOLA),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (s in seksi) {
                item(key = "judul-" + s.judul, span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        s.judul,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    )
                }
                items(s.item, key = { s.judul + "-" + it.judul }) { item ->
                    KartuItemKelola(item, Modifier.fillMaxWidth().height(tinggiKartu))
                }
            }
        }
    }
}

/**
 * Tinggi kartu = padding + wadah ikon + jarak + 2 baris label. Tinggi baris memakai sp, jadi
 * kartu ikut membesar saat ukuran huruf sistem diperbesar dan 2 baris label tetap muat.
 */
@Composable
private fun tinggiKartuKelola(): Dp {
    val gaya = MaterialTheme.typography.labelMedium
    val tinggiBaris = if (gaya.lineHeight.isSpecified) gaya.lineHeight else gaya.fontSize * 1.4f
    val baris = with(LocalDensity.current) { tinggiBaris.toDp() }
    return PADDING_KARTU * 2 + UKURAN_WADAH_IKON + JARAK_LABEL + baris * 2
}

@Composable
private fun KartuItemKelola(item: ItemMenuKelola, modifier: Modifier) {
    val skema = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(role = Role.Button, onClick = item.aksi),
        shape = RoundedCornerShape(12.dp),
        color = LocalWarnaPos.current.kartu,
        border = BorderStroke(1.dp, skema.outlineVariant),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = PADDING_KARTU),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Surface(
                modifier = Modifier.size(UKURAN_WADAH_IKON),
                shape = RoundedCornerShape(14.dp),
                color = item.warnaWadah,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(item.ikon, contentDescription = null, tint = item.warnaIkon, modifier = Modifier.size(28.dp))
                }
            }
            LabelKelola(
                item.judul,
                MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = skema.onSurface),
                Modifier.padding(top = JARAK_LABEL),
            )
        }
    }
}

/**
 * Label maks. 2 baris yang tidak memotong di tengah kata ("Sinkronisas / i"): bila kata terpanjang
 * tidak muat selebar kartu (layar sempit atau huruf sistem besar), ukuran huruf dikecilkan bertahap
 * sampai [SKALA_MIN]. Label menu dibuat pendek sehingga di ukuran normal tidak perlu dikecilkan.
 */
@Composable
private fun LabelKelola(teks: String, gayaDasar: TextStyle, modifier: Modifier) {
    val pengukur = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val lebar = constraints.maxWidth
        val gaya = remember(teks, lebar, gayaDasar, pengukur) {
            val kata = teks.split(' ', '\n').filter { it.isNotEmpty() }
            var skala = 1f
            var hasil = gayaDasar
            while (true) {
                hasil = gayaDasar.copy(
                    fontSize = gayaDasar.fontSize * skala,
                    lineHeight = if (gayaDasar.lineHeight.isSpecified) gayaDasar.lineHeight * skala else gayaDasar.lineHeight,
                )
                val terlebar = kata.maxOfOrNull { pengukur.measure(it, hasil, maxLines = 1).size.width } ?: 0
                if (terlebar <= lebar || skala <= SKALA_MIN) break
                skala -= 0.05f
            }
            hasil
        }
        Text(
            teks,
            style = gaya,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val PADDING_KARTU = 10.dp
private val UKURAN_WADAH_IKON = 48.dp
private val JARAK_LABEL = 6.dp
private const val SKALA_MIN = 0.7f
