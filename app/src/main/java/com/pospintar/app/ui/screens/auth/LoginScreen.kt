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
import androidx.compose.foundation.layout.systemBarsPadding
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
        // Satu layar tanpa gulir di HP 360×640: logo kecil satu baris, pilihan pengguna satu baris
        // geser, keypad mengisi sisa tinggi, tombol Masuk selalu terlihat.
        LayarPin(
            modifier = Modifier.padding(padding),
            atas = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.PointOfSale,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                if (s.pengguna.isEmpty()) {
                    Text(stringResource(R.string.login_tidak_ada_pengguna), style = MaterialTheme.typography.bodyLarge)
                } else {
                    PilihPenggunaRingkas(s.pengguna, s.terpilih, vm::pilih)
                }
                val u = s.terpilih
                if (u == null) {
                    Text(stringResource(R.string.login_pilih_pengguna), style = MaterialTheme.typography.titleMedium)
                    IndikatorPin(0)
                } else {
                    val judulPin = when (s.tahap) {
                        TahapLogin.PIN -> stringResource(R.string.login_pin_untuk_pengguna, u.nama, namaPeran(u.peran))
                        TahapLogin.BUAT_PIN -> stringResource(R.string.login_buat_pin_owner)
                        TahapLogin.ULANGI_PIN -> stringResource(R.string.login_ulangi_pin)
                    }
                    Text(
                        judulPin,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                    Text(
                        stringResource(if (s.tahap == TahapLogin.BUAT_PIN) R.string.pin_aturan_baru else R.string.login_pin_digit),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    IndikatorPin(s.panjangPin)
                    TeksPesan(s.pesan)
                }
            },
            papan = { tinggi ->
                // Keypad selalu tampil (tata letak tidak melompat); aktif setelah pengguna dipilih.
                PapanPin(
                    onAngka = vm::tekan,
                    onHapus = vm::hapus,
                    onBersihkan = vm::bersihkan,
                    aktif = s.terpilih != null && !s.terkunci && !s.sedangProses,
                    gayaLogin = true,
                    tinggiTombol = tinggi,
                )
            },
            bawah = {
                Button(
                    onClick = vm::ok,
                    enabled = s.terpilih != null && !s.terkunci && !s.sedangProses && s.panjangPin >= 4,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Text(stringResource(if (s.tahap == TahapLogin.PIN) R.string.masuk else R.string.lanjut))
                }
                TombolTeks(R.string.login_lupa_pin_owner, onLupaPin)
            },
        )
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
        LayarPin(
            modifier = Modifier.systemBarsPadding(),
            atas = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        stringResource(R.string.sesi_terkunci_judul),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                Text(
                    stringResource(R.string.sesi_terkunci_pesan, namaPengguna),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                IndikatorPin(s.panjangPin)
                TeksPesan(s.pesan)
            },
            papan = { tinggi ->
                PapanPin(
                    onAngka = vm::tekan,
                    onHapus = vm::hapus,
                    onBersihkan = vm::bersihkan,
                    aktif = !s.sedangProses,
                    tinggiTombol = tinggi,
                )
            },
            bawah = {
                Button(
                    onClick = vm::ok,
                    enabled = !s.sedangProses && s.panjangPin >= 4,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.buka)) }
                TombolTeks(R.string.ganti_pengguna, vm::gantiPengguna)
            },
        )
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
            pesanAtas?.let { Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
            isiTambahan()
            IndikatorPin(panjangPin)
            TeksPesan(pesan)
            // Keypad dikecilkan sesuai tinggi layar agar dialog muat tanpa digeser di HP kecil.
            PapanPin(onAngka, onHapus, onBersihkan = null, aktif = !sedangProses, tinggiTombol = tinggiTombolPinDialog())
            // Batal + OK satu baris: hemat satu baris tinggi dibanding ditumpuk.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onBatal,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.batal)) }
                Button(
                    onClick = onOk,
                    enabled = !sedangProses && panjangPin >= 4,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                ) { Text(stringResource(R.string.ok)) }
            }
        }
    }
}
