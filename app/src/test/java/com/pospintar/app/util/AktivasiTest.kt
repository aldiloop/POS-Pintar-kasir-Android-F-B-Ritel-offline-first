package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kode aktivasi: terikat Device ID, deterministik, format 8 karakter tanpa O/0/I/1. */
class AktivasiTest {

    private val secret = "SECRET-UJI-1234567890-abcdefgh"
    private val deviceA = "a1b2c3d4e5f60718"
    private val deviceB = "9988776655443322"

    @Test
    fun `kode deterministik untuk device dan secret yang sama`() {
        assertEquals(Aktivasi.buatKode(deviceA, secret), Aktivasi.buatKode(deviceA, secret))
    }

    @Test
    fun `kode benar untuk device A dan panjang 8 tanpa karakter membingungkan`() {
        val kode = Aktivasi.buatKode(deviceA, secret)
        assertEquals(8, kode.length)
        assertTrue(kode.all { it in Aktivasi.ALFABET_KODE })
        assertFalse(kode.any { it == 'O' || it == '0' || it == 'I' || it == '1' })
        assertTrue(Aktivasi.kodeBenar(deviceA, secret, kode))
    }

    @Test
    fun `kode device A tidak berlaku di device B`() {
        val kodeA = Aktivasi.buatKode(deviceA, secret)
        assertFalse(Aktivasi.kodeBenar(deviceB, secret, kodeA))
    }

    @Test
    fun `kode salah ditolak`() {
        assertFalse(Aktivasi.kodeBenar(deviceA, secret, "AAAAAAAA"))
        assertFalse(Aktivasi.kodeBenar(deviceA, secret, ""))
        assertFalse(Aktivasi.kodeBenar(deviceA, secret, "ABC"))
        assertFalse(Aktivasi.kodeBenar(deviceA, secret, "ABCDEFGH9"))
    }

    @Test
    fun `huruf kecil dan tanda hubung diterima`() {
        val kode = Aktivasi.buatKode(deviceA, secret)
        val tampil = Aktivasi.formatTampil(kode)
        assertEquals(9, tampil.length)
        assertEquals('-', tampil[4])
        assertTrue(Aktivasi.kodeBenar(deviceA, secret, tampil.lowercase()))
        assertTrue(Aktivasi.kodeBenar(deviceA, secret, " ${tampil} "))
    }

    @Test
    fun `device atau secret kosong ditolak`() {
        assertFalse(Aktivasi.kodeBenar("", secret, "ABCDEFGH"))
        assertFalse(Aktivasi.kodeBenar(deviceA, "", "ABCDEFGH"))
    }
}
