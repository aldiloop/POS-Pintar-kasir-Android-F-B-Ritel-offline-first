package com.pospintar.app.ui.screens.settings

import kotlinx.coroutines.launch
import com.pospintar.app.ui.screens.ChipPilihan
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.adaptif.batasLebarKonten
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.screens.kasir.metodeLabel
import com.pospintar.app.ui.viewmodel.PembayaranViewModel

/** Nama penyedia gateway untuk ditampilkan (F1): dari strings.xml, bukan nama enum. */
@Composable
fun namaPenyedia(p: PenyediaGateway): String = stringResource(
    when (p) {
        PenyediaGateway.MIDTRANS -> R.string.penyedia_midtrans
        PenyediaGateway.XENDIT -> R.string.penyedia_xendit
    }
)

/**
 * Pengaturan → Pembayaran (T13.6, T13A.2; R16-AC6, R17-AC2, AC7). Owner only.
 * Kunci hanya tampil 4 karakter terakhir; peringatan kunci ditampilkan saat menyimpan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PembayaranScreen(
    onKembali: () -> Unit,
    vm: PembayaranViewModel = viewModel(factory = PembayaranViewModel.Factory),
) {
    val penyedia by vm.penyedia.collectAsStateWithLifecycle()
    val sandbox by vm.sandbox.collectAsStateWithLifecycle()
    val qrisStatis by vm.qrisStatis.collectAsStateWithLifecycle()
    val batasManual by vm.batasManual.collectAsStateWithLifecycle()
    val batasKasbon by vm.batasKasbon.collectAsStateWithLifecycle()
    val metodeAktif by vm.metodeAktif.collectAsStateWithLifecycle()
    val pesan by vm.pesan.collectAsStateWithLifecycle()
    val kunciTerakhir by vm.kunciTerakhir.collectAsStateWithLifecycle()
    val sedangTes by vm.sedangTes.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var kunciTeks by remember { mutableStateOf("") }
    var qrisTeks by remember { mutableStateOf(qrisStatis ?: "") }
    var batasTeks by remember { mutableStateOf(batasManual.toString()) }
    var batasKasbonTeks by remember { mutableStateOf(batasKasbon.toString()) }
    var tampilHapus by remember { mutableStateOf(false) }

    // teksPesan adalah @Composable: hitung di scope composable, bukan di LaunchedEffect.
    val teksPesanSnackbar = pesan?.let { teksPesan(it) }

    LaunchedEffect(pesan) {
        teksPesanSnackbar?.let {
            snackbar.showSnackbar(it)
            vm.pesanDitampilkan()
        }
    }
    LaunchedEffect(qrisStatis) { qrisTeks = qrisStatis ?: "" }
    // Unggah gambar QRIS statis sekali (R48-AC2): payload dibaca lokal lalu divalidasi CRC.
    val konteksQr = androidx.compose.ui.platform.LocalContext.current
    val scopeQr = androidx.compose.runtime.rememberCoroutineScope()
    var qrGagal by remember { mutableStateOf(false) }
    val pilihGambarQr = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) {
            scopeQr.launch {
                val payload = BacaGambarQr.baca(konteksQr, uri)
                qrGagal = payload == null
                if (payload != null) {
                    qrisTeks = payload
                    vm.simpanQrisStatis(payload)
                }
            }
        }
    }
    LaunchedEffect(batasManual) { batasTeks = batasManual.toString() }
    LaunchedEffect(batasKasbon) { batasKasbonTeks = batasKasbon.toString() }

    val penyediaAktif = penyedia ?: PenyediaGateway.MIDTRANS

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pembayaran_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().batasLebarKonten().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Stitch terbaru: Metode pembayaran paling atas, baris berikon dengan sakelar.
            SeksiBayar(stringResource(R.string.pembayaran_metode_aktif)) {
                KartuPos(Modifier.fillMaxWidth()) {
                    MetodeBayar.entries.forEachIndexed { i, m ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .toggleable(value = m in metodeAktif, role = Role.Switch, onValueChange = { vm.ubahMetode(m, it) })
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(ikonMetode(m), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(stringResource(metodeLabel(m)), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Switch(checked = m in metodeAktif, onCheckedChange = null)
                        }
                    }
                }
                Text(stringResource(R.string.pembayaran_demo_catatan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            SeksiBayar(stringResource(R.string.pembayaran_qris_statis)) {
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.pembayaran_qris_statis_jelasan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = qrisTeks,
                            onValueChange = { qrisTeks = it.trim() },
                            label = { Text(stringResource(R.string.pembayaran_qris_statis)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (qrGagal) {
                            Text(stringResource(R.string.qris_gambar_gagal), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pilihGambarQr.launch("image/*") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.qris_unggah_gambar), textAlign = TextAlign.Center)
                            }
                            Button(onClick = { vm.simpanQrisStatis(qrisTeks) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.simpan))
                            }
                        }
                    }
                }
            }

            SeksiBayar(stringResource(R.string.pembayaran_batas_manual)) {
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.pembayaran_batas_manual_jelasan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        BarisNominalSimpan(
                            nilai = batasTeks,
                            onUbah = { batasTeks = saringNominal(it) },
                            bolehSimpan = true,
                            onSimpan = { vm.simpanBatasManual(nilaiBatasManual(batasTeks)) },
                        )
                    }
                }
            }

            SeksiBayar(stringResource(R.string.pembayaran_batas_kasbon)) {
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.pembayaran_batas_kasbon_jelasan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val batasKasbonBaru = batasKasbonTeks.toLongOrNull()
                        BarisNominalSimpan(
                            nilai = batasKasbonTeks,
                            onUbah = { batasKasbonTeks = saringNominal(it) },
                            bolehSimpan = batasKasbonBaru != null,
                            onSimpan = { batasKasbonBaru?.let { vm.simpanBatasKasbon(it) } },
                            galat = if (batasKasbonBaru == null) stringResource(R.string.pembayaran_batas_kasbon_kosong) else null,
                        )
                    }
                }
            }

            SeksiBayar(stringResource(R.string.pembayaran_penyedia)) {
                KartuPos(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (p in PenyediaGateway.entries) {
                                ChipPilihan(
                                    selected = penyedia == p,
                                    onClick = { vm.pilihPenyedia(p) },
                                    label = { Text(namaPenyedia(p)) },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .toggleable(value = sandbox, role = Role.Switch, onValueChange = vm::setSandbox),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.pembayaran_sandbox), modifier = Modifier.weight(1f))
                            Switch(checked = sandbox, onCheckedChange = null)
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(
                                stringResource(R.string.gateway_kunci_peringatan),
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        OutlinedTextField(
                            value = kunciTeks,
                            onValueChange = { kunciTeks = it.trim() },
                            label = {
                                Text(
                                    if (penyediaAktif == PenyediaGateway.MIDTRANS) stringResource(R.string.gateway_kunci_midtrans)
                                    else stringResource(R.string.gateway_kunci_xendit),
                                )
                            },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            supportingText = kunciTerakhir?.let { { Text(stringResource(R.string.gateway_kunci_tersimpan_label, it)) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { vm.simpanKunci(penyediaAktif, kunciTeks) },
                            enabled = kunciTeks.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.simpan)) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.tesKoneksi(penyediaAktif, kunciTeks, sandbox) },
                                enabled = kunciTeks.isNotBlank() && !sedangTes,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                if (sedangTes) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                else Text(stringResource(R.string.gateway_tes_koneksi), textAlign = TextAlign.Center)
                            }
                            OutlinedButton(
                                onClick = { tampilHapus = true },
                                enabled = kunciTerakhir != null,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text(stringResource(R.string.hapus)) }
                        }
                    }
                }
            }
        }
    }

    if (tampilHapus) {
        AlertDialog(
            onDismissRequest = { tampilHapus = false },
            title = { Text(stringResource(R.string.gateway_hapus_kunci_judul)) },
            text = { Text(stringResource(R.string.gateway_hapus_kunci_pesan)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.hapusKunci(penyediaAktif)
                    tampilHapus = false
                }) { Text(stringResource(R.string.hapus)) }
            },
            dismissButton = {
                TextButton(onClick = { tampilHapus = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

/** Seksi Stitch terbaru: label abu kecil di atas isi, tanpa kotak berwarna. */
@Composable
private fun SeksiBayar(judul: String, isi: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            judul,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() },
        )
        isi()
    }
}

/** Isian nominal Rupiah + tombol Simpan sebaris (batas manual, batas kasbon). */
@Composable
private fun BarisNominalSimpan(
    nilai: String,
    onUbah: (String) -> Unit,
    bolehSimpan: Boolean,
    onSimpan: () -> Unit,
    galat: String? = null,
) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = nilai,
            onValueChange = onUbah,
            prefix = { Text(stringResource(R.string.rp)) },
            singleLine = true,
            isError = galat != null,
            supportingText = galat?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onSimpan, enabled = bolehSimpan, modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.simpan))
        }
    }
}

/** Ikon satu warna per metode bayar (Stitch terbaru). */
private fun ikonMetode(m: MetodeBayar): ImageVector = when (m) {
    MetodeBayar.CASH -> Icons.Filled.Payments
    MetodeBayar.QRIS -> Icons.Filled.QrCode2
    MetodeBayar.CARD -> Icons.Filled.CreditCard
    MetodeBayar.EWALLET -> Icons.Filled.AccountBalanceWallet
}

/** Isian nominal hanya angka, maksimal 9 digit. */
internal fun saringNominal(teks: String): String = teks.filter { it.isDigit() }.take(9)

/** Batas konfirmasi manual yang disimpan: isian kosong/tidak valid kembali ke bawaan Rp500.000. */
internal fun nilaiBatasManual(teks: String): Long = teks.toLongOrNull() ?: 500_000L
