package com.pospintar.app.payment

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.Repositori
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
import com.pospintar.app.data.repository.HasilCheckout
import com.pospintar.app.data.repository.HasilKeranjang
import com.pospintar.app.data.repository.RoomPortKasir
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananKodePemulihan
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * SEMENTARA — bukti H-03, M-07, M-08, L-11, L-13 pada kode lama. Diharapkan GAGAL sebelum
 * perbaikan. Data sintetis, gateway palsu, tanpa jaringan. Dihapus setelah bukti tercatat.
 */
@RunWith(AndroidJUnit4::class)
class BuktiH03Test {
    private val namaDb = "uji-bukti-h03.db"
    private var db: AppDatabase? = null
    private var fileSetelan: File? = null
    private val o = "o-uji"

    @After
    fun tutup() {
        db?.close()
        UjiAkunSintetis.hapusDb(namaDb)
        fileSetelan?.delete()
    }

    private class Dunia(val repo: Repositori, val d: AppDatabase, val orderId: String, val paymentId: String)

    private suspend fun siapkan(stok: Int = 10): Dunia {
        val d = UjiAkunSintetis.bukaDb(namaDb).also { db = it }
        val f = File(UjiAkunSintetis.konteks().cacheDir, "uji-h03-${System.nanoTime()}.preferences_pb").also { fileSetelan = it }
        val setelan = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { f }))
        val kred = KredensialStore(SecureStoreMemori())
        val hasher = Pbkdf2PinHasher(iterasi = 100_000)
        val repo = Repositori(
            d, setelan, SecureStoreMemori(), hasher, kred, LayananPin(kred, hasher), LayananKodePemulihan(kred, hasher),
            sesiPelaku = { null },
        )
        d.outletDao().insert(Outlet(id = o, nama = "Toko Uji", kodeStruk = "UJI", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        d.userDao().upsert(UjiAkunSintetis.user("kasir-1", Peran.CASHIER, outletId = o))
        d.produkDao().upsertKategori(Category(id = "k1", outletId = o, nama = "Umum", createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsert(Product(id = "p1", outletId = o, categoryId = "k1", nama = "Barang Uji", hargaJual = 50_000, stokAwal = stok, stok = stok, createdAt = 1L, updatedAt = 1L))
        repo.shift.bukaShift(o, "kasir-1", 0)
        val orderId = (repo.kasir.keranjang.tambahProduk(o, "kasir-1", "p1", false) as HasilKeranjang.Berhasil).orderId
        val payment = repo.payment.buatPaymentQris(
            orderId, "kasir-1", 50_000, "PP-uji-1", "qr-uji", System.currentTimeMillis() + 15 * 60_000L, PenyediaGateway.MIDTRANS,
        )!!
        return Dunia(repo, d, orderId, payment.id)
    }

    /** H-03: uang QRIS masuk tapi stok habis → order tidak boleh tetap jadi keranjang aktif kasir. */
    @Test
    fun h03StokHabisOrderTidakJadiKeranjangAktif() = runBlocking {
        val w = siapkan(stok = 1)
        w.d.produkDao().tambahStok("p1", -1, 2L) // terjual di transaksi lain sebelum QR dibayar
        val gateway = FakePaymentGateway(ArrayDeque(listOf("settlement")), jumlahBerikutnya = 50_000L)
        PaymentVerifier(RoomPortKasir(w.d), w.repo.payment, penunda = {}).verifikasi(w.paymentId, gateway, "kasir-1", false)
        assertEquals(StatusBayar.SUCCESS, w.d.orderDao().ambilPaymentById(w.paymentId)!!.status)
        assertNull("order yang sudah dibayar masih jadi keranjang aktif", w.d.orderDao().keranjangAktif(o, "kasir-1"))
    }

    /** H-03: worker (kasir "sistem", tanpa shift) — kejadian wajib tercatat untuk ditinjau. */
    @Test
    fun h03TanpaShiftTercatatUntukDitinjau() = runBlocking {
        val w = siapkan()
        w.repo.payment.terapkanHasilGateway(w.paymentId, StatusGateway.SUCCESS, 50_000L, "sistem", false)
        assertEquals(StatusOrder.OPEN, w.d.orderDao().ambilOrder(w.orderId)!!.status)
        assertTrue("tidak ada catatan audit", w.d.auditDao().daftarAudit(o).any { it.refId == w.orderId })
    }

    /** M-08: QRIS terlambat SUCCESS setelah order dilunasi tunai → harus tercatat pembayaran ganda. */
    @Test
    fun m08PembayaranGandaTercatat() = runBlocking {
        val w = siapkan()
        val tunai = w.repo.kasir.checkout.bayarTunai(w.orderId, "kasir-1", 50_000, false)
        assertTrue("kontrol: tunai lunas, hasil $tunai", tunai is HasilCheckout.Berhasil)
        w.repo.payment.terapkanHasilGateway(w.paymentId, StatusGateway.SUCCESS, 50_000L, "kasir-1", false)
        assertTrue("pembayaran ganda tidak tercatat", w.d.auditDao().daftarAudit(o).any { it.aksi == "PEMBAYARAN_GANDA" })
    }

    /** M-07: batal QR tapi gateway masih PENDING → payment lokal tetap PENDING (masih bisa dibayar). */
    @Test
    fun m07BatalSaatGatewayMasihPendingTidakMenghapusPembayaran() = runBlocking {
        val w = siapkan()
        val gateway = FakePaymentGateway(ArrayDeque(listOf("pending")))
        PaymentVerifier(RoomPortKasir(w.d), w.repo.payment, penunda = {}).batalkanDanCekUlang(w.paymentId, gateway, "kasir-1", false)
        assertEquals(StatusBayar.PENDING, w.d.orderDao().ambilPaymentById(w.paymentId)!!.status)
    }

    /** L-13: galat jaringan terus-menerus → polling harus berhenti setelah QR kedaluwarsa. */
    @Test
    fun l13PollingBerhentiSaatGalatTerus() = runBlocking {
        val w = siapkan()
        val jam = JamPalsu(System.currentTimeMillis())
        var tidur = 0
        val verifier = PaymentVerifier(RoomPortKasir(w.d), w.repo.payment, jam = jam, penunda = {
            jam.maju(it)
            tidur++
            if (tidur > 500) throw AssertionError("polling tidak berhenti walau QR sudah kedaluwarsa")
        })
        val gateway = FakePaymentGateway(ArrayDeque(List(1_000) { "GALAT" }))
        verifier.verifikasi(w.paymentId, gateway, "kasir-1", false)
        assertTrue(tidur <= 500)
    }

    /** L-11: rekonsiliasi tidak boleh memanggil gateway (jaringan) di dalam transaksi database. */
    @Test
    fun l11CekGatewayDiLuarTransaksiDb() = runBlocking {
        val w = siapkan()
        val manual = Payment(
            id = "pay-manual", outletId = o, orderId = w.orderId, metode = MetodeBayar.QRIS, jumlah = 50_000,
            status = StatusBayar.SUCCESS, verifikasi = Verifikasi.MANUAL, gatewayOrderId = "PP-uji-manual",
            createdAt = 3L, updatedAt = 3L,
        )
        w.d.orderDao().upsertPayment(manual)
        var dalamTransaksi: Boolean? = null
        val gateway = FakePaymentGateway(ArrayDeque(listOf("settlement")), jumlahBerikutnya = 50_000L)
        gateway.onCek = { dalamTransaksi = w.d.inTransaction() }
        w.repo.payment.rekonsiliasiManual("pay-manual", gateway)
        assertFalse("gateway dipanggil di dalam transaksi DB", dalamTransaksi ?: true)
    }
}
