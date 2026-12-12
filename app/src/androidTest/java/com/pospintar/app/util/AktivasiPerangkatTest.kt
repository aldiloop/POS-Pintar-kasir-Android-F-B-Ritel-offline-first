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
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEYK7jcFyF7HyGoaQqS2yRMW7i4+9Y7fcp7DbcYfv7Ua5KEoZ+hEIkKx3Xt0Oq1pZP595jF6RuChX/+DcnuIH/JA=="
    private val deviceUji = "0123456789abcdef"

    /** Dibuat dengan --masa 30h: terbit 2026-12-11 (20798), berlaku sampai 2027-01-10 (20828). */
    private val kodeUji =
        "LE9F-CZCG-XK9P-J3YJ-QAP7-KPD9-R6T6-BF2P-FRXJ-FFGY-5T74-8X46-Y37B-A4YF-VYBE-" +
            "RWFH-WS35-4EDC-DMH4-RWGM-6FVC-NZDP-K88C-XL69-ZW3P-76HS-3953-6"

    @Test
    fun kodeDariGeneratorPemilikDiterimaDiAndroid() {
        assertNotNull(Aktivasi.bacaKunciPublik(kunciPublikUji))
        val hasil = Aktivasi.bacaKode(deviceUji, kunciPublikUji, kodeUji)
        assertEquals(HasilPeriksa.BERHASIL, hasil.hasil)
        assertEquals(Aktivasi.IsiKode(20_798L, 20_828L), hasil.isi)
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
            update(Aktivasi.pesan(deviceUji, 20_798L, 20_828L))
            sign()
        }
        val kode = Aktivasi.susunKode(20_798L, 20_828L, Aktivasi.derKeMentah(der)!!)
        val publik = Base64.getEncoder().encodeToString(pasangan.public.encoded)
        assertEquals(HasilPeriksa.BERHASIL, Aktivasi.periksa(deviceUji, publik, kode))
        assertEquals(HasilPeriksa.TIDAK_COCOK, Aktivasi.periksa("fedcba9876543210", publik, kode))
    }
}
