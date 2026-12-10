package com.pospintar.app.ui.viewmodel

import com.pospintar.app.R
import com.pospintar.app.data.Order
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.payment.PaymentVerifier.HasilVerifikasi
import com.pospintar.app.payment.StatusGateway
import com.pospintar.app.ui.screens.auth.Pesan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Logika murni layar QRIS (review A1/A2): V11 untuk konfirmasi manual, kapan struk dibuka setelah
 * gateway SUCCESS, dan state saat total naik.
 */
class QrisLogikaLayarTest {

    private fun order(status: StatusOrder = StatusOrder.OPEN, perluTinjau: Boolean = false) = Order(
        id = "ord-1", outletId = "o1", kasirId = "kasir-1", status = status, subtotal = 100_000,
        total = 110_000, perluTinjauBayar = perluTinjau, createdAt = 1L, updatedAt = 1L,
    )

    private val sukses = HasilVerifikasi(StatusGateway.SUCCESS, lunas = true)

    @Test
    fun v11LayarQrisMengikutiSumberQrBukanStatusOnline() {
        // QR statis/demo yang tampil: gateway dianggap tidak tersedia untuk V11 walau HP online lagi.
        assertFalse(gatewayTersediaKonfirmasiManualQris(SumberQris.STATIS))
        assertFalse(gatewayTersediaKonfirmasiManualQris(SumberQris.DEMO))
        assertFalse(gatewayTersediaKonfirmasiManualQris(null))
        assertEquals(true, gatewayTersediaKonfirmasiManualQris(SumberQris.GATEWAY))
    }

    @Test
    fun suksesTetapiOrderMasihOpenMengembalikanSisa() {
        assertEquals(10_000L, sisaTagihSetelahSukses(sukses, order(), 10_000))
    }

    @Test
    fun orderSudahPaidMembukaStruk() {
        assertNull(sisaTagihSetelahSukses(sukses, order(StatusOrder.PAID), 0))
        assertNull(sisaTagihSetelahSukses(sukses, order(StatusOrder.PAID), 10_000))
    }

    @Test
    fun tinjauanAtauBukanSuksesTidakDianggapTotalBerubah() {
        assertNull(sisaTagihSetelahSukses(sukses, order(perluTinjau = true), 10_000))
        assertNull(sisaTagihSetelahSukses(sukses.copy(perluTinjau = true), order(), 10_000))
        assertNull(sisaTagihSetelahSukses(sukses.copy(lunas = false), order(), 10_000))
        assertNull(sisaTagihSetelahSukses(HasilVerifikasi(StatusGateway.EXPIRED, false), order(), 10_000))
        assertNull(sisaTagihSetelahSukses(sukses, order(), 0))
        assertNull(sisaTagihSetelahSukses(sukses, null, 10_000))
        assertNull(sisaTagihSetelahSukses(sukses, order(), null))
    }

    @Test
    fun stateTotalBerubahMenyembunyikanQrLamaDanMenagihSisa() {
        val awal = QrisState(
            sedangMemuat = false, sumber = SumberQris.GATEWAY, status = StatusGateway.SUCCESS,
            kedaluwarsaPada = 99L, paymentId = "pay-1", jumlah = 100_000, lunasOrderId = "ord-1", perluTinjau = true,
        )

        val s = awal.denganTotalBerubah(10_000)

        // EXPIRED → layar menampilkan "Buat QR Baru" (buatUlang memakai sisaBayar).
        assertEquals(StatusGateway.EXPIRED, s.status)
        assertNull(s.qrBitmap)
        assertNull(s.kedaluwarsaPada)
        assertNull(s.paymentId)
        assertNull(s.lunasOrderId)
        assertFalse(s.perluTinjau)
        assertFalse(s.bolehKonfirmasiManual)
        assertEquals(10_000L, s.jumlah)
        assertEquals(Pesan(R.string.qris_total_berubah, "Rp10.000"), s.pesan)
    }
}
