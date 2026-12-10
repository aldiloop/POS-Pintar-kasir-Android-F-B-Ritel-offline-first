package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.CicilanPiutang
import com.pospintar.app.data.JenisKas
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Piutang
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi C2: uang kembali retur dibagi sesuai metode bayar asal. Hanya bagian tunai yang keluar
 * dari laci shift pelaku (CashMovement OUT ber-shiftId); bagian non-tunai dicatat tanpa shift
 * tetapi tetap berawalan "Retur " untuk laporan. Retur tunai tanpa shift terbuka ditolak tanpa
 * perubahan data.
 */
class ReturKasShiftTest {

    private lateinit var port: PortKasirMemori
    private lateinit var checkout: CheckoutUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu }

    private val pemilik = "own-1"
    private val orderId = "ord-1"
    private val modalAwal = 200_000L

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Barang", hargaJual = 25_000,
            stokAwal = 10, stok = 8, lacakStok = true, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[pemilik] = User(id = pemilik, outletId = "o1", nama = "Pemilik", peran = Peran.OWNER, createdAt = 1L, updatedAt = 1L)
        port.shift["s-own"] = Shift(id = "s-own", outletId = "o1", kasirId = pemilik, mulai = 1L, modalAwal = modalAwal, createdAt = 1L, updatedAt = 1L)
        checkout = CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC })
    }

    /** Order PAID Rp50.000 (2 x Rp25.000) dengan pembayaran [bayar] (metode, jumlah, kembalian). */
    private fun buatOrderLunas(vararg bayar: Triple<MetodeBayar, Long, Long>) {
        port.order[orderId] = Order(
            id = orderId, outletId = "o1", kasirId = pemilik, shiftId = "s-own", status = StatusOrder.PAID,
            nomorStruk = "TST-0001", subtotal = 50_000, total = 50_000, dibayarPada = waktu,
            createdAt = waktu, updatedAt = waktu,
        )
        port.item["it-1"] = OrderItem(
            id = "it-1", outletId = "o1", orderId = orderId, productId = "p1", namaSnapshot = "Barang",
            hargaSnapshot = 25_000, hppSnapshot = 15_000, qty = 2, createdAt = waktu, updatedAt = waktu,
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

    /** ShiftDao.returShift di atas data memori: OUT ber-refId di shift itu. */
    private fun returShift(shiftId: String) =
        port.kas.filter { it.shiftId == shiftId && it.jenis == JenisKas.OUT && it.refId != null && it.deletedAt == null }.sumOf { it.jumlah }

    /** LaporanDao.totalRetur di atas data memori: OUT berawalan "Retur ". */
    private fun totalReturLaporan() =
        port.kas.filter { it.jenis == JenisKas.OUT && it.alasan.startsWith("Retur ") && it.deletedAt == null }.sumOf { it.jumlah }

    @Test
    fun returOrderTunaiPenuhMasukShiftPelaku() = runBlocking {
        buatOrderLunas(Triple(MetodeBayar.CASH, 100_000L, 50_000L))

        val h = checkout.retur(orderId, pemilik, null, mapOf("it-1" to 1), "rusak")

        assertEquals(HasilVoidRetur.BerhasilRetur(25_000, 25_000), h)
        val kas = port.kas.single()
        assertEquals("s-own", kas.shiftId)
        assertEquals(orderId, kas.refId)
        assertEquals(25_000L, kas.jumlah)
        assertEquals("Retur TST-0001: rusak", kas.alasan)
        assertEquals(25_000L, returShift("s-own"))
        assertEquals(25_000L, totalReturLaporan())
    }

    @Test
    fun returOrderQrisTidakMengurangiLaci() = runBlocking {
        buatOrderLunas(Triple(MetodeBayar.QRIS, 50_000L, 0L))

        val h = checkout.retur(orderId, pemilik, null, mapOf("it-1" to 1), "rusak")

        assertEquals(HasilVoidRetur.BerhasilRetur(25_000, 0), h)
        assertTrue(port.kas.none { it.shiftId != null })
        val kas = port.kas.single()
        assertEquals(null, kas.shiftId)
        assertEquals(orderId, kas.refId)
        assertTrue(kas.alasan.startsWith("Retur "))
        assertEquals(0L, returShift("s-own"))
        assertEquals(25_000L, totalReturLaporan())
        val audit = port.audit.single { it.aksi == AksiAudit.RETUR }
        assertTrue(audit.detail!!.contains("uangKembali=25000; tunai=0; nonTunai=25000"))
    }

    @Test
    fun returQrisTidakButuhShift() = runBlocking {
        port.shift.remove("s-own")
        buatOrderLunas(Triple(MetodeBayar.QRIS, 50_000L, 0L))

        assertEquals(HasilVoidRetur.BerhasilRetur(25_000, 0), checkout.retur(orderId, pemilik, null, mapOf("it-1" to 1), "rusak"))
    }

    @Test
    fun returCampuranDibagiProporsional() = runBlocking {
        buatOrderLunas(Triple(MetodeBayar.CASH, 40_000L, 10_000L), Triple(MetodeBayar.QRIS, 20_000L, 0L))

        val h = checkout.retur(orderId, pemilik, null, mapOf("it-1" to 1), "rusak")

        // Tunai bersih 30.000 dari 50.000 → 60% dari 25.000 = 15.000.
        assertEquals(HasilVoidRetur.BerhasilRetur(25_000, 15_000), h)
        assertEquals(15_000L, port.kas.single { it.shiftId == "s-own" }.jumlah)
        assertEquals(10_000L, port.kas.single { it.shiftId == null }.jumlah)
        assertEquals(15_000L, returShift("s-own"))
        assertEquals(25_000L, totalReturLaporan())
    }

    @Test
    fun returTunaiTanpaShiftDitolakTanpaPerubahan() = runBlocking {
        port.shift.remove("s-own")
        buatOrderLunas(Triple(MetodeBayar.CASH, 50_000L, 0L))
        port.piutang["pt-1"] = Piutang(
            id = "pt-1", outletId = "o1", customerId = "c1", orderId = "lain", nomorStruk = null,
            totalTagihan = 10_000, sisaHutang = 10_000, jatuhTempo = null, dibuatOleh = pemilik, createdAt = 1L, updatedAt = 1L,
        )
        val stokAwal = port.produk.getValue("p1").stok
        val piutangAwal = port.piutang.getValue("pt-1")

        val h = checkout.retur(orderId, pemilik, null, mapOf("it-1" to 1), "rusak")

        assertEquals(HasilVoidRetur.TanpaShift, h)
        assertEquals(0, port.item.getValue("it-1").qtyRetur)
        assertEquals(stokAwal, port.produk.getValue("p1").stok)
        assertTrue(port.mutasi.isEmpty())
        assertTrue(port.kas.isEmpty())
        assertTrue(port.cicilan.isEmpty())
        assertEquals(piutangAwal, port.piutang.getValue("pt-1"))
        assertTrue(port.audit.isEmpty())
    }

    @Test
    fun returKasbonTanpaShiftDitolakSebelumPotongPiutang() = runBlocking {
        port.shift.remove("s-own")
        // Kasbon: DP tunai 20.000, sisa 30.000 jadi piutang. Retur 2 item = 50.000:
        // potong piutang 30.000, uang kembali tunai 20.000 butuh shift.
        buatOrderLunas(Triple(MetodeBayar.CASH, 20_000L, 0L))
        port.piutang["pt-1"] = Piutang(
            id = "pt-1", outletId = "o1", customerId = "c1", orderId = orderId, nomorStruk = "TST-0001",
            totalTagihan = 30_000, sisaHutang = 30_000, jatuhTempo = null, dibuatOleh = pemilik, createdAt = 1L, updatedAt = 1L,
        )

        assertEquals(HasilVoidRetur.TanpaShift, checkout.retur(orderId, pemilik, null, mapOf("it-1" to 2), "rusak"))
        assertEquals(30_000L, port.piutang.getValue("pt-1").sisaHutang)
        assertTrue(port.cicilan.isEmpty())
        assertEquals(0, port.item.getValue("it-1").qtyRetur)
    }

    @Test
    fun returKasbonTetapPotongPiutangDulu() = runBlocking {
        buatOrderLunas(Triple(MetodeBayar.CASH, 20_000L, 0L))
        port.piutang["pt-1"] = Piutang(
            id = "pt-1", outletId = "o1", customerId = "c1", orderId = orderId, nomorStruk = "TST-0001",
            totalTagihan = 30_000, sisaHutang = 30_000, jatuhTempo = null, dibuatOleh = pemilik, createdAt = 1L, updatedAt = 1L,
        )

        val h = checkout.retur(orderId, pemilik, null, mapOf("it-1" to 2), "rusak")

        assertEquals(HasilVoidRetur.BerhasilRetur(20_000, 20_000), h)
        assertEquals(0L, port.piutang.getValue("pt-1").sisaHutang)
        assertEquals(30_000L, port.cicilan.single().jumlah)
        assertEquals(20_000L, port.kas.single { it.shiftId == "s-own" }.jumlah)
        assertEquals(2, port.item.getValue("it-1").qtyRetur)
        assertEquals(10, port.produk.getValue("p1").stok)
    }

    // --- Kasbon yang dicicil (review v1, isu 1) ---

    private fun kasbon(sisa: Long) {
        port.piutang["pt-1"] = Piutang(
            id = "pt-1", outletId = "o1", customerId = "c1", orderId = orderId, nomorStruk = "TST-0001",
            totalTagihan = 30_000, sisaHutang = sisa, jatuhTempo = null, dibuatOleh = pemilik,
            lunasPada = if (sisa == 0L) waktu else null, createdAt = 1L, updatedAt = 1L,
        )
    }

    private fun cicilan(id: String, jumlah: Long, tunai: Boolean, catatan: String? = null) {
        port.cicilan += CicilanPiutang(
            id = id, outletId = "o1", piutangId = "pt-1", jumlah = jumlah, tunai = tunai,
            catatan = catatan, userId = pemilik, createdAt = waktu++,
        )
    }

    @Test
    fun returKasbonLunasDenganCicilanTunaiMengambilTunaiDariLaci() = runBlocking {
        // Order 50.000 = QRIS 20.000 + kasbon 30.000 yang lalu dilunasi tunai.
        buatOrderLunas(Triple(MetodeBayar.QRIS, 20_000L, 0L))
        kasbon(sisa = 0)
        cicilan("ci-1", 30_000, tunai = true)

        val h = checkout.retur(orderId, pemilik, null, mapOf("it-1" to 2), "rusak")

        assertEquals(HasilVoidRetur.BerhasilRetur(50_000, 30_000), h)
        assertEquals(30_000L, returShift("s-own"))
        assertEquals(20_000L, port.kas.single { it.shiftId == null }.jumlah)
        assertEquals(50_000L, totalReturLaporan())
    }

    @Test
    fun returDpTunaiDanCicilanTransferHanyaDpDariLaci() = runBlocking {
        // DP tunai 20.000, sisa 30.000 dilunasi lewat transfer (cicilan non-tunai).
        buatOrderLunas(Triple(MetodeBayar.CASH, 20_000L, 0L))
        kasbon(sisa = 0)
        cicilan("ci-1", 30_000, tunai = false, catatan = "Transfer BCA")

        val h = checkout.retur(orderId, pemilik, null, mapOf("it-1" to 2), "rusak")

        assertEquals(HasilVoidRetur.BerhasilRetur(50_000, 20_000), h)
        assertEquals(20_000L, returShift("s-own"))
        assertEquals(50_000L, totalReturLaporan())
    }

    @Test
    fun potonganReturSebelumnyaBukanUangDiterima() = runBlocking {
        // DP QRIS 20.000, kasbon 30.000. Retur pertama 25.000 seluruhnya memotong piutang.
        buatOrderLunas(Triple(MetodeBayar.QRIS, 20_000L, 0L))
        kasbon(sisa = 30_000)
        assertEquals(HasilVoidRetur.BerhasilRetur(0, 0), checkout.retur(orderId, pemilik, null, mapOf("it-1" to 1), "rusak"))
        assertEquals(5_000L, port.piutang.getValue("pt-1").sisaHutang)
        // Sisa 5.000 dilunasi tunai, lalu item kedua diretur: uang diterima = QRIS 20.000 +
        // tunai 5.000 (potongan retur 25.000 bukan uang), jadi 5.000 dari laci.
        port.piutang["pt-1"] = port.piutang.getValue("pt-1").copy(sisaHutang = 0, lunasPada = waktu)
        cicilan("ci-2", 5_000, tunai = true)

        val h = checkout.retur(orderId, pemilik, null, mapOf("it-1" to 1), "rusak")

        assertEquals(HasilVoidRetur.BerhasilRetur(25_000, 5_000), h)
        assertEquals(5_000L, returShift("s-own"))
    }

    // --- Pembagian murni ---

    @Test
    fun bagiMenghitungCicilanTanpaPotonganRetur() {
        val c = listOf(
            CicilanPiutang(id = "a", outletId = "o1", piutangId = "pt-1", jumlah = 30_000, tunai = true, catatan = null, userId = null, createdAt = 1L),
            CicilanPiutang(id = "b", outletId = "o1", piutangId = "pt-1", jumlah = 10_000, tunai = false, catatan = "Transfer", userId = null, createdAt = 2L),
            CicilanPiutang(
                id = "c", outletId = "o1", piutangId = "pt-1", jumlah = 50_000, tunai = false,
                catatan = CheckoutUseCase.CATATAN_POTONG_RETUR + "rusak", userId = null, createdAt = 3L,
            ),
        )
        // Diterima: QRIS 20.000 + cicilan tunai 30.000 + transfer 10.000 = 60.000; tunai 50%.
        assertEquals(30_000L to 30_000L, CheckoutUseCase.bagiUangKembali(60_000, listOf(bayar(MetodeBayar.QRIS, 20_000)), c))
        // Hanya cicilan (tanpa Payment): sesuai penanda tunai cicilan.
        assertEquals(30_000L to 10_000L, CheckoutUseCase.bagiUangKembali(40_000, emptyList(), c))
    }

    private fun bayar(metode: MetodeBayar, jumlah: Long, kembalian: Long = 0, status: StatusBayar = StatusBayar.SUCCESS, dikembalikan: Long? = null) =
        Payment(
            id = "x-${metode.name}-$jumlah", outletId = "o1", orderId = orderId, metode = metode, jumlah = jumlah,
            kembalian = kembalian, status = status, verifikasi = Verifikasi.MANUAL, dikembalikanPada = dikembalikan,
            createdAt = 1L, updatedAt = 1L,
        )

    @Test
    fun bagiTanpaPembayaranSeluruhnyaTunai() {
        assertEquals(10_000L to 0L, CheckoutUseCase.bagiUangKembali(10_000, emptyList()))
        assertEquals(0L to 0L, CheckoutUseCase.bagiUangKembali(0, listOf(bayar(MetodeBayar.CASH, 5_000))))
    }

    @Test
    fun bagiPembulatanJumlahnyaTetapSama() {
        val p = listOf(bayar(MetodeBayar.CASH, 1), bayar(MetodeBayar.QRIS, 2))
        val (tunai, nonTunai) = CheckoutUseCase.bagiUangKembali(100, p)
        assertEquals(33L, tunai)
        assertEquals(67L, nonTunai)
        for (u in listOf(1L, 7L, 99_999L, 1_000_000_007L)) {
            val (a, b) = CheckoutUseCase.bagiUangKembali(u, p)
            assertEquals(u, a + b)
            assertTrue(a in 0..u)
        }
    }

    @Test
    fun bagiAbaikanPembayaranTidakEfektif() {
        val p = listOf(
            bayar(MetodeBayar.CASH, 30_000),
            bayar(MetodeBayar.QRIS, 20_000, status = StatusBayar.FAILED),
            bayar(MetodeBayar.CARD, 20_000, dikembalikan = 5L),
        )
        assertEquals(10_000L to 0L, CheckoutUseCase.bagiUangKembali(10_000, p))
    }

    @Test
    fun bagiNominalBesarTidakOverflow() {
        val p = listOf(bayar(MetodeBayar.CASH, Long.MAX_VALUE / 2), bayar(MetodeBayar.EWALLET, Long.MAX_VALUE / 2))
        val (a, b) = CheckoutUseCase.bagiUangKembali(Long.MAX_VALUE / 2, p)
        assertEquals(Long.MAX_VALUE / 2, a + b)
    }
}
