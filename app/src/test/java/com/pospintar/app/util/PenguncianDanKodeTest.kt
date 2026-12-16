package com.pospintar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Jam yang dapat dimajukan di test. */
private class JamUji(var t: Long = 1_000_000L) : Jam {
    override fun sekarang() = t
}

/** Lihat isi mentah SecureStore uji untuk memastikan PIN/kode tidak tersimpan polos. */
private fun InMemorySecureStore.semuaNilai(kunci: List<String>): String =
    kunci.mapNotNull { ambilString(it) }.joinToString("|")

/** T5.4, T5A.5: kebijakan penguncian. */
class PenguncianTest {
    @Test fun pinTerkunci30DetikSetelah5SalahLaluBerlipat() {
        val k = KebijakanKunci.PIN
        var s = StatusKunci.AWAL
        repeat(4) { s = k.catatGagal(s, 0L); assertEquals(0L, k.sisaMs(s, 0L)) }
        assertEquals(1, k.sisaPercobaan(s))
        s = k.catatGagal(s, 0L)
        assertEquals(30_000L, k.sisaMs(s, 0L))
        // Kunci berakhir, salah lagi → 60 detik, lalu 120 detik.
        s = k.catatGagal(s, 30_000L)
        assertEquals(60_000L, k.sisaMs(s, 30_000L))
        s = k.catatGagal(s, 90_000L)
        assertEquals(120_000L, k.sisaMs(s, 90_000L))
    }

    @Test fun kodeTerkunci5MenitBerlipatMaksimal24Jam() {
        val k = KebijakanKunci.KODE_PEMULIHAN
        var s = StatusKunci.AWAL
        var t = 0L
        repeat(5) { s = k.catatGagal(s, t) }
        assertEquals(5 * 60_000L, k.sisaMs(s, t))
        repeat(20) {
            t = s.terkunciSampai
            s = k.catatGagal(s, t)
        }
        assertEquals(24 * 60 * 60_000L, k.sisaMs(s, t))
    }

    @Test fun jamDimundurkanTidakMemperpanjangKunci() {
        val k = KebijakanKunci.PIN
        var s = StatusKunci.AWAL
        repeat(5) { s = k.catatGagal(s, 1_000_000L) }
        assertEquals(30_000L, k.sisaMs(s, 0L))
    }

    @Test fun statusBertahanLewatTeks() {
        val s = StatusKunci(7, 123_456L, 60_000L)
        assertEquals(s, StatusKunci.dariTeks(s.keTeks()))
        assertEquals(StatusKunci.AWAL, StatusKunci.dariTeks(null))
        assertEquals(StatusKunci.AWAL, StatusKunci.dariTeks("rusak"))
    }
}

/** T5.1, T5.4: verifikasi PIN dengan penguncian persisten. */
class LayananPinTest {
    private val hasher = Pbkdf2PinHasher()

    @Test fun pinBenarSalahDanKunci() {
        val store = InMemorySecureStore()
        val jam = JamUji()
        val layanan = LayananPin(KredensialStore(store), hasher, jam)
        layanan.simpanPin("u1", "482615".toCharArray())
        assertEquals(HasilVerifikasi.Cocok, layanan.verifikasi("u1", "482615".toCharArray()))
        repeat(4) { i ->
            assertEquals(HasilVerifikasi.Salah(4 - i), layanan.verifikasi("u1", "111111".toCharArray()))
        }
        assertTrue(layanan.verifikasi("u1", "111111".toCharArray()) is HasilVerifikasi.Terkunci)
        // Saat terkunci, PIN benar pun ditolak dan tidak dihitung.
        assertTrue(layanan.verifikasi("u1", "482615".toCharArray()) is HasilVerifikasi.Terkunci)

        // Penghitung persisten: instance baru di atas store yang sama tetap terkunci.
        val layananBaru = LayananPin(KredensialStore(store), hasher, jam)
        assertTrue(layananBaru.sisaKunciMs("u1") > 0)

        jam.t += 30_000L
        assertEquals(HasilVerifikasi.Cocok, layananBaru.verifikasi("u1", "482615".toCharArray()))
        assertEquals(0L, layananBaru.sisaKunciMs("u1"))
    }

    @Test fun pinTidakTersimpanPolos() {
        val store = InMemorySecureStore()
        LayananPin(KredensialStore(store), hasher).simpanPin("u1", "482615".toCharArray())
        val isi = store.semuaNilai(listOf(KredensialStore.kunciPin("u1")))
        assertTrue(isi.isNotEmpty())
        assertFalse(isi.contains("482615"))
    }

    @Test fun aturanPinBaru() {
        // Terapan 2026-12-16: PIN baru wajib tepat 6 digit; urutan sederhana ditolak.
        assertTrue(LayananPin.pinBaruValid("482615".toCharArray()))
        assertFalse(LayananPin.pinBaruValid("4826".toCharArray()))
        assertFalse(LayananPin.pinBaruValid("123456".toCharArray()))
        assertFalse(LayananPin.pinBaruValid("654321".toCharArray()))
        assertFalse(LayananPin.pinBaruValid("482".toCharArray()))
        assertFalse(LayananPin.pinBaruValid("4826157".toCharArray()))
        assertFalse(LayananPin.pinBaruValid("48a615".toCharArray()))
    }

    @Test fun belumAdaPin() {
        val layanan = LayananPin(KredensialStore(InMemorySecureStore()), hasher)
        assertEquals(HasilVerifikasi.BelumAda, layanan.verifikasi("x", "482615".toCharArray()))
    }
}

/** T5A.8: hash kode pemulihan, penguncian, dan sekali pakai (R41-AC3, AC5, AC6). */
class LayananKodePemulihanTest {
    private val hasher = Pbkdf2PinHasher()

    @Test fun kodeHanyaDisimpanSebagaiHash() {
        val store = InMemorySecureStore()
        val layanan = LayananKodePemulihan(KredensialStore(store), hasher)
        val kode = layanan.buatBaru("owner")
        val polos = String(kode)
        val isi = store.semuaNilai(listOf(KredensialStore.kunciKode("owner")))
        assertTrue(isi.startsWith("pbkdf2-sha256$"))
        assertFalse(isi.contains(polos))
        assertFalse(isi.contains(RecoveryCodeGenerator.format(kode)))
        val bagian = isi.split("$")
        assertTrue(bagian[1].toInt() >= 100_000)
        assertEquals(16, java.util.Base64.getDecoder().decode(bagian[2]).size)
    }

    @Test fun verifikasiDenganNormalisasi() {
        val layanan = LayananKodePemulihan(KredensialStore(InMemorySecureStore()), hasher)
        val kode = layanan.buatBaru("owner")
        val isian = RecoveryCodeGenerator.format(kode).lowercase().replace('0', 'o').replace('1', 'l')
        assertEquals(HasilVerifikasi.Cocok, layanan.verifikasi("owner", isian))
        assertEquals(HasilVerifikasi.FormatSalah, layanan.verifikasi("owner", "pendek"))
    }

    @Test fun kodeSekaliPakaiDanKodeBaruBerlaku() {
        val layanan = LayananKodePemulihan(KredensialStore(InMemorySecureStore()), hasher)
        val lama = String(layanan.buatBaru("owner"))
        var aksiJalan = false
        val (hasil, baru) = layanan.pakai("owner", lama) { aksiJalan = true }
        assertEquals(HasilVerifikasi.Cocok, hasil)
        assertTrue(aksiJalan)
        assertNotNull(baru)
        // Kode lama tidak berlaku lagi; kode baru berlaku.
        assertTrue(layanan.verifikasi("owner", lama) is HasilVerifikasi.Salah)
        assertEquals(HasilVerifikasi.Cocok, layanan.verifikasi("owner", String(baru!!)))
    }

    @Test fun buatUlangMembatalkanKodeLama() {
        val layanan = LayananKodePemulihan(KredensialStore(InMemorySecureStore()), hasher)
        val lama = String(layanan.buatBaru("owner"))
        val baru = String(layanan.buatBaru("owner"))
        assertTrue(layanan.verifikasi("owner", lama) is HasilVerifikasi.Salah)
        assertEquals(HasilVerifikasi.Cocok, layanan.verifikasi("owner", baru))
    }

    @Test fun aksiGagalKodeLamaTetapBerlaku() {
        val layanan = LayananKodePemulihan(KredensialStore(InMemorySecureStore()), hasher)
        val lama = String(layanan.buatBaru("owner"))
        try {
            layanan.pakai("owner", lama) { error("gagal simpan PIN") }
        } catch (e: IllegalStateException) {
        }
        assertEquals(HasilVerifikasi.Cocok, layanan.verifikasi("owner", lama))
    }

    @Test fun limaKaliSalahMengunciPersisten() {
        val store = InMemorySecureStore()
        val jam = JamUji()
        val layanan = LayananKodePemulihan(KredensialStore(store), hasher, jam = jam)
        val benar = String(layanan.buatBaru("owner"))
        val salah = "ZZZZ-ZZZZ-ZZZZ"
        repeat(4) { assertTrue(layanan.verifikasi("owner", salah) is HasilVerifikasi.Salah) }
        val h = layanan.verifikasi("owner", salah)
        assertTrue(h is HasilVerifikasi.Terkunci)
        assertEquals(5 * 60_000L, (h as HasilVerifikasi.Terkunci).sisaMs)
        // Mulai ulang aplikasi = instance baru, store sama: masih terkunci, kode benar pun ditolak.
        val ulang = LayananKodePemulihan(KredensialStore(store), hasher, jam = jam)
        assertTrue(ulang.verifikasi("owner", benar) is HasilVerifikasi.Terkunci)
        jam.t += 5 * 60_000L
        // Gagal sekali lagi setelah kunci berakhir → 10 menit.
        val h2 = ulang.verifikasi("owner", salah)
        assertEquals(10 * 60_000L, (h2 as HasilVerifikasi.Terkunci).sisaMs)
        jam.t += 10 * 60_000L
        assertEquals(HasilVerifikasi.Cocok, ulang.verifikasi("owner", benar))
        assertEquals(0L, ulang.sisaKunciMs())
    }

    @Test fun ownerTanpaKodeDihitungSalah() {
        val layanan = LayananKodePemulihan(KredensialStore(InMemorySecureStore()), hasher)
        assertTrue(layanan.verifikasi("tidak-ada", "ABCD-EFGH-JKMN") is HasilVerifikasi.Salah)
    }

    @Test fun rahasiaBackupHanyaHashPinDanKode() {
        val store = InMemorySecureStore()
        val kred = KredensialStore(store)
        kred.simpanHashPin("u1", "hash-pin")
        kred.simpanHashKode("u1", "hash-kode")
        kred.simpanKunciPin("u1", StatusKunci(3, 0, 0))
        store.simpanString("db_kunci_v1", "kunci-db")
        store.simpanString("sync_token", "token")
        val r = kred.rahasiaUntukBackup(listOf("u1"))
        assertEquals(setOf(KredensialStore.kunciPin("u1"), KredensialStore.kunciKode("u1")), r.keys)
        assertFalse(KredensialStore.bolehDibackup("db_kunci_v1"))
        assertFalse(KredensialStore.bolehDibackup("pin_kunci_u1"))
        assertNull(KredensialStore.userIdDari("sync_token"))
        assertEquals("u1", KredensialStore.userIdDari(KredensialStore.kunciKode("u1")))
    }
}
