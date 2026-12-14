package com.pospintar.app.ui.screens.auth

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import com.pospintar.app.ui.screens.KartuPos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.ui.screens.kasir.KartuInfo
import com.pospintar.app.ui.screens.scan.BarcodeScanner
import com.pospintar.app.ui.screens.scan.adaKamera
import com.pospintar.app.ui.screens.settings.BacaGambarQr
import com.pospintar.app.ui.viewmodel.AktivasiViewModel
import com.pospintar.app.util.Aktivasi
import kotlinx.coroutines.launch

/** Keadaan kamera untuk pindai QR kode aktivasi. */
private enum class StatusKamera { TERTUTUP, TERBUKA, PERLU_RASIONAL, DITOLAK, TIDAK_ADA }

/**
 * Layar aktivasi (hanya flavor prod, sebelum onboarding/login).
 *
 * Pembeli mengirim Device ID di bawah ini ke penjual; penjual membalas kode aktivasi
 * panjang (109 karakter, tanda tangan digital dengan masa berlaku) yang hanya berlaku di HP ini. Kode bisa
 * diketik, ditempel dari WhatsApp, dipindai dari QR dengan kamera, atau dibaca dari gambar
 * QR (misalnya screenshot). Setelah berhasil, status aktif disimpan di DataStore, jadi buka
 * berikutnya langsung masuk. Bila data aplikasi dihapus, aktivasi diulang dengan kode yang
 * sama (Device ID tidak berubah) selama masa berlakunya belum lewat.
 *
 * [perpanjang] = true: dibuka dari Pengaturan/Akun untuk melihat status masa berlaku dan
 * memasukkan kode baru. Setelah kode diterima layar tetap terbuka dan menampilkan masa
 * berlaku baru; [onSelesai] dipanggil lewat tombol Selesai/Kembali.
 */
@Composable
fun AktivasiScreen(
    onSelesai: () -> Unit,
    perpanjang: Boolean = false,
    vm: AktivasiViewModel = viewModel(factory = AktivasiViewModel.Factory),
) {
    val kode by vm.kode.collectAsStateWithLifecycle()
    val hasil by vm.hasil.collectAsStateWithLifecycle()
    val memproses by vm.memproses.collectAsStateWithLifecycle()
    val statusMasa by vm.statusMasa.collectAsStateWithLifecycle()
    val diterima by vm.diterima.collectAsStateWithLifecycle()
    // Aktivasi pertama: lanjut ke alur berikutnya. Perpanjang: tetap di layar, tampilkan hasil.
    val setelahBerhasil: () -> Unit = if (perpanjang) ({}) else onSelesai
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var disalin by remember { mutableStateOf(false) }
    var statusKamera by remember { mutableStateOf(StatusKamera.TERTUTUP) }
    // Pesan untuk tempel/QR yang gagal sebelum kode diperiksa (null = tidak ada).
    var pesanInput by remember { mutableStateOf<Int?>(null) }
    var membacaGambar by remember { mutableStateOf(false) }

    val bisaAktivasi = vm.kunciTersedia && vm.deviceId.isNotBlank()
    val inputAktif = bisaAktivasi && !memproses && !membacaGambar

    fun pakaiKode(teks: String) {
        pesanInput = null
        vm.isiKode(teks, langsungAktifkan = true, onBerhasil = setelahBerhasil)
    }

    val izinKamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        statusKamera = when {
            ok -> StatusKamera.TERBUKA
            context.cariActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true ->
                StatusKamera.PERLU_RASIONAL
            else -> StatusKamera.DITOLAK
        }
    }

    fun bukaKamera() {
        pesanInput = null
        val sudah = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        statusKamera = when {
            !adaKamera(context) -> StatusKamera.TIDAK_ADA
            sudah -> StatusKamera.TERBUKA
            context.cariActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == true ->
                StatusKamera.PERLU_RASIONAL
            else -> {
                izinKamera.launch(Manifest.permission.CAMERA)
                StatusKamera.TERTUTUP
            }
        }
    }

    val pilihGambarQr = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            membacaGambar = true
            scope.launch {
                try {
                    val isi = BacaGambarQr.baca(context, uri)
                    if (isi.isNullOrBlank()) {
                        pesanInput = R.string.aktivasi_qr_tidak_terbaca
                    } else {
                        pakaiKode(isi)
                    }
                } finally {
                    membacaGambar = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(if (perpanjang) R.string.perpanjang_aktivasi_menu else R.string.aktivasi_judul),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(if (perpanjang) R.string.aktivasi_perpanjang_penjelasan else R.string.aktivasi_penjelasan),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        if (perpanjang) {
            statusMasa?.let { teksStatusMasa(it) }?.let { teks ->
                Spacer(Modifier.height(16.dp))
                val bermasalah = statusMasa is Aktivasi.StatusMasa.Habis ||
                    statusMasa is Aktivasi.StatusMasa.JamMundur ||
                    statusMasa is Aktivasi.StatusMasa.Tenggang
                KartuInfo(teks, galat = bermasalah)
            }
            diterima?.let { isi ->
                Spacer(Modifier.height(12.dp))
                KartuInfo(
                    isi.berlakuSampaiHari?.let {
                        stringResource(R.string.aktivasi_perpanjang_berhasil_sampai, tanggalHari(it))
                    } ?: stringResource(R.string.aktivasi_perpanjang_berhasil_selamanya),
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onSelesai, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.selesai))
                }
            }
        }
        if (!vm.kunciTersedia) {
            Spacer(Modifier.height(16.dp))
            KartuInfo(stringResource(R.string.aktivasi_kunci_belum_ada), galat = true)
        }
        Spacer(Modifier.height(16.dp))
        KartuPos(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.aktivasi_device_id),
                    style = MaterialTheme.typography.labelLarge,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = vm.deviceId.ifBlank { "-" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(vm.deviceId))
                        disalin = true
                    },
                    enabled = vm.deviceId.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(
                            if (disalin) R.string.aktivasi_disalin else R.string.aktivasi_salin_id,
                        ),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // Cara cepat mengisi kode: tempel, pindai QR, atau gambar QR.
        OutlinedButton(
            onClick = {
                val teks = clipboard.getText()?.text.orEmpty()
                if (teks.isBlank()) {
                    pesanInput = R.string.aktivasi_clipboard_kosong
                } else {
                    pakaiKode(teks)
                }
            },
            enabled = inputAktif,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.aktivasi_tempel))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = ::bukaKamera,
            enabled = inputAktif && statusKamera != StatusKamera.TERBUKA,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.aktivasi_pindai_qr))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                pesanInput = null
                pilihGambarQr.launch("image/*")
            },
            enabled = inputAktif,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.aktivasi_pilih_gambar_qr))
        }

        when (statusKamera) {
            StatusKamera.TERBUKA -> {
                Spacer(Modifier.height(12.dp))
                // Hanya kode aktivasi pertama yang terbaca dipakai; kamera langsung ditutup.
                // Barcode lain (misalnya barcode produk) diabaikan dan kamera tetap terbuka.
                var sudahTerbaca by remember { mutableStateOf(false) }
                Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                    BarcodeScanner(
                        onKode = { teks ->
                            if (sudahTerbaca) return@BarcodeScanner
                            if (!Aktivasi.miripKode(teks)) {
                                pesanInput = R.string.aktivasi_qr_bukan_kode
                            } else {
                                sudahTerbaca = true
                                statusKamera = StatusKamera.TERTUTUP
                                pakaiKode(teks)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        statusKamera = StatusKamera.TERTUTUP
                        pesanInput = null
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.aktivasi_tutup_kamera))
                }
            }
            StatusKamera.PERLU_RASIONAL -> {
                Spacer(Modifier.height(12.dp))
                KartuInfo(stringResource(R.string.aktivasi_rasional_kamera))
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { izinKamera.launch(Manifest.permission.CAMERA) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.aktivasi_izinkan_kamera))
                }
            }
            StatusKamera.DITOLAK -> {
                Spacer(Modifier.height(12.dp))
                KartuInfo(stringResource(R.string.aktivasi_izin_kamera_ditolak), galat = true)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val i = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        runCatching { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.scan_buka_pengaturan))
                }
            }
            StatusKamera.TIDAK_ADA -> {
                Spacer(Modifier.height(12.dp))
                KartuInfo(stringResource(R.string.aktivasi_tidak_ada_kamera), galat = true)
            }
            StatusKamera.TERTUTUP -> Unit
        }

        pesanInput?.let {
            Spacer(Modifier.height(12.dp))
            KartuInfo(stringResource(it), galat = true)
        }

        Spacer(Modifier.height(16.dp))
        val pesanGalat = hasil?.let { pesanHasil(it, statusMasa) }
        OutlinedTextField(
            value = kode,
            onValueChange = {
                pesanInput = null
                vm.ubahKode(it)
            },
            enabled = bisaAktivasi && !memproses,
            label = { Text(stringResource(R.string.aktivasi_kode)) },
            placeholder = { Text(stringResource(R.string.aktivasi_kode_contoh)) },
            singleLine = false,
            minLines = 3,
            maxLines = 6,
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            isError = pesanGalat != null,
            supportingText = pesanGalat?.let { teks -> { Text(teks) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = KeyboardType.Text,
                autoCorrect = false,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                pesanInput = null
                vm.aktifkan(setelahBerhasil)
            },
            enabled = !memproses && !membacaGambar && bisaAktivasi && kode.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            if (memproses) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.aktivasi_memeriksa))
                }
            } else {
                Text(stringResource(R.string.aktivasi_tombol))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.aktivasi_bantuan),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (perpanjang) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSelesai,
                enabled = !memproses,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.kembali))
            }
        }
    }
}

/**
 * Pesan galat untuk tiap hasil pemeriksaan; null untuk [Aktivasi.HasilPeriksa.BERHASIL].
 * [Aktivasi.HasilPeriksa.LEBIH_PENDEK] menyebut tanggal berakhir yang sedang aktif.
 */
@Composable
private fun pesanHasil(hasil: Aktivasi.HasilPeriksa, status: Aktivasi.StatusMasa?): String? {
    if (hasil == Aktivasi.HasilPeriksa.LEBIH_PENDEK) {
        val sampai = berlakuSampai(status)
        return if (sampai == null) {
            stringResource(R.string.aktivasi_galat_lebih_pendek_selamanya)
        } else {
            stringResource(R.string.aktivasi_galat_lebih_pendek, tanggalHari(sampai))
        }
    }
    return idPesanHasil(hasil)?.let { stringResource(it) }
}

/** Hari terakhir masa berlaku yang sedang aktif; null = selamanya / tidak diketahui. */
private fun berlakuSampai(status: Aktivasi.StatusMasa?): Long? = when (status) {
    is Aktivasi.StatusMasa.Aktif -> status.berlakuSampaiHari
    is Aktivasi.StatusMasa.Peringatan -> status.berlakuSampaiHari
    is Aktivasi.StatusMasa.Tenggang -> status.berlakuSampaiHari
    is Aktivasi.StatusMasa.Habis -> status.berlakuSampaiHari
    is Aktivasi.StatusMasa.JamMundur -> status.berlakuSampaiHari
    else -> null
}

@StringRes
private fun idPesanHasil(hasil: Aktivasi.HasilPeriksa): Int? = when (hasil) {
    Aktivasi.HasilPeriksa.BERHASIL -> null
    Aktivasi.HasilPeriksa.KOSONG -> R.string.aktivasi_galat_kosong
    Aktivasi.HasilPeriksa.KODE_LAMA -> R.string.aktivasi_galat_kode_lama
    Aktivasi.HasilPeriksa.FORMAT_SALAH -> R.string.aktivasi_galat_format
    Aktivasi.HasilPeriksa.TIDAK_COCOK -> R.string.aktivasi_galat_tidak_cocok
    Aktivasi.HasilPeriksa.DEVICE_ID_KOSONG -> R.string.aktivasi_galat_device_id
    Aktivasi.HasilPeriksa.KUNCI_BELUM_DIPASANG -> R.string.aktivasi_galat_kunci
    Aktivasi.HasilPeriksa.KEDALUWARSA -> R.string.aktivasi_galat_kedaluwarsa
    Aktivasi.HasilPeriksa.LEBIH_PENDEK -> R.string.aktivasi_galat_lebih_pendek
}
