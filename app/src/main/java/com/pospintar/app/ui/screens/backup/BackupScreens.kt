package com.pospintar.app.ui.screens.backup

import android.Manifest
import com.pospintar.app.ui.screens.ChipPilihan
import com.pospintar.app.ui.screens.KartuPos
import android.content.ClipData
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.backup.AturanPengingat
import com.pospintar.app.backup.BackupRestorer
import com.pospintar.app.backup.RingkasanData
import com.pospintar.app.ui.screens.auth.KerangkaLayar
import com.pospintar.app.ui.screens.auth.Pesan
import com.pospintar.app.ui.screens.auth.TeksPesan
import com.pospintar.app.ui.screens.auth.TombolTeks
import com.pospintar.app.ui.viewmodel.BackupViewModel
import com.pospintar.app.ui.viewmodel.PermintaanBackup
import com.pospintar.app.ui.viewmodel.PulihkanViewModel
import com.pospintar.app.ui.viewmodel.TahapPulihkan
import com.pospintar.app.ui.viewmodel.TujuanBackup
import com.pospintar.app.util.TanggalFormatter

/** Tipe MIME file `.posbak` untuk SAF (tidak ada tipe terdaftar). */
private const val MIME_POSBAK = "application/octet-stream"

/**
 * Teks peringatan untuk ekspor CSV laporan (R38-AC12). Dipasang di dialog bagikan CSV pada T16.7;
 * disiapkan di sini agar teksnya satu sumber dengan layar backup.
 */
val TEKS_PERINGATAN_CSV: Int = R.string.csv_tidak_terenkripsi

/**
 * Pengaturan → Backup & Pulihkan (T4A.8, R38-AC1, AC5, AC10, AC11). Hanya Owner (rute dijaga
 * RoleGuard, aksi dicek lagi di ViewModel).
 */
@Composable
fun BackupScreen(
    onKembali: () -> Unit,
    onPulihkan: () -> Unit,
    vm: BackupViewModel = viewModel(factory = BackupViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val terakhir by vm.backupTerakhir.collectAsStateWithLifecycle()
    val sejak by vm.transaksiSejak.collectAsStateWithLifecycle()
    val aturan by vm.aturan.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var konfirmasiMatikan by rememberSaveable { mutableStateOf(false) }
    var notifDiizinkan by remember { mutableStateOf(vm.notifikasiDiizinkan()) }

    val pilihLokasi = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_POSBAK)) { uri ->
        vm.lokasiDipilih(uri)
    }
    val pilihFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        vm.folderDipilih(uri)
    }
    val folderOtomatis by vm.folderOtomatis.collectAsStateWithLifecycle()
    val namaFolderOtomatis by vm.namaFolderOtomatis.collectAsStateWithLifecycle()
    val statusOtomatis by vm.statusOtomatis.collectAsStateWithLifecycle()
    var konfirmasiMatikanOtomatis by rememberSaveable { mutableStateOf(false) }
    val mintaIzinNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifDiizinkan = vm.notifikasiDiizinkan()
    }
    val judulBagikan = stringResource(R.string.backup_bagikan_judul)

    LaunchedEffect(s.permintaan) {
        when (val p = s.permintaan) {
            is PermintaanBackup.PilihLokasi -> {
                vm.permintaanDitangani()
                pilihLokasi.launch(p.namaDefault)
            }
            is PermintaanBackup.Bagikan -> {
                vm.permintaanDitangani()
                val kirim = Intent(Intent.ACTION_SEND).apply {
                    type = MIME_POSBAK
                    putExtra(Intent.EXTRA_STREAM, p.uri)
                    clipData = ClipData.newRawUri("", p.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(kirim, judulBagikan))
            }
            PermintaanBackup.PilihFolder -> {
                vm.permintaanDitangani()
                pilihFolder.launch(null)
            }
            null -> Unit
        }
    }

    KerangkaLayar(stringResource(R.string.backup_judul), onKembali) {
        KartuPos(modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val sudah = statusCadangan(terakhir) == StatusCadangan.SUDAH
                Icon(
                    if (sudah) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (sudah) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        terakhir?.let { stringResource(R.string.backup_terakhir, TanggalFormatter.tanggalJam(it)) }
                            ?: stringResource(R.string.backup_belum_pernah),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            stringResource(R.string.backup_label_transaksi_sejak),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(sejak.toString(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.End)
                    }
                    Text(stringResource(R.string.backup_info_tidak_cloud), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (s.sedangProses) {
            Text(stringResource(R.string.backup_sedang_dibuat), style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(progress = { s.progres }, modifier = Modifier.fillMaxWidth())
        }
        TeksPesan(s.pesan)
        Button(
            onClick = vm::bukaDialog,
            enabled = !s.sedangProses,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.backup_buat)) }
        OutlinedButton(
            onClick = onPulihkan,
            enabled = !s.sedangProses,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.db_terkunci_pulihkan)) }

        HorizontalDivider()
        BagianPengingat(
            aturan = aturan,
            notifDiizinkan = notifDiizinkan,
            onAktif = { aktif -> if (aktif) vm.aktifkanPengingat() else konfirmasiMatikan = true },
            onHari = vm::setHari,
            onTransaksi = vm::setTransaksi,
            onTunda = vm::tunda,
            onIzinkanNotif = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    mintaIzinNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )

        HorizontalDivider()
        BagianBackupOtomatis(
            aktif = folderOtomatis != null,
            namaFolder = namaFolderOtomatis,
            status = statusOtomatis?.let { st ->
                st.alasan?.let { a ->
                    stringResource(R.string.backup_otomatis_terakhir_gagal, TanggalFormatter.tanggalJam(st.waktu), vm.teksAlasanOtomatis(a))
                } ?: stringResource(R.string.backup_otomatis_terakhir_ok, TanggalFormatter.tanggalJam(st.waktu))
            },
            statusGagal = statusOtomatis?.berhasil == false,
            sibuk = s.sedangProses,
            onAktif = { aktif -> if (aktif) vm.mulaiAturOtomatis() else konfirmasiMatikanOtomatis = true },
            onUbah = vm::mulaiAturOtomatis,
            onSekarang = vm::backupOtomatisSekarang,
        )
    }

    if (s.dialogOtomatis) {
        DialogPasswordOtomatis(
            pesan = s.pesanDialogOtomatis,
            onKonfirmasi = vm::konfirmasiPasswordOtomatis,
            onBatal = vm::tutupDialogOtomatis,
        )
    }
    if (konfirmasiMatikanOtomatis) {
        AlertDialog(
            onDismissRequest = { konfirmasiMatikanOtomatis = false },
            title = { Text(stringResource(R.string.backup_otomatis_matikan_judul)) },
            text = { Text(stringResource(R.string.backup_otomatis_matikan_pesan)) },
            confirmButton = {
                TextButton(onClick = {
                    konfirmasiMatikanOtomatis = false
                    vm.matikanOtomatisDikonfirmasi()
                }) { Text(stringResource(R.string.backup_otomatis_matikan_tombol), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { konfirmasiMatikanOtomatis = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }

    if (s.dialogPassword) {
        DialogPasswordBackup(
            pesan = s.pesanDialog,
            onKonfirmasi = vm::konfirmasiPassword,
            onBatal = vm::tutupDialog,
        )
    }
    if (konfirmasiMatikan) {
        AlertDialog(
            onDismissRequest = { konfirmasiMatikan = false },
            title = { Text(stringResource(R.string.pengingat_matikan_judul)) },
            text = { Text(stringResource(R.string.pengingat_matikan_pesan)) },
            confirmButton = {
                TextButton(onClick = {
                    konfirmasiMatikan = false
                    vm.matikanPengingatDikonfirmasi()
                }) { Text(stringResource(R.string.pengingat_matikan_tombol), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { konfirmasiMatikan = false }) { Text(stringResource(R.string.batal)) }
            },
        )
    }
}

@Composable
private fun BagianPengingat(
    aturan: AturanPengingat,
    notifDiizinkan: Boolean,
    onAktif: (Boolean) -> Unit,
    onHari: (Int) -> Unit,
    onTransaksi: (Int) -> Unit,
    onTunda: () -> Unit,
    onIzinkanNotif: () -> Unit,
) {
    var isianTransaksi by rememberSaveable(aturan.transaksi) { mutableStateOf(aturan.transaksi.toString()) }
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.pengingat_judul), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Switch(checked = aturan.aktif, onCheckedChange = onAktif)
            }
            if (!aturan.aktif) return@Column
            Text(stringResource(R.string.pengingat_hari_label), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AturanPengingat.PILIHAN_HARI.forEach { h ->
                    ChipPilihan(
                        selected = aturan.hari == h,
                        onClick = { onHari(h) },
                        label = { Text(stringResource(R.string.pengingat_hari_opsi, h)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            OutlinedTextField(
                value = isianTransaksi,
                onValueChange = { v ->
                    isianTransaksi = v.filter { it.isDigit() }.take(5)
                    isianTransaksi.toIntOrNull()?.let(onTransaksi)
                },
                singleLine = true,
                label = { Text(stringResource(R.string.pengingat_transaksi_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = onTunda, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.pengingat_tunda))
            }
            if (!notifDiizinkan) {
                Text(stringResource(R.string.pengingat_izin_notif_rasional), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    TombolTeks(R.string.pengingat_izin_notif_tombol, onIzinkanNotif)
                }
            }
        }
    }
}

/**
 * Password backup dua kali (R38-AC1) dengan peringatan bahwa password tidak bisa dipulihkan.
 * Isian dipindah ke [CharArray] saat dikirim dan dikosongkan dari state.
 */
@Composable
private fun DialogPasswordBackup(
    pesan: Pesan?,
    onKonfirmasi: (CharArray, CharArray, TujuanBackup) -> Unit,
    onBatal: () -> Unit,
) {
    var pw by remember { mutableStateOf("") }
    var ulangi by remember { mutableStateOf("") }
    fun kirim(t: TujuanBackup) {
        val a = pw.toCharArray()
        val b = ulangi.toCharArray()
        pw = ""
        ulangi = ""
        onKonfirmasi(a, b, t)
    }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.backup_buat)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.backup_peringatan_password), style = MaterialTheme.typography.bodyMedium)
                KolomPassword(pw, { pw = it.take(PANJANG_MAKS_ISIAN) }, R.string.backup_password_label)
                KolomPassword(ulangi, { ulangi = it.take(PANJANG_MAKS_ISIAN) }, R.string.backup_password_ulangi)
                Text(stringResource(R.string.backup_password_aturan), style = MaterialTheme.typography.bodySmall)
                TeksPesan(pesan)
                Button(
                    onClick = { kirim(TujuanBackup.SIMPAN) },
                    enabled = pw.isNotEmpty() && ulangi.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.backup_simpan_ke_file)) }
                OutlinedButton(
                    onClick = { kirim(TujuanBackup.BAGIKAN) },
                    enabled = pw.isNotEmpty() && ulangi.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.bagikan)) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) } },
    )
}

/** Backup otomatis saat tutup shift (R38-AC15). */
@Composable
private fun BagianBackupOtomatis(
    aktif: Boolean,
    namaFolder: String?,
    status: String?,
    statusGagal: Boolean,
    sibuk: Boolean,
    onAktif: (Boolean) -> Unit,
    onUbah: () -> Unit,
    onSekarang: () -> Unit,
) {
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.backup_otomatis_judul), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Switch(checked = aktif, onCheckedChange = onAktif, enabled = !sibuk)
            }
            Text(stringResource(R.string.backup_otomatis_keterangan), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.backup_otomatis_saran_folder), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!aktif) return@Column
            HorizontalDivider()
            Text(
                stringResource(R.string.backup_otomatis_folder, namaFolder?.ifEmpty { null } ?: stringResource(R.string.backup_otomatis_folder_tanpa_nama)),
                style = MaterialTheme.typography.bodyMedium,
            )
            status?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (statusGagal) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onSekarang, enabled = !sibuk, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.backup_otomatis_sekarang))
            }
            OutlinedButton(onClick = onUbah, enabled = !sibuk, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.backup_otomatis_ubah))
            }
        }
    }
}

/** Password backup otomatis dua kali; disimpan terenkripsi di HP ini (R38-AC15). */
@Composable
private fun DialogPasswordOtomatis(
    pesan: Pesan?,
    onKonfirmasi: (CharArray, CharArray) -> Unit,
    onBatal: () -> Unit,
) {
    var pw by remember { mutableStateOf("") }
    var ulangi by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { Text(stringResource(R.string.backup_otomatis_judul)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.backup_otomatis_peringatan_password), style = MaterialTheme.typography.bodyMedium)
                KolomPassword(pw, { pw = it.take(PANJANG_MAKS_ISIAN) }, R.string.backup_password_label)
                KolomPassword(ulangi, { ulangi = it.take(PANJANG_MAKS_ISIAN) }, R.string.backup_password_ulangi)
                Text(stringResource(R.string.backup_password_aturan), style = MaterialTheme.typography.bodySmall)
                TeksPesan(pesan)
                Button(
                    onClick = {
                        val a = pw.toCharArray()
                        val b = ulangi.toCharArray()
                        pw = ""
                        ulangi = ""
                        onKonfirmasi(a, b)
                    },
                    enabled = pw.isNotEmpty() && ulangi.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.backup_otomatis_pilih_folder)) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onBatal) { Text(stringResource(R.string.batal)) } },
    )
}

/** Sedikit di atas batas 128 agar galat "terlalu panjang" tetap dapat ditampilkan. */
private const val PANJANG_MAKS_ISIAN = 129

@Composable
private fun KolomPassword(nilai: String, onUbah: (String) -> Unit, label: Int) {
    OutlinedTextField(
        value = nilai,
        onValueChange = onUbah,
        singleLine = true,
        label = { Text(stringResource(label)) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Alur restore (T4A.5, T4A.6, T4A.10): pilih file → password → ringkasan backup vs data saat ini →
 * ketik `PULIHKAN` → selesai. Gagal di tahap mana pun tidak mengubah data (R38-AC6).
 *
 * @param onBuatBackupDulu null bila konteks tidak punya akses backup (onboarding/DB terkunci).
 */
@Composable
fun PulihkanScreen(
    onSelesai: () -> Unit,
    onKembali: () -> Unit,
    onBuatBackupDulu: (() -> Unit)?,
    vm: PulihkanViewModel = viewModel(factory = PulihkanViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    val pilihFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        vm.fileDipilih(uri)
    }
    val kembali = {
        vm.batal()
        onKembali()
    }

    KerangkaLayar(stringResource(R.string.pulihkan_judul), kembali) {
        if (!s.diizinkan) {
            Text(stringResource(R.string.akses_ditolak_pesan), style = MaterialTheme.typography.bodyLarge)
            return@KerangkaLayar
        }
        TeksPesan(s.pesan)
        when (s.tahap) {
            TahapPulihkan.PILIH_FILE -> {
                Text(stringResource(R.string.pulihkan_penjelasan), style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = { pilihFile.launch(arrayOf(MIME_POSBAK, "*/*")) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.pulihkan_pilih_file)) }
            }
            TahapPulihkan.PASSWORD -> LangkahPassword(s.namaFile, vm::periksa, vm::pilihUlang)
            TahapPulihkan.MEMERIKSA, TahapPulihkan.MENERAPKAN -> {
                Text(
                    stringResource(if (s.tahap == TahapPulihkan.MEMERIKSA) R.string.pulihkan_memeriksa else R.string.pulihkan_menerapkan),
                    style = MaterialTheme.typography.bodyLarge,
                )
                LinearProgressIndicator(progress = { s.progres }, modifier = Modifier.fillMaxWidth())
            }
            TahapPulihkan.KONFIRMASI -> LangkahKonfirmasi(
                dibuatPada = s.dibuatPada,
                backup = s.ringkasanBackup,
                saatIni = s.ringkasanSaatIni,
                adaLebihBaru = s.adaTransaksiLebihBaru,
                onBuatBackupDulu = if (s.bolehBackupDulu) onBuatBackupDulu else null,
                onPulihkan = vm::terapkan,
                onBatal = kembali,
            )
            TahapPulihkan.BERHASIL -> {
                Text(stringResource(R.string.pulihkan_berhasil), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.pulihkan_isi_ulang_kunci), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onSelesai, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.masuk))
                }
            }
        }
    }
}

@Composable
private fun LangkahPassword(namaFile: String?, onPeriksa: (CharArray) -> Unit, onPilihUlang: () -> Unit) {
    var pw by remember { mutableStateOf("") }
    namaFile?.let { Text(stringResource(R.string.pulihkan_file, it), style = MaterialTheme.typography.bodyMedium) }
    KolomPassword(pw, { pw = it.take(PANJANG_MAKS_ISIAN) }, R.string.backup_password_label)
    Button(
        onClick = {
            val a = pw.toCharArray()
            pw = ""
            onPeriksa(a)
        },
        enabled = pw.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) { Text(stringResource(R.string.pulihkan_periksa)) }
    TombolTeks(R.string.pulihkan_pilih_file_lain, onPilihUlang)
}

@Composable
private fun KartuRingkasan(judul: String, r: RingkasanData?, kosong: Int) {
    KartuPos(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(judul, style = MaterialTheme.typography.titleSmall)
            if (r == null) {
                Text(stringResource(kosong), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            barisRingkasanPulihkan(r).forEach { (label, nilai) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(label),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(nilai, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                }
            }
        }
    }
}

@Composable
private fun LangkahKonfirmasi(
    dibuatPada: Long?,
    backup: RingkasanData?,
    saatIni: RingkasanData?,
    adaLebihBaru: Boolean,
    onBuatBackupDulu: (() -> Unit)?,
    onPulihkan: (String) -> Unit,
    onBatal: () -> Unit,
) {
    var isian by rememberSaveable { mutableStateOf("") }
    val tanggal = dibuatPada?.let { TanggalFormatter.tanggalJam(it) } ?: "-"
    KartuRingkasan(stringResource(R.string.pulihkan_ringkasan_backup, tanggal), backup, R.string.pulihkan_tidak_terbaca)
    KartuRingkasan(stringResource(R.string.pulihkan_ringkasan_saat_ini), saatIni, R.string.pulihkan_data_saat_ini_terkunci)
    KartuPos(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.pulihkan_peringatan_timpa), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.pulihkan_isi_ulang_kunci), style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (adaLebihBaru) {
        Text(stringResource(R.string.pulihkan_ada_lebih_baru), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        if (onBuatBackupDulu != null) {
            OutlinedButton(onClick = onBuatBackupDulu, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.pulihkan_backup_dulu))
            }
        }
    }
    OutlinedTextField(
        value = isian,
        onValueChange = { isian = it.take(20) },
        singleLine = true,
        label = { Text(stringResource(R.string.ketik_untuk_konfirmasi, BackupRestorer.KONFIRMASI)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = { onPulihkan(isian) },
        enabled = isian == BackupRestorer.KONFIRMASI,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) { Text(stringResource(R.string.pulihkan_tombol)) }
    TombolTeks(R.string.batal, onBatal)
}

/** Status kartu cadangan teratas (Stitch "Cadangan terakhir"): ikon centang bila pernah backup. */
internal enum class StatusCadangan { SUDAH, BELUM }

internal fun statusCadangan(terakhir: Long?): StatusCadangan = if (terakhir != null) StatusCadangan.SUDAH else StatusCadangan.BELUM

/** Baris label-nilai ringkasan backup/data saat ini: label kiri, angka rata kanan. */
internal fun barisRingkasanPulihkan(r: RingkasanData): List<Pair<Int, String>> = listOf(
    R.string.pulihkan_label_outlet to r.outlet.joinToString(", ").ifEmpty { "-" },
    R.string.pulihkan_label_transaksi to r.jumlahTransaksi.toString(),
    R.string.pulihkan_label_produk to r.jumlahProduk.toString(),
    R.string.pulihkan_label_pelanggan to r.jumlahPelanggan.toString(),
)
