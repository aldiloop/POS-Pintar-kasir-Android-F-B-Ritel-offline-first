package com.pospintar.app.util

import com.pospintar.app.util.Aktivasi.HasilPeriksa
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kode aktivasi tanda tangan ECDSA P-256 (Keputusan Owner 2): hanya pemegang kunci privat
 * yang bisa membuat kode; APK (kunci publik) hanya memeriksa. Kode terikat Device ID.
 */
class AktivasiTest {

    private val deviceA = "a1b2c3d4e5f60718"
    private val deviceB = "9988776655443322"

    private val pasangan: KeyPair = buatPasangan()
    private val publikB64: String = Base64.getEncoder().encodeToString(pasangan.public.encoded)

    private fun buatPasangan(kurva: String = "secp256r1"): KeyPair =
        KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec(kurva)) }
            .generateKeyPair()

    /** Sama seperti generator pemilik: tanda tangan DER -> mentah r||s -> base32. */
    private fun buatKode(deviceId: String, privat: PrivateKey = pasangan.private): String {
        val der = Signature.getInstance("SHA256withECDSA").run {
            initSign(privat)
            update(Aktivasi.pesan(deviceId))
            sign()
        }
        return Aktivasi.enkode(Aktivasi.derKeMentah(der)!!)
    }

    private fun periksa(kode: String, device: String = deviceA, kunci: String = publikB64) =
        Aktivasi.periksa(device, kunci, kode)

    @Test
    fun `kode dari kunci privat pemilik berhasil dan panjang 103 tanpa karakter membingungkan`() {
        val kode = buatKode(deviceA)
        assertEquals(Aktivasi.PANJANG_KODE, kode.length)
        assertTrue(kode.all { it in Aktivasi.ALFABET_KODE })
        assertFalse(kode.any { it == 'O' || it == '0' || it == 'I' || it == '1' })
        assertEquals(HasilPeriksa.BERHASIL, periksa(kode))
        assertTrue(Aktivasi.kodeBenar(deviceA, publikB64, kode))
    }

    @Test
    fun `kode device A tidak berlaku di device B`() {
        val kodeA = buatKode(deviceA)
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(kodeA, device = deviceB))
        assertFalse(Aktivasi.kodeBenar(deviceB, publikB64, kodeA))
    }

    @Test
    fun `satu karakter diubah tidak pernah berhasil`() {
        val kode = buatKode(deviceA)
        for (posisi in listOf(0, 10, 50, 101, 102)) {
            val asli = kode[posisi]
            val ganti = Aktivasi.ALFABET_KODE.first { it != asli }
            val rusak = kode.substring(0, posisi) + ganti + kode.substring(posisi + 1)
            val hasil = periksa(rusak)
            assertNotEquals("posisi $posisi", HasilPeriksa.BERHASIL, hasil)
            assertTrue(
                "posisi $posisi: $hasil",
                hasil == HasilPeriksa.TIDAK_COCOK || hasil == HasilPeriksa.FORMAT_SALAH,
            )
        }
    }

    @Test
    fun `kode dari kunci lain ditolak`() {
        val kunciLain = buatPasangan()
        val kodePalsu = buatKode(deviceA, kunciLain.private)
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(kodePalsu))
    }

    @Test
    fun `huruf kecil, tanda hubung, dan baris baru dari WhatsApp diterima`() {
        val kode = buatKode(deviceA)
        val tampil = Aktivasi.formatTampil(kode)
        assertEquals('-', tampil[4])
        assertEquals(kode, Aktivasi.normalisasiKode(tampil))
        assertEquals(HasilPeriksa.BERHASIL, periksa(tampil))
        assertEquals(HasilPeriksa.BERHASIL, periksa(tampil.lowercase()))
        assertEquals(HasilPeriksa.BERHASIL, periksa("  $tampil \n"))
        // WhatsApp memotong baris panjang, kadang dengan spasi tak-putus (U+00A0) atau tab.
        val terpotong = kode.chunked(20).joinToString(separator = "\n") +
            "\u00A0"
        assertEquals(HasilPeriksa.BERHASIL, periksa(terpotong))
        val campur = kode.chunked(4).joinToString(separator = " ") { it } + "\t\r\n"
        assertEquals(HasilPeriksa.BERHASIL, periksa(campur))
        val nbsp = kode.chunked(8).joinToString(separator = "\u00A0-\u00A0")
        assertEquals(HasilPeriksa.BERHASIL, periksa(nbsp))
    }

    @Test
    fun `karakter di luar alfabet ditolak sebagai format salah`() {
        val kode = buatKode(deviceA)
        for (c in listOf('O', '0', '1', 'I', '#', '.')) {
            val rusak = c + kode.substring(1)
            assertEquals("karakter $c", HasilPeriksa.FORMAT_SALAH, periksa(rusak))
        }
        // Karakter asing tidak dibuang diam-diam.
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa(kode.substring(0, 50) + "." + kode.substring(50)))
    }

    @Test
    fun `kode terpotong atau kelebihan karakter ditolak sebagai format salah`() {
        val kode = buatKode(deviceA)
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa(kode.dropLast(1)))
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa(kode + "A"))
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa(kode.take(50)))
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa("ABC"))
    }

    @Test
    fun `bit sisa di karakter terakhir harus nol`() {
        val kode = buatKode(deviceA)
        val nilaiAkhir = Aktivasi.ALFABET_KODE.indexOf(kode.last())
        assertEquals(0, nilaiAkhir and 0x07)
        val rusak = kode.dropLast(1) + Aktivasi.ALFABET_KODE[nilaiAkhir or 0x01]
        assertNull(Aktivasi.dekode(rusak))
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa(rusak))
    }

    @Test
    fun `enkode dan dekode bolak-balik termasuk byte nol di depan`() {
        val contoh = listOf(
            ByteArray(64),
            ByteArray(64) { 0xFF.toByte() },
            ByteArray(64) { i -> if (i < 5) 0 else (i * 37).toByte() },
            ByteArray(64) { i -> (255 - i).toByte() },
        )
        for (data in contoh) {
            val kode = Aktivasi.enkode(data)
            assertEquals(Aktivasi.PANJANG_KODE, kode.length)
            assertArrayEquals(data, Aktivasi.dekode(kode))
        }
        assertEquals("A".repeat(103), Aktivasi.enkode(ByteArray(64)))
    }

    @Test
    fun `konversi mentah ke DER dan balik untuk r atau s dengan nol di depan dan bit tinggi`() {
        val mentah = ByteArray(64).also {
            it[0] = 0; it[1] = 0; it[2] = 0x7F // r diawali nol
            it[32] = 0x80.toByte() // s bit tertinggi menyala (butuh 0x00 di DER)
            it[63] = 1
        }
        val der = Aktivasi.mentahKeDer(mentah)
        assertArrayEquals(mentah, Aktivasi.derKeMentah(der))
        assertNull(Aktivasi.derKeMentah(byteArrayOf(0x30, 0x02, 0x02, 0x00)))
    }

    @Test
    fun `kode lama 8 karakter dikenali dan ditolak`() {
        val kodeLama = kodeHmacLama(deviceA, "SECRET-UJI-1234567890-abcdefgh")
        assertEquals(8, kodeLama.length)
        assertEquals(HasilPeriksa.KODE_LAMA, periksa(kodeLama))
        assertEquals(HasilPeriksa.KODE_LAMA, periksa(kodeLama.substring(0, 4) + "-" + kodeLama.substring(4)))
        assertEquals(HasilPeriksa.KODE_LAMA, periksa(kodeLama.lowercase()))
        assertFalse(Aktivasi.kodeBenar(deviceA, publikB64, kodeLama))
        // Kode lama dengan secret "DEV" (fallback lama yang bisa dibongkar) juga ditolak.
        assertEquals(HasilPeriksa.KODE_LAMA, periksa(kodeHmacLama(deviceA, "DEV")))
    }

    /** Algoritma skema lama (HMAC-SHA256, 8 karakter), hanya untuk membuktikan ditolak. */
    private fun kodeHmacLama(deviceId: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val hash = mac.doFinal(deviceId.trim().toByteArray(Charsets.UTF_8))
        return String(CharArray(8) { i -> Aktivasi.ALFABET_KODE[(hash[i].toInt() and 0xFF) % 32] })
    }

    @Test
    fun `kunci publik kosong, placeholder, rusak, RSA, atau P-384 berarti kunci belum dipasang`() {
        val kode = buatKode(deviceA)
        val rsa = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val p384 = buatPasangan("secp384r1")
        val salah = listOf(
            "",
            "   ",
            Aktivasi.KUNCI_PLACEHOLDER,
            "abc",
            "bukan-base64!!",
            Base64.getEncoder().encodeToString("sampah".toByteArray()),
            Base64.getEncoder().encodeToString(rsa.public.encoded),
            Base64.getEncoder().encodeToString(p384.public.encoded),
        )
        for (k in salah) {
            assertNull("kunci '$k'", Aktivasi.bacaKunciPublik(k))
            assertEquals("kunci '$k'", HasilPeriksa.KUNCI_BELUM_DIPASANG, periksa(kode, kunci = k))
        }
        // Spasi di sekitar kunci yang benar tetap diterima.
        assertEquals(HasilPeriksa.BERHASIL, periksa(kode, kunci = " $publikB64\n"))
    }

    @Test
    fun `device kosong dan kode kosong`() {
        val kode = buatKode(deviceA)
        assertEquals(HasilPeriksa.DEVICE_ID_KOSONG, periksa(kode, device = ""))
        assertEquals(HasilPeriksa.DEVICE_ID_KOSONG, periksa(kode, device = "   "))
        assertEquals(HasilPeriksa.KOSONG, periksa(""))
        assertEquals(HasilPeriksa.KOSONG, periksa(" - \n"))
    }

    @Test
    fun `device ID dengan spasi di tepi diperlakukan sama`() {
        val kode = buatKode(deviceA)
        assertEquals(HasilPeriksa.BERHASIL, periksa(kode, device = " $deviceA "))
    }

    @Test
    fun `status aktif tersimpan tetap berlaku tanpa memeriksa ulang kode`() {
        // Demo selalu aktif.
        assertTrue(Aktivasi.statusAktifBerlaku(true, false, null, ""))
        // HP yang sudah aktif (termasuk yang dulu aktif dengan kode lama) tetap aktif.
        assertTrue(Aktivasi.statusAktifBerlaku(false, true, deviceA, deviceA))
        // Device ID berubah (mis. factory reset) atau kosong: harus aktivasi ulang.
        assertFalse(Aktivasi.statusAktifBerlaku(false, true, deviceA, deviceB))
        assertFalse(Aktivasi.statusAktifBerlaku(false, true, "", ""))
        assertFalse(Aktivasi.statusAktifBerlaku(false, true, null, deviceA))
        // Belum pernah aktivasi.
        assertFalse(Aktivasi.statusAktifBerlaku(false, false, deviceA, deviceA))
    }

    @Test
    fun `miripKode hanya menerima teks berbentuk kode aktivasi`() {
        val kode = buatKode(deviceA)
        assertTrue(Aktivasi.miripKode(kode))
        assertTrue(Aktivasi.miripKode(Aktivasi.formatTampil(kode).lowercase()))
        assertTrue(Aktivasi.miripKode(kode.chunked(10).joinToString("\n")))
        // Barcode produk (EAN-13), kode lama 8 huruf, dan teks bebas diabaikan kamera.
        assertFalse(Aktivasi.miripKode("8991234567890"))
        assertFalse(Aktivasi.miripKode("ABCDEFGH"))
        assertFalse(Aktivasi.miripKode("https://contoh.id/produk/123"))
        assertFalse(Aktivasi.miripKode(""))
        assertFalse(Aktivasi.miripKode(kode.dropLast(1)))
        assertFalse(Aktivasi.miripKode(kode.dropLast(1) + "0"))
    }

    @Test
    fun `vektor tetap dari generator pemilik juga dipakai test perangkat`() {
        // Sama dengan AktivasiPerangkatTest (androidTest). Kunci privat ujinya sudah dibuang.
        val publik = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEtqs7MbyrbFfembglAKyYt95rTuIPw5VK6UrQ6ToIcHiRPFj5" +
            "+gPg4DSiEZnXkYIoyjbtU17owaoIxZYPLbddwg=="
        val kode = "NC6M-SE3T-8C79-CMQ2-TENS-3MC4-2JT2-R355-93NN-KRML-XPET-MYBB-PM6N-YY8J-RBJD-49V2-FTX9-" +
            "AGGA-ZUZ5-ECH9-C3YY-WJ9Z-3TKM-TL7T-8EYM-W2S"
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.periksa("0123456789abcdef", publik, kode))
        assertEquals(HasilPeriksa.TIDAK_COCOK, Aktivasi.periksa("fedcba9876543210", publik, kode))
    }
}
