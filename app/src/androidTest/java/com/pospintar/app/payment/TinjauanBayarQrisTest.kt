package com.pospintar.app.payment

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.Repositori
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.Category
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.SecureStoreMemori
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.UjiAkunSintetis
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.repository.AlasanTinjauBayar
import com.pospintar.app.data.repository.HasilCheckout
import com.pospintar.app.data.repository.HasilKeranjang
import com.pospintar.app.data.repository.HasilTinjauBayar
import com.pospintar.app.data.repository.RoomPortKasir
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananKodePemulihan
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression paket integritas QRIS: H-03 (opsi B: "sudah dibayar, perlu ditinjau"), M-07, M-08,
 * L-11, L-13. Data sintetis, gateway palsu, tanpa jaringan. Database uji terpisah dari aplikasi.
 */
@RunWith(AndroidJUnit4::class)
class TinjauanBayarQrisTest {
    private val namaDb = "uji-tinjau-qris.db"
    private var db: AppDatabase? = null
    private var fileSetelan: File? = null
    private val o = "o-uji"

    @After
    fun tutup() {
        db?.close()
        UjiAkunSintetis.hapusDb(namaDb)
        fileSetelan?.delete()
    }

    private class Dunia(val repo: Repositori, val d: AppDatabase, val orderId: String, val paymentId: String) {
        val verifier = PaymentVerifier(RoomPortKasir(d), repo.payment, penunda = {})
    }

    private suspend fun siapkan(stok: Int = 10): Dunia {
        val d = UjiAkunSintetis.bukaDb(namaDb).also { db = it }
        val f = File(UjiAkunSintetis.konteks().cacheDir, "uji-tinjau-${System.nanoTime()}.preferences_pb").also { fileSetelan = it }
        val setelan = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { f }))
        val kred = KredensialStore(SecureStoreMemori())
        val hasher = Pbkdf2PinHasher(iterasi = 100_000)
        val repo = Repositori(
            d, setelan, SecureStoreMemori(), hasher, kred, LayananPin(kred, hasher), LayananKodePemulihan(kred, hasher),
            sesiPelaku = { null },
        )
        d.outletDao().insert(Outlet(id = o, nama = "Toko Uji", kodeStruk = "UJI", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        d.outletDao().insert(Outlet(id = "o-lain", nama = "Toko Lain", kodeStruk = "LAN", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        d.userDao().upsert(UjiAkunSintetis.user("kasir-1", Peran.CASHIER, outletId = o))
        d.userDao().upsert(UjiAkunSintetis.user("mgr-1", Peran.MANAGER, outletId = o))
        d.userDao().upsert(UjiAkunSintetis.user("mgr-lain", Peran.MANAGER, outletId = "o-lain"))
        d.userDao().upsert(UjiAkunSintetis.user("owner-1", Peran.OWNER, outletId = null))
        d.produkDao().upsertKategori(Category(id = "k1", outletId = o, nama = "Umum", createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsert(Product(id = "p1", outletId = o, categoryId = "k1", nama = "Barang Uji", hargaJual = 50_000, stokAwal = stok, stok = stok, createdAt = 1L, updatedAt = 1L))
        repo.shift.bukaShift(o, "kasir-1", 0)
        repo.shift.bukaShift(o, "mgr-1", 0)
        val orderId = (repo.kasir.keranjang.tambahProduk(o, "kasir-1", "p1", false) as HasilKeranjang.Berhasil).orderId
        val payment = repo.payment.buatPaymentQris(
            orderId, "kasir-1", 50_000, "PP-uji-1", "qr-uji", System.currentTimeMillis() + 15 * 60_000L, PenyediaGateway.MIDTRANS,
        )!!
        return Dunia(repo, d, orderId, payment.id)
    }

    private fun gatewaySukses() = FakePaymentGateway(ArrayDeque(listOf("settlement")), jumlahBerikutnya = 50_000L)

    /** Uang QRIS masuk saat stok sudah habis → stok kurang tidak boleh membuat uang "hilang". */
    private suspend fun duniaStokHabisSudahDibayar(): Dunia {
        val w = siapkan(stok = 1)
        w.d.produkDao().tambahStok("p1", -1, 2L)
        val hasil = w.verifier.verifikasi(w.paymentId, gatewaySukses(), "kasir-1", false)
        assertEquals(StatusGateway.SUCCESS, hasil.statusAkhir)
        assertFalse(hasil.lunas)
        assertTrue("layar QRIS harus tahu transaksi perlu ditinjau", hasil.perluTinjau)
        return w
    }

    @Test
    fun h03StokHabisDitandaiPerluTinjauDanKeluarDariKeranjang() = runBlocking {
        val w = duniaStokHabisSudahDibayar()
        val order = w.d.orderDao().ambilOrder(w.orderId)!!
        assertEquals(StatusOrder.OPEN, order.status)
        assertTrue(order.perluTinjauBayar)
        assertEquals(AlasanTinjauBayar.STOK_KURANG, order.alasanTinjauBayar)
        assertEquals(StatusBayar.SUCCESS, w.d.orderDao().ambilPaymentById(w.paymentId)!!.status)
        assertNull("order yang sudah dibayar tidak boleh jadi keranjang aktif", w.d.orderDao().keranjangAktif(o, "kasir-1"))
        assertTrue(w.d.auditDao().daftarAudit(o).any { it.aksi == AksiAudit.BAYAR_PERLU_TINJAU && it.refId == w.orderId })
        assertEquals(1, w.repo.laporan.observePerluTinjauBayar(o).first().size)
        // Barang baru masuk ke keranjang BARU, bukan ke order yang sudah dibayar.
        w.d.produkDao().tambahStok("p1", 5, 3L)
        val baru = (w.repo.kasir.keranjang.tambahProduk(o, "kasir-1", "p1", false) as HasilKeranjang.Berhasil).orderId
        assertTrue(baru != w.orderId)
    }

    @Test
    fun h03OrderBertandaTidakBisaDitagihLagi() = runBlocking {
        val w = duniaStokHabisSudahDibayar()
        assertEquals(HasilCheckout.TidakDitemukan, w.repo.kasir.checkout.bayarTunai(w.orderId, "kasir-1", 50_000, true))
        assertNull(
            w.repo.payment.buatPaymentQris(w.orderId, "kasir-1", 50_000, "PP-uji-2", "qr", 0L, PenyediaGateway.MIDTRANS),
        )
        assertEquals(1, w.d.orderDao().ambilPayment(w.orderId).size)
    }

    @Test
    fun h03TanpaShiftLewatWorkerDitandaiPerluTinjau() = runBlocking {
        val w = siapkan()
        assertFalse(w.repo.payment.terapkanHasilGateway(w.paymentId, StatusGateway.SUCCESS, 50_000L, "sistem", false))
        val order = w.d.orderDao().ambilOrder(w.orderId)!!
        assertEquals(StatusOrder.OPEN, order.status)
        assertTrue(order.perluTinjauBayar)
        assertEquals(AlasanTinjauBayar.TANPA_SHIFT, order.alasanTinjauBayar)
    }

    @Test
    fun h03ManagerMelanjutkanPenjualan() = runBlocking {
        val w = duniaStokHabisSudahDibayar()
        val h = w.repo.payment.lanjutkanPenjualanTinjauan(w.orderId, "mgr-1")
        assertTrue("hasil: $h", h is HasilTinjauBayar.Lunas)
        val order = w.d.orderDao().ambilOrder(w.orderId)!!
        assertEquals(StatusOrder.PAID, order.status)
        assertFalse(order.perluTinjauBayar)
        assertNull(order.alasanTinjauBayar)
        assertNotNull(order.nomorStruk)
        assertEquals("stok boleh minus atas persetujuan peninjau", -1, w.d.produkDao().ambil("p1")!!.stok)
        assertTrue(w.d.auditDao().daftarAudit(o).any { it.aksi == AksiAudit.TINJAU_BAYAR_LANJUT && it.userId == "mgr-1" })
        assertEquals(0L, w.repo.payment.sisaBayar(w.orderId))
    }

    @Test
    fun h03KasirDanManagerOutletLainTidakBolehMeninjau() = runBlocking {
        val w = duniaStokHabisSudahDibayar()
        assertEquals(HasilTinjauBayar.TanpaWewenang, w.repo.payment.lanjutkanPenjualanTinjauan(w.orderId, "kasir-1"))
        assertEquals(HasilTinjauBayar.TanpaWewenang, w.repo.payment.catatUangDikembalikanTinjauan(w.orderId, "kasir-1"))
        assertEquals(HasilTinjauBayar.TanpaWewenang, w.repo.payment.lanjutkanPenjualanTinjauan(w.orderId, "mgr-lain"))
        assertEquals(HasilTinjauBayar.TanpaWewenang, w.repo.payment.lanjutkanPenjualanTinjauan(w.orderId, "tidak-ada"))
        val order = w.d.orderDao().ambilOrder(w.orderId)!!
        assertEquals(StatusOrder.OPEN, order.status)
        assertTrue(order.perluTinjauBayar)
    }

    @Test
    fun h03UangDikembalikanMembatalkanOrderTanpaMengubahStok() = runBlocking {
        val w = duniaStokHabisSudahDibayar()
        assertEquals(HasilTinjauBayar.Dikembalikan, w.repo.payment.catatUangDikembalikanTinjauan(w.orderId, "owner-1"))
        val order = w.d.orderDao().ambilOrder(w.orderId)!!
        assertEquals(StatusOrder.VOID, order.status)
        assertFalse(order.perluTinjauBayar)
        val p = w.d.orderDao().ambilPaymentById(w.paymentId)!!
        assertEquals(StatusBayar.SUCCESS, p.status) // jejak uang masuk tetap ada
        assertNotNull(p.dikembalikanPada)
        assertEquals("owner-1", p.dikembalikanOleh)
        assertEquals(0, w.d.produkDao().ambil("p1")!!.stok)
        assertTrue(w.d.auditDao().daftarAudit(o).any { it.aksi == AksiAudit.TINJAU_BAYAR_KEMBALI })
        // Tidak bisa ditinjau dua kali.
        assertEquals(HasilTinjauBayar.TidakDitemukan, w.repo.payment.catatUangDikembalikanTinjauan(w.orderId, "owner-1"))
    }

    @Test
    fun m08QrisTerlambatSetelahLunasTunaiDitandaiGandaLaluDikembalikan() = runBlocking {
        val w = siapkan()
        val tunai = w.repo.kasir.checkout.bayarTunai(w.orderId, "kasir-1", 50_000, false)
        assertTrue("kontrol: $tunai", tunai is HasilCheckout.Berhasil)
        assertFalse(w.repo.payment.terapkanHasilGateway(w.paymentId, StatusGateway.SUCCESS, 50_000L, "kasir-1", false))
        val order = w.d.orderDao().ambilOrder(w.orderId)!!
        assertEquals(StatusOrder.PAID, order.status)
        assertTrue(order.perluTinjauBayar)
        assertEquals(AlasanTinjauBayar.PEMBAYARAN_GANDA, order.alasanTinjauBayar)
        assertTrue(w.d.auditDao().daftarAudit(o).any { it.aksi == AksiAudit.PEMBAYARAN_GANDA && it.refId == w.orderId })
        val shiftId = order.shiftId!!
        assertEquals(50_000L, w.d.shiftDao().penjualanPerMetodeShift(shiftId).first { it.metode == MetodeBayar.QRIS }.total)
        // Pembayaran ganda tidak bisa "dilanjutkan"; hanya dicatat dikembalikan.
        assertEquals(HasilTinjauBayar.TidakBisaDilanjutkan, w.repo.payment.lanjutkanPenjualanTinjauan(w.orderId, "mgr-1"))
        assertEquals(HasilTinjauBayar.Dikembalikan, w.repo.payment.catatUangDikembalikanTinjauan(w.orderId, "mgr-1"))
        val akhir = w.d.orderDao().ambilOrder(w.orderId)!!
        assertEquals(StatusOrder.PAID, akhir.status)
        assertFalse(akhir.perluTinjauBayar)
        assertNotNull(w.d.orderDao().ambilPaymentById(w.paymentId)!!.dikembalikanPada)
        val tunaiPay = w.d.orderDao().ambilPayment(w.orderId).first { it.metode == MetodeBayar.CASH }
        assertNull("pembayaran tunai yang sah tidak ikut dikembalikan", tunaiPay.dikembalikanPada)
        assertTrue(w.d.shiftDao().penjualanPerMetodeShift(shiftId).none { it.metode == MetodeBayar.QRIS && it.total > 0 })
        assertEquals(0L, w.repo.payment.sisaBayar(w.orderId))
    }

    @Test
    fun m08DuaQrisDibayarUntukOrderYangSamaYangKeduaGanda() = runBlocking {
        val w = siapkan()
        val kedua = w.repo.payment.buatPaymentQris(
            w.orderId, "kasir-1", 50_000, "PP-uji-2", "qr-2", System.currentTimeMillis() + 15 * 60_000L, PenyediaGateway.MIDTRANS,
        )!!
        assertTrue(w.repo.payment.terapkanHasilGateway(w.paymentId, StatusGateway.SUCCESS, 50_000L, "kasir-1", false))
        assertEquals(StatusOrder.PAID, w.d.orderDao().ambilOrder(w.orderId)!!.status)
        assertFalse(w.repo.payment.terapkanHasilGateway(kedua.id, StatusGateway.SUCCESS, 50_000L, "kasir-1", false))
        assertEquals(AlasanTinjauBayar.PEMBAYARAN_GANDA, w.d.orderDao().ambilOrder(w.orderId)!!.alasanTinjauBayar)
    }

    @Test
    fun m07BatalSaatGatewayMasihPendingPaymentTetapPendingLaluTerlambatTertangkap() = runBlocking {
        val w = siapkan()
        val batal = w.verifier.batalkanDanCekUlang(w.paymentId, FakePaymentGateway(ArrayDeque(listOf("pending"))), "kasir-1", false)
        assertEquals(StatusGateway.PENDING, batal.statusAkhir)
        assertEquals(StatusBayar.PENDING, w.d.orderDao().ambilPaymentById(w.paymentId)!!.status)
        // Worker masih memeriksa dan menangkap pembayaran terlambat.
        assertTrue(w.d.orderDao().daftarPaymentPendingGateway().any { it.id == w.paymentId })
        assertEquals(StatusGateway.SUCCESS, w.verifier.cekSekali(w.paymentId, gatewaySukses(), "kasir-1", false))
        assertEquals(StatusOrder.PAID, w.d.orderDao().ambilOrder(w.orderId)!!.status)
    }

    @Test
    fun m07KedaluwarsaMenurutJamPerangkatTidakMenghapusPembayaran() = runBlocking {
        val w = siapkan()
        val jam = JamPalsu(System.currentTimeMillis())
        val verifier = PaymentVerifier(RoomPortKasir(w.d), w.repo.payment, jam = jam, penunda = { jam.maju(it) })
        val gateway = FakePaymentGateway(ArrayDeque(listOf("pending")))
        gateway.onCek = { jam.maju(60_000L) }
        assertEquals(StatusGateway.EXPIRED, verifier.verifikasi(w.paymentId, gateway, "kasir-1", false).statusAkhir)
        assertEquals(StatusBayar.PENDING, w.d.orderDao().ambilPaymentById(w.paymentId)!!.status)
    }

    @Test
    fun m07GatewayMenyatakanExpiredTetapDicatatExpired() = runBlocking {
        val w = siapkan()
        w.verifier.verifikasi(w.paymentId, FakePaymentGateway(ArrayDeque(listOf("expire"))), "kasir-1", false)
        assertEquals(StatusBayar.EXPIRED, w.d.orderDao().ambilPaymentById(w.paymentId)!!.status)
    }

    @Test
    fun l13GalatJaringanTerusBerhentiSetelahKedaluwarsa() = runBlocking {
        val w = siapkan()
        val jam = JamPalsu(System.currentTimeMillis())
        var tidur = 0
        val verifier = PaymentVerifier(RoomPortKasir(w.d), w.repo.payment, jam = jam, penunda = {
            jam.maju(it)
            tidur++
            if (tidur > 500) throw AssertionError("polling tidak berhenti")
        })
        val hasil = verifier.verifikasi(w.paymentId, FakePaymentGateway(ArrayDeque(List(1_000) { "GALAT" })), "kasir-1", false)
        assertEquals(StatusGateway.PENDING, hasil.statusAkhir)
        assertTrue("jumlah jeda: $tidur", tidur in 1..60)
        assertEquals(StatusBayar.PENDING, w.d.orderDao().ambilPaymentById(w.paymentId)!!.status)
    }

    @Test
    fun l11RekonsiliasiMemanggilGatewayDiLuarTransaksiDanTetapBerhasil() = runBlocking {
        val w = siapkan()
        val manual = Payment(
            id = "pay-manual", outletId = o, orderId = w.orderId, metode = MetodeBayar.QRIS, jumlah = 50_000,
            status = StatusBayar.SUCCESS, verifikasi = Verifikasi.MANUAL, gatewayOrderId = "PP-uji-manual",
            createdAt = 3L, updatedAt = 3L,
        )
        w.d.orderDao().upsertPayment(manual)
        var dalamTransaksi: Boolean? = null
        val gateway = gatewaySukses()
        gateway.onCek = { dalamTransaksi = w.d.inTransaction() }
        assertTrue(w.repo.payment.rekonsiliasiManual("pay-manual", gateway))
        assertEquals(false, dalamTransaksi)
        assertEquals(Verifikasi.GATEWAY, w.d.orderDao().ambilPaymentById("pay-manual")!!.verifikasi)
    }
}
