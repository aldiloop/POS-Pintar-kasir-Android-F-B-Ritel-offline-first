package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.JenisKas
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi C1: void transaksi PAID yang dibayar tunai harus mengeluarkan uangnya dari kas
 * seharusnya shift pelaku void (CashMovement OUT, refId = Order), bukan membiarkan uang itu
 * tetap terhitung di laci. Payment tidak ditandai dikembalikan (penanda milik alur refund gateway).
 */
class VoidKasShiftTest {

    private lateinit var port: PortKasirMemori
    private lateinit var checkout: CheckoutUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu }

    private val kasir = "kasir-1"
    private val manager = "mgr-1"
    private val orderId = "ord-1"
    private val modalAwal = 200_000L

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Barang", hargaJual = 50_000,
            stokAwal = 10, stok = 9, lacakStok = true, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[manager] = User(id = manager, outletId = "o1", nama = "Manager", peran = Peran.MANAGER, createdAt = 1L, updatedAt = 1L)
        port.shift["s-mgr"] = Shift(id = "s-mgr", outletId = "o1", kasirId = manager, mulai = 1L, modalAwal = modalAwal, createdAt = 1L, updatedAt = 1L)
        checkout = CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC })
    }

    /** Order PAID Rp50.000 di shift [shiftId] dengan pembayaran [bayar] (metode → jumlah, kembalian). */
    private fun buatOrderLunas(shiftId: String, vararg bayar: Triple<MetodeBayar, Long, Long>) {
        port.order[orderId] = Order(
            id = orderId, outletId = "o1", kasirId = manager, shiftId = shiftId, status = StatusOrder.PAID,
            nomorStruk = "TST-0001", subtotal = 50_000, total = 50_000, dibayarPada = waktu,
            createdAt = waktu, updatedAt = waktu,
        )
        port.item["it-1"] = OrderItem(
            id = "it-1", outletId = "o1", orderId = orderId, productId = "p1", namaSnapshot = "Barang",
            hargaSnapshot = 50_000, hppSnapshot = 30_000, qty = 1, createdAt = waktu, updatedAt = waktu,
        )
        bayar.forEachIndexed { i, (metode, jumlah, kembalian) ->
            port.payment["pay-$i"] = Payment(
                id = "pay-$i", outletId = "o1", orderId = orderId, metode = metode, jumlah = jumlah,
                kembalian = kembalian, status = StatusBayar.SUCCESS,
                verifikasi = if (metode == MetodeBayar.CASH) Verifikasi.TUNAI else Verifikasi.MANUAL,
                createdAt = waktu, updatedAt = waktu,
            )
        }
    }

    /** Rumus kas seharusnya ShiftRepository (R26-AC3) di atas data memori, tanpa kas non-penjualan. */
    private fun kasSeharusnya(shiftId: String): Long {
        val shift = port.shift.getValue(shiftId)
        val tunai = port.payment.values.filter { p ->
            port.order[p.orderId]?.shiftId == shiftId && p.metode == MetodeBayar.CASH &&
                p.status == StatusBayar.SUCCESS && p.dikembalikanPada == null && p.deletedAt == null
        }.sumOf { it.jumlah - it.kembalian }
        val keluarBerRef = port.kas.filter { it.shiftId == shiftId && it.jenis == JenisKas.OUT && it.refId != null && it.deletedAt == null }
            .sumOf { it.jumlah }
        return shift.modalAwal + tunai - keluarBerRef
    }

    @Test
    fun voidTunaiMencatatKasKeluarDiShiftPelaku() = runBlocking {
        buatOrderLunas("s-mgr", Triple(MetodeBayar.CASH, 100_000L, 50_000L))
        assertEquals(modalAwal + 50_000, kasSeharusnya("s-mgr"))

        val h = checkout.void(orderId, manager, null, "salah input")

        assertEquals(HasilVoidRetur.Berhasil, h)
        assertEquals(1, port.kas.size)
        val kas = port.kas.single()
        assertEquals(JenisKas.OUT, kas.jenis)
        assertEquals(orderId, kas.refId)
        assertEquals("s-mgr", kas.shiftId)
        assertEquals(50_000L, kas.jumlah)
        assertFalse(kas.alasan.startsWith("Retur "))
        assertTrue(kas.alasan.startsWith("Void "))
        // Void di shift yang sama: kas seharusnya kembali ke modal awal (tidak ada selisih palsu).
        assertEquals(modalAwal, kasSeharusnya("s-mgr"))
        // Payment tidak ditandai dikembalikan (tidak dikurangkan dua kali).
        assertTrue(port.payment.values.all { it.dikembalikanPada == null })
        val audit = port.audit.single { it.aksi == AksiAudit.VOID_TRANSAKSI }
        assertTrue(audit.detail!!.contains("uangKembaliTunai=50000"))
        assertTrue(audit.detail!!.contains("uangKembaliNonTunai=0"))
    }

    @Test
    fun voidDiShiftLainMengurangiKasShiftPelaku() = runBlocking {
        port.shift["s-lama"] = Shift(
            id = "s-lama", outletId = "o1", kasirId = kasir, mulai = 1L, selesai = 2L, modalAwal = 0,
            createdAt = 1L, updatedAt = 2L,
        )
        buatOrderLunas("s-lama", Triple(MetodeBayar.CASH, 50_000L, 0L))

        assertEquals(HasilVoidRetur.Berhasil, checkout.void(orderId, manager, null, "dibatalkan pelanggan"))

        // Shift penerima uang tetap utuh; uang keluar dari laci shift pelaku void.
        assertEquals(50_000L, kasSeharusnya("s-lama"))
        assertEquals(modalAwal - 50_000, kasSeharusnya("s-mgr"))
    }

    @Test
    fun voidTunaiTanpaShiftTerbukaDitolakTanpaPerubahan() = runBlocking {
        port.shift.remove("s-mgr")
        port.shift["s-kasir"] = Shift(id = "s-kasir", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        buatOrderLunas("s-kasir", Triple(MetodeBayar.CASH, 50_000L, 0L))
        val stokAwal = port.produk.getValue("p1").stok
        val auditAwal = port.audit.size

        val h = checkout.void(orderId, manager, null, "salah input")

        assertEquals(HasilVoidRetur.TanpaShift, h)
        assertEquals(StatusOrder.PAID, port.order.getValue(orderId).status)
        assertNull(port.order.getValue(orderId).alasanVoid)
        assertEquals(stokAwal, port.produk.getValue("p1").stok)
        assertTrue(port.kas.isEmpty())
        assertTrue(port.mutasi.isEmpty())
        assertEquals(auditAwal, port.audit.size)
    }

    @Test
    fun voidNonTunaiTidakButuhShiftDanTanpaKasKeluar() = runBlocking {
        port.shift.remove("s-mgr")
        buatOrderLunas("s-x", Triple(MetodeBayar.QRIS, 50_000L, 0L))

        val h = checkout.void(orderId, manager, null, "salah input")

        assertEquals(HasilVoidRetur.Berhasil, h)
        assertEquals(StatusOrder.VOID, port.order.getValue(orderId).status)
        assertTrue(port.kas.isEmpty())
        assertTrue(port.payment.values.all { it.dikembalikanPada == null })
        val audit = port.audit.single { it.aksi == AksiAudit.VOID_TRANSAKSI }
        assertTrue(audit.detail!!.contains("uangKembaliTunai=0"))
        assertTrue(audit.detail!!.contains("uangKembaliNonTunai=50000"))
    }

    @Test
    fun voidCampuranHanyaBagianTunaiKeluarDariLaci() = runBlocking {
        buatOrderLunas(
            "s-mgr",
            Triple(MetodeBayar.CASH, 30_000L, 0L),
            Triple(MetodeBayar.QRIS, 20_000L, 0L),
        )
        // Payment yang sudah dikembalikan lewat alur refund gateway tidak dihitung lagi.
        port.payment["pay-refund"] = Payment(
            id = "pay-refund", outletId = "o1", orderId = orderId, metode = MetodeBayar.CASH, jumlah = 5_000,
            kembalian = 0, status = StatusBayar.SUCCESS, verifikasi = Verifikasi.TUNAI,
            dikembalikanPada = waktu, createdAt = waktu, updatedAt = waktu,
        )

        assertEquals(HasilVoidRetur.Berhasil, checkout.void(orderId, manager, null, "salah input"))

        assertEquals(30_000L, port.kas.single().jumlah)
        val audit = port.audit.single { it.aksi == AksiAudit.VOID_TRANSAKSI }
        assertTrue(audit.detail!!.contains("uangKembaliTunai=30000"))
        assertTrue(audit.detail!!.contains("uangKembaliNonTunai=20000"))
    }
}
