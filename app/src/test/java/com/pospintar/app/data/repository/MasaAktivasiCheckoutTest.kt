package com.pospintar.app.data.repository

import com.pospintar.app.data.Customer
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Masa aktivasi APK prod: [CheckoutUseCase.bayarTunai] menolak penjualan baru bila
 * penjaga mengatakan tidak boleh, TANPA mengubah data apa pun. [CheckoutUseCase.tandaiLunas]
 * tidak dijaga (uang gateway/QRIS yang sudah masuk tetap harus tercatat).
 * Jalur mulai bayar di [PaymentUseCase] (kasbon, tunai sebagian/porsi, buat QRIS, manual
 * kartu/e-wallet) juga ditolak di domain, tidak hanya oleh penjaga navigasi.
 */
class MasaAktivasiCheckoutTest {

    private lateinit var port: PortKasirMemori
    private val waktu = 1_700_000_000_000L
    private val jam = Jam { waktu }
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
    }

    private fun checkout(boleh: Boolean) =
        CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC }, bolehPenjualanBaru = { boleh })

    @Test
    fun `masa habis - bayar tunai ditolak tanpa perubahan data`() = runBlocking {
        val syncSebelum = port.sync.size
        val auditSebelum = port.audit.size
        val hasil = checkout(boleh = false).bayarTunai(orderId, kasir, 20_000, izinkanStokMinus = false)

        assertEquals(HasilCheckout.MasaAktivasiHabis, hasil)
        val o = port.order.getValue(orderId)
        assertEquals(StatusOrder.OPEN, o.status)
        assertNull(o.nomorStruk)
        assertTrue(port.payment.values.none { it.orderId == orderId })
        assertTrue(port.mutasi.isEmpty())
        assertEquals(10, port.produk.getValue("p1").stok)
        assertEquals(syncSebelum, port.sync.size)
        assertEquals(auditSebelum, port.audit.size)
    }

    @Test
    fun `masa masih berlaku - bayar tunai berhasil seperti biasa`() = runBlocking {
        val hasil = checkout(boleh = true).bayarTunai(orderId, kasir, 20_000, izinkanStokMinus = false)

        assertTrue(hasil is HasilCheckout.Berhasil)
        assertEquals(10_000L, (hasil as HasilCheckout.Berhasil).kembalian)
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
        assertEquals(1, port.payment.values.count { it.orderId == orderId })
        assertEquals(9, port.produk.getValue("p1").stok)
    }

    @Test
    fun `default tanpa penjaga tetap boleh berjualan`() = runBlocking {
        val hasil = CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC })
            .bayarTunai(orderId, kasir, 10_000, izinkanStokMinus = false)
        assertTrue(hasil is HasilCheckout.Berhasil)
    }

    @Test
    fun `masa habis - tandaiLunas untuk uang yang sudah masuk tetap jalan`() = runBlocking {
        // Contoh: konfirmasi QRIS/gateway yang uangnya sudah diterima sebelum masa habis.
        port.payment["pay-1"] = com.pospintar.app.data.Payment(
            id = "pay-1", outletId = "o1", orderId = orderId, metode = MetodeBayar.QRIS,
            jumlah = 10_000, status = StatusBayar.SUCCESS, verifikasi = Verifikasi.GATEWAY,
            dibuatOleh = kasir, createdAt = waktu, updatedAt = waktu,
        )
        val hasil = checkout(boleh = false).tandaiLunas(orderId, kasir, izinkanStokMinus = false)

        assertTrue(hasil is HasilCheckout.Berhasil)
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
    }

    private fun payment(boleh: Boolean) = PaymentUseCase(port, checkout(boleh), jam = jam)

    private fun assertTidakAdaPerubahan(syncSebelum: Int, auditSebelum: Int) {
        val o = port.order.getValue(orderId)
        assertEquals(StatusOrder.OPEN, o.status)
        assertNull(o.nomorStruk)
        assertTrue(port.payment.values.none { it.orderId == orderId })
        assertTrue(port.piutang.isEmpty())
        assertTrue(port.mutasi.isEmpty())
        assertEquals(10, port.produk.getValue("p1").stok)
        assertEquals(syncSebelum, port.sync.size)
        assertEquals(auditSebelum, port.audit.size)
    }

    @Test
    fun `masa habis - kasbon ditolak tanpa perubahan data`() = runBlocking {
        port.customer["c1"] = Customer(id = "c1", outletId = "o1", nama = "Pelanggan", createdAt = 1L, updatedAt = 1L)
        val sync = port.sync.size
        val audit = port.audit.size
        val hasil = payment(boleh = false).kasbon(orderId, kasir, "c1", null, izinkanStokMinus = false, batasKasbon = 1_000_000)
        assertEquals(HasilKasbon.MasaAktivasiHabis, hasil)
        assertTidakAdaPerubahan(sync, audit)
    }

    @Test
    fun `masa berlaku - kasbon tetap berhasil`() = runBlocking {
        port.customer["c1"] = Customer(id = "c1", outletId = "o1", nama = "Pelanggan", createdAt = 1L, updatedAt = 1L)
        val hasil = payment(boleh = true).kasbon(orderId, kasir, "c1", null, izinkanStokMinus = false, batasKasbon = 1_000_000)
        assertEquals(HasilKasbon.Berhasil(10_000), hasil)
    }

    @Test
    fun `masa habis - tunai sebagian dan porsi split ditolak tanpa perubahan data`() = runBlocking {
        val sync = port.sync.size
        val audit = port.audit.size
        val p = payment(boleh = false)
        assertEquals(HasilBayarSebagian.MasaAktivasiHabis, p.bayarTunaiSebagian(orderId, kasir, 4_000, izinkanStokMinus = false))
        assertEquals(HasilBayarSebagian.MasaAktivasiHabis, p.bayarTunaiPorsi(orderId, kasir, porsi = 4_000, diterima = 5_000))
        assertTidakAdaPerubahan(sync, audit)
    }

    @Test
    fun `masa berlaku - tunai sebagian tetap tercatat`() = runBlocking {
        val hasil = payment(boleh = true).bayarTunaiSebagian(orderId, kasir, 4_000, izinkanStokMinus = false)
        assertEquals(HasilBayarSebagian.Berhasil(lunas = false, kembalian = 0, nomorStruk = null), hasil)
    }

    @Test
    fun `masa habis - membuat tagihan QRIS baru ditolak`() = runBlocking {
        val sync = port.sync.size
        val audit = port.audit.size
        val hasil = payment(boleh = false).buatPaymentQris(
            orderId, kasir, 10_000, "PP-ord-1-1", "payload", waktu + 900_000, PenyediaGateway.MIDTRANS,
        )
        assertNull(hasil)
        assertTidakAdaPerubahan(sync, audit)
    }

    @Test
    fun `masa habis - manual kartu ditolak, manual QRIS dari QR yang sudah tampil tetap tercatat`() = runBlocking {
        val sync = port.sync.size
        val audit = port.audit.size
        val input = ManualInput("REF1234", "1234", "Kartu EDC", null)
        val p = payment(boleh = false)
        val kartu = p.konfirmasiManual(
            orderId, kasir, MetodeBayar.CARD, null, 10_000, input, penyetujuId = null,
            gatewayTersedia = false, batasManual = 1_000_000,
        )
        assertEquals(HasilManual.MasaAktivasiHabis, kartu)
        assertTidakAdaPerubahan(sync, audit)

        val qris = p.konfirmasiManual(
            orderId, kasir, MetodeBayar.QRIS, null, 10_000,
            ManualInput("REF1234", "1234", "QRIS statis", null), penyetujuId = null,
            gatewayTersedia = false, batasManual = 1_000_000,
        )
        assertEquals(HasilManual.Berhasil(lunas = true), qris)
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
    }
}
