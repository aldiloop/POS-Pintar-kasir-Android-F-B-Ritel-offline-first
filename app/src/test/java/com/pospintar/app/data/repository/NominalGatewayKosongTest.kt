package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.payment.HasilBatal
import com.pospintar.app.payment.HasilBuatQris
import com.pospintar.app.payment.HasilCekStatus
import com.pospintar.app.payment.PaymentGateway
import com.pospintar.app.payment.PaymentVerifier
import com.pospintar.app.payment.StatusGateway
import com.pospintar.app.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi A3: gateway yang melaporkan SUCCESS tanpa nominal (atau nominal tidak terbaca) tidak
 * boleh dianggap cocok (R17/R39-AC3: SUCCESS hanya bila nominal gateway sama persis).
 */
class NominalGatewayKosongTest {

    private lateinit var port: PortKasirMemori
    private lateinit var payment: PaymentUseCase
    private val waktu = 1_700_000_000_000L
    private val kasir = "kasir-1"
    private val orderId = "ord-1"

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Barang", hargaJual = 10_000,
            stokAwal = 10, stok = 10, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        port.order[orderId] = Order(
            id = orderId, outletId = "o1", kasirId = kasir, status = StatusOrder.OPEN,
            subtotal = 10_000, total = 10_000, createdAt = waktu, updatedAt = waktu,
        )
        port.item["it-1"] = OrderItem(
            id = "it-1", outletId = "o1", orderId = orderId, productId = "p1", namaSnapshot = "Barang",
            hargaSnapshot = 10_000, hppSnapshot = 5_000, qty = 1, createdAt = waktu, updatedAt = waktu,
        )
        val jam = Jam { waktu }
        payment = PaymentUseCase(port, CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC }), jam = jam)
    }

    private fun qris(): Payment = runBlocking {
        payment.buatPaymentQris(orderId, kasir, 10_000, "PP-ord-1-1", "qr", waktu + 900_000, PenyediaGateway.MIDTRANS)!!
    }

    @Test
    fun suksesTanpaNominalTidakMelunasi() = runBlocking {
        val qr = qris()

        val diterima = payment.terapkanHasilGateway(qr.id, StatusGateway.SUCCESS, null, kasir, izinkanStokMinus = false)

        assertFalse(diterima)
        assertEquals(StatusBayar.PENDING, port.payment.getValue(qr.id).status)
        assertEquals(StatusOrder.OPEN, port.order.getValue(orderId).status)
        assertEquals(10, port.produk.getValue("p1").stok)
        val log = port.audit.single { it.aksi == AksiAudit.NOMINAL_TIDAK_COCOK && it.refId == orderId }
        assertEquals("gateway tanpa nominal, tagihan 10000", log.alasan)
    }

    @Test
    fun suksesNominalSamaTetapMelunasi() = runBlocking {
        val qr = qris()

        assertTrue(payment.terapkanHasilGateway(qr.id, StatusGateway.SUCCESS, 10_000, kasir, izinkanStokMinus = false))
        assertEquals(StatusBayar.SUCCESS, port.payment.getValue(qr.id).status)
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
    }

    @Test
    fun rekonsiliasiManualTanpaNominalDitolak() = runBlocking {
        port.payment["pay-m"] = Payment(
            id = "pay-m", outletId = "o1", orderId = orderId, metode = MetodeBayar.QRIS, jumlah = 10_000,
            status = StatusBayar.SUCCESS, verifikasi = Verifikasi.MANUAL, gatewayOrderId = "PP-m",
            createdAt = waktu, updatedAt = waktu,
        )

        assertFalse(payment.rekonsiliasiManual("pay-m", GatewayTetap(null)))
        assertEquals(Verifikasi.MANUAL, port.payment.getValue("pay-m").verifikasi)
        assertTrue(payment.rekonsiliasiManual("pay-m", GatewayTetap(10_000)))
        assertEquals(Verifikasi.GATEWAY, port.payment.getValue("pay-m").verifikasi)
    }

    @Test
    fun suksesTanpaNominalTetapPendingDanDicekUlangWorker() = runBlocking {
        // Review A3 #5: SUCCESS tanpa nominal → Payment tetap PENDING, masuk daftar cek worker
        // (VerifikasiWorker memanggil cekSekali tiap putaran 15 menit, hingga 24 jam), dan tiap
        // putaran mencatat satu AuditLog NOMINAL_TIDAK_COCOK.
        val qr = qris()
        val verifier = PaymentVerifier(port, payment, jam = Jam { waktu }, penunda = {})

        val layar = verifier.verifikasi(qr.id, GatewayTetap(null), kasir, izinkanStokMinus = false)
        assertEquals(StatusGateway.SUCCESS, layar.statusAkhir)
        assertFalse(layar.lunas)
        assertTrue(layar.nominalTidakCocok)

        repeat(2) {
            assertEquals(StatusGateway.SUCCESS, verifier.cekSekali(qr.id, GatewayTetap(null), kasir, izinkanStokMinus = false))
            assertEquals(StatusBayar.PENDING, port.payment.getValue(qr.id).status)
            assertTrue(port.daftarPaymentPendingGateway().any { it.id == qr.id })
        }
        assertEquals(3, port.audit.count { it.aksi == AksiAudit.NOMINAL_TIDAK_COCOK && it.refId == orderId })
        assertEquals(StatusOrder.OPEN, port.order.getValue(orderId).status)

        // Putaran berikut gateway melaporkan nominal yang benar → lunas.
        assertEquals(StatusGateway.SUCCESS, verifier.cekSekali(qr.id, GatewayTetap(10_000), kasir, izinkanStokMinus = false))
        assertEquals(StatusBayar.SUCCESS, port.payment.getValue(qr.id).status)
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
        assertFalse(port.daftarPaymentPendingGateway().any { it.id == qr.id })
    }

    /** Gateway uji yang selalu menjawab SUCCESS dengan nominal [jumlah]. */
    private class GatewayTetap(private val jumlah: Long?) : PaymentGateway {
        override val penyedia = PenyediaGateway.MIDTRANS
        override suspend fun buatQris(gatewayOrderId: String, jumlah: Long, kedaluwarsaMenit: Int): HasilBuatQris =
            error("tidak dipakai di uji")
        override suspend fun cekStatus(gatewayOrderId: String): HasilCekStatus =
            HasilCekStatus.Status(StatusGateway.SUCCESS, jumlah)
        override suspend fun batalkan(gatewayOrderId: String): HasilBatal = HasilBatal.TidakDidukung
    }
}
