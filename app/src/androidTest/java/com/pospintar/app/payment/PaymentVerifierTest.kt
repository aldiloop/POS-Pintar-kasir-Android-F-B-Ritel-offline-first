package com.pospintar.app.payment

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.Category
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.repository.CheckoutUseCase
import com.pospintar.app.data.repository.PaymentUseCase
import com.pospintar.app.data.repository.RoomPortKasir
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Uji vektor verifikasi gateway V1–V8 + V16 (T13A.11, R39-AC13) dengan database Room file
 * sungguhan, FakePaymentGateway, dan JamPalsu (tanpa menunggu waktu nyata — penunda = {}).
 *
 * Tagihan uji: 1× Nasi Goreng Rp15.000 + 2× Es Teh Rp5.000 = Rp25.000.
 */
@RunWith(AndroidJUnit4::class)
class PaymentVerifierTest {

    private lateinit var db: AppDatabase
    private lateinit var paymentUseCase: PaymentUseCase
    private lateinit var verifier: PaymentVerifier
    private lateinit var jam: JamPalsu

    private fun bukaDb(): AppDatabase {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return Room.databaseBuilder(context, AppDatabase::class.java, "uji-verifier.db")
            .openHelperFactory(SupportOpenHelperFactory("uji-ver".toByteArray()))
            .build()
    }

    @Before
    fun siapkan() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-verifier.db").delete()
        db = bukaDb()
        jam = JamPalsu(1_700_000_000_000L)
        db.outletDao().upsert(Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsertKategori(Category(id = "k1", outletId = "o1", nama = "Menu", createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p1", outletId = "o1", categoryId = "k1", nama = "Nasi Goreng", hargaJual = 15_000, stokAwal = 100, stok = 100, tipe = TipeProduk.MENU, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p2", outletId = "o1", categoryId = "k1", nama = "Es Teh", hargaJual = 5_000, stokAwal = 100, stok = 100, tipe = TipeProduk.MENU, createdAt = 1L, updatedAt = 1L))
        db.userDao().upsert(User(id = "kasir-1", outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L))
        val port = RoomPortKasir(db)
        paymentUseCase = PaymentUseCase(port, CheckoutUseCase(port, jam = jam), jam = jam)
        verifier = PaymentVerifier(port, paymentUseCase, jam = jam, penunda = {})
    }

    @After
    fun tutup() {
        db.close()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-verifier.db").delete()
        File(context.getDatabasePath("uji-verifier.db").path + "-wal").delete()
        File(context.getDatabasePath("uji-verifier.db").path + "-shm").delete()
    }

    /** Buat Order OPEN Rp25.000 + Payment QRIS PENDING (kedaluwarsa 15 menit dari jam palsu). */
    private suspend fun buatTagihanQris(): String {
        val order = Order(
            id = "ord-1", outletId = "o1", kasirId = "kasir-1", status = StatusOrder.OPEN,
            subtotal = 25_000, total = 25_000, createdAt = jam.sekarang(), updatedAt = jam.sekarang(),
        )
        db.orderDao().upsertOrder(order)
        db.orderDao().upsertItem(OrderItem(id = "it-1", outletId = "o1", orderId = "ord-1", productId = "p1", namaSnapshot = "Nasi Goreng", hargaSnapshot = 15_000, hppSnapshot = 8_000, qty = 1, createdAt = jam.sekarang(), updatedAt = jam.sekarang()))
        db.orderDao().upsertItem(OrderItem(id = "it-2", outletId = "o1", orderId = "ord-1", productId = "p2", namaSnapshot = "Es Teh", hargaSnapshot = 5_000, hppSnapshot = 2_000, qty = 2, createdAt = jam.sekarang(), updatedAt = jam.sekarang()))
        val payment = paymentUseCase.buatPaymentQris(
            "ord-1", "kasir-1", 25_000, "PP-ord-1-1", "000201010212QR-PALSU",
            jam.sekarang() + 15 * 60_000L, com.pospintar.app.data.PenyediaGateway.MIDTRANS,
        )!!
        return payment.id
    }

    @Test
    fun v1SuksesSetelahPendingTigaKali() = runBlocking {
        val paymentId = buatTagihanQris()
        val gateway = FakePaymentGateway(ArrayDeque(listOf("pending", "pending", "pending", "settlement")), jumlahBerikutnya = 25_000L)
        val hasil = verifier.verifikasi(paymentId, gateway, "kasir-1", false)
        assertEquals(StatusGateway.SUCCESS, hasil.statusAkhir)
        assertTrue(hasil.lunas)
        val payment = db.orderDao().ambilPaymentById(paymentId)!!
        assertEquals(StatusBayar.SUCCESS, payment.status)
        assertEquals(Verifikasi.GATEWAY, payment.verifikasi)
        assertEquals(StatusOrder.PAID, db.orderDao().ambilOrder("ord-1")!!.status)
        assertFalse(db.orderDao().ambilOrder("ord-1")!!.perluCekMutasi)
    }

    @Test
    fun v2GagalOrderTetapTerbukaDanQrBaruBisaDibuat() = runBlocking {
        val paymentId = buatTagihanQris()
        val gateway = FakePaymentGateway(ArrayDeque(listOf("pending", "deny")))
        val hasil = verifier.verifikasi(paymentId, gateway, "kasir-1", false)
        assertEquals(StatusGateway.FAILED, hasil.statusAkhir)
        assertFalse(hasil.lunas)
        assertEquals(StatusBayar.FAILED, db.orderDao().ambilPaymentById(paymentId)!!.status)
        assertEquals(StatusOrder.OPEN, db.orderDao().ambilOrder("ord-1")!!.status)
        // QR baru bisa dibuat untuk order yang sama.
        val paymentBaru = paymentUseCase.buatPaymentQris(
            "ord-1", "kasir-1", 25_000, "PP-ord-1-2", "000201010212QR-PALSU",
            jam.sekarang() + 15 * 60_000L, com.pospintar.app.data.PenyediaGateway.MIDTRANS,
        )
        assertTrue(paymentBaru != null)
    }

    @Test
    fun v3KedaluwarsaSetelah15Menit() = runBlocking {
        val paymentId = buatTagihanQris()
        val gateway = FakePaymentGateway(ArrayDeque(listOf("pending")))
        gateway.onCek = { jam.maju(60_000L) } // setiap cek, jam maju 1 menit
        val hasil = verifier.verifikasi(paymentId, gateway, "kasir-1", false)
        assertEquals(StatusGateway.EXPIRED, hasil.statusAkhir)
        assertFalse(hasil.lunas)
        // M-07: gateway belum menyatakan kedaluwarsa → Payment tetap PENDING (worker masih mengecek).
        assertEquals(StatusBayar.PENDING, db.orderDao().ambilPaymentById(paymentId)!!.status)
        assertEquals(StatusOrder.OPEN, db.orderDao().ambilOrder("ord-1")!!.status)
    }

    @Test
    fun v4DibayarDiDetikTerakhir() = runBlocking {
        val paymentId = buatTagihanQris()
        // 14 cek PENDING (jam maju 1 menit tiap cek), cek ke-15 SUCCESS tepat sebelum kedaluwarsa.
        val urutan = ArrayDeque<Any>(List(14) { "pending" } + "settlement")
        val gateway = FakePaymentGateway(urutan, jumlahBerikutnya = 25_000L)
        gateway.onCek = { jam.maju(60_000L) }
        val hasil = verifier.verifikasi(paymentId, gateway, "kasir-1", false)
        assertEquals(StatusGateway.SUCCESS, hasil.statusAkhir)
        assertTrue(hasil.lunas)
        assertEquals(StatusOrder.PAID, db.orderDao().ambilOrder("ord-1")!!.status)
    }

    @Test
    fun v5NominalTidakCocokTidakLunas() = runBlocking {
        val paymentId = buatTagihanQris()
        val gateway = FakePaymentGateway(ArrayDeque(listOf("settlement")), jumlahBerikutnya = 20_000L)
        val hasil = verifier.verifikasi(paymentId, gateway, "kasir-1", false)
        assertTrue(hasil.nominalTidakCocok)
        assertFalse(hasil.lunas)
        assertEquals(StatusBayar.PENDING, db.orderDao().ambilPaymentById(paymentId)!!.status)
        assertEquals(StatusOrder.OPEN, db.orderDao().ambilOrder("ord-1")!!.status)
        val audit = db.auditDao().daftarAudit("o1")
        assertTrue(audit.any { it.aksi == com.pospintar.app.data.AksiAudit.NOMINAL_TIDAK_COCOK })
    }

    @Test
    fun v6StatusTakDikenalTetapPending() = runBlocking {
        val paymentId = buatTagihanQris()
        val gateway = FakePaymentGateway(ArrayDeque(listOf("unknown", "settlement")), jumlahBerikutnya = 25_000L)
        val hasil = verifier.verifikasi(paymentId, gateway, "kasir-1", false)
        assertEquals(StatusGateway.SUCCESS, hasil.statusAkhir)
        assertTrue(hasil.lunas)
    }

    @Test
    fun v7GalatJaringanDuaKaliLaluSukses() = runBlocking {
        val paymentId = buatTagihanQris()
        val gateway = FakePaymentGateway(ArrayDeque(listOf("GALAT", "GALAT", "settlement")), jumlahBerikutnya = 25_000L)
        val hasil = verifier.verifikasi(paymentId, gateway, "kasir-1", false)
        assertEquals(StatusGateway.SUCCESS, hasil.statusAkhir)
        assertTrue(hasil.lunas)
        assertEquals(StatusOrder.PAID, db.orderDao().ambilOrder("ord-1")!!.status)
    }

    @Test
    fun v8BatalTapiTernyataSudahDibayar() = runBlocking {
        val paymentId = buatTagihanQris()
        val gateway = FakePaymentGateway(ArrayDeque(listOf("settlement")), jumlahBerikutnya = 25_000L)
        val hasil = verifier.batalkanDanCekUlang(paymentId, gateway, "kasir-1", false)
        assertEquals(1, gateway.batalkanDipanggil)
        assertEquals(StatusGateway.SUCCESS, hasil.statusAkhir)
        assertTrue(hasil.lunas)
        assertEquals(StatusOrder.PAID, db.orderDao().ambilOrder("ord-1")!!.status)
    }

    @Test
    fun v16RekonsiliasiManualJadiGateway() = runBlocking {
        val paymentId = buatTagihanQris()
        // Manual dengan gatewayOrderId (mis. QRIS statis yang ternyata tercatat di gateway).
        val payment = db.orderDao().ambilPaymentById(paymentId)!!
        val manual = payment.copy(
            status = StatusBayar.SUCCESS, verifikasi = Verifikasi.MANUAL,
            gatewayOrderId = "PP-ord-1-1", referensi = "REF1234",
            empatDigitTerakhir = "1234", alasanManual = "QRIS statis",
        )
        db.orderDao().upsertPayment(manual)
        val order = db.orderDao().ambilOrder("ord-1")!!.copy(perluCekMutasi = true)
        db.orderDao().upsertOrder(order)
        val gateway = FakePaymentGateway(ArrayDeque(listOf("settlement")), jumlahBerikutnya = 25_000L)
        val ok = paymentUseCase.rekonsiliasiManual(paymentId, gateway)
        assertTrue(ok)
        val sesudah = db.orderDao().ambilPaymentById(paymentId)!!
        assertEquals(Verifikasi.GATEWAY, sesudah.verifikasi)
        assertFalse(db.orderDao().ambilOrder("ord-1")!!.perluCekMutasi)
    }
}
