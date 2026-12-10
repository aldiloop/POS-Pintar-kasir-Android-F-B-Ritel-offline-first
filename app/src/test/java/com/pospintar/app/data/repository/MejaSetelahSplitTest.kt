package com.pospintar.app.data.repository

import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusMeja
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi B3: status meja setelah split bill. Meja hanya Kosong setelah SEMUA bagian lunas
 * (R11-AC3, R14-AC3), apa pun urutan pelunasan; billAktifId dialihkan ke sub-bill yang masih
 * OPEN sehingga bill itu tetap bisa dibuka dari grid meja. Sebelumnya: induk dilunasi dulu →
 * meja menunjuk bill PAID, sub-bill terlepas, dan meja tidak pernah kosong.
 */
class MejaSetelahSplitTest {

    private lateinit var port: PortKasirMemori
    private lateinit var meja: PortMejaMemori
    private lateinit var bill: BillMejaUseCase
    private lateinit var mergeSplit: MergeSplitUseCase
    private lateinit var payment: PaymentUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu++ }

    private val kasir = "kasir-1"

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
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        meja.meja["m1"] = DiningTable(id = "m1", outletId = "o1", nomor = 1, nama = "Meja 1", createdAt = 1L, updatedAt = 1L)
        meja.meja["m2"] = DiningTable(id = "m2", outletId = "o1", nomor = 2, nama = "Meja 2", createdAt = 1L, updatedAt = 1L)
        bill = BillMejaUseCase(port, meja, jam = jam)
        mergeSplit = MergeSplitUseCase(port, meja, jam = jam)
        payment = PaymentUseCase(port, CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC }), jam = jam)
    }

    private fun order(id: String) = port.order.getValue(id)
    private fun m1() = meja.meja.getValue("m1")

    /** Bill di meja 1 berisi Kopi + Roti; Roti dipisah ke sub-bill. Hasil: (induk, sub). */
    private suspend fun bukaDanSplit(): Pair<Order, Order> {
        val induk = (bill.bukaBill("o1", "m1", kasir) as HasilBukaBill.Berhasil).order
        assertTrue(bill.tambahRonde(induk.id, listOf(ItemRonde("p1", 1), ItemRonde("p2", 1))) is HasilRonde.Berhasil)
        val roti = port.ambilItem(induk.id).first { it.productId == "p2" }
        val sub = (mergeSplit.splitPerItem(induk.id, listOf(PindahItem(roti.id, 1)), kasir) as HasilSplit.Berhasil).subBill
        assertEquals(induk.id, sub.splitDariId)
        assertEquals("m1", sub.tableId)
        assertEquals(induk.id, m1().billAktifId)
        return induk to sub
    }

    /** Lunasi tunai persis total lalu kosongkan meja (alur KasirViewModel setelah checkout). */
    private suspend fun lunasi(orderId: String) {
        val h = payment.bayarTunaiSebagian(orderId, kasir, order(orderId).total, izinkanStokMinus = false)
        assertTrue("hasil: $h", h is HasilBayarSebagian.Berhasil && h.lunas)
        assertEquals(StatusOrder.PAID, order(orderId).status)
        bill.kosongkanMejaUntukOrder(orderId)
    }

    @Test
    fun indukDilunasiDuluMejaMenunjukSubBillLaluKosong() = runBlocking {
        val (induk, sub) = bukaDanSplit()

        lunasi(induk.id)
        assertEquals(StatusMeja.OCCUPIED, m1().status)
        assertEquals(sub.id, m1().billAktifId)

        lunasi(sub.id)
        assertEquals(StatusMeja.EMPTY, m1().status)
        assertNull(m1().billAktifId)

        // Idempoten: dipanggil lagi tidak mengubah apa-apa.
        val sebelum = m1()
        bill.kosongkanMejaUntukOrder(sub.id)
        bill.kosongkanMejaUntukOrder(induk.id)
        assertEquals(sebelum, m1())
    }

    @Test
    fun subBillDilunasiDuluMejaTetapTerisiLaluKosong() = runBlocking {
        val (induk, sub) = bukaDanSplit()

        lunasi(sub.id)
        assertEquals(StatusMeja.OCCUPIED, m1().status)
        assertEquals(induk.id, m1().billAktifId)

        lunasi(induk.id)
        assertEquals(StatusMeja.EMPTY, m1().status)
        assertNull(m1().billAktifId)
    }

    @Test
    fun bukaBillMejaDenganBillAktifBasiMembukaSubBillTanpaBillBaru() = runBlocking {
        val (induk, sub) = bukaDanSplit()
        // Induk lunas tanpa kosongkanMejaUntukOrder (mis. data lama sebelum perbaikan):
        // meja masih menunjuk induk yang sudah PAID.
        val h = payment.bayarTunaiSebagian(induk.id, kasir, order(induk.id).total, izinkanStokMinus = false)
        assertTrue(h is HasilBayarSebagian.Berhasil && h.lunas)
        assertEquals(induk.id, m1().billAktifId)
        val jumlahOrder = port.order.size

        val dibuka = bill.bukaBill("o1", "m1", kasir)

        assertTrue("hasil: $dibuka", dibuka is HasilBukaBill.Berhasil)
        assertEquals(sub.id, (dibuka as HasilBukaBill.Berhasil).order.id)
        assertEquals(jumlahOrder, port.order.size)
        assertEquals(StatusMeja.OCCUPIED, m1().status)
        assertEquals(sub.id, m1().billAktifId)
    }

    @Test
    fun pindahIndukDenganSubBillTerbukaMejaAsalTetapTerisi() = runBlocking {
        val (induk, sub) = bukaDanSplit()

        assertEquals(HasilPindah.Berhasil, bill.pindahBill(induk.id, "m2", kasir))

        assertEquals(StatusMeja.OCCUPIED, m1().status)
        assertEquals(sub.id, m1().billAktifId)
        assertEquals(StatusMeja.OCCUPIED, meja.meja.getValue("m2").status)
        assertEquals(induk.id, meja.meja.getValue("m2").billAktifId)
    }

    @Test
    fun pindahBillTanpaSubBillMejaAsalKosong() = runBlocking {
        val o = (bill.bukaBill("o1", "m1", kasir) as HasilBukaBill.Berhasil).order
        bill.tambahRonde(o.id, listOf(ItemRonde("p1", 1)))

        assertEquals(HasilPindah.Berhasil, bill.pindahBill(o.id, "m2", kasir))

        assertEquals(StatusMeja.EMPTY, m1().status)
        assertNull(m1().billAktifId)
        assertEquals(o.id, meja.meja.getValue("m2").billAktifId)
    }

    @Test
    fun gabungSubBillKeIndukDiMejaSamaMejaTetapTerisi() = runBlocking {
        val (induk, sub) = bukaDanSplit()

        assertTrue(mergeSplit.gabung(induk.id, listOf(sub.id), kasir) is HasilGabung.Berhasil)
        assertEquals(StatusMeja.OCCUPIED, m1().status)
        assertEquals(induk.id, m1().billAktifId)

        // Gabung induk ke sub-bill (arah sebaliknya): meja dialihkan ke sub-bill, tetap Terisi.
        val (induk2, sub2) = run {
            lunasi(induk.id)
            assertEquals(StatusMeja.EMPTY, m1().status)
            bukaDanSplit()
        }
        assertTrue(mergeSplit.gabung(sub2.id, listOf(induk2.id), kasir) is HasilGabung.Berhasil)
        assertEquals(StatusMeja.OCCUPIED, m1().status)
        assertEquals(sub2.id, m1().billAktifId)
    }

    @Test
    fun gabungBillMejaLainKosongkanMejaAsal() = runBlocking {
        val a = (bill.bukaBill("o1", "m1", kasir) as HasilBukaBill.Berhasil).order
        bill.tambahRonde(a.id, listOf(ItemRonde("p1", 1)))
        val b = (bill.bukaBill("o1", "m2", kasir) as HasilBukaBill.Berhasil).order
        bill.tambahRonde(b.id, listOf(ItemRonde("p2", 1)))

        assertTrue(mergeSplit.gabung(b.id, listOf(a.id), kasir) is HasilGabung.Berhasil)

        assertEquals(StatusMeja.EMPTY, m1().status)
        assertNull(m1().billAktifId)
        assertEquals(b.id, meja.meja.getValue("m2").billAktifId)
    }
}
