package com.pospintar.app.ui.screens.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.data.Peran
import com.pospintar.app.ui.navigation.Sesi
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.theme.LocalWarnaPos

/**
 * Layar Akun utama (Stitch Screen 10: 10-akun_pos_pintar).
 * Profil pengguna, preferensi (mode gelap, bahasa), keamanan (PIN, kunci layar), bantuan, dan keluar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AkunScreen(
    sesi: Sesi?,
    peran: Peran?,
    onGantiPin: () -> Unit,
    onBantuan: () -> Unit,
    onPengaturan: () -> Unit = {},
    onKunciLayar: () -> Unit,
    onKeluar: () -> Unit,
    modifier: Modifier = Modifier,
    /** Status + perpanjang kode aktivasi (hanya prod; null di demo). */
    onKodeAktivasi: (() -> Unit)? = null,
) {
    val skema = MaterialTheme.colorScheme
    var modeGelap by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            stringResource(R.string.nav_akun),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = skema.background,
                        titleContentColor = skema.onSurface,
                    ),
                )
                HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.6f))
            }
        },
        containerColor = skema.background,
        modifier = modifier,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .batasLebarKonten()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Profile Card (Screen 10 Stitch)
            KartuPos(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = skema.primary,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (sesi?.nama ?: stringResource(R.string.akun_pengguna)).first().uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = skema.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = sesi?.nama ?: stringResource(R.string.akun_pengguna),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = skema.primaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(
                                            when (peran) {
                                                Peran.OWNER -> R.string.peran_owner
                                                Peran.MANAGER -> R.string.peran_manager
                                                Peran.CASHIER -> R.string.peran_kasir
                                                null -> R.string.peran_kasir
                                            }
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = skema.onPrimaryContainer,
                                    )
                                }
                            }
                            Text(
                                text = sesi?.outletId?.let { stringResource(R.string.akun_outlet, it) } ?: stringResource(R.string.app_name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = skema.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Preferensi Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.akun_preferensi),
                    style = MaterialTheme.typography.labelLarge,
                    color = skema.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                KartuPos(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column {
                        // Mode Gelap
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = CircleShape,
                                    color = skema.surfaceContainer,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.DarkMode, contentDescription = null, tint = skema.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Text(stringResource(R.string.akun_mode_gelap), style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(
                                checked = modeGelap,
                                onCheckedChange = { modeGelap = it },
                            )
                        }
                        HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                        // Bahasa
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = CircleShape,
                                    color = skema.primaryContainer,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Language, contentDescription = null, tint = skema.onPrimaryContainer, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Text(stringResource(R.string.akun_bahasa), style = MaterialTheme.typography.bodyLarge)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(stringResource(R.string.akun_bahasa_indonesia), style = MaterialTheme.typography.labelMedium, color = skema.onSurfaceVariant)
                                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = skema.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Keamanan Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.akun_keamanan),
                    style = MaterialTheme.typography.labelLarge,
                    color = skema.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                KartuPos(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Column {
                        BarisMenuAkun(
                            ikon = Icons.Filled.Settings,
                            warnaWadah = skema.primaryContainer,
                            warnaIkon = skema.onPrimaryContainer,
                            judul = stringResource(R.string.pengaturan_judul),
                            onKlik = onPengaturan,
                        )
                        HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                        BarisMenuAkun(
                            ikon = Icons.Filled.Key,
                            warnaWadah = skema.primaryContainer,
                            warnaIkon = skema.onPrimaryContainer,
                            judul = stringResource(R.string.ganti_pin_judul),
                            onKlik = onGantiPin,
                        )
                        HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                        BarisMenuAkun(
                            ikon = Icons.Filled.Lock,
                            warnaWadah = skema.primaryContainer,
                            warnaIkon = skema.onPrimaryContainer,
                            judul = stringResource(R.string.kunci_layar),
                            onKlik = onKunciLayar,
                        )
                        if (onKodeAktivasi != null) {
                            HorizontalDivider(color = skema.outlineVariant.copy(alpha = 0.5f))
                            BarisMenuAkun(
                                ikon = Icons.Filled.Verified,
                                warnaWadah = skema.primaryContainer,
                                warnaIkon = skema.onPrimaryContainer,
                                judul = stringResource(R.string.aktivasi_kode),
                                onKlik = onKodeAktivasi,
                            )
                        }
                    }
                }
            }

            // Bantuan Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.akun_bantuan_dukungan),
                    style = MaterialTheme.typography.labelLarge,
                    color = skema.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                KartuPos(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    BarisMenuAkun(
                        ikon = Icons.AutoMirrored.Filled.HelpOutline,
                        warnaWadah = skema.primaryContainer,
                        warnaIkon = skema.onPrimaryContainer,
                        judul = stringResource(R.string.bantuan_judul),
                        onKlik = onBantuan,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Tombol Keluar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onKeluar),
                shape = RoundedCornerShape(12.dp),
                color = LocalWarnaPos.current.kartu,
                border = androidx.compose.foundation.BorderStroke(1.dp, skema.outlineVariant),
                shadowElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = skema.error,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stringResource(R.string.keluar),
                        style = MaterialTheme.typography.labelLarge,
                        color = skema.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun BarisMenuAkun(
    ikon: ImageVector,
    warnaWadah: Color,
    warnaIkon: Color,
    judul: String,
    onKlik: () -> Unit,
) {
    val skema = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onKlik)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = warnaWadah,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(ikon, contentDescription = null, tint = warnaIkon, modifier = Modifier.size(20.dp))
                }
            }
            Text(judul, style = MaterialTheme.typography.bodyLarge)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = skema.onSurfaceVariant)
    }
}
