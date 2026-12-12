package com.pospintar.app.ui.screens.kelola

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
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
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    val warnaIkon: Color? = null,
    val warnaWadah: Color? = null,
)

/**
 * Layar Kelola utama (Stitch Screen 9: 9-kelola_pos_pintar).
 * Grid menu pengaturan dan manajemen toko dengan guard peran & mode usaha.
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
    onPengaturan: () -> Unit,
    onLaporanPajak: () -> Unit,
    onPaketBackup: () -> Unit,
    onCekMutasi: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    val daftar = buildList {
        if (RoleGuard.boleh(peran, Permission.LAPORAN_OUTLET_SENDIRI)) {
            add(ItemMenuKelola(Icons.Filled.Assessment, stringResource(R.string.menu_laporan), onLaporan, skema.primary, skema.primaryContainer))
        }
        if (RoleGuard.boleh(peran, Permission.TANDAI_CEK_MUTASI)) {
            add(ItemMenuKelola(Icons.Filled.Verified, stringResource(R.string.menu_cek_mutasi_tinjau), onCekMutasi, skema.tertiary, skema.tertiaryContainer))
        }
        if (RoleGuard.boleh(peran, Permission.LAPORAN_SEMUA_OUTLET)) {
            add(ItemMenuKelola(Icons.Filled.RequestQuote, stringResource(R.string.pajak_judul), onLaporanPajak, skema.secondary, skema.secondaryContainer))
        }
        if (RoleGuard.boleh(peran, Permission.KELOLA_INVENTORI)) {
            add(ItemMenuKelola(Icons.Filled.ShoppingBag, stringResource(R.string.menu_pembelian), onPembelian, skema.primary, skema.primaryContainer))
        }
        add(ItemMenuKelola(Icons.Filled.People, stringResource(R.string.menu_shift), onShift, skema.tertiary, skema.tertiaryContainer))
        add(ItemMenuKelola(Icons.Filled.AccountBalanceWallet, stringResource(R.string.piutang_judul), onPiutang, skema.secondary, skema.secondaryContainer))
        if (RoleGuard.boleh(peran, Permission.PENGATURAN_OUTLET)) {
            add(ItemMenuKelola(Icons.Filled.Store, stringResource(R.string.menu_outlet), onOutlet, skema.primary, skema.primaryContainer))
        }
        add(ItemMenuKelola(Icons.Filled.Sync, stringResource(R.string.sync_judul), onSinkronisasi, skema.tertiary, skema.tertiaryContainer))
        if (RoleGuard.boleh(peran, Permission.KELOLA_PROMO_PELANGGAN)) {
            add(ItemMenuKelola(Icons.Filled.Group, stringResource(R.string.menu_pelanggan), onCrm, skema.primary, skema.primaryContainer))
            add(ItemMenuKelola(Icons.Filled.LocalOffer, stringResource(R.string.menu_promo), onCrm, skema.secondary, skema.secondaryContainer))
        }
        if (mode == ModeUsaha.FNB) {
            add(ItemMenuKelola(Icons.Filled.TableRestaurant, stringResource(R.string.meja_judul), onMeja, skema.tertiary, skema.tertiaryContainer))
            if (RoleGuard.boleh(peran, Permission.KELOLA_MEJA)) {
                add(ItemMenuKelola(Icons.Filled.Edit, stringResource(R.string.meja_kelola_judul), onKelolaMeja, skema.primary, skema.primaryContainer))
            }
        }
        if (RoleGuard.boleh(peran, Permission.BACKUP_RESTORE)) {
            add(ItemMenuKelola(Icons.Filled.Backup, stringResource(R.string.paket_judul), onPaketBackup, skema.tertiary, skema.tertiaryContainer))
        }
        if (RoleGuard.boleh(peran, Permission.BUKA_PENGATURAN)) {
            add(ItemMenuKelola(Icons.Filled.Settings, stringResource(R.string.pengaturan_judul), onPengaturan, skema.primary, skema.primaryContainer))
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(stringResource(R.string.nav_lainnya), style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Pengaturan & Manajemen Toko",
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
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(daftar) { item ->
                KartuItemKelola(item)
            }
        }
    }
}

@Composable
private fun KartuItemKelola(item: ItemMenuKelola) {
    val skema = MaterialTheme.colorScheme
    val warnaIkon = item.warnaIkon ?: skema.primary
    val warnaWadah = item.warnaWadah ?: skema.primaryContainer

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clickable(role = Role.Button, onClick = item.aksi),
        shape = RoundedCornerShape(12.dp),
        color = LocalWarnaPos.current.kartu,
        border = androidx.compose.foundation.BorderStroke(1.dp, skema.outlineVariant),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = warnaWadah,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(item.ikon, contentDescription = null, tint = warnaIkon, modifier = Modifier.size(24.dp))
                }
            }
            Text(
                text = item.judul,
                modifier = Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = skema.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = androidx.compose.ui.unit.TextUnit(14f, androidx.compose.ui.unit.TextUnitType.Sp),
            )
        }
    }
}
