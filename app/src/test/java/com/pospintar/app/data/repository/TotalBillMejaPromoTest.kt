package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.util.Jam
import com.pospintar.app.util.LangkahPoin
import com.pospintar.app.util.LangkahPotongan
import com.pospintar.app.util.PriceCalculator
import com.pospintar.app.util.langkahB1g1
import com.pospintar.app.util.langkahMember
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi B1: total bill meja (ronde, kurangi item terkirim, split, gabung) wajib dihitung
 * dengan pembangun kalkulator promo yang sama dengan checkout. Sebelumnya bill meja memakai
 * kalkulator dasar sehingga total tersimpan lebih besar dari total saat dilunasi (pelanggan
 * membayar lebih, tercatat LEBIH_BAYAR).
 */
class TotalBillMejaPromoTest {

    private lateinit var port: PortKasirMemori
    private lateinit var meja: PortMejaMemori
    private lateinit var bill: BillMejaUseCase
    private lateinit var mergeSplit: MergeSplitUseCase
    private lateinit var payment: PaymentUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu++ }

    private val kasir = "kasir-1"
    private val manager = "mgr-1"

    /** Promo B1G1 untuk p1; pelanggan terpasang mendapat diskon member 10%. */
    private val pembangun: suspend (Order) -> KonteksPromo = { order ->
        KonteksPromo(
            PriceCalculator(
                promoB1g1 = langkahB1g1(setOf("p1")),
                diskonMember = if (order.customerId != null) langkahMember(10) else LangkahPotongan.TIDAK_ADA,
            ),
            LangkahPoin(0, 100, 50),
            10_000L,
        )
    }

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        meja = PortMejaMemori(port)
        port.outlet["o1"] = Outlet(id = "o1", nama = "Kafe Uji", kodeStruk = "TST", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Kopi", hargaJual = 50_000,
            stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.produk["p2"] = Product(
            id = "p2", outletId = "o1", categoryId = "k1", nama = "Roti", hargaJual = 20_000,
            stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[manager] = User(id = manager, outletId = "o1", nama = "Manager", peran = Peran.MANAGER, createdAt = 1L, updatedAt = 1L)
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        meja.meja["m1"] = DiningTable(id = "m1", outletId = "o1", nomor = 1, nama = "Meja 1", createdAt = 1L, updatedAt = 1L)
        meja.meja["m2"] = DiningTable(id = "m2", outletId = "o1", nomor = 2, nama = "Meja 2", createdAt = 1L, updatedAt = 1L)
        bill = BillMejaUseCase(port, meja, jam = jam, pembangunKalkulator = pembangun)
        mergeSplit = MergeSplitUseCase(port, meja, jam = jam, pembangunKalkulator = pembangun)
        val checkout = CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC }, pembangunKalkulator = pembangun)
        payment = PaymentUseCase(port, checkout, jam = jam)
    }

    private suspend fun buka(mejaId: String): Order =
        (bill.bukaBill("o1", mejaId, kasir) as HasilBukaBill.Berhasil).order

    private fun order(id: String) = port.order.getValue(id)

    /** Bayar tunai persis total tersimpan: harus lunas tanpa LEBIH_BAYAR/TOTAL_BERUBAH. */
    private suspend fun bayarPersisTotalTersimpan(orderId: String) {
        val total = order(orderId).total
        val h = payment.bayarTunaiSebagian(orderId, kasir, total, izinkanStokMinus = false)
        assertTrue("hasil: $h", h is HasilBayarSebagian.Berhasil && h.lunas && h.kembalian == 0L)
        assertEquals(StatusOrder.PAID, order(orderId).status)
        assertEquals(total, order(orderId).total)
        assertTrue(port.audit.none { it.refId == orderId && it.aksi == AksiAudit.LEBIH_BAYAR })
        assertTrue(port.audit.none { it.refId == orderId && it.aksi == AksiAudit.TOTAL_BERUBAH })
    }

    @Test
    fun tambahRondeMemakaiPromoDanSamaDenganTotalLunas() = runBlocking {
        val o = buka("m1")
        assertTrue(bill.tambahRonde(o.id, listOf(ItemRonde("p1", 2))) is HasilRonde.Berhasil)

        // 2 x 50.000 dengan B1G1 = 50.000 (bukan 100.000).
        assertEquals(100_000L, order(o.id).subtotal)
        assertEquals(50_000L, order(o.id).total)
        bayarPersisTotalTersimpan(o.id)
    }

    @Test
    fun diskonMemberIkutDihitungDiBillMeja() = runBlocking {
        val o = buka("m1")
        port.order[o.id] = order(o.id).copy(customerId = "c1")
        bill.tambahRonde(o.id, listOf(ItemRonde("p2", 1)))

        // 20.000 diskon member 10% = 18.000.
        assertEquals(18_000L, order(o.id).total)
        bayarPersisTotalTersimpan(o.id)
    }

    @Test
    fun kurangiItemTerkirimMenghitungUlangDenganPromo() = runBlocking {
        val o = buka("m1")
        bill.tambahRonde(o.id, listOf(ItemRonde("p1", 3)))
        bill.simpanRonde(o.id, 1)
        val item = port.item.values.single { it.orderId == o.id }

        val h = bill.ubahQtyItemTerkirim(o.id, item.id, 2, kasir, manager)

        assertEquals(HasilKurangiRonde.Berhasil, h)
        assertEquals(50_000L, order(o.id).total)
        bayarPersisTotalTersimpan(o.id)
    }

    @Test
    fun splitPerItemMemakaiPromoDiKeduaBill() = runBlocking {
        val o = buka("m1")
        bill.tambahRonde(o.id, listOf(ItemRonde("p1", 4), ItemRonde("p2", 1)))
        val kopi = port.item.values.single { it.orderId == o.id && it.productId == "p1" }
        // 4 kopi B1G1 = 100.000 + roti 20.000.
        assertEquals(120_000L, order(o.id).total)

        val h = mergeSplit.splitPerItem(o.id, listOf(PindahItem(kopi.id, 2)), kasir)

        val sub = (h as HasilSplit.Berhasil).subBill
        assertEquals(50_000L, sub.total)
        assertEquals(50_000L, order(sub.id).total)
        assertEquals(70_000L, order(o.id).total)
        bayarPersisTotalTersimpan(sub.id)
        bayarPersisTotalTersimpan(o.id)
    }

    @Test
    fun gabungMemakaiPromoPadaItemGabungan() = runBlocking {
        val a = buka("m1")
        val b = buka("m2")
        port.order[a.id] = order(a.id).copy(customerId = "c1")
        bill.tambahRonde(a.id, listOf(ItemRonde("p1", 2)))
        bill.tambahRonde(b.id, listOf(ItemRonde("p2", 1)))
        // 2 kopi B1G1 = 50.000, diskon member 10% = 45.000.
        assertEquals(45_000L, order(a.id).total)

        val h = mergeSplit.gabung(a.id, listOf(b.id), kasir)

        // (100.000 - 50.000 B1G1 + 20.000) - 10% member = 63.000 (dasar tanpa promo: 120.000).
        assertEquals(63_000L, (h as HasilGabung.Berhasil).orderTujuan.total)
        assertEquals(63_000L, order(a.id).total)
        bayarPersisTotalTersimpan(a.id)
    }
}
