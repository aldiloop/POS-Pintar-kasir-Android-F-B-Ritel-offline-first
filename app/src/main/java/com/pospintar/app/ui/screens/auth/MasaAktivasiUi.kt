package com.pospintar.app.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pospintar.app.R
import com.pospintar.app.ui.screens.LayarPesan
import com.pospintar.app.util.Aktivasi
import com.pospintar.app.util.TanggalFormatter
import java.time.LocalDate

/** Tanggal dari epoch day, contoh `4 Desember 2026`. */
fun tanggalHari(epochDay: Long): String = TanggalFormatter.tanggalPanjang(LocalDate.ofEpochDay(epochDay))

/** Teks status masa berlaku untuk layar perpanjang; null untuk demo. */
@Composable
fun teksStatusMasa(status: Aktivasi.StatusMasa): String? = when (status) {
    Aktivasi.StatusMasa.TidakPerlu -> null
    Aktivasi.StatusMasa.Selamanya -> stringResource(R.string.masa_status_selamanya)
    is Aktivasi.StatusMasa.Aktif ->
        stringResource(R.string.masa_status_aktif, tanggalHari(status.berlakuSampaiHari), status.sisaHari.toInt())
    is Aktivasi.StatusMasa.Peringatan ->
        if (status.sisaHari == 0L) {
            stringResource(R.string.masa_status_hari_terakhir, tanggalHari(status.berlakuSampaiHari))
        } else {
            stringResource(R.string.masa_status_aktif, tanggalHari(status.berlakuSampaiHari), status.sisaHari.toInt())
        }
    is Aktivasi.StatusMasa.Tenggang -> stringResource(
        R.string.masa_status_tenggang,
        tanggalHari(status.berlakuSampaiHari),
        status.sisaHariTenggang.toInt(),
    )
    is Aktivasi.StatusMasa.Habis -> stringResource(R.string.masa_status_habis, tanggalHari(status.berlakuSampaiHari))
    is Aktivasi.StatusMasa.JamMundur -> stringResource(R.string.masa_status_jam_mundur)
}

/**
 * Banner H-7 dan masa tenggang di layar tab. Tidak tampil untuk status lain
 * (demo, selamanya, aktif, habis, jam mundur: dua terakhir punya layar sendiri).
 */
@Composable
fun BannerMasaAktivasi(
    status: Aktivasi.StatusMasa?,
    onPerpanjang: () -> Unit,
    onTutup: (() -> Unit)? = null,
) {
    var ditutup by rememberSaveable { mutableStateOf(false) }
    if (ditutup) return

    val teks = when (status) {
        is Aktivasi.StatusMasa.Peringatan ->
            if (status.sisaHari == 0L) {
                stringResource(R.string.masa_banner_hari_terakhir, tanggalHari(status.berlakuSampaiHari))
            } else {
                stringResource(
                    R.string.masa_banner_peringatan,
                    status.sisaHari.toInt(),
                    tanggalHari(status.berlakuSampaiHari),
                )
            }
        is Aktivasi.StatusMasa.Tenggang ->
            stringResource(R.string.masa_banner_tenggang, status.sisaHariTenggang.toInt())
        else -> return
    }
    val tenggang = status is Aktivasi.StatusMasa.Tenggang
    Surface(
        color = if (tenggang) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = if (tenggang) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(teks, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onPerpanjang, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.masa_perpanjang))
            }
            IconButton(
                onClick = {
                    ditutup = true
                    onTutup?.invoke()
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.tutup),
                )
            }
        }
    }
}

/** Layar pengganti rute penjualan baru saat masa habis atau jam HP mundur. */
@Composable
fun LayarPenjualanDiblokir(status: Aktivasi.StatusMasa, onPerpanjang: () -> Unit) {
    val jamMundur = status is Aktivasi.StatusMasa.JamMundur
    val sampai = (status as? Aktivasi.StatusMasa.Habis)?.berlakuSampaiHari
    LayarPesan(
        judul = stringResource(if (jamMundur) R.string.masa_jam_mundur_judul else R.string.masa_habis_judul),
        pesan = if (jamMundur || sampai == null) {
            stringResource(R.string.masa_jam_mundur_pesan)
        } else {
            stringResource(R.string.masa_habis_pesan, tanggalHari(sampai))
        },
        teksTombol = stringResource(R.string.masa_masukkan_kode_baru),
        onTombol = onPerpanjang,
    )
}
