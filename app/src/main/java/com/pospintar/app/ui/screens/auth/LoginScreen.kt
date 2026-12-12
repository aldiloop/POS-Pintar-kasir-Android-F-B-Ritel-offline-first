package com.pospintar.app.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.adaptif.AdaptiveSheetOrDialog
import com.pospintar.app.data.Peran
import com.pospintar.app.data.User
import com.pospintar.app.ui.viewmodel.KunciSesiViewModel
import com.pospintar.app.ui.viewmodel.LoginViewModel
import com.pospintar.app.ui.viewmodel.TahapLogin

@Composable
fun namaPeran(p: Peran): String = stringResource(
    when (p) {
        Peran.OWNER -> R.string.peran_owner
        Peran.MANAGER -> R.string.peran_manager
        Peran.CASHIER -> R.string.peran_kasir
    }
)

/** Baris pilihan pengguna: yang terpilih jelas — border primer 2 dp + centang + tint primer. */
@Composable
fun PilihPengguna(pengguna: List<User>, terpilih: User?, onPilih: (User) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        pengguna.forEach { u ->
            val dipilih = u.id == terpilih?.id
            Surface(
                onClick = { onPilih(u) },
                shape = RoundedCornerShape(12.dp),
                color = if (dipilih) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (dipilih) 2.dp else 1.dp,
                    if (dipilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = if (dipilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                u.nama.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (dipilih) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(u.nama, style = MaterialTheme.typography.titleMedium)
                        Text(
                            namaPeran(u.peran),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (dipilih) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.login_pengguna_terpilih),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

/** Latar hijau sangat muda ala Stitch (tema gelap memakai skema gelap). */
private val AbuLatarLogin = Color(0xFFF6FBF5)

@Composable
private fun warnaKartuLogin(temaGelap: Boolean): Color =
    if (temaGelap) MaterialTheme.colorScheme.surface else Color.White

/**
 * Layar login PIN ala Stitch (T5.3, R25-AC1): identitas POS Pintar, pilihan pengguna, kartu
 * PIN, 6 titik PIN besar, keypad angka, tombol Masuk full width, dan tautan pemulihan.
 * Logika PIN tidak berubah. Juga menangani "Buat PIN Owner" (T5.9) dan tautan
 * "Lupa PIN Owner?" (T5A.4).
 */
@Composable
fun LoginScreen(
    onMasuk: () -> Unit,
    onLupaPin: () -> Unit,
    vm: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(s.berhasil) {
        if (s.berhasil) {
            vm.berhasilDitangani()
            onMasuk()
        }
    }
    val temaGelap = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val kartuPutih = warnaKartuLogin(temaGelap)

    Scaffold(containerColor = if (temaGelap) MaterialTheme.colorScheme.background else AbuLatarLogin) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 4.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.PointOfSale,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    stringResource(R.string.login_subjudul),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (s.pengguna.isEmpty()) {
                Text(stringResource(R.string.login_tidak_ada_pengguna), style = MaterialTheme.typography.bodyLarge)
            } else {
                KartuPos(
                    colors = CardDefaults.cardColors(containerColor = kartuPutih),
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.login_pilih_pengguna), style = MaterialTheme.typography.titleMedium)
                        PilihPengguna(s.pengguna, s.terpilih, vm::pilih)
                    }
                }
            }
            s.terpilih?.let { u ->
                val judulPin = when (s.tahap) {
                    TahapLogin.PIN -> stringResource(R.string.login_pin_untuk_pengguna, u.nama, namaPeran(u.peran))
                    TahapLogin.BUAT_PIN -> stringResource(R.string.login_buat_pin_owner)
                    TahapLogin.ULANGI_PIN -> stringResource(R.string.login_ulangi_pin)
                }
                val petunjukPin = stringResource(
                    if (s.tahap == TahapLogin.BUAT_PIN) R.string.pin_aturan_baru else R.string.login_pin_digit
                )
                KartuPos(
                    colors = CardDefaults.cardColors(containerColor = kartuPutih),
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            judulPin,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            petunjukPin,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        IndikatorPin(s.panjangPin)
                        TeksPesan(s.pesan)
                        PapanPin(
                            onAngka = vm::tekan,
                            onHapus = vm::hapus,
                            onBersihkan = vm::bersihkan,
                            aktif = !s.terkunci && !s.sedangProses,
                            gayaLogin = true,
                        )
                        Button(
                            onClick = vm::ok,
                            enabled = !s.terkunci && !s.sedangProses && s.panjangPin >= 4,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Text(
                                stringResource(
                                    if (s.tahap == TahapLogin.PIN) R.string.masuk else R.string.lanjut
                                )
                            )
                        }
                    }
                }
            }
            TombolTeks(R.string.login_lupa_pin_owner, onLupaPin)
        }
    }
}

/**
 * Layar kunci sesi (T5.5, R25-AC5) yang menutupi seluruh layar di atas NavHost. Keranjang dan
 * isian layar di bawahnya tidak hilang. "Ganti pengguna" mengakhiri sesi.
 * Gaya sama dengan LoginScreen (kartu PIN putih ala BigPOS Locked di latar abu-abu muda).
 */
@Composable
fun KunciSesiOverlay(
    namaPengguna: String,
    vm: KunciSesiViewModel = viewModel(factory = KunciSesiViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    // Tombol Kembali tidak boleh menjalankan navigasi di bawah layar kunci.
    androidx.activity.compose.BackHandler(enabled = true) {}
    val temaGelap = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val kartuPutih = warnaKartuLogin(temaGelap)
    androidx.compose.material3.Surface(
        Modifier.fillMaxSize(),
        color = if (temaGelap) MaterialTheme.colorScheme.background else AbuLatarLogin,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KartuPos(
                colors = CardDefaults.cardColors(containerColor = kartuPutih),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        stringResource(R.string.sesi_terkunci_judul),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.sesi_terkunci_pesan, namaPengguna),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    IndikatorPin(s.panjangPin)
                    TeksPesan(s.pesan)
                    PapanPin(
                        onAngka = vm::tekan,
                        onHapus = vm::hapus,
                        onBersihkan = vm::bersihkan,
                        aktif = !s.sedangProses,
                    )
                    Button(
                        onClick = vm::ok,
                        enabled = !s.sedangProses && s.panjangPin >= 4,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.buka)) }
                }
            }
            TombolTeks(R.string.ganti_pengguna, vm::gantiPengguna)
        }
    }
}

/** Dialog sederhana berisi papan PIN (dipakai Buat ulang kode dan persetujuan). */
@Composable
fun DialogPin(
    judul: String,
    pesanAtas: String?,
    panjangPin: Int,
    pesan: Pesan?,
    sedangProses: Boolean,
    onAngka: (Char) -> Unit,
    onHapus: () -> Unit,
    onOk: () -> Unit,
    onBatal: () -> Unit,
    isiTambahan: @Composable () -> Unit = {},
) {
    // HP: bottom sheet; tablet: dialog maks 480 dp (R50-AC4). Papan PIN tetap 1 kolom di tengah.
    AdaptiveSheetOrDialog(onTutup = onBatal, judul = judul, jarak = 12.dp) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            pesanAtas?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            isiTambahan()
            IndikatorPin(panjangPin)
            TeksPesan(pesan)
            PapanPin(onAngka, onHapus, onBersihkan = null, aktif = !sedangProses)
            Button(
                onClick = onOk,
                enabled = !sedangProses && panjangPin >= 4,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.ok)) }
            TextButton(onClick = onBatal, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.batal)) }
        }
    }
}
