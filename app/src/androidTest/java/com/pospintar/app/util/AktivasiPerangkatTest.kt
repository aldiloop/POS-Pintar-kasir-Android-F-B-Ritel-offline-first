package com.pospintar.app.util

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.util.Aktivasi.HasilPeriksa
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pemeriksaan kode aktivasi ECDSA di runtime Android asli (tindak lanjut review Keputusan
 * Owner 2). Unit test JVM memakai provider kripto desktop; test ini memastikan KeyFactory("EC"),
 * pengecekan kurva P-256, dan SHA256withECDSA juga bekerja dengan provider Android.
 */
@RunWith(AndroidJUnit4::class)
class AktivasiPerangkatTest {

    /**
     * Vektor tetap dari generator pemilik (tools/aktivasi/BuatKodeAktivasi.java) dengan kunci
     * uji sekali pakai. Kunci privatnya sudah dibuang; yang disimpan hanya kunci publik dan kode.
     */
    private val kunciPublikUji =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEtqs7MbyrbFfembglAKyYt95rTuIPw5VK6UrQ6ToIcHiRPFj5+gPg4DSiEZnXkYIoyjbtU17owaoIxZYPLbddwg=="
    private val deviceUji = "0123456789abcdef"
    private val kodeUji =
        "NC6M-SE3T-8C79-CMQ2-TENS-3MC4-2JT2-R355-93NN-KRML-XPET-MYBB-PM6N-YY8J-RBJD-49V2-FTX9-" +
            "AGGA-ZUZ5-ECH9-C3YY-WJ9Z-3TKM-TL7T-8EYM-W2S"

    @Test
    fun kodeDariGeneratorPemilikDiterimaDiAndroid() {
        assertNotNull(Aktivasi.bacaKunciPublik(kunciPublikUji))
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.periksa(deviceUji, kunciPublikUji, kodeUji))
    }

    @Test
    fun kodeGeneratorDitolakUntukDeviceLainDiAndroid() {
        assertEquals(
            HasilPeriksa.TIDAK_COCOK,
            Aktivasi.periksa("fedcba9876543210", kunciPublikUji, kodeUji),
        )
    }

    @Test
    fun tandaTanganBuatanProviderAndroidJugaDiterima() {
        val pasangan = KeyPairGenerator.getInstance("EC")
            .apply { initialize(ECGenParameterSpec("secp256r1")) }
            .generateKeyPair()
        val der = Signature.getInstance("SHA256withECDSA").run {
            initSign(pasangan.private)
            update(Aktivasi.pesan(deviceUji))
            sign()
        }
        val kode = Aktivasi.enkode(Aktivasi.derKeMentah(der)!!)
        val publik = Base64.getEncoder().encodeToString(pasangan.public.encoded)
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.periksa(deviceUji, publik, kode))
        assertEquals(HasilPeriksa.TIDAK_COCOK, Aktivasi.periksa("fedcba9876543210", publik, kode))
    }
}
