package com.pospintar.app.data

import com.pospintar.app.util.Aktivasi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** Status masa aktivasi dari data tersimpan ([PenjagaAktivasi.hitungStatus]). */
class PenjagaAktivasiTest {

    private val zona = ZoneOffset.UTC
    private val hariIni = LocalDate.of(2026, 12, 11).toEpochDay()
    private val sekarangMs = hariIni * Aktivasi.MS_PER_HARI + 10 * 3_600_000L

    private fun data(
        selesai: Boolean = true,
        terbit: Long? = hariIni - 1,
        sampai: Long?,
        tertinggi: Long? = sekarangMs,
    ) = SettingsStore.DataMasaAktivasi(selesai, "dev", terbit, sampai, tertinggi)

    private fun status(d: SettingsStore.DataMasaAktivasi, isDemo: Boolean = false) =
        PenjagaAktivasi.hitungStatus(isDemo, d, sekarangMs, zona)

    @Test
    fun `HP aktif versi lama tanpa data masa tetap selamanya`() {
        val lama = SettingsStore.DataMasaAktivasi(true, "dev", null, null, null)
        assertEquals(Aktivasi.StatusMasa.Selamanya, status(lama))
    }

    @Test
    fun `demo selalu tidak perlu walau data habis`() {
        assertEquals(Aktivasi.StatusMasa.TidakPerlu, status(data(sampai = hariIni - 30), isDemo = true))
    }

    @Test
    fun `status mengikuti hari terakhir`() {
        assertEquals(Aktivasi.StatusMasa.Aktif(hariIni + 20, 20), status(data(sampai = hariIni + 20)))
        assertEquals(Aktivasi.StatusMasa.Peringatan(hariIni + 7, 7), status(data(sampai = hariIni + 7)))
        assertEquals(Aktivasi.StatusMasa.Tenggang(hariIni - 1, 3), status(data(sampai = hariIni - 1)))
        assertEquals(Aktivasi.StatusMasa.Habis(hariIni - 4), status(data(sampai = hariIni - 4)))
    }

    @Test
    fun `jam mundur dari penanda tertinggi`() {
        val s = status(data(sampai = hariIni + 20, tertinggi = sekarangMs + 2 * Aktivasi.MS_PER_HARI))
        assertEquals(Aktivasi.StatusMasa.JamMundur(hariIni + 20), s)
        assertTrue(!Aktivasi.bolehPenjualan(s))
    }

    @Test
    fun `belum aktif dianggap selamanya (layar aktivasi diurus StartupViewModel)`() {
        assertEquals(Aktivasi.StatusMasa.Selamanya, status(data(selesai = false, sampai = hariIni - 10)))
    }

    @Test
    fun `hari ini memakai zona HP`() {
        // 23.00 UTC tanggal 11 = tanggal 12 di WIB (UTC+7).
        val ms = hariIni * Aktivasi.MS_PER_HARI + 23 * 3_600_000L
        assertEquals(hariIni, PenjagaAktivasi.hariIni(ms, ZoneOffset.UTC))
        assertEquals(hariIni + 1, PenjagaAktivasi.hariIni(ms, ZoneOffset.ofHours(7)))
    }
}
