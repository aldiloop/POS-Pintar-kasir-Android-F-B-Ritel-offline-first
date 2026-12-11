package com.pospintar.app.data

import com.pospintar.app.util.Aktivasi
import com.pospintar.app.util.Jam
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

/**
 * Penjaga masa berlaku aktivasi (hanya flavor prod). Menghitung [Aktivasi.StatusMasa]
 * dari data tersimpan di [SettingsStore] dan jam HP, serta mencatat jam tertinggi yang
 * pernah terlihat supaya jam yang dimundurkan bisa dikenali.
 *
 * Flavor demo selalu [Aktivasi.StatusMasa.TidakPerlu] dan penjualan selalu boleh.
 * Device ID yang berbeda tetap ditangani StartupViewModel (layar aktivasi), bukan di sini.
 */
class PenjagaAktivasi(
    private val settings: SettingsStore,
    private val isDemo: Boolean,
    private val jam: Jam = Jam.SISTEM,
    private val zona: () -> ZoneId = { ZoneId.systemDefault() },
) {

    /**
     * Status yang selalu diperbarui: berubah bila data aktivasi berubah, dan dihitung ulang
     * tiap [JEDA_CEK_MS] (sekaligus mencatat jam tertinggi).
     */
    val status: Flow<Aktivasi.StatusMasa> =
        if (isDemo) {
            flowOf(Aktivasi.StatusMasa.TidakPerlu)
        } else {
            combine(settings.dataMasaAktivasi, detak()) { data, _ -> hitung(data, jam.sekarang()) }
        }

    private fun detak(): Flow<Unit> = flow {
        while (true) {
            catatWaktuTertinggi()
            emit(Unit)
            delay(JEDA_CEK_MS)
        }
    }

    /** Catat jam HP sekarang sebagai jam tertinggi bila lebih tinggi. Galat diabaikan. */
    suspend fun catatWaktuTertinggi() {
        if (isDemo) return
        runCatching { settings.catatWaktuTertinggi(jam.sekarang()) }
    }

    /** Catat jam tertinggi lalu hitung status saat ini. */
    suspend fun statusSekarang(): Aktivasi.StatusMasa {
        if (isDemo) return Aktivasi.StatusMasa.TidakPerlu
        catatWaktuTertinggi()
        return hitung(settings.dataMasaAktivasi.first(), jam.sekarang())
    }

    /** Penjualan baru boleh dibuat sekarang? Demo selalu true. */
    suspend fun bolehPenjualan(): Boolean = Aktivasi.bolehPenjualan(statusSekarang())

    /** Epoch day menurut jam dan zona waktu HP. */
    fun hariIni(): Long = hariIni(jam.sekarang(), zona())

    /** Jam HP sekarang (milidetik). */
    fun sekarangMs(): Long = jam.sekarang()

    private fun hitung(data: SettingsStore.DataMasaAktivasi, sekarangMs: Long): Aktivasi.StatusMasa =
        hitungStatus(isDemo, data, sekarangMs, zona())

    companion object {
        /** Status dihitung ulang tiap 60 detik. */
        const val JEDA_CEK_MS = 60_000L

        fun hariIni(sekarangMs: Long, zona: ZoneId): Long =
            Instant.ofEpochMilli(sekarangMs).atZone(zona).toLocalDate().toEpochDay()

        /**
         * Fungsi murni (bisa diuji di JVM). HP yang belum aktif atau aktif tanpa data masa
         * berlaku (versi lama) dianggap SELAMANYA di sini; HP yang belum aktif sudah
         * diarahkan ke layar aktivasi oleh StartupViewModel.
         */
        fun hitungStatus(
            isDemo: Boolean,
            data: SettingsStore.DataMasaAktivasi,
            sekarangMs: Long,
            zona: ZoneId,
        ): Aktivasi.StatusMasa = Aktivasi.statusMasa(
            isDemo = isDemo,
            berlakuSampaiHari = if (data.selesai) data.berlakuSampaiHari else null,
            terbitHari = data.terbitHari,
            hariIni = hariIni(sekarangMs, zona),
            sekarangMs = sekarangMs,
            waktuTertinggiMs = data.waktuTertinggiMs,
        )
    }
}
