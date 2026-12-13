package com.pospintar.app.selforder

import com.pospintar.app.data.Order
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StatusOrder.AWAITING_CASHIER_CONFIRM
import com.pospintar.app.data.StatusOrder.AWAITING_PAYMENT
import com.pospintar.app.data.StatusOrder.CANCELLED
import com.pospintar.app.data.StatusOrder.EXPIRED
import com.pospintar.app.data.StatusOrder.PAID
import com.pospintar.app.data.StatusOrder.VOID
import com.pospintar.app.data.SumberPesanan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Aturan murni self-order (bagian 4). */
class AturanSelfOrderTest {
    private val t0 = 1_700_000_000_000L

    private fun o(id: String, status: StatusOrder, total: Long = 24_000, tablet: String = "A", batas: Long? = t0 + 300_000) = Order(
        id = id, outletId = "o1", status = status, total = total, sumber = SumberPesanan.SELF_ORDER,
        perangkatSelfOrder = tablet, kedaluwarsaPada = batas, createdAt = t0, updatedAt = t0,
    )

    @Test
    fun a_transisi_status_pesanan() {
        assertTrue(AturanSelfOrder.bolehTransisi(AWAITING_PAYMENT, AWAITING_CASHIER_CONFIRM))
        assertTrue(AturanSelfOrder.bolehTransisi(AWAITING_PAYMENT, PAID))
        assertTrue(AturanSelfOrder.bolehTransisi(AWAITING_PAYMENT, EXPIRED))
        assertTrue(AturanSelfOrder.bolehTransisi(AWAITING_PAYMENT, CANCELLED))
        assertTrue(AturanSelfOrder.bolehTransisi(AWAITING_CASHIER_CONFIRM, PAID))
        assertTrue(AturanSelfOrder.bolehTransisi(AWAITING_CASHIER_CONFIRM, EXPIRED))
        assertFalse(AturanSelfOrder.bolehTransisi(AWAITING_CASHIER_CONFIRM, AWAITING_PAYMENT))
        // Kedaluwarsa hanya boleh dilunasi saat ditinjau, tidak kembali menunggu.
        assertTrue(AturanSelfOrder.bolehTransisi(EXPIRED, PAID))
        assertFalse(AturanSelfOrder.bolehTransisi(EXPIRED, AWAITING_PAYMENT))
        assertFalse(AturanSelfOrder.bolehTransisi(EXPIRED, CANCELLED))
        // Final.
        for (ke in StatusOrder.entries) {
            assertFalse(AturanSelfOrder.bolehTransisi(PAID, ke))
            assertFalse(AturanSelfOrder.bolehTransisi(CANCELLED, ke))
        }
    }

    @Test
    fun b_kedaluwarsa_qr() {
        val p = o("x", AWAITING_PAYMENT)
        assertFalse(AturanSelfOrder.kedaluwarsa(p, t0 + 299_999))
        assertTrue(AturanSelfOrder.kedaluwarsa(p, t0 + 300_000))
        assertTrue(AturanSelfOrder.kedaluwarsa(p.copy(status = AWAITING_CASHIER_CONFIRM), t0 + 300_000))
        // Status final / tanpa batas tidak pernah "kedaluwarsa".
        assertFalse(AturanSelfOrder.kedaluwarsa(p.copy(status = PAID), t0 + 999_999))
        assertFalse(AturanSelfOrder.kedaluwarsa(p.copy(kedaluwarsaPada = null), t0 + 999_999))
        assertEquals(60_000L, AturanSelfOrder.sisaMs(p, t0 + 240_000))
        assertEquals(0L, AturanSelfOrder.sisaMs(p, t0 + 400_000))
    }

    @Test
    fun c_satu_qr_aktif_per_tablet() {
        val a = o("a", AWAITING_PAYMENT, tablet = "A")
        val b = o("b", AWAITING_CASHIER_CONFIRM, tablet = "B")
        assertEquals("a", AturanSelfOrder.qrAktif(listOf(a, b), "A", t0)?.id)
        assertEquals("b", AturanSelfOrder.qrAktif(listOf(a, b), "B", t0)?.id)
        assertNull(AturanSelfOrder.qrAktif(listOf(a, b), "C", t0))
        // Lewat batas waktu = tidak lagi memegang QR.
        assertNull(AturanSelfOrder.qrAktif(listOf(a), "A", t0 + 300_000))
        assertNull(AturanSelfOrder.qrAktif(listOf(a.copy(status = EXPIRED)), "A", t0))
    }

    @Test
    fun d_penandaan_nominal_kembar() {
        val daftar = listOf(
            o("a", AWAITING_PAYMENT, 24_000, "A"),
            o("b", AWAITING_CASHIER_CONFIRM, 24_000, "B"),
            o("c", AWAITING_PAYMENT, 30_000, "C"),
            o("d", EXPIRED, 30_000, "D"), // bukan menunggu → tidak dihitung
        )
        assertEquals(setOf("a", "b"), AturanSelfOrder.nominalKembar(daftar))
        assertTrue(AturanSelfOrder.nominalKembar(listOf(o("a", AWAITING_PAYMENT))).isEmpty())
    }

    @Test
    fun e_nomor_antrean() {
        assertEquals("A-001", NomorAntrean.berikutnya("A", null))
        assertEquals("A-013", NomorAntrean.berikutnya("A", "A-012"))
        assertEquals("B-1000", NomorAntrean.berikutnya("B", "B-999"))
        assertEquals("A-001", NomorAntrean.berikutnya("ab", null))
        assertTrue(NomorAntrean.prefiksValid("Z"))
        assertFalse(NomorAntrean.prefiksValid("a"))
        assertFalse(NomorAntrean.prefiksValid("%"))
        assertFalse(NomorAntrean.prefiksValid("AB"))
    }

    @Test
    fun g_pull_paid_menang_walau_lebih_lama_status_mundur_ditolak_walau_lebih_baru() {
        // Kasir PAID pukul 10, tablet sudah EXPIRED pukul 11 sebelum menerima sync → PAID tetap diterapkan.
        assertTrue(bolehTerapkanOrderPull(EXPIRED, 11, PAID, 10))
        assertTrue(bolehTerapkanOrderPull(CANCELLED, 11, PAID, 10))
        assertTrue(bolehTerapkanOrderPull(AWAITING_PAYMENT, 11, PAID, 10))
        // PAID lokal tidak ditimpa EXPIRED yang lebih baru.
        assertFalse(bolehTerapkanOrderPull(PAID, 10, EXPIRED, 11))
        // Self-order yang sedang ditinjau (OPEN lokal) tidak ditimpa EXPIRED dari tablet.
        assertFalse(bolehTerapkanOrderPull(StatusOrder.OPEN, 10, EXPIRED, 11))
        // Selain itu last-write-wins biasa.
        assertTrue(bolehTerapkanOrderPull(AWAITING_PAYMENT, 10, AWAITING_CASHIER_CONFIRM, 11))
        assertFalse(bolehTerapkanOrderPull(AWAITING_CASHIER_CONFIRM, 11, AWAITING_PAYMENT, 10))
        assertFalse(bolehTerapkanOrderPull(PAID, 11, VOID, 11))
        assertTrue(bolehTerapkanOrderPull(null, null, AWAITING_PAYMENT, 1))
    }

    @Test
    fun f_sync_status_final_tidak_ditimpa_status_mundur() {
        assertFalse(AturanSelfOrder.bolehTimpaStatus(PAID, EXPIRED))
        assertFalse(AturanSelfOrder.bolehTimpaStatus(PAID, AWAITING_PAYMENT))
        assertFalse(AturanSelfOrder.bolehTimpaStatus(PAID, CANCELLED))
        assertFalse(AturanSelfOrder.bolehTimpaStatus(EXPIRED, AWAITING_CASHIER_CONFIRM))
        assertTrue(AturanSelfOrder.bolehTimpaStatus(EXPIRED, PAID))
        assertTrue(AturanSelfOrder.bolehTimpaStatus(AWAITING_PAYMENT, PAID))
        assertTrue(AturanSelfOrder.bolehTimpaStatus(null, AWAITING_PAYMENT))
        assertTrue(AturanSelfOrder.bolehTimpaStatus(PAID, VOID))
    }
}
