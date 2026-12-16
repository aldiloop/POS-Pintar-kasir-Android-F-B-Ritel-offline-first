package com.pospintar.app.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pospintar.app.R
import com.pospintar.app.data.Peran
import com.pospintar.app.data.User
import com.pospintar.app.ui.adaptif.LEBAR_DIALOG_MAKS
import com.pospintar.app.ui.adaptif.LocalUkuranLayar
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

/**
 * Pilihan pengguna ringkas untuk layar PIN (desain Stitch: chip pengguna satu baris, bisa
 * digeser) supaya layar PIN tetap muat satu layar walau penggunanya banyak.
 */
@Composable
fun PilihPenggunaRingkas(
    pengguna: List<User>,
    terpilih: User?,
    onPilih: (User) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(pengguna, key = { it.id }) { u ->
            val dipilih = u.id == terpilih?.id
            FilterChip(
                selected = dipilih,
                onClick = { onPilih(u) },
                label = {
                    Text(
                        stringResource(R.string.login_nama_peran, u.nama, namaPeran(u.peran)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = if (dipilih) {
                    {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.login_pengguna_terpilih),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

/** Latar hijau sangat muda ala Stitch (tema gelap memakai skema gelap). */
private val AbuLatarLogin = Color(0xFFF6FBF5)

@Composable
private fun warnaLatarPin(): Color {
    val temaGelap = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (temaGelap) MaterialTheme.colorScheme.background else AbuLatarLogin
}

/** Kepala layar PIN ala Stitch: ikon toko + nama aplikasi + pengguna terpilih (nama · peran). */
@Composable
private fun KepalaPin(keterangan: String?) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.PointOfSale,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            keterangan?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Titik PIN + pesan galat sebagai satu bagian [KolomPin]. */
@Composable
internal fun TitikDanPesan(panjangPin: Int, pesan: Pesan?) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IndikatorPin(panjangPin)
        TeksPesan(pesan)
    }
}

/**
 * Layar login PIN ala Stitch terbaru (T5.3, R25-AC1): kepala identitas + pengguna terpilih,
 * chip pengguna, judul PIN, titik PIN, keypad yang mengisi sisa tinggi, tombol Masuk, dan
 * tautan pemulihan. Selalu muat satu layar tanpa gulir di 360×640 huruf 1,3× ([KolomPin]).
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

    Scaffold(containerColor = warnaLatarPin()) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            KolomPin(
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                KepalaPin(s.terpilih?.let { stringResource(R.string.login_nama_peran, it.nama, namaPeran(it.peran)) })
                if (s.pengguna.isEmpty()) {
                    Text(stringResource(R.string.login_tidak_ada_pengguna), style = MaterialTheme.typography.bodyLarge)
                } else if (s.pengguna.size > 1 || s.terpilih == null) {
                    PilihPenggunaRingkas(s.pengguna, s.terpilih, vm::pilih)
                }
                s.terpilih?.let {
                    val judulPin = when (s.tahap) {
                        TahapLogin.PIN -> stringResource(R.string.login_masukkan_pin)
                        TahapLogin.BUAT_PIN -> stringResource(R.string.login_buat_pin_owner)
                        TahapLogin.ULANGI_PIN -> stringResource(R.string.login_ulangi_pin)
                    }
                    val petunjukPin = stringResource(
                        if (s.tahap == TahapLogin.BUAT_PIN) R.string.pin_aturan_baru else R.string.login_pin_digit
                    )
                    Text(
                        judulPin,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().semantics { heading() },
                    )
                    Text(
                        petunjukPin,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().opsionalPin(),
                    )
                    TitikDanPesan(s.panjangPin, s.pesan)
                    PapanPin(
                        onAngka = vm::tekan,
                        onHapus = vm::hapus,
                        onBersihkan = vm::bersihkan,
                        aktif = !s.terkunci && !s.sedangProses,
                        modifier = Modifier.keypadPin(),
                        isiTinggi = true,
                    )
                    Button(
                        onClick = vm::ok,
                        // PIN 6 digit langsung diproses saat digit ke-6; tombol tetap ada untuk
                        // PIN warisan 4–5 digit (migrasi) dan aksesibilitas.
                        enabled = !s.terkunci && !s.sedangProses &&
                            (s.panjangPin >= 6 || (s.tahap == TahapLogin.PIN && s.panjangPin >= 4)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(
                            stringResource(
                                if (s.tahap == TahapLogin.PIN) R.string.masuk else R.string.lanjut
                            )
                        )
                    }
                }
                TombolTeks(R.string.login_lupa_pin_owner, onLupaPin)
            }
        }
    }
}

/**
 * Layar kunci sesi (T5.5, R25-AC5) yang menutupi seluruh layar di atas NavHost. Keranjang dan
 * isian layar di bawahnya tidak hilang. "Ganti pengguna" mengakhiri sesi.
 * Gaya sama dengan LoginScreen; selalu muat satu layar tanpa gulir ([KolomPin]).
 */
@Composable
fun KunciSesiOverlay(
    namaPengguna: String,
    vm: KunciSesiViewModel = viewModel(factory = KunciSesiViewModel.Factory),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    // Tombol Kembali tidak boleh menjalankan navigasi di bawah layar kunci.
    androidx.activity.compose.BackHandler(enabled = true) {}
    Surface(Modifier.fillMaxSize(), color = warnaLatarPin()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            KolomPin(
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Surface(
                    modifier = Modifier.size(56.dp).opsionalPin(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Text(
                    stringResource(R.string.sesi_terkunci_judul),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { heading() },
                )
                Text(
                    stringResource(R.string.sesi_terkunci_pesan, namaPengguna),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                TitikDanPesan(s.panjangPin, s.pesan)
                PapanPin(
                    onAngka = vm::tekan,
                    onHapus = vm::hapus,
                    onBersihkan = vm::bersihkan,
                    aktif = !s.sedangProses,
                    modifier = Modifier.keypadPin(),
                    isiTinggi = true,
                )
                Button(
                    onClick = vm::ok,
                    enabled = !s.sedangProses && s.panjangPin >= 4,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.buka)) }
                TombolTeks(R.string.ganti_pengguna, vm::gantiPengguna)
            }
        }
    }
}

/**
 * Dialog berisi papan PIN (dipakai Buat ulang kode dan persetujuan PIN Manager). HP: layar
 * penuh ala Stitch (tombol tutup + judul di atas, keypad mengisi sisa tinggi, tanpa gulir).
 * Tablet: dialog maks 480 dp (R50-AC4).
 */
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
    val ringkas = LocalUkuranLayar.current.ringkas
    Dialog(onDismissRequest = onBatal, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val isi: @Composable () -> Unit = {
            IsiDialogPin(judul, pesanAtas, panjangPin, pesan, sedangProses, onAngka, onHapus, onOk, onBatal, ringkas, isiTambahan)
        }
        if (ringkas) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { isi() }
        } else {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                tonalElevation = 6.dp,
                modifier = Modifier.padding(24.dp).widthIn(max = LEBAR_DIALOG_MAKS).fillMaxWidth(),
            ) { isi() }
        }
    }
}

@Composable
private fun IsiDialogPin(
    judul: String,
    pesanAtas: String?,
    panjangPin: Int,
    pesan: Pesan?,
    sedangProses: Boolean,
    onAngka: (Char) -> Unit,
    onHapus: () -> Unit,
    onOk: () -> Unit,
    onBatal: () -> Unit,
    penuh: Boolean,
    isiTambahan: @Composable () -> Unit,
) {
    Column(if (penuh) Modifier.fillMaxSize() else Modifier) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBatal) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.batal))
            }
            Text(
                judul,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }
        KolomPin(
            modifier = (if (penuh) Modifier.weight(1f) else Modifier)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            isiPenuh = penuh,
        ) {
            pesanAtas?.let {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
            Column(Modifier.fillMaxWidth()) { isiTambahan() }
            TitikDanPesan(panjangPin, pesan)
            PapanPin(
                onAngka,
                onHapus,
                onBersihkan = null,
                aktif = !sedangProses,
                modifier = Modifier.keypadPin(),
                isiTinggi = true,
            )
            Button(
                onClick = onOk,
                enabled = !sedangProses && panjangPin >= 6,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(stringResource(R.string.ok)) }
        }
    }
}
