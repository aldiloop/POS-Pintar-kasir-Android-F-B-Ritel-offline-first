package com.pospintar.app.data

import com.pospintar.app.util.Aktivasi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    // --- Kode dimasukkan ulang saat jam HP dimundurkan (review v1, temuan 1) ---

    private val hariT = hariIni
    private fun msHari(h: Long) = h * Aktivasi.MS_PER_HARI + 10 * 3_600_000L
    private val kode30 = Aktivasi.IsiKode(terbitHari = hariT, berlakuSampaiHari = hariT + 30)

    /** HP aktif dengan [kode30]; jam tertinggi yang pernah terlihat = hari [hariTertinggi]. */
    private fun aktifKode30(hariTertinggi: Long) =
        SettingsStore.DataMasaAktivasi(true, "dev", kode30.terbitHari, kode30.berlakuSampaiHari, msHari(hariTertinggi))

    @Test
    fun `masa habis lalu jam dimundurkan - kode yang sama ditempel ulang tetap ditolak`() {
        val data = aktifKode30(hariTertinggi = hariT + 35)
        val sekarangMundur = msHari(hariT + 5)
        // Sebelum: status jam mundur, penjualan diblokir.
        val sebelum = PenjagaAktivasi.hitungStatus(false, data, sekarangMundur, zona)
        assertEquals(Aktivasi.StatusMasa.JamMundur(hariT + 30), sebelum)

        val keputusan = PenjagaAktivasi.putuskanKode(data, sudahAktif = true, isi = kode30, sekarangMs = sekarangMundur, zona = zona)
        assertEquals(Aktivasi.HasilPeriksa.KEDALUWARSA, keputusan.hasil)
        assertNull(keputusan.waktuTertinggiMs)
        // Data tidak disimpan, jadi status tetap diblokir.
        assertFalse(Aktivasi.bolehPenjualan(PenjagaAktivasi.hitungStatus(false, data, sekarangMundur, zona)))
    }

    @Test
    fun `masih berlaku lalu jam dimundurkan - kode yang sama tidak menurunkan penanda jam`() {
        val data = aktifKode30(hariTertinggi = hariT + 20)
        val sekarangMundur = msHari(hariT + 5)
        val keputusan = PenjagaAktivasi.putuskanKode(data, sudahAktif = true, isi = kode30, sekarangMs = sekarangMundur, zona = zona)
        // Boleh diterima (masih berlaku), tetapi penanda tetap di hari T+20.
        assertEquals(Aktivasi.HasilPeriksa.BERHASIL, keputusan.hasil)
        assertEquals(msHari(hariT + 20), keputusan.waktuTertinggiMs)
        val sesudah = data.copy(waktuTertinggiMs = keputusan.waktuTertinggiMs)
        assertEquals(Aktivasi.StatusMasa.JamMundur(hariT + 30), PenjagaAktivasi.hitungStatus(false, sesudah, sekarangMundur, zona))
    }

    @Test
    fun `kode lebih lama tapi lebih panjang dinilai dengan jam tertinggi`() {
        // Kode lama terbit T-10 berlaku sampai T+33; kode aktif terbit T. Jam tertinggi T+40.
        val data = aktifKode30(hariTertinggi = hariT + 40)
        val lama = Aktivasi.IsiKode(terbitHari = hariT - 10, berlakuSampaiHari = hariT + 33)
        val keputusan = PenjagaAktivasi.putuskanKode(data, sudahAktif = true, isi = lama, sekarangMs = msHari(hariT + 5), zona = zona)
        assertEquals(Aktivasi.HasilPeriksa.KEDALUWARSA, keputusan.hasil)
    }

    @Test
    fun `kode baru dari pemilik tetap memulihkan HP yang jamnya pernah maju jauh`() {
        // Jam HP pernah maju ke T+400 (penanda ikut tinggi). Jam sekarang sudah benar (T+10).
        val data = aktifKode30(hariTertinggi = hariT + 400)
        val sekarang = msHari(hariT + 10)
        val baru = Aktivasi.IsiKode(terbitHari = hariT + 10, berlakuSampaiHari = hariT + 40)
        val keputusan = PenjagaAktivasi.putuskanKode(data, sudahAktif = true, isi = baru, sekarangMs = sekarang, zona = zona)
        assertEquals(Aktivasi.HasilPeriksa.BERHASIL, keputusan.hasil)
        assertEquals(sekarang, keputusan.waktuTertinggiMs)
        val sesudah = SettingsStore.DataMasaAktivasi(true, "dev", baru.terbitHari, baru.berlakuSampaiHari, keputusan.waktuTertinggiMs)
        assertEquals(Aktivasi.StatusMasa.Aktif(hariT + 40, 30), PenjagaAktivasi.hitungStatus(false, sesudah, sekarang, zona))
    }

    @Test
    fun `aktivasi pertama (data kosong) tetap memakai jam HP`() {
        val kosong = SettingsStore.DataMasaAktivasi(false, null, null, null, null)
        val sekarang = msHari(hariT)
        val keputusan = PenjagaAktivasi.putuskanKode(kosong, sudahAktif = false, isi = kode30, sekarangMs = sekarang, zona = zona)
        assertEquals(Aktivasi.HasilPeriksa.BERHASIL, keputusan.hasil)
        assertEquals(sekarang, keputusan.waktuTertinggiMs)
    }
}
