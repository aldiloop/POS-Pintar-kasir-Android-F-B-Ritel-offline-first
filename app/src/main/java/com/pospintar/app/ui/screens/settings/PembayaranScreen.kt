package com.pospintar.app.ui.screens.settings

import kotlinx.coroutines.launch
import com.pospintar.app.ui.screens.ChipPilihan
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
import androidx.compose.material3.Checkbox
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.pembayaran_penyedia), style = MaterialTheme.typography.titleLarge)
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
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.pembayaran_sandbox), modifier = Modifier.weight(1f))
                        Switch(checked = sandbox, onCheckedChange = vm::setSandbox)
                    }
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            stringResource(R.string.gateway_kunci_peringatan),
                            modifier = Modifier.padding(14.dp),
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
                        modifier = Modifier.fillMaxWidth(),
                    )
                    kunciTerakhir?.let {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                stringResource(R.string.gateway_kunci_tersimpan_label, it),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Button(
                        onClick = { vm.simpanKunci(penyediaAktif, kunciTeks) },
                        enabled = kunciTeks.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.simpan)) }
                    OutlinedButton(
                        onClick = { vm.tesKoneksi(penyediaAktif, kunciTeks, sandbox) },
                        enabled = kunciTeks.isNotBlank() && !sedangTes,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) {
                        if (sedangTes) CircularProgressIndicator(Modifier.padding(4.dp))
                        else Text(stringResource(R.string.gateway_tes_koneksi))
                    }
                    OutlinedButton(
                        onClick = { tampilHapus = true },
                        enabled = kunciTerakhir != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.hapus)) }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.pembayaran_qris_statis), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.pembayaran_qris_statis_jelasan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = qrisTeks,
                        onValueChange = { qrisTeks = it.trim() },
                        label = { Text(stringResource(R.string.pembayaran_qris_statis)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(onClick = { vm.simpanQrisStatis(qrisTeks) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.simpan))
                    }
                    OutlinedButton(onClick = { pilihGambarQr.launch("image/*") }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(R.string.qris_unggah_gambar))
                    }
                    if (qrGagal) {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(stringResource(R.string.qris_gambar_gagal), modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.pembayaran_batas_manual), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.pembayaran_batas_manual_jelasan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = batasTeks,
                        onValueChange = { batasTeks = it.filter { c -> c.isDigit() }.take(9) },
                        label = { Text(stringResource(R.string.rp)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { vm.simpanBatasManual(batasTeks.toLongOrNull() ?: 500_000L) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.simpan)) }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.pembayaran_batas_kasbon), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.pembayaran_batas_kasbon_jelasan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val batasKasbonBaru = batasKasbonTeks.toLongOrNull()
                    OutlinedTextField(
                        value = batasKasbonTeks,
                        onValueChange = { batasKasbonTeks = it.filter { c -> c.isDigit() }.take(9) },
                        label = { Text(stringResource(R.string.rp)) },
                        singleLine = true,
                        isError = batasKasbonBaru == null,
                        supportingText = if (batasKasbonBaru == null) {
                            { Text(stringResource(R.string.pembayaran_batas_kasbon_kosong)) }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { batasKasbonBaru?.let { vm.simpanBatasKasbon(it) } },
                        enabled = batasKasbonBaru != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    ) { Text(stringResource(R.string.simpan)) }
                }
            }

            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.pembayaran_metode_aktif), style = MaterialTheme.typography.titleLarge)
                    MetodeBayar.entries.forEach { m ->
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = m in metodeAktif, onCheckedChange = { vm.ubahMetode(m, it) })
                            Text(stringResource(metodeLabel(m)))
                        }
                    }
                    Text(stringResource(R.string.pembayaran_demo_catatan), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
