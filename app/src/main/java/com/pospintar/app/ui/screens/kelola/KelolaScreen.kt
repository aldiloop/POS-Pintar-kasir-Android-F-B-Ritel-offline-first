package com.pospintar.app.ui.screens.kelola

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Peran
import com.pospintar.app.ui.theme.LocalWarnaPos

private fun ikon(m: MenuKelola): ImageVector = when (m) {
    MenuKelola.CEK_MUTASI -> Icons.Filled.Verified
    MenuKelola.PIUTANG -> Icons.Filled.AccountBalanceWallet
    MenuKelola.BILL_MEJA -> Icons.Filled.TableRestaurant
    MenuKelola.KELOLA_MEJA -> Icons.Filled.Edit
    MenuKelola.LAPORAN -> Icons.Filled.Assessment
    MenuKelola.LAPORAN_PAJAK -> Icons.Filled.RequestQuote
    MenuKelola.SHIFT -> Icons.Filled.People
    MenuKelola.PEMBELIAN -> Icons.Filled.ShoppingBag
    MenuKelola.OUTLET -> Icons.Filled.Store
    MenuKelola.PELANGGAN -> Icons.Filled.Group
    MenuKelola.PROMO -> Icons.Filled.LocalOffer
    MenuKelola.SINKRONISASI -> Icons.Filled.Sync
    MenuKelola.BACKUP -> Icons.Filled.Backup
}

@Composable
private fun judul(m: MenuKelola): String = stringResource(
    when (m) {
        MenuKelola.CEK_MUTASI -> R.string.menu_cek_mutasi_tinjau
        MenuKelola.PIUTANG -> R.string.piutang_judul
        MenuKelola.BILL_MEJA -> R.string.meja_judul
        MenuKelola.KELOLA_MEJA -> R.string.meja_kelola_judul
        MenuKelola.LAPORAN -> R.string.menu_laporan
        MenuKelola.LAPORAN_PAJAK -> R.string.pajak_judul
        MenuKelola.SHIFT -> R.string.menu_shift
        MenuKelola.PEMBELIAN -> R.string.menu_pembelian
        MenuKelola.OUTLET -> R.string.menu_outlet
        MenuKelola.PELANGGAN -> R.string.menu_pelanggan
        MenuKelola.PROMO -> R.string.menu_promo
        MenuKelola.SINKRONISASI -> R.string.sync_judul
        MenuKelola.BACKUP -> R.string.paket_judul
    }
)

@Composable
private fun judulSeksi(s: SeksiKelola): String = stringResource(
    when (s) {
        SeksiKelola.PENJUALAN -> R.string.kelola_seksi_penjualan
        SeksiKelola.LAPORAN -> R.string.kelola_seksi_laporan
        SeksiKelola.OPERASIONAL -> R.string.kelola_seksi_operasional
        SeksiKelola.PELANGGAN -> R.string.kelola_seksi_pelanggan
        SeksiKelola.DATA -> R.string.kelola_seksi_data
    }
)

/**
 * Layar Kelola (desain Stitch terbaru kelompok J): grid 3 kolom per seksi Penjualan, Laporan,
 * Operasional, Pelanggan, Data & sistem; kartu sama tinggi, label maks 2 baris, ikon satu warna
 * (primer), tanpa subjudul di top bar. Guard peran & mode usaha di [menuKelola].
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
) {
    val aksi: (MenuKelola) -> Unit = { m ->
        when (m) {
            MenuKelola.CEK_MUTASI -> onCekMutasi()
            MenuKelola.PIUTANG -> onPiutang()
            MenuKelola.BILL_MEJA -> onMeja()
            MenuKelola.KELOLA_MEJA -> onKelolaMeja()
            MenuKelola.LAPORAN -> onLaporan()
            MenuKelola.LAPORAN_PAJAK -> onLaporanPajak()
            MenuKelola.SHIFT -> onShift()
            MenuKelola.PEMBELIAN -> onPembelian()
            MenuKelola.OUTLET -> onOutlet()
            MenuKelola.PELANGGAN, MenuKelola.PROMO -> onCrm()
            MenuKelola.SINKRONISASI -> onSinkronisasi()
            MenuKelola.BACKUP -> onPaketBackup()
        }
    }
    val seksi = menuKelola(mode, peran)

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(stringResource(R.string.nav_lainnya)) },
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
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            seksi.forEachIndexed { i, (s, isi) ->
                item(key = "seksi-${s.name}", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        judulSeksi(s),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = if (i == 0) 0.dp else 8.dp, bottom = 0.dp)
                            .semantics { heading() },
                    )
                }
                items(isi, key = { it.name }) { m ->
                    KartuItemKelola(ikon(m), judul(m)) { aksi(m) }
                }
            }
        }
    }
}

@Composable
private fun KartuItemKelola(ikon: ImageVector, judul: String, onClick: () -> Unit) {
    val skema = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = LocalWarnaPos.current.kartu,
        border = BorderStroke(1.dp, skema.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                color = skema.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(ikon, contentDescription = null, tint = skema.onPrimaryContainer, modifier = Modifier.size(24.dp))
                }
            }
            Text(
                text = judul,
                style = MaterialTheme.typography.labelLarge,
                color = skema.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
