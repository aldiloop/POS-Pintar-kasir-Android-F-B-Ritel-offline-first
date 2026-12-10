package com.pospintar.app.data.repository

import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.MetodeBayar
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
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi B4: batas konfirmasi manual (Rp500.000, V12–V15) tidak boleh dilewati dengan memecah
 * bill. Sebelumnya batas dihitung per Order, sehingga bill Rp800.000 yang di-split menjadi dua
 * bagian Rp400.000 bisa dikonfirmasi manual seluruhnya tanpa PIN Manager.
 */
class BatasManualSplitTest {

    private lateinit var port: PortKasirMemori
    private lateinit var meja: PortMejaMemori
    private lateinit var bill: BillMejaUseCase
    private lateinit var mergeSplit: MergeSplitUseCase
    private lateinit var payment: PaymentUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu++ }

    private val kasir = "kasir-1"
    private val manager = "mgr-1"
    private val batas = 500_000L
    private val input = ManualInput("REF1234", "1234", "Kartu EDC", null)

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        meja = PortMejaMemori(port)
        port.outlet["o1"] = Outlet(id = "o1", nama = "Kafe Uji", kodeStruk = "TST", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Paket", hargaJual = 400_000,
            stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.produk["p2"] = Product(
            id = "p2", outletId = "o1", categoryId = "k1", nama = "Teh", hargaJual = 100_000,
            stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[manager] = User(id = manager, outletId = "o1", nama = "Manager", peran = Peran.MANAGER, createdAt = 1L, updatedAt = 1L)
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        meja.meja["m1"] = DiningTable(id = "m1", outletId = "o1", nomor = 1, nama = "Meja 1", createdAt = 1L, updatedAt = 1L)
        meja.meja["m2"] = DiningTable(id = "m2", outletId = "o1", nomor = 2, nama = "Meja 2", createdAt = 1L, updatedAt = 1L)
        bill = BillMejaUseCase(port, meja, jam = jam)
        mergeSplit = MergeSplitUseCase(port, meja, jam = jam)
        payment = PaymentUseCase(port, CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC }), jam = jam)
    }

    private fun order(id: String) = port.order.getValue(id)

    private suspend fun billMeja(mejaId: String, vararg items: ItemRonde): Order {
        val o = (bill.bukaBill("o1", mejaId, kasir) as HasilBukaBill.Berhasil).order
        assertTrue(bill.tambahRonde(o.id, items.toList()) is HasilRonde.Berhasil)
        return order(o.id)
    }

    /** Bill Rp800.000 (2 x Paket) dipecah: induk Rp400.000 + sub-bill Rp400.000. */
    private suspend fun billDipecah(): Pair<Order, Order> {
        val induk = billMeja("m1", ItemRonde("p1", 2))
        assertEquals(800_000L, induk.total)
        val item = port.ambilItem(induk.id).single()
        val sub = (mergeSplit.splitPerItem(induk.id, listOf(PindahItem(item.id, 1)), kasir) as HasilSplit.Berhasil).subBill
        assertEquals(400_000L, order(induk.id).total)
        assertEquals(400_000L, order(sub.id).total)
        return order(induk.id) to order(sub.id)
    }

    private suspend fun manual(orderId: String, jumlah: Long, penyetujuId: String? = null) =
        payment.konfirmasiManual(
            orderId, kasir, MetodeBayar.CARD, null, jumlah, input, penyetujuId = penyetujuId,
            gatewayTersedia = false, batasManual = batas,
        )

    @Test
    fun subBillKeduaButuhManagerKarenaTotalKeluargaMelewatiBatas() = runBlocking {
        val (induk, sub) = billDipecah()

        // Bagian pertama: 400.000 ≤ 500.000 → tanpa PIN.
        assertEquals(HasilManual.Berhasil(lunas = true), manual(induk.id, 400_000))
        assertNull(port.ambilPayment(induk.id).single().disetujuiOleh)
        assertEquals(400_000L, payment.totalManual(sub.id))

        // Bagian kedua: total keluarga 800.000 > 500.000 → wajib Manager.
        assertEquals(HasilManual.ButuhPersetujuanManager, manual(sub.id, 400_000))
        assertTrue(port.ambilPayment(sub.id).isEmpty())
        assertEquals(StatusOrder.OPEN, order(sub.id).status)
        // PIN kasir tidak sah sebagai penyetuju.
        assertEquals(HasilManual.ButuhPersetujuanManager, manual(sub.id, 400_000, penyetujuId = kasir))

        assertEquals(HasilManual.Berhasil(lunas = true), manual(sub.id, 400_000, penyetujuId = manager))
        assertEquals(manager, port.ambilPayment(sub.id).single().disetujuiOleh)
        assertEquals(StatusOrder.PAID, order(sub.id).status)
        assertEquals(800_000L, payment.totalManual(induk.id))
    }

    @Test
    fun subBillDibayarDuluIndukIkutDihitung() = runBlocking {
        val (induk, sub) = billDipecah()

        assertEquals(HasilManual.Berhasil(lunas = true), manual(sub.id, 400_000))
        assertEquals(HasilManual.ButuhPersetujuanManager, manual(induk.id, 400_000))
        assertEquals(HasilManual.Berhasil(lunas = true), manual(induk.id, 400_000, penyetujuId = manager))
    }

    @Test
    fun splitBertingkatTetapSatuKeluarga() = runBlocking {
        // 2 x Paket + 1 x Teh = 900.000; Teh dipecah dari sub-bill (cucu dari induk).
        val induk = billMeja("m1", ItemRonde("p1", 2), ItemRonde("p2", 1))
        val paket = port.ambilItem(induk.id).first { it.productId == "p1" }
        val teh = port.ambilItem(induk.id).first { it.productId == "p2" }
        val sub = (mergeSplit.splitPerItem(induk.id, listOf(PindahItem(paket.id, 1), PindahItem(teh.id, 1)), kasir) as HasilSplit.Berhasil).subBill
        val tehSub = port.ambilItem(sub.id).first { it.productId == "p2" }
        val cucu = (mergeSplit.splitPerItem(sub.id, listOf(PindahItem(tehSub.id, 1)), kasir) as HasilSplit.Berhasil).subBill
        assertEquals(400_000L, order(induk.id).total)
        assertEquals(400_000L, order(sub.id).total)
        assertEquals(100_000L, order(cucu.id).total)

        assertEquals(HasilManual.Berhasil(lunas = true), manual(cucu.id, 100_000))
        // 100.000 (cucu) + 400.000 = 500.000 ≤ batas → masih tanpa PIN.
        assertEquals(HasilManual.Berhasil(lunas = true), manual(induk.id, 400_000))
        // 900.000 > batas → sub-bill wajib Manager.
        assertEquals(HasilManual.ButuhPersetujuanManager, manual(sub.id, 400_000))
        assertEquals(500_000L, payment.totalManual(cucu.id))
        assertEquals(HasilManual.Berhasil(lunas = true), manual(sub.id, 400_000, penyetujuId = manager))
        assertEquals(900_000L, payment.totalManual(cucu.id))
    }

    @Test
    fun billTanpaSplitTidakBerubah() = runBlocking {
        val a = billMeja("m1", ItemRonde("p1", 1))
        val b = billMeja("m2", ItemRonde("p1", 1))

        // Bill lain (bukan keluarga split) tidak saling menambah total manual.
        assertEquals(HasilManual.Berhasil(lunas = true), manual(a.id, 400_000))
        assertEquals(0L, payment.totalManual(b.id))
        assertEquals(HasilManual.Berhasil(lunas = true), manual(b.id, 400_000))
        assertNull(port.ambilPayment(b.id).single().disetujuiOleh)
    }

    @Test
    fun billTanpaSplitDiAtasBatasTetapButuhManager() = runBlocking {
        val a = billMeja("m1", ItemRonde("p1", 2))

        assertEquals(HasilManual.ButuhPersetujuanManager, manual(a.id, 800_000))
        assertEquals(HasilManual.Berhasil(lunas = true), manual(a.id, 800_000, penyetujuId = manager))
    }
}
