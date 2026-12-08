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
import com.pospintar.app.data.repository.HasilBayarSebagian
import com.pospintar.app.data.repository.HasilManual
import com.pospintar.app.data.repository.ManualInput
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
 * Uji konfirmasi manual V9–V15 (T13A.11, R39-AC13) + pembayaran campuran tunai (T13.2)
 * dengan database Room file sungguhan.
 */
@RunWith(AndroidJUnit4::class)
class PaymentUseCaseTest {

    private lateinit var db: AppDatabase
    private lateinit var paymentUseCase: PaymentUseCase
    private lateinit var jam: JamPalsu
    private var nomorOrder = 0

    private fun bukaDb(): AppDatabase {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return Room.databaseBuilder(context, AppDatabase::class.java, "uji-payment-usecase.db")
            .openHelperFactory(SupportOpenHelperFactory("uji-pu".toByteArray()))
            .build()
    }

    @Before
    fun siapkan() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-payment-usecase.db").delete()
        db = bukaDb()
        jam = JamPalsu(1_700_000_000_000L)
        db.outletDao().upsert(Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsertKategori(Category(id = "k1", outletId = "o1", nama = "Umum", createdAt = 1L, updatedAt = 1L))
        db.produkDao().upsert(Product(id = "p1", outletId = "o1", categoryId = "k1", nama = "Barang", hargaJual = 25_000, stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L))
        db.userDao().upsert(User(id = "kasir-1", outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L))
        db.userDao().upsert(User(id = "mgr-1", outletId = "o1", nama = "Manager", peran = Peran.MANAGER, createdAt = 1L, updatedAt = 1L))
        db.userDao().upsert(User(id = "owner-1", outletId = "o1", nama = "Owner", peran = Peran.OWNER, createdAt = 1L, updatedAt = 1L))
        val port = RoomPortKasir(db)
        paymentUseCase = PaymentUseCase(port, CheckoutUseCase(port, jam = jam), jam = jam)
    }

    @After
    fun tutup() {
        db.close()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getDatabasePath("uji-payment-usecase.db").delete()
        File(context.getDatabasePath("uji-payment-usecase.db").path + "-wal").delete()
        File(context.getDatabasePath("uji-payment-usecase.db").path + "-shm").delete()
    }

    /** Buat Order OPEN dengan total [total] (1 item produk p1, harga diubah sesuai total). */
    private suspend fun buatOrder(total: Long): String {
        nomorOrder++
        val id = "ord-$nomorOrder"
        db.orderDao().upsertOrder(
            Order(id = id, outletId = "o1", kasirId = "kasir-1", status = StatusOrder.OPEN, subtotal = total, total = total, createdAt = jam.sekarang(), updatedAt = jam.sekarang()),
        )
        db.orderDao().upsertItem(
            OrderItem(id = "it-$nomorOrder", outletId = "o1", orderId = id, productId = "p1", namaSnapshot = "Barang", hargaSnapshot = total, hppSnapshot = total / 2, qty = 1, createdAt = jam.sekarang(), updatedAt = jam.sekarang()),
        )
        return id
    }

    private fun inputLengkap() = ManualInput("REF1234", "1234", "Kartu EDC", null)

    private suspend fun manual(
        orderId: String,
        jumlah: Long,
        metode: MetodeBayar = MetodeBayar.CARD,
        input: ManualInput = inputLengkap(),
        penyetujuId: String? = null,
        gatewayTersedia: Boolean = false,
        batas: Long = 500_000L,
        demo: Boolean = false,
    ) = paymentUseCase.konfirmasiManual(
        orderId, "kasir-1", metode, null, jumlah, input, penyetujuId, gatewayTersedia, batas, demo,
    )

    @Test
    fun v9ManualDiBawahBatasLangsungLunas() = runBlocking {
        val orderId = buatOrder(150_000)
        val hasil = manual(orderId, 150_000)
        assertTrue(hasil is HasilManual.Berhasil && hasil.lunas)
        val payment = db.orderDao().ambilPayment(orderId).first()
        assertEquals(StatusBayar.SUCCESS, payment.status)
        assertEquals(Verifikasi.MANUAL, payment.verifikasi)
        assertEquals(StatusOrder.PAID, db.orderDao().ambilOrder(orderId)!!.status)
        assertTrue(db.orderDao().ambilOrder(orderId)!!.perluCekMutasi)
        assertTrue(db.auditDao().daftarAudit("o1").any { it.aksi == com.pospintar.app.data.AksiAudit.KONFIRMASI_MANUAL })
    }

    @Test
    fun v10ManualTanpaFieldWajibDitolak() = runBlocking {
        val orderId = buatOrder(25_000)
        assertEquals(HasilManual.InputTidakLengkap, manual(orderId, 25_000, input = ManualInput("AB", "12", "Kartu EDC", null)))
        assertEquals(HasilManual.InputTidakLengkap, manual(orderId, 25_000, input = ManualInput("REF1234", "1234", "Lainnya", null)))
        assertEquals(HasilManual.InputTidakLengkap, manual(orderId, 25_000, input = ManualInput("REF1234", "1234", "Alasan bebas", null)))
        assertEquals(StatusOrder.OPEN, db.orderDao().ambilOrder(orderId)!!.status)
        assertTrue(db.orderDao().ambilPayment(orderId).isEmpty())
    }

    @Test
    fun v11ManualQrisDitolakBilaGatewayTersedia() = runBlocking {
        val orderId = buatOrder(25_000)
        assertEquals(
            HasilManual.ManualDitolakGatewayTersedia,
            manual(orderId, 25_000, metode = MetodeBayar.QRIS, gatewayTersedia = true),
        )
        assertEquals(StatusOrder.OPEN, db.orderDao().ambilOrder(orderId)!!.status)
    }

    @Test
    fun v12BatasPas500RibuTanpaPin() = runBlocking {
        val orderId = buatOrder(500_000)
        val hasil = manual(orderId, 500_000)
        assertTrue(hasil is HasilManual.Berhasil && hasil.lunas)
    }

    @Test
    fun v13DiAtasBatasButuhPinManager() = runBlocking {
        val orderId = buatOrder(500_001)
        // Tanpa PIN → ditolak.
        assertEquals(HasilManual.ButuhPersetujuanManager, manual(orderId, 500_001))
        // PIN kasir → ditolak.
        assertEquals(HasilManual.ButuhPersetujuanManager, manual(orderId, 500_001, penyetujuId = "kasir-1"))
        // PIN Manager → berhasil.
        val hasil = manual(orderId, 500_001, penyetujuId = "mgr-1")
        assertTrue(hasil is HasilManual.Berhasil && hasil.lunas)
        val payment = db.orderDao().ambilPayment(orderId).first()
        assertEquals("mgr-1", payment.disetujuiOleh)
    }

    @Test
    fun v14DuaManualPinDiPembayaranKedua() = runBlocking {
        val orderId = buatOrder(600_000)
        // Manual pertama 300.000 tanpa PIN → OK (total manual 300.000 ≤ 500.000).
        val pertama = manual(orderId, 300_000)
        assertTrue(pertama is HasilManual.Berhasil && !pertama.lunas)
        // Manual kedua 300.000 tanpa PIN → ditolak (total manual 600.000 > 500.000).
        assertEquals(HasilManual.ButuhPersetujuanManager, manual(orderId, 300_000))
        // Dengan PIN Manager → lunas.
        val kedua = manual(orderId, 300_000, penyetujuId = "mgr-1")
        assertTrue(kedua is HasilManual.Berhasil && kedua.lunas)
        assertEquals(StatusOrder.PAID, db.orderDao().ambilOrder(orderId)!!.status)
    }

    @Test
    fun v15BatasNolSelaluButuhPin() = runBlocking {
        val orderId = buatOrder(10_000)
        assertEquals(HasilManual.ButuhPersetujuanManager, manual(orderId, 10_000, batas = 0L))
        val hasil = manual(orderId, 10_000, batas = 0L, penyetujuId = "owner-1")
        assertTrue(hasil is HasilManual.Berhasil && hasil.lunas)
    }

    @Test
    fun splitTenderTunaiDuaKaliLaluLunasStokSekali() = runBlocking {
        val orderId = buatOrder(25_000)
        val pertama = paymentUseCase.bayarTunaiSebagian(orderId, "kasir-1", 10_000, false)
        assertTrue(pertama is HasilBayarSebagian.Berhasil && !pertama.lunas)
        assertEquals(StatusOrder.OPEN, db.orderDao().ambilOrder(orderId)!!.status)
        assertEquals(15_000L, paymentUseCase.sisaBayar(orderId))
        val kedua = paymentUseCase.bayarTunaiSebagian(orderId, "kasir-1", 15_000, false)
        assertTrue(kedua is HasilBayarSebagian.Berhasil && kedua.lunas)
        assertEquals(StatusOrder.PAID, db.orderDao().ambilOrder(orderId)!!.status)
        // Stok berkurang tepat 1x (saat lunas), bukan 2x.
        assertEquals(99, db.produkDao().ambil("p1")!!.stok)
        assertEquals(2, db.orderDao().ambilPayment(orderId).size)
    }

    @Test
    fun splitTenderCampuranTunaiDanManual() = runBlocking {
        val orderId = buatOrder(100_000)
        val tunai = paymentUseCase.bayarTunaiSebagian(orderId, "kasir-1", 40_000, false)
        assertTrue(tunai is HasilBayarSebagian.Berhasil && !tunai.lunas)
        val manualHasil = manual(orderId, 60_000, metode = MetodeBayar.EWALLET)
        assertTrue(manualHasil is HasilManual.Berhasil && manualHasil.lunas)
        assertEquals(StatusOrder.PAID, db.orderDao().ambilOrder(orderId)!!.status)
    }
}
