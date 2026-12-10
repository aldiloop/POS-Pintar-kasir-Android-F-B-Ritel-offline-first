package com.pospintar.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pospintar.app.Repositori
import com.pospintar.app.data.repository.HasilCheckout
import com.pospintar.app.data.repository.HasilShift
import com.pospintar.app.data.repository.HasilVoidRetur
import com.pospintar.app.data.repository.TokoRepository
import com.pospintar.app.util.HitungPiutang
import com.pospintar.app.util.KredensialStore
import com.pospintar.app.util.LayananKodePemulihan
import com.pospintar.app.util.LayananPin
import com.pospintar.app.util.Pbkdf2PinHasher
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regresi C1 di Room: void transaksi tunai mengurangi kas seharusnya shift pelaku void
 * (CashMovement OUT ber-refId lewat ShiftDao.returShift), dan penjualan per metode shift tidak
 * lagi memuat transaksi VOID. Regresi C2: uang kembali retur non-tunai tidak mengurangi kas laci
 * tetapi tetap masuk laporan retur. Data sintetis, database uji terpisah dari aplikasi.
 */
@RunWith(AndroidJUnit4::class)
class KasShiftVoidReturTest {
    private val namaDb = "uji-kas-void.db"
    private var db: AppDatabase? = null
    private var fileSetelan: File? = null
    private val o = "o-uji"

    @After
    fun tutup() {
        db?.close()
        UjiAkunSintetis.hapusDb(namaDb)
        fileSetelan?.delete()
    }

    private suspend fun siapkan(): Pair<Repositori, AppDatabase> {
        val d = UjiAkunSintetis.bukaDb(namaDb).also { db = it }
        val f = File(UjiAkunSintetis.konteks().cacheDir, "uji-kas-${System.nanoTime()}.preferences_pb").also { fileSetelan = it }
        val setelan = SettingsStore(PreferenceDataStoreFactory.create(produceFile = { f }))
        val kred = KredensialStore(SecureStoreMemori())
        val hasher = Pbkdf2PinHasher(iterasi = 100_000)
        val repo = Repositori(
            d, setelan, SecureStoreMemori(), hasher, kred, LayananPin(kred, hasher), LayananKodePemulihan(kred, hasher),
            sesiPelaku = { null },
        )
        d.outletDao().insert(Outlet(id = o, nama = "Toko Uji", kodeStruk = "UJI", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L))
        d.userDao().upsert(UjiAkunSintetis.user("kasir-1", Peran.CASHIER, outletId = o))
        d.userDao().upsert(UjiAkunSintetis.user("mgr-1", Peran.MANAGER, outletId = o))
        d.produkDao().upsertKategori(Category(id = "k1", outletId = o, nama = "Umum", createdAt = 1L, updatedAt = 1L))
        d.produkDao().upsert(Product(id = "p1", outletId = o, categoryId = "k1", nama = "Barang Uji", hargaJual = 50_000, stokAwal = 10, stok = 10, createdAt = 1L, updatedAt = 1L))
        return repo to d
    }

    private suspend fun bill(d: AppDatabase, id: String) {
        d.orderDao().upsertOrder(Order(id = id, outletId = o, kasirId = "kasir-1", status = StatusOrder.OPEN, subtotal = 50_000, total = 50_000, createdAt = 2L, updatedAt = 2L))
        d.orderDao().upsertItem(OrderItem(id = "it-$id", outletId = o, orderId = id, productId = "p1", namaSnapshot = "Barang Uji", hargaSnapshot = 50_000, hppSnapshot = 0, qty = 1, createdAt = 2L, updatedAt = 2L))
    }

    @Test
    fun c1VoidDiShiftYangSamaKasSeharusnyaKembaliKeModal() = runBlocking {
        val (repo, d) = siapkan()
        assertEquals(HasilShift.Berhasil, repo.shift.bukaShift(o, "kasir-1", 100_000))
        val shift = repo.shift.shiftTerbuka(o, "kasir-1")!!
        bill(d, "A")
        assertTrue(repo.kasir.checkout.bayarTunai("A", "kasir-1", 100_000, false) is HasilCheckout.Berhasil)
        assertEquals(150_000L, repo.shift.hitungKasSeharusnya(shift.id))

        assertEquals(HasilVoidRetur.Berhasil, repo.kasir.checkout.void("A", "kasir-1", "mgr-1", "salah input"))

        assertEquals(100_000L, repo.shift.hitungKasSeharusnya(shift.id))
        val ringkasan = repo.shift.ringkasanShift(shift.id)!!
        assertEquals(50_000L, ringkasan.retur)
        assertEquals(0, ringkasan.jumlahTransaksi)
        assertTrue(ringkasan.penjualanPerMetode.none { it.total != 0L })
        assertTrue(d.orderDao().ambilPayment("A").all { it.dikembalikanPada == null })
    }

    @Test
    fun c1VoidDiShiftBerikutnyaMengurangiShiftPelaku() = runBlocking {
        val (repo, d) = siapkan()
        assertEquals(HasilShift.Berhasil, repo.shift.bukaShift(o, "kasir-1", 0))
        val lama = repo.shift.shiftTerbuka(o, "kasir-1")!!
        bill(d, "A")
        assertTrue(repo.kasir.checkout.bayarTunai("A", "kasir-1", 50_000, false) is HasilCheckout.Berhasil)
        assertEquals(HasilShift.Berhasil, repo.shift.tutupShift(lama.id, 50_000))

        assertEquals(HasilVoidRetur.TanpaShift, repo.kasir.checkout.void("A", "mgr-1", null, "dibatalkan"))
        assertEquals(StatusOrder.PAID, d.orderDao().ambilOrder("A")!!.status)

        assertEquals(HasilShift.Berhasil, repo.shift.bukaShift(o, "mgr-1", 200_000))
        val baru = repo.shift.shiftTerbuka(o, "mgr-1")!!
        assertEquals(HasilVoidRetur.Berhasil, repo.kasir.checkout.void("A", "mgr-1", null, "dibatalkan"))

        assertEquals(150_000L, repo.shift.hitungKasSeharusnya(baru.id))
        // Shift penerima uang tetap 50.000 (uang memang masuk di shift itu).
        assertEquals(50_000L, repo.shift.hitungKasSeharusnya(lama.id))
    }

    @Test
    fun c2ReturQrisTidakMengurangiKasLaciTetapiTetapMasukLaporanRetur() = runBlocking {
        val (repo, d) = siapkan()
        d.userDao().upsert(UjiAkunSintetis.user("own-1", Peran.OWNER, outletId = o))
        assertEquals(HasilShift.Berhasil, repo.shift.bukaShift(o, "kasir-1", 100_000))
        val shift = repo.shift.shiftTerbuka(o, "kasir-1")!!
        d.orderDao().upsertOrder(
            Order(
                id = "Q", outletId = o, kasirId = "kasir-1", shiftId = shift.id, status = StatusOrder.PAID, nomorStruk = "UJI-Q",
                subtotal = 50_000, total = 50_000, dibayarPada = 3L, createdAt = 2L, updatedAt = 3L,
            )
        )
        d.orderDao().upsertItem(OrderItem(id = "it-Q", outletId = o, orderId = "Q", productId = "p1", namaSnapshot = "Barang Uji", hargaSnapshot = 50_000, hppSnapshot = 0, qty = 1, createdAt = 2L, updatedAt = 2L))
        d.orderDao().upsertPayment(
            Payment(
                id = "pay-Q", outletId = o, orderId = "Q", metode = MetodeBayar.QRIS, jumlah = 50_000, status = StatusBayar.SUCCESS,
                verifikasi = Verifikasi.MANUAL, createdAt = 3L, updatedAt = 3L,
            )
        )
        val kasAwal = repo.shift.hitungKasSeharusnya(shift.id)
        assertEquals(100_000L, kasAwal)

        // Pemilik tanpa shift terbuka: bagian tunai 0, jadi tidak butuh shift.
        val h = repo.kasir.checkout.retur("Q", "own-1", null, mapOf("it-Q" to 1), "barang rusak")

        assertEquals(HasilVoidRetur.BerhasilRetur(50_000, 0), h)
        assertEquals(kasAwal, repo.shift.hitungKasSeharusnya(shift.id))
        assertEquals(0L, repo.shift.ringkasanShift(shift.id)!!.retur)
        // Laporan retur (R22) dan arus kas (R23) tetap memuat seluruh uang kembali.
        assertEquals(50_000L, d.laporanDao().totalRetur(o, 0L, Long.MAX_VALUE))
        assertEquals(50_000L, repo.laporan.arusKas(o, 0L, Long.MAX_VALUE).totalKeluar)
    }

    private suspend fun piutang(d: AppDatabase): Piutang {
        val p = Piutang(
            id = "pt-1", outletId = o, customerId = "c-1", orderId = "K", nomorStruk = "UJI-K",
            totalTagihan = 50_000, sisaHutang = 50_000, jatuhTempo = null, dibuatOleh = "kasir-1", createdAt = 2L, updatedAt = 2L,
        )
        d.tokoDao().upsertPiutang(p)
        return p
    }

    private fun jumlahKas(d: AppDatabase): Int =
        d.query("SELECT COUNT(*) FROM cash_movements", null).use { it.moveToFirst(); it.getInt(0) }

    @Test
    fun c4CicilanTunaiTanpaShiftDitolakTanpaPerubahanData() = runBlocking {
        val (_, d) = siapkan()
        val toko = TokoRepository(d)
        piutang(d)

        val h = toko.cicil("pt-1", 20_000, tunai = true, catatan = null, userId = "kasir-1")

        assertEquals(HitungPiutang.HasilCicilan.TanpaShift, h)
        assertEquals(50_000L, d.tokoDao().ambilPiutang("pt-1")!!.sisaHutang)
        assertEquals(0, d.tokoDao().jumlahCicilan("pt-1"))
        assertEquals(0, jumlahKas(d))
    }

    @Test
    fun c4CicilanTunaiDenganShiftMasukKasLaciDanNonTunaiTanpaShiftTetapBisa() = runBlocking {
        val (repo, d) = siapkan()
        val toko = TokoRepository(d)
        piutang(d)
        // Non-tunai tanpa shift: tetap diterima, tidak menyentuh kas laci.
        assertEquals(HitungPiutang.HasilCicilan.Berhasil(40_000, false), toko.cicil("pt-1", 10_000, false, "Transfer", "kasir-1"))
        assertEquals(0, jumlahKas(d))

        assertEquals(HasilShift.Berhasil, repo.shift.bukaShift(o, "kasir-1", 100_000))
        val shift = repo.shift.shiftTerbuka(o, "kasir-1")!!
        assertEquals(HitungPiutang.HasilCicilan.Berhasil(20_000, false), toko.cicil("pt-1", 20_000, true, null, "kasir-1"))
        assertEquals(120_000L, repo.shift.hitungKasSeharusnya(shift.id))
        assertEquals(2, d.tokoDao().jumlahCicilan("pt-1"))
    }

    /** Order PAID [id] satu item, dibayar [bayar] (metode, jumlah). */
    private suspend fun orderLunas(d: AppDatabase, id: String, subtotal: Long, pajak: Long, vararg bayar: Pair<MetodeBayar, Long>) {
        d.orderDao().upsertOrder(
            Order(
                id = id, outletId = o, kasirId = "kasir-1", status = StatusOrder.PAID, nomorStruk = "UJI-$id",
                subtotal = subtotal, pajak = pajak, total = subtotal + pajak, dibayarPada = 3L, createdAt = 2L, updatedAt = 3L,
            )
        )
        d.orderDao().upsertItem(OrderItem(id = "it-$id", outletId = o, orderId = id, productId = "p1", namaSnapshot = "Barang Uji", hargaSnapshot = subtotal, hppSnapshot = 0, qty = 1, createdAt = 2L, updatedAt = 2L))
        bayar.forEachIndexed { i, (metode, jumlah) ->
            d.orderDao().upsertPayment(
                Payment(
                    id = "pay-$id-$i", outletId = o, orderId = id, metode = metode, jumlah = jumlah, status = StatusBayar.SUCCESS,
                    verifikasi = if (metode == MetodeBayar.CASH) Verifikasi.TUNAI else Verifikasi.MANUAL, createdAt = 3L, updatedAt = 3L,
                )
            )
        }
    }

    @Test
    fun c2ReturKasbonLunasCicilanTunaiMengurangiKasLaci() = runBlocking {
        val (repo, d) = siapkan()
        d.userDao().upsert(UjiAkunSintetis.user("own-1", Peran.OWNER, outletId = o))
        assertEquals(HasilShift.Berhasil, repo.shift.bukaShift(o, "own-1", 100_000))
        val shift = repo.shift.shiftTerbuka(o, "own-1")!!
        // Order 50.000 = QRIS 20.000 + kasbon 30.000 yang lalu dilunasi tunai.
        orderLunas(d, "K", 50_000, 0, MetodeBayar.QRIS to 20_000L)
        d.tokoDao().upsertPiutang(
            Piutang(
                id = "pt-K", outletId = o, customerId = "c-1", orderId = "K", nomorStruk = "UJI-K",
                totalTagihan = 30_000, sisaHutang = 30_000, jatuhTempo = null, dibuatOleh = "kasir-1", createdAt = 2L, updatedAt = 2L,
            )
        )
        assertEquals(HitungPiutang.HasilCicilan.Berhasil(0, true), TokoRepository(d).cicil("pt-K", 30_000, true, null, "own-1"))
        assertEquals(130_000L, repo.shift.hitungKasSeharusnya(shift.id))

        val h = repo.kasir.checkout.retur("K", "own-1", null, mapOf("it-K" to 1), "barang rusak")

        assertEquals(HasilVoidRetur.BerhasilRetur(50_000, 30_000), h)
        assertEquals(100_000L, repo.shift.hitungKasSeharusnya(shift.id))
        assertEquals(50_000L, d.laporanDao().totalRetur(o, 0L, Long.MAX_VALUE))
    }

    @Test
    fun c2PajakReturCampuranDibulatkanSekaliPerRetur() = runBlocking {
        val (repo, d) = siapkan()
        d.userDao().upsert(UjiAkunSintetis.user("own-1", Peran.OWNER, outletId = o))
        assertEquals(HasilShift.Berhasil, repo.shift.bukaShift(o, "own-1", 0))
        // Total 100 (subtotal 89 + pajak 11), dibayar tunai 50 + QRIS 50.
        orderLunas(d, "P", 89, 11, MetodeBayar.CASH to 50L, MetodeBayar.QRIS to 50L)

        assertEquals(HasilVoidRetur.BerhasilRetur(100, 50), repo.kasir.checkout.retur("P", "own-1", null, mapOf("it-P" to 1), "rusak"))

        // Dua baris kas (50 + 50); per baris 5 + 5 = 10, sekali per retur = 11.
        assertEquals(11L, d.laporanDao().pajakRetur(o, 0L, Long.MAX_VALUE))
        assertEquals(0L, d.laporanDao().serviceRetur(o, 0L, Long.MAX_VALUE))
    }
}
