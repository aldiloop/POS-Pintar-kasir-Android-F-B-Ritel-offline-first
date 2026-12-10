package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Regresi B2 (R12-AC3): item meja yang BELUM terkirim boleh dikurangi/dihapus langsung lewat
 * [KeranjangUseCase]; item yang SUDAH terkirim hanya lewat [BillMejaUseCase.ubahQtyItemTerkirim]
 * dengan penyetuju Owner/Manager dan tercatat di AuditLog. [KeranjangUseCase] menolak
 * pengurangan/hapus item terkirim agar jalur tanpa persetujuan tidak ada.
 */
class KurangiItemMejaTest {

    private lateinit var port: PortKasirMemori
    private lateinit var meja: PortMejaMemori
    private lateinit var bill: BillMejaUseCase
    private lateinit var keranjang: KeranjangUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu++ }

    private val kasir = "kasir-1"
    private val manager = "mgr-1"
    private val owner = "own-1"
    private lateinit var orderId: String

    @Before
    fun siapkan() = runBlocking {
        port = PortKasirMemori()
        meja = PortMejaMemori(port)
        port.outlet["o1"] = Outlet(id = "o1", nama = "Kafe Uji", kodeStruk = "TST", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Kopi", hargaJual = 20_000,
            stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.produk["p2"] = Product(
            id = "p2", outletId = "o1", categoryId = "k1", nama = "Roti", hargaJual = 10_000,
            stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[manager] = User(id = manager, outletId = "o1", nama = "Manager", peran = Peran.MANAGER, createdAt = 1L, updatedAt = 1L)
        port.user[owner] = User(id = owner, outletId = "o1", nama = "Owner", peran = Peran.OWNER, createdAt = 1L, updatedAt = 1L)
        meja.meja["m1"] = DiningTable(id = "m1", outletId = "o1", nomor = 1, nama = "Meja 1", createdAt = 1L, updatedAt = 1L)
        bill = BillMejaUseCase(port, meja, jam = jam)
        keranjang = KeranjangUseCase(port, jam = jam)
        orderId = (bill.bukaBill("o1", "m1", kasir) as HasilBukaBill.Berhasil).order.id
        // Ronde 1 (Kopi x3) sudah dikirim ke dapur; ronde 2 (Roti x2) belum.
        bill.tambahRonde(orderId, listOf(ItemRonde("p1", 3)))
        bill.simpanRonde(orderId, 1)
        bill.tambahRonde(orderId, listOf(ItemRonde("p2", 2)))
        assertEquals(80_000L, total())
    }

    private fun total() = port.order.getValue(orderId).total
    private fun itemProduk(productId: String): OrderItem = port.item.values.single { it.orderId == orderId && it.productId == productId }
    private fun terkirim() = itemProduk("p1")
    private fun belumTerkirim() = itemProduk("p2")
    private fun auditKurangi() = port.audit.filter { it.aksi == AksiAudit.KURANGI_ITEM_RONDE && it.refId == orderId }

    @Test
    fun kurangiItemBelumTerkirimLangsungTanpaPersetujuan() = runBlocking {
        val h = keranjang.ubahQty(belumTerkirim().id, orderId, 1, izinkanStokMinus = false)

        assertEquals(HasilKeranjang.Berhasil(orderId), h)
        assertEquals(1, belumTerkirim().qty)
        assertEquals(70_000L, total())
        assertTrue(auditKurangi().isEmpty())
    }

    @Test
    fun hapusItemBelumTerkirimLangsungTanpaPersetujuan() = runBlocking {
        val id = belumTerkirim().id

        val h = keranjang.hapusItem(id, orderId)

        assertEquals(HasilKeranjang.Berhasil(orderId), h)
        assertNotNull(port.item.getValue(id).deletedAt)
        assertEquals(60_000L, total())
    }

    @Test
    fun keranjangMenolakKurangiItemTerkirim() = runBlocking {
        val sebelum = terkirim()

        val h = keranjang.ubahQty(sebelum.id, orderId, 2, izinkanStokMinus = false)

        assertEquals(HasilKeranjang.ItemSudahTerkirim, h)
        assertEquals(sebelum, terkirim())
        assertEquals(80_000L, total())
    }

    @Test
    fun keranjangMenolakHapusItemTerkirim() = runBlocking {
        val sebelum = terkirim()

        val h = keranjang.hapusItem(sebelum.id, orderId)

        assertEquals(HasilKeranjang.ItemSudahTerkirim, h)
        assertNull(port.item.getValue(sebelum.id).deletedAt)
        assertEquals(sebelum, terkirim())
        assertEquals(80_000L, total())
    }

    @Test
    fun managerMengurangiItemTerkirimDenganAudit() = runBlocking {
        // Manager login: pelaku sekaligus penyetuju (tanpa memasukkan PIN lagi).
        val h = bill.ubahQtyItemTerkirim(orderId, terkirim().id, 2, pelakuId = manager, penyetujuId = manager)

        assertEquals(HasilKurangiRonde.Berhasil, h)
        assertEquals(2, terkirim().qty)
        assertEquals(60_000L, total())
        val log = auditKurangi().single()
        assertEquals(manager, log.userId)
        assertEquals("Disetujui Manager", log.alasan)
    }

    @Test
    fun ownerMenghapusItemTerkirimDenganAudit() = runBlocking {
        val id = terkirim().id

        val h = bill.ubahQtyItemTerkirim(orderId, id, 0, pelakuId = owner, penyetujuId = owner)

        assertEquals(HasilKurangiRonde.Berhasil, h)
        assertNotNull(port.item.getValue(id).deletedAt)
        assertEquals(20_000L, total())
        assertEquals("Disetujui Owner", auditKurangi().single().alasan)
    }

    @Test
    fun kasirDenganPinManagerBolehKasirSendiriDitolak() = runBlocking {
        val sebelum = terkirim()

        assertEquals(
            HasilKurangiRonde.BukanManager,
            bill.ubahQtyItemTerkirim(orderId, sebelum.id, 2, pelakuId = kasir, penyetujuId = kasir),
        )
        assertEquals(sebelum, terkirim())
        assertTrue(auditKurangi().isEmpty())

        // Kasir + PIN Manager (penyetuju = Manager) berhasil dan pelaku tetap kasir di audit.
        assertEquals(
            HasilKurangiRonde.Berhasil,
            bill.ubahQtyItemTerkirim(orderId, sebelum.id, 2, pelakuId = kasir, penyetujuId = manager),
        )
        assertEquals(kasir, auditKurangi().single().userId)
    }

    @Test
    fun jalurTerkirimTidakUntukItemBelumTerkirim() = runBlocking {
        assertEquals(
            HasilKurangiRonde.BukanItemTerkirim,
            bill.ubahQtyItemTerkirim(orderId, belumTerkirim().id, 1, pelakuId = manager, penyetujuId = manager),
        )
        assertEquals(2, belumTerkirim().qty)
    }
}
