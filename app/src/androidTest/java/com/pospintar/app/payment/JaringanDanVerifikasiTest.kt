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
import com.pospintar.app.data.repository.HasilKeranjang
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression H-01 dan H-02 dengan data sintetis. Jaringan hanya ke 127.0.0.1 port tertutup
 * (tidak menghubungi server mana pun). Database dan DataStore uji terpisah dari aplikasi.
 */
@RunWith(AndroidJUnit4::class)
class JaringanDanVerifikasiTest {
    private val namaDb = "uji-h01-h02.db"
    private var db: AppDatabase? = null
    private var fileSetelan: File? = null

    @After
    fun tutup() {
        db?.close()
        UjiAkunSintetis.hapusDb(namaDb)
        fileSetelan?.delete()
    }

    private fun panggilDariMainThread(blok: suspend () -> HasilHttp): Pair<HasilHttp?, Throwable?> {
        var hasil: HasilHttp? = null
        var galat: Throwable? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            try {
                hasil = runBlocking { blok() }
            } catch (t: Throwable) {
                galat = t
            }
        }
        return hasil to galat
    }

    /** H-01: GET dari main thread (seperti viewModelScope) tidak crash, hasilnya galat jaringan biasa. */
    @Test
    fun getDariMainThreadTidakCrash() {
        val (hasil, galat) = panggilDariMainThread { HttpClientNyata(timeoutMs = 2_000).get("https://127.0.0.1:1/uji") }
        assertNull("exception di main thread: $galat", galat)
        assertTrue("hasil: $hasil", hasil is HasilHttp.GalatJaringan || hasil is HasilHttp.WaktuHabis)
    }

    /** H-01: POST (dipakai buat QRIS dan push sync) juga aman dari main thread. */
    @Test
    fun postDariMainThreadTidakCrash() {
        val (hasil, galat) = panggilDariMainThread { HttpClientNyata(timeoutMs = 2_000).post("https://127.0.0.1:1/uji", body = "{}") }
        assertNull("exception di main thread: $galat", galat)
        assertTrue("hasil: $hasil", hasil is HasilHttp.GalatJaringan || hasil is HasilHttp.WaktuHabis)
    }

    private class Dunia(val repo: Repositori, val orderId: String, val ditagih: Long, val paymentId: String)

    private suspend fun siapkanOrderMember(): Dunia {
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
        val payment = repo.payment.buatPaymentQris(orderId, "kasir-1", ditagih, "PP-uji-1", "qr-uji", 0L, PenyediaGateway.MIDTRANS)!!
        return Dunia(repo, orderId, ditagih, payment.id)
    }

    /** H-02: worker memakai PaymentUseCase aplikasi yang sama, bukan susunan baru tanpa promo. */
    @Test
    fun workerMemakaiPaymentUseCaseAplikasi() = runBlocking {
        val w = siapkanOrderMember()
        assertSame(w.repo.payment, VerifikasiWorker.paymentUseCase(w.repo))
    }

    /** H-02: QRIS lunas lewat jalur worker tetap memakai total yang ditagih (diskon member tidak hilang). */
    @Test
    fun lunasLewatJalurWorkerMempertahankanDiskonMember() = runBlocking {
        val w = siapkanOrderMember()
        assertEquals("kontrol: total keranjang sudah didiskon member", 90_000L, w.ditagih)
        val pakai = VerifikasiWorker.paymentUseCase(w.repo)
        assertTrue(pakai.terapkanHasilGateway(w.paymentId, StatusGateway.SUCCESS, w.ditagih, "kasir-1", false))
        val akhir = db!!.orderDao().ambilOrder(w.orderId)!!
        assertEquals(StatusOrder.PAID, akhir.status)
        assertEquals(w.ditagih, akhir.total)
        assertEquals(10_000L, akhir.diskonMember)
        assertEquals(0L, w.repo.payment.sisaBayar(w.orderId))
    }
}
