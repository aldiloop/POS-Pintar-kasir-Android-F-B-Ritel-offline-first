package com.pospintar.app.util

import com.pospintar.app.util.Aktivasi.HasilPeriksa
import com.pospintar.app.util.Aktivasi.IsiKode
import com.pospintar.app.util.Aktivasi.StatusMasa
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
 * Kode aktivasi tanda tangan ECDSA P-256 dengan masa berlaku (format v2): hanya pemegang
 * kunci privat yang bisa membuat kode; APK (kunci publik) hanya memeriksa. Kode terikat
 * Device ID, hari terbit, dan hari terakhir berlaku.
 */
class AktivasiTest {

    private val deviceA = "a1b2c3d4e5f60718"
    private val deviceB = "9988776655443322"

    /** 2026-12-10 sebagai epoch day. */
    private val terbit = 20_797L
    private val sampai = terbit + 30

    private val pasangan: KeyPair = buatPasangan()
    private val publikB64: String = Base64.getEncoder().encodeToString(pasangan.public.encoded)

    private fun buatPasangan(kurva: String = "secp256r1"): KeyPair =
        KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec(kurva)) }
            .generateKeyPair()

    /** Sama seperti generator pemilik: tanda tangan DER -> mentah r||s -> data 68 byte -> base32. */
    private fun buatKode(
        deviceId: String,
        terbitHari: Long = terbit,
        berlakuSampaiHari: Long? = sampai,
        privat: PrivateKey = pasangan.private,
    ): String {
        val der = Signature.getInstance("SHA256withECDSA").run {
            initSign(privat)
            update(Aktivasi.pesan(deviceId, terbitHari, berlakuSampaiHari ?: Aktivasi.HARI_SELAMANYA))
            sign()
        }
        return Aktivasi.susunKode(terbitHari, berlakuSampaiHari, Aktivasi.derKeMentah(der)!!)
    }

    private fun periksa(kode: String, device: String = deviceA, kunci: String = publikB64) =
        Aktivasi.periksa(device, kunci, kode)

    /** Ubah satu byte data kode lalu enkode ulang (tanda tangan tetap sama). */
    private fun ubahByte(kode: String, indeks: Int, ubah: (Int) -> Int): String {
        val data = Aktivasi.dekode(kode)!!
        data[indeks] = ubah(data[indeks].toInt() and 0xFF).toByte()
        return Aktivasi.enkode(data)
    }

    @Test
    fun `kode bermasa berlaku diterima dengan isi yang benar dan panjang 109`() {
        val kode = buatKode(deviceA)
        assertEquals(109, Aktivasi.PANJANG_KODE)
        assertEquals(Aktivasi.PANJANG_KODE, kode.length)
        assertTrue(kode.all { it in Aktivasi.ALFABET_KODE })
        assertFalse(kode.any { it == 'O' || it == '0' || it == 'I' || it == '1' })
        val hasil = Aktivasi.bacaKode(deviceA, publikB64, kode)
        assertEquals(HasilPeriksa.BERHASIL, hasil.hasil)
        assertEquals(IsiKode(terbit, sampai), hasil.isi)
        assertTrue(Aktivasi.kodeBenar(deviceA, publikB64, kode))
    }

    @Test
    fun `kode selamanya diterima dengan berlaku null`() {
        val kode = buatKode(deviceA, berlakuSampaiHari = null)
        assertEquals(Aktivasi.PANJANG_KODE, kode.length)
        val hasil = Aktivasi.bacaKode(deviceA, publikB64, kode)
        assertEquals(HasilPeriksa.BERHASIL, hasil.hasil)
        assertEquals(IsiKode(terbit, null), hasil.isi)
    }

    @Test
    fun `kode gagal tidak membawa isi`() {
        val hasil = Aktivasi.bacaKode(deviceB, publikB64, buatKode(deviceA))
        assertEquals(HasilPeriksa.TIDAK_COCOK, hasil.hasil)
        assertNull(hasil.isi)
    }

    @Test
    fun `mengubah hari terakhir berlaku merusak tanda tangan`() {
        val kode = buatKode(deviceA)
        // Diperpanjang 1 hari dan 256 hari: harus ditolak.
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(ubahByte(kode, 3) { it xor 0x01 }))
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(ubahByte(kode, 2) { (it + 1) and 0xFF }))
        // Diubah menjadi selamanya (0): harus ditolak.
        val selamanya = ubahByte(ubahByte(kode, 2) { 0 }, 3) { 0 }
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(selamanya))
        // Kode selamanya diberi tanggal: harus ditolak.
        val kodeSelamanya = buatKode(deviceA, berlakuSampaiHari = null)
        val diberiTanggal = ubahByte(ubahByte(kodeSelamanya, 2) { 0xFF }, 3) { 0xFF }
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(diberiTanggal))
    }

    @Test
    fun `mengubah hari terbit merusak tanda tangan`() {
        val kode = buatKode(deviceA)
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(ubahByte(kode, 1) { it xor 0x01 }))
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(ubahByte(kode, 0) { (it - 1) and 0xFF }))
        val kodeSelamanya = buatKode(deviceA, berlakuSampaiHari = null)
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(ubahByte(kodeSelamanya, 1) { it xor 0x10 }))
    }

    @Test
    fun `hari terakhir sebelum hari terbit ditolak sebagai format salah`() {
        val kode = buatKode(deviceA)
        // Hari terakhir dibuat jauh sebelum terbit (byte tinggi 0).
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa(ubahByte(kode, 2) { 0 }))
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
        for (posisi in listOf(0, 1, 3, 6, 10, 50, 101, 107, 108)) {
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
        val kodePalsu = buatKode(deviceA, privat = kunciLain.private)
        assertEquals(HasilPeriksa.TIDAK_COCOK, periksa(kodePalsu))
    }

    @Test
    fun `kode v1 103 karakter ditolak sebagai format salah`() {
        // Format v1: tanda tangan atas "pospintar-aktivasi-v1:<id>" tanpa masa berlaku.
        val der = Signature.getInstance("SHA256withECDSA").run {
            initSign(pasangan.private)
            update(("pospintar-aktivasi-v1:" + deviceA).toByteArray(Charsets.UTF_8))
            sign()
        }
        val kodeV1 = Aktivasi.enkode(Aktivasi.derKeMentah(der)!!)
        assertEquals(103, kodeV1.length)
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa(kodeV1))
        assertFalse(Aktivasi.miripKode(kodeV1))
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
        val terpotong = kode.chunked(20).joinToString(separator = "\n") + "\u00A0"
        assertEquals(HasilPeriksa.BERHASIL, periksa(terpotong))
        val campur = kode.chunked(4).joinToString(separator = " ") + "\t\r\n"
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
        assertEquals(0, nilaiAkhir and 0x01)
        val rusak = kode.dropLast(1) + Aktivasi.ALFABET_KODE[nilaiAkhir or 0x01]
        assertNull(Aktivasi.dekode(rusak))
        assertEquals(HasilPeriksa.FORMAT_SALAH, periksa(rusak))
    }

    @Test
    fun `enkode dan dekode bolak-balik termasuk byte nol di depan`() {
        val contoh = listOf(
            ByteArray(68),
            ByteArray(68) { 0xFF.toByte() },
            ByteArray(68) { i -> if (i < 5) 0 else (i * 37).toByte() },
            ByteArray(68) { i -> (255 - i).toByte() },
        )
        for (data in contoh) {
            val kode = Aktivasi.enkode(data)
            assertEquals(Aktivasi.PANJANG_KODE, kode.length)
            assertArrayEquals(data, Aktivasi.dekode(kode))
        }
        assertEquals("A".repeat(109), Aktivasi.enkode(ByteArray(68)))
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

    // ------------------------------------------------------------------ status masa berlaku

    /** Jam tetap untuk test status: siang hari [hari] (UTC). */
    private fun ms(hari: Long) = hari * Aktivasi.MS_PER_HARI + 12 * 3_600_000L

    private fun status(
        hariIni: Long,
        berlaku: Long? = sampai,
        terbitHari: Long? = terbit,
        sekarangMs: Long = ms(hariIni),
        tertinggi: Long? = sekarangMs,
        demo: Boolean = false,
    ) = Aktivasi.statusMasa(demo, berlaku, terbitHari, hariIni, sekarangMs, tertinggi)

    @Test
    fun `demo tidak perlu aktivasi apa pun keadaannya`() {
        assertEquals(StatusMasa.TidakPerlu, status(sampai + 100, demo = true))
        assertEquals(StatusMasa.TidakPerlu, status(terbit - 50, demo = true, tertinggi = ms(sampai + 100)))
        assertEquals(StatusMasa.TidakPerlu, status(terbit, berlaku = null, demo = true))
    }

    @Test
    fun `tanpa data masa berlaku dianggap selamanya dan tidak pernah jam mundur`() {
        // HP yang aktif sebelum ada masa berlaku: tidak ada terbit dan tidak ada berlaku.
        assertEquals(StatusMasa.Selamanya, status(sampai + 1000, berlaku = null, terbitHari = null, tertinggi = null))
        // Kode v2 selamanya: jam mundur jauh pun tetap selamanya.
        assertEquals(StatusMasa.Selamanya, status(terbit - 100, berlaku = null, tertinggi = ms(terbit + 500)))
    }

    @Test
    fun `aktif lalu peringatan H-7 sampai hari terakhir`() {
        assertEquals(StatusMasa.Aktif(sampai, 30), status(terbit))
        assertEquals(StatusMasa.Aktif(sampai, 8), status(sampai - 8))
        assertEquals(StatusMasa.Peringatan(sampai, 7), status(sampai - 7))
        assertEquals(StatusMasa.Peringatan(sampai, 1), status(sampai - 1))
        assertEquals(StatusMasa.Peringatan(sampai, 0), status(sampai))
    }

    @Test
    fun `tenggang 3 hari setelah hari terakhir lalu habis`() {
        assertEquals(StatusMasa.Tenggang(sampai, 3), status(sampai + 1))
        assertEquals(StatusMasa.Tenggang(sampai, 2), status(sampai + 2))
        assertEquals(StatusMasa.Tenggang(sampai, 1), status(sampai + 3))
        assertEquals(StatusMasa.Habis(sampai), status(sampai + 4))
        assertEquals(StatusMasa.Habis(sampai), status(sampai + 400))
    }

    @Test
    fun `jam mundur dikenali dari waktu tertinggi`() {
        val tertinggi = ms(sampai + 10)
        // Jam diputar balik ke tengah masa berlaku: tetap terdeteksi.
        assertEquals(StatusMasa.JamMundur(sampai), status(terbit + 5, tertinggi = tertinggi))
        // Lebih dari 1 hari di bawah waktu tertinggi.
        val sekarang = ms(terbit + 5)
        assertEquals(
            StatusMasa.JamMundur(sampai),
            status(terbit + 5, sekarangMs = sekarang, tertinggi = sekarang + Aktivasi.MS_PER_HARI + 1),
        )
    }

    @Test
    fun `jam mundur dikenali dari tanggal sebelum terbit`() {
        assertEquals(StatusMasa.JamMundur(sampai), status(terbit - 2, tertinggi = null))
        assertEquals(StatusMasa.JamMundur(sampai), status(terbit - 30, tertinggi = null))
    }

    @Test
    fun `jam mundur dalam batas toleransi tidak dianggap curang`() {
        val sekarang = ms(terbit + 5)
        // Mundur tepat 1 hari (misalnya ganti zona waktu atau sinkron jam) masih wajar.
        assertEquals(
            StatusMasa.Aktif(sampai, 25),
            status(terbit + 5, sekarangMs = sekarang, tertinggi = sekarang + Aktivasi.MS_PER_HARI),
        )
        // Satu hari sebelum terbit (beda zona waktu komputer pemilik dan HP) masih wajar.
        assertEquals(StatusMasa.Aktif(sampai, 31), status(terbit - 1, tertinggi = null))
        // Waktu tertinggi belum tercatat.
        assertEquals(StatusMasa.Aktif(sampai, 30), status(terbit, tertinggi = null))
    }

    @Test
    fun `penjualan baru hanya diblokir saat habis atau jam mundur`() {
        assertTrue(Aktivasi.bolehPenjualan(StatusMasa.TidakPerlu))
        assertTrue(Aktivasi.bolehPenjualan(StatusMasa.Selamanya))
        assertTrue(Aktivasi.bolehPenjualan(StatusMasa.Aktif(sampai, 20)))
        assertTrue(Aktivasi.bolehPenjualan(StatusMasa.Peringatan(sampai, 0)))
        assertTrue(Aktivasi.bolehPenjualan(StatusMasa.Tenggang(sampai, 1)))
        assertFalse(Aktivasi.bolehPenjualan(StatusMasa.Habis(sampai)))
        assertFalse(Aktivasi.bolehPenjualan(StatusMasa.JamMundur(sampai)))
    }

    // ------------------------------------------------------------------ perpanjangan

    @Test
    fun `aturan ganti kode saat perpanjangan`() {
        val hariIni = terbit + 20
        // Belum aktif: kode yang belum lewat diterima, terbatas maupun selamanya.
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.bolehGanti(null, false, hariIni + 7, hariIni))
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.bolehGanti(null, false, null, hariIni))
        // Lebih lama diterima, sama diterima, lebih pendek ditolak.
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.bolehGanti(sampai, true, sampai + 30, hariIni))
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.bolehGanti(sampai, true, sampai, hariIni))
        assertEquals(HasilPeriksa.LEBIH_PENDEK, Aktivasi.bolehGanti(sampai, true, sampai - 1, hariIni))
        // Selamanya menggantikan yang terbatas.
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.bolehGanti(sampai, true, null, hariIni))
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.bolehGanti(null, true, null, hariIni))
        // Selamanya tidak boleh turun menjadi terbatas.
        assertEquals(HasilPeriksa.LEBIH_PENDEK, Aktivasi.bolehGanti(null, true, sampai + 365, hariIni))
    }

    @Test
    fun `kode yang hari terakhirnya sudah lewat ditolak kedaluwarsa`() {
        val hariIni = sampai + 2 // sedang tenggang
        assertEquals(HasilPeriksa.KEDALUWARSA, Aktivasi.bolehGanti(null, false, sampai, hariIni))
        assertEquals(HasilPeriksa.KEDALUWARSA, Aktivasi.bolehGanti(sampai, true, sampai + 1, hariIni))
        // Hari terakhirnya hari ini masih diterima.
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.bolehGanti(sampai, true, hariIni, hariIni))
    }

    @Test
    fun `waktu tertinggi hanya naik dan disetel ulang oleh kode baru`() {
        assertEquals(500L, Aktivasi.waktuTertinggiBaru(null, 500L))
        assertEquals(900L, Aktivasi.waktuTertinggiBaru(500L, 900L))
        assertEquals(900L, Aktivasi.waktuTertinggiBaru(900L, 100L))
        var tinggi: Long? = null
        for (t in listOf(10L, 50L, 20L, 70L, 5L)) {
            val baru = Aktivasi.waktuTertinggiBaru(tinggi, t)
            assertTrue(baru >= (tinggi ?: 0L))
            tinggi = baru
        }
        assertEquals(70L, tinggi)
        // Kode baru: penanda yang terlanjur terlalu tinggi diganti jam sekarang.
        val sekarang = ms(terbit + 3)
        assertEquals(sekarang, Aktivasi.waktuTertinggiSetelahKodeBaru(sekarang, terbit))
        // Jam HP sebelum awal hari terbit: penanda dinaikkan ke awal hari terbit.
        assertEquals(terbit * Aktivasi.MS_PER_HARI, Aktivasi.waktuTertinggiSetelahKodeBaru(ms(terbit - 1), terbit))
    }

    @Test
    fun `vektor tetap dari generator pemilik juga dipakai test perangkat`() {
        // Sama dengan AktivasiPerangkatTest (androidTest). Kunci privat ujinya sudah dibuang.
        assertEquals(
            Aktivasi.HasilKode(
                HasilPeriksa.BERHASIL,
                IsiKode(VektorAktivasi.TERBIT, VektorAktivasi.BERLAKU_SAMPAI),
            ),
            Aktivasi.bacaKode(VektorAktivasi.DEVICE, VektorAktivasi.KUNCI_PUBLIK, VektorAktivasi.KODE),
        )
        assertEquals(
            HasilPeriksa.TIDAK_COCOK,
            Aktivasi.periksa("fedcba9876543210", VektorAktivasi.KUNCI_PUBLIK, VektorAktivasi.KODE),
        )
    }

    /** Disalin juga ke AktivasiPerangkatTest. */
    private object VektorAktivasi {
        const val DEVICE = "0123456789abcdef"
        const val KUNCI_PUBLIK = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEYK7jcFyF7HyGoaQqS2yRMW7i4+9Y7fcp7DbcYfv7Ua5K" +
            "EoZ+hEIkKx3Xt0Oq1pZP595jF6RuChX/+DcnuIH/JA=="
        const val KODE = "LE9F-CZCG-XK9P-J3YJ-QAP7-KPD9-R6T6-BF2P-FRXJ-FFGY-5T74-8X46-Y37B-A4YF-VYBE-" +
            "RWFH-WS35-4EDC-DMH4-RWGM-6FVC-NZDP-K88C-XL69-ZW3P-76HS-3953-6"

        /** 2026-12-11 dan 2027-01-10 (dibuat dengan --masa 30h). */
        const val TERBIT = 20_798L
        const val BERLAKU_SAMPAI = 20_828L
    }
}
