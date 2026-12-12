package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.Customer
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Piutang
import com.pospintar.app.data.Product
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Keputusan Owner 3: total kasbon aktif per pelanggan (termasuk kasbon baru) paling banyak
 * Rp100.000 tanpa persetujuan. Di atas itu wajib PIN Manager/Owner aktif di outlet yang sama;
 * Owner/Manager yang mencatat sendiri tidak perlu PIN. Penolakan tidak mengubah data apa pun.
 */
class BatasKasbonTest {

    private lateinit var port: PortKasirMemori
    private lateinit var payment: PaymentUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu++ }

    private val kasir = "kasir-1"
    private val kasirLain = "kasir-2"
    private val manager = "mgr-1"
    private val owner = "own-1"
    private val orderId = "ord-1"
    private val batas = 100_000L

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Barang", hargaJual = 30_000,
            stokAwal = 10, stok = 10, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[kasirLain] = User(id = kasirLain, outletId = "o1", nama = "Kasir 2", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[manager] = User(id = manager, outletId = "o1", nama = "Manager", peran = Peran.MANAGER, createdAt = 1L, updatedAt = 1L)
        port.user[owner] = User(id = owner, outletId = null, nama = "Owner", peran = Peran.OWNER, createdAt = 1L, updatedAt = 1L)
        for (u in listOf(kasir, manager, owner)) {
            port.shift["s-$u"] = Shift(id = "s-$u", outletId = "o1", kasirId = u, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        }
        port.customer["c1"] = Customer(id = "c1", outletId = "o1", nama = "Pelanggan", createdAt = 1L, updatedAt = 1L)
        port.customer["c2"] = Customer(id = "c2", outletId = "o1", nama = "Pelanggan Lain", createdAt = 1L, updatedAt = 1L)
        payment = PaymentUseCase(port, CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC }), jam = jam)
        // Order baru Rp30.000 (1 x Barang).
        port.order[orderId] = Order(
            id = orderId, outletId = "o1", kasirId = kasir, status = StatusOrder.OPEN,
            subtotal = 30_000, total = 30_000, createdAt = 1L, updatedAt = 1L,
        )
        port.item["it-1"] = OrderItem(
            id = "it-1", outletId = "o1", orderId = orderId, productId = "p1", namaSnapshot = "Barang",
            hargaSnapshot = 30_000, hppSnapshot = 10_000, qty = 1, createdAt = 1L, updatedAt = 1L,
        )
    }

    private fun piutangLama(
        id: String,
        sisa: Long,
        customerId: String = "c1",
        dibatalkan: Boolean = false,
    ) {
        port.piutang[id] = Piutang(
            id = id, outletId = "o1", customerId = customerId, orderId = "lama-$id", nomorStruk = "TST-$id",
            totalTagihan = maxOf(sisa, 10_000), sisaHutang = sisa, jatuhTempo = null,
            lunasPada = if (sisa == 0L) 1L else null, dibatalkanPada = if (dibatalkan) 1L else null,
            dibuatOleh = kasir, createdAt = 1L, updatedAt = 1L,
        )
    }

    private suspend fun kasbon(pelaku: String = kasir, penyetujuId: String? = null) =
        payment.kasbon(orderId, pelaku, "c1", jatuhTempo = null, izinkanStokMinus = false, batasKasbon = batas, penyetujuId = penyetujuId)

    private fun auditKasbon() = port.audit.filter { it.aksi == AksiAudit.KASBON && it.refId == orderId }
    private fun piutangBaru() = port.piutang.values.filter { it.orderId == orderId }

    /** Tidak ada yang berubah: Order OPEN, stok utuh, tanpa piutang/audit/mutasi/antrean sync baru. */
    private fun pastikanTidakBerubah(jumlahPiutangAwal: Int) {
        val o = port.order.getValue(orderId)
        assertEquals(StatusOrder.OPEN, o.status)
        assertNull(o.nomorStruk)
        assertNull(o.dibayarPada)
        assertEquals(10, port.produk.getValue("p1").stok)
        assertTrue(port.mutasi.isEmpty())
        assertTrue(piutangBaru().isEmpty())
        assertEquals(jumlahPiutangAwal, port.piutang.size)
        assertTrue(port.audit.isEmpty())
        assertTrue(port.sync.isEmpty())
    }

    private fun pastikanLunasKasbon(jumlah: Long) {
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
        assertEquals(9, port.produk.getValue("p1").stok)
        val p = piutangBaru().single()
        assertEquals(jumlah, p.sisaHutang)
        assertEquals("c1", p.customerId)
    }

    @Test
    fun kasirMelewatiBatasTanpaPenyetujuDitolakTanpaPerubahan() = runBlocking {
        piutangLama("a", 80_000)

        val h = kasbon()

        assertEquals(HasilKasbon.ButuhPersetujuan(totalAktif = 80_000, kasbonBaru = 30_000, batas = batas), h)
        pastikanTidakBerubah(jumlahPiutangAwal = 1)
    }

    @Test
    fun managerOutletSamaMenyetujuiKasbonDiAtasBatas() = runBlocking {
        piutangLama("a", 80_000)

        assertEquals(HasilKasbon.Berhasil(30_000), kasbon(penyetujuId = manager))

        pastikanLunasKasbon(30_000)
        val detail = auditKasbon().single().detail!!
        assertTrue(detail, detail.contains("disetujuiOleh=$manager"))
        assertTrue(detail, detail.contains("totalKasbon=110000"))
        assertTrue(detail, detail.contains("batas=100000"))
    }

    @Test
    fun ownerTanpaOutletBolehMenyetujui() = runBlocking {
        piutangLama("a", 80_000)

        assertEquals(HasilKasbon.Berhasil(30_000), kasbon(penyetujuId = owner))
        assertTrue(auditKasbon().single().detail!!.contains("disetujuiOleh=$owner"))
    }

    @Test
    fun penyetujuTidakSahDitolak() = runBlocking {
        piutangLama("a", 80_000)
        port.user["mgr-nonaktif"] = port.user.getValue(manager).copy(id = "mgr-nonaktif", aktif = false)
        port.user["mgr-hapus"] = port.user.getValue(manager).copy(id = "mgr-hapus", deletedAt = 5L)
        port.user["mgr-lain"] = port.user.getValue(manager).copy(id = "mgr-lain", outletId = "o2")
        port.user["own-lain"] = port.user.getValue(owner).copy(id = "own-lain", outletId = "o2")

        for (id in listOf(kasirLain, kasir, "mgr-nonaktif", "mgr-hapus", "mgr-lain", "own-lain", "tidak-ada")) {
            val h = kasbon(penyetujuId = id)
            assertTrue("penyetuju $id", h is HasilKasbon.ButuhPersetujuan)
        }
        pastikanTidakBerubah(jumlahPiutangAwal = 1)
    }

    @Test
    fun ownerMencatatSendiriTanpaPin() = runBlocking {
        piutangLama("a", 80_000)

        assertEquals(HasilKasbon.Berhasil(30_000), kasbon(pelaku = owner))

        pastikanLunasKasbon(30_000)
        val detail = auditKasbon().single().detail!!
        assertTrue(detail, detail.contains("olehPeran=OWNER"))
        assertFalse(detail, detail.contains("disetujuiOleh"))
    }

    @Test
    fun managerMencatatSendiriTanpaPin() = runBlocking {
        piutangLama("a", 80_000)

        assertEquals(HasilKasbon.Berhasil(30_000), kasbon(pelaku = manager))
        assertTrue(auditKasbon().single().detail!!.contains("olehPeran=MANAGER"))
    }

    @Test
    fun totalTepatSamaDenganBatasTanpaPersetujuan() = runBlocking {
        piutangLama("a", 70_000)

        assertEquals(HasilKasbon.Berhasil(30_000), kasbon())

        pastikanLunasKasbon(30_000)
        // Di bawah/sama dengan batas: detail audit sama seperti sebelum aturan batas.
        assertEquals("struk=${port.order.getValue(orderId).nomorStruk}; pelanggan=c1; jumlah=30000", auditKasbon().single().detail)
    }

    @Test
    fun piutangDibatalkanDanLunasTidakDihitung() = runBlocking {
        piutangLama("batal", 90_000, dibatalkan = true)
        piutangLama("lunas", 0)
        piutangLama("aktif", 50_000)

        assertEquals(HasilKasbon.Berhasil(30_000), kasbon())
        pastikanLunasKasbon(30_000)
    }

    @Test
    fun kasbonPelangganLainTidakDihitung() = runBlocking {
        piutangLama("lain", 95_000, customerId = "c2")

        assertEquals(HasilKasbon.Berhasil(30_000), kasbon())
        pastikanLunasKasbon(30_000)
    }

    @Test
    fun kasbonBaruSendiriMelebihiBatasButuhPersetujuan() = runBlocking {
        port.produk["p1"] = port.produk.getValue("p1").copy(hargaJual = 150_000)
        port.order[orderId] = port.order.getValue(orderId).copy(subtotal = 150_000, total = 150_000)
        port.item["it-1"] = port.item.getValue("it-1").copy(hargaSnapshot = 150_000)

        assertEquals(HasilKasbon.ButuhPersetujuan(totalAktif = 0, kasbonBaru = 150_000, batas = batas), kasbon())
        pastikanTidakBerubah(jumlahPiutangAwal = 0)
    }
}
