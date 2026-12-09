package com.pospintar.app.payment

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pospintar.app.Repositori
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.Category
import com.pospintar.app.data.Customer
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.SecureStoreMemori
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.UjiAkunSintetis
import com.pospintar.app.data.repository.CheckoutUseCase
import com.pospintar.app.data.repository.HasilKeranjang
import com.pospintar.app.data.repository.PaymentUseCase
import com.pospintar.app.data.repository.RoomPortKasir
import com.pospintar.app.net.HasilHttp
import com.pospintar.app.net.HttpClientNyata
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananKodePemulihan
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * SEMENTARA — bukti H-01 dan H-02 pada kode LAMA. Mengharapkan perilaku benar, jadi pada kode
 * lama harus GAGAL. Dihapus setelah bukti terkumpul. Data sintetis; jaringan hanya ke
 * 127.0.0.1 (port tertutup), tidak menghubungi server mana pun.
 */
@RunWith(AndroidJUnit4::class)
class BuktiH01H02Test {
    private val namaDb = "uji-bukti-h01.db"
    private var db: AppDatabase? = null
    private var fileSetelan: File? = null

    @After
    fun tutup() {
        db?.close()
        UjiAkunSintetis.hapusDb(namaDb)
        fileSetelan?.delete()
    }

    /** H-01: panggilan HTTP dari main thread (seperti viewModelScope) tidak boleh melempar exception. */
    @Test
    fun h01PanggilanHttpDariMainThreadTidakCrash() {
        var galat: Throwable? = null
        var hasil: HasilHttp? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            try {
                hasil = runBlocking { HttpClientNyata(timeoutMs = 2_000).get("https://127.0.0.1:1/uji") }
            } catch (t: Throwable) {
                galat = t
            }
        }
        assertNull("H-01: exception di main thread: $galat", galat)
        assertTrue("hasil: $hasil", hasil is HasilHttp.GalatJaringan || hasil is HasilHttp.WaktuHabis)
    }

    /**
     * H-02: susunan PaymentUseCase yang sama persis dengan VerifikasiWorker.kt:43-46 (kode lama)
     * melunasi order tanpa diskon member, padahal QR ditagih sesudah diskon.
     */
    @Test
    fun h02WorkerMempertahankanDiskonMember() = runBlocking {
        val d = UjiAkunSintetis.bukaDb(namaDb).also { db = it }
        val f = File(UjiAkunSintetis.konteks().cacheDir, "uji-h02-${System.nanoTime()}.preferences_pb").also { fileSetelan = it }
        val setelan = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { f }))
        setelan.setDiskonMemberPersen(10)
        val kred = KredensialStore(SecureStoreMemori())
        val hasher = Pbkdf2PinHasher(iterasi = 100_000)
        val repo = Repositori(
            d, setelan, SecureStoreMemori(), hasher, kred, LayananPin(kred, hasher), LayananKodePemulihan(kred, hasher),
            sesiPelaku = { null },
        )
        val o = "o-uji"
        d.outletDao().insert(Outlet(id = o, nama = "Toko Uji", kodeStruk = "UJI", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        d.userDao().upsert(UjiAkunSintetis.user("kasir-1", Peran.CASHIER, outletId = o))
        d.produkDao().upsertKategori(Category(id = "k1", outletId = o, nama = "Umum", createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsert(Product(id = "p1", outletId = o, categoryId = "k1", nama = "Barang Uji", hargaJual = 100_000, stokAwal = 10, stok = 10, createdAt = 1L, updatedAt = 1L))
        d.pelangganDao().upsert(Customer(id = "c1", outletId = o, nama = "Member Uji", member = true, createdAt = 1L, updatedAt = 1L))
        repo.shift.bukaShift(o, "kasir-1", 0)
        val orderId = (repo.kasir.keranjang.tambahProduk(o, "kasir-1", "p1", false) as HasilKeranjang.Berhasil).orderId
        val ditagih = repo.kasir.keranjang.aturPelanggan(orderId, "c1")!!.total
        assertEquals("kontrol: total keranjang sudah didiskon member", 90_000L, ditagih)
        val payment = repo.payment.buatPaymentQris(orderId, "kasir-1", ditagih, "PP-uji-1", "qr-uji", 0L, PenyediaGateway.MIDTRANS)!!

        val port = RoomPortKasir(d)
        val pakaiWorkerLama = PaymentUseCase(port, CheckoutUseCase(port, kodePerangkat = { null }, bukaShiftOtomatis = { false }))
        assertTrue(pakaiWorkerLama.terapkanHasilGateway(payment.id, StatusGateway.SUCCESS, ditagih, "kasir-1", false))

        val akhir = d.orderDao().ambilOrder(orderId)!!
        assertEquals(StatusOrder.PAID, akhir.status)
        assertEquals("H-02: total lunas harus = yang dibayar pelanggan", ditagih, akhir.total)
        assertEquals("H-02: diskon member hilang", 10_000L, akhir.diskonMember)
    }
}
