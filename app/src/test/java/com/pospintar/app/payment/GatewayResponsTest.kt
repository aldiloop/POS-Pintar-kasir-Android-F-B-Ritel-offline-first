package com.pospintar.app.payment

import com.pospintar.app.net.HttpClientPalsu
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression H-01: respons gateway yang bukan JSON (contoh halaman HTML dari proxy atau Wi-Fi
 * publik) tidak boleh membuat aplikasi crash. Memakai klien HTTP palsu: tidak ada jaringan,
 * tidak ada kunci asli.
 */
class GatewayResponsTest {
    private val html = "<html><body>Login Wi-Fi</body></html>"

    private fun klien(isi: String) = HttpClientPalsu().apply { bawaan = ok(200, isi) }

    @Test fun midtransBuatQrisResponsBukanJsonJadiGagal() = runBlocking {
        val h = MidtransGateway(klien(html), "kunci-uji-palsu", sandbox = true).buatQris("PP-uji-1", 10_000)
        assertTrue("hasil: $h", h is HasilBuatQris.Gagal)
    }

    @Test fun midtransCekStatusResponsBukanJsonJadiGalatJaringan() = runBlocking {
        assertEquals(HasilCekStatus.GalatJaringan, MidtransGateway(klien(html), "kunci-uji-palsu", sandbox = true).cekStatus("PP-uji-1"))
    }

    @Test fun xenditBuatQrisResponsBukanJsonJadiGagal() = runBlocking {
        val h = XenditGateway(klien("{rusak"), "kunci-uji-palsu").buatQris("PP-uji-1", 10_000)
        assertTrue("hasil: $h", h is HasilBuatQris.Gagal)
    }

    @Test fun xenditCekStatusResponsBukanJsonJadiGalatJaringan() = runBlocking {
        assertEquals(HasilCekStatus.GalatJaringan, XenditGateway(klien(html), "kunci-uji-palsu").cekStatus("PP-uji-1"))
    }

    /** Regresi A3: Midtrans mengirim gross_amount sebagai teks desimal. */
    @Test fun midtransCekStatusGrossAmountDesimalTerbaca() = runBlocking {
        val isi = """{"transaction_status":"settlement","gross_amount":"10000.00"}"""
        assertEquals(
            HasilCekStatus.Status(StatusGateway.SUCCESS, 10_000L),
            MidtransGateway(klien(isi), "kunci-uji-palsu", sandbox = true).cekStatus("PP-uji-1"),
        )
    }

    @Test fun midtransCekStatusNominalPecahanJadiNull() = runBlocking {
        val isi = """{"transaction_status":"settlement","gross_amount":"10000.50"}"""
        assertEquals(
            HasilCekStatus.Status(StatusGateway.SUCCESS, null),
            MidtransGateway(klien(isi), "kunci-uji-palsu", sandbox = true).cekStatus("PP-uji-1"),
        )
    }

    @Test fun xenditCekStatusNominalAngkaDanTeksTerbaca() = runBlocking {
        val angka = """{"status":"COMPLETED","amount":10000}"""
        val teks = """{"status":"COMPLETED","amount":"10000.00"}"""
        assertEquals(HasilCekStatus.Status(StatusGateway.SUCCESS, 10_000L), XenditGateway(klien(angka), "kunci-uji-palsu").cekStatus("x"))
        assertEquals(HasilCekStatus.Status(StatusGateway.SUCCESS, 10_000L), XenditGateway(klien(teks), "kunci-uji-palsu").cekStatus("x"))
    }

    /** Kontrol: respons JSON yang benar tetap dibaca seperti sebelumnya. */
    @Test fun midtransResponsJsonValidTetapBerhasil() = runBlocking {
        val isi = """{"qr_string":"00020101021226...","transaction_status":"pending"}"""
        val h = MidtransGateway(klien(isi), "kunci-uji-palsu", sandbox = true).buatQris("PP-uji-1", 10_000)
        assertTrue("hasil: $h", h is HasilBuatQris.Berhasil)
    }
}
