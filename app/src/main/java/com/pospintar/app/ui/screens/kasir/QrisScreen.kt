package com.pospintar.app.ui.screens.kasir

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.pospintar.app.ui.screens.KartuPos
import com.pospintar.app.ui.theme.GayaUang
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.payment.StatusGateway
import com.pospintar.app.ui.screens.auth.teksPesan
import com.pospintar.app.ui.screens.settings.namaPenyedia
import com.pospintar.app.ui.viewmodel.QrisViewModel
import com.pospintar.app.ui.viewmodel.SumberQris
import com.pospintar.app.util.RupiahFormatter
import kotlinx.coroutines.delay

/**
 * Layar QRIS (T13.4, T13.7, R16-AC3): QR + nominal + nama merchant + hitung mundur
 * kedaluwarsa (default 15 menit). Label sumber jujur: nama gateway, "QRIS Statis", atau
 * "DEMO — bukan pembayaran sungguhan". Status dicek otomatis (polling T13A.4); bila lunas,
 * layar pindah ke struk. QRIS statis/demo dikonfirmasi lewat form manual (T13A.6).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrisScreen(
    orderId: String,
    onKembali: () -> Unit,
    onLunas: (orderId: String) -> Unit,
    vm: QrisViewModel = viewModel(factory = QrisViewModel.factory(orderId)),
) {
    val order by vm.order.collectAsStateWithLifecycle()
    val namaOutlet by vm.namaOutlet.collectAsStateWithLifecycle()
    val s by vm.state.collectAsStateWithLifecycle()
    val batasManual by vm.batasManual.collectAsStateWithLifecycle()
    val totalManual by vm.totalManual.collectAsStateWithLifecycle()
    val ambang by vm.ambangChecklist.collectAsStateWithLifecycle()
    var tampilKamera by remember { mutableStateOf(false) }
    var sekarang by remember { mutableStateOf(System.currentTimeMillis()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    // Izin kamera hanya diminta saat kasir menekan "Foto bukti" (foto tetap opsional).
    val izinKamera = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { ok -> if (ok) tampilKamera = true else vm.izinKameraDitolak() }
    val fotoGambar by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, s.fotoBukti) {
        value = s.fotoBukti?.let { vm.muatFoto(it) }
    }

    LaunchedEffect(s.lunasOrderId) {
        s.lunasOrderId?.let {
            vm.lunasDitangani()
            onLunas(it)
        }
    }
    LaunchedEffect(s.kedaluwarsaPada, s.status) {
        while (s.status == StatusGateway.PENDING && s.kedaluwarsaPada != null) {
            delay(1_000)
            sekarang = System.currentTimeMillis()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.qris_judul)) },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.kembali))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (s.sedangMemuat) {
                CircularProgressIndicator()
                return@Column
            }
            s.pesan?.let { KartuInfo(teksPesan(it), galat = it.galat) }
            // Nominal di QR = sisa bayar (split bayar), bukan selalu total.
            val total = s.jumlah.takeIf { it > 0 } ?: order?.total ?: 0L
            Text(RupiahFormatter.format(total), style = GayaUang.totalBesar, color = MaterialTheme.colorScheme.primary)
            if (s.sumber == SumberQris.STATIS) {
                // R48-AC2: pengingat wajib untuk QRIS statis→dinamis tanpa verifikasi gateway.
                // Teks ramah kasir dengan aksi jelas (pengganti banner merah "cek mutasi").
                KartuInfo(stringResource(R.string.qris_banner_offline), galat = false)
            }
            namaOutlet?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            s.qrBitmap?.let { bitmap ->
                // Kartu putih selalu (juga di tema gelap) agar QR kontras dan terbaca pemindai.
                KartuPos(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Box(Modifier.padding(16.dp)) {
                        Image(bitmap.asImageBitmap(), contentDescription = stringResource(R.string.qris_judul), modifier = Modifier.size(280.dp))
                    }
                }
            }
            when (s.sumber) {
                SumberQris.GATEWAY -> Text(stringResource(R.string.qris_sumber_gateway, s.penyedia?.let { namaPenyedia(it) } ?: ""))
                SumberQris.STATIS -> Text(stringResource(R.string.qris_sumber_statis))
                SumberQris.DEMO -> Text(
                    stringResource(R.string.qris_sumber_demo),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.titleMedium,
                )
                null -> Unit
            }
            s.kedaluwarsaPada?.let { kedaluwarsa ->
                val sisaMs = (kedaluwarsa - sekarang).coerceAtLeast(0)
                Text(
                    stringResource(R.string.qris_sisa_waktu, sisaMs / 60_000, (sisaMs / 1_000) % 60),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            when (s.status) {
                StatusGateway.PENDING -> {
                    if (s.sumber != SumberQris.STATIS) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(stringResource(R.string.qris_menunggu), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    // A2: hanya QR statis / Mode Demo yang tampil; gagal buat QR tidak membuka manual.
                    if (s.bolehKonfirmasiManual) {
                        PanelKonfirmasiQris(
                            jumlah = total,
                            namaMerchant = s.namaMerchant ?: namaOutlet,
                            perluChecklist = com.pospintar.app.payment.AturanKonfirmasiQris.perluChecklist(total, ambang),
                            butuhPin = totalManual + total > batasManual,
                            batasManual = batasManual,
                            sibuk = s.sibuk,
                            foto = fotoGambar,
                            adaFoto = s.fotoBukti != null,
                            ocr = s.ocr,
                            onSudahCek = { lengkap, penyetujuId ->
                                vm.konfirmasiQris(com.pospintar.app.data.repository.CaraKonfirmasiQris.SUDAH_CEK, lengkap, penyetujuId)
                            },
                            onVerifikasiNanti = { penyetujuId ->
                                vm.konfirmasiQris(com.pospintar.app.data.repository.CaraKonfirmasiQris.VERIFIKASI_NANTI, false, penyetujuId)
                            },
                            onFoto = {
                                val sudah = androidx.core.content.ContextCompat.checkSelfPermission(
                                    context, android.Manifest.permission.CAMERA,
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (sudah) tampilKamera = true else izinKamera.launch(android.Manifest.permission.CAMERA)
                            },
                            onHapusFoto = vm::hapusFoto,
                        )
                    }
                    // Batalkan hanya untuk QR gateway/demo yang punya tagihan di gateway.
                    if (s.sumber != SumberQris.STATIS) {
                        OutlinedButton(
                            onClick = vm::batalkan,
                            enabled = s.paymentId != null,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text(stringResource(R.string.qris_batalkan)) }
                    }
                }
                StatusGateway.SUCCESS -> {
                    Text(stringResource(R.string.qris_lunas), style = MaterialTheme.typography.titleMedium)
                    if (s.perluTinjau) {
                        Text(
                            stringResource(R.string.qris_perlu_tinjau),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                else -> {
                    Button(
                        onClick = vm::buatUlang,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) { Text(stringResource(R.string.qris_buat_ulang)) }
                }
            }
        }
    }

    if (tampilKamera) {
        KameraBukti(
            onFoto = { gambar, rotasi ->
                tampilKamera = false
                vm.simpanFoto(gambar, rotasi)
            },
            onBatal = { tampilKamera = false },
        )
    }
}
