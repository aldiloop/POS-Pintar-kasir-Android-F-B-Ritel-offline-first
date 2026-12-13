package com.pospintar.app.data.repository

import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StatusVerifikasi
import com.pospintar.app.data.SumberPesanan
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.util.Jam
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Bagian 4: mode self-order. Satu QR aktif per tablet, nomor antrean, kedaluwarsa, transisi
 * status pesanan, stok hanya terpotong saat PAID, konfirmasi kasir atomik.
 */
class SelfOrderUseCaseTest {
    private lateinit var port: PortKasirMemori
    // 13 Des 2026 10.00 UTC.
    private var waktu = 1_797_156_000_000L
    private val jam = Jam { waktu }
    private val kasir = "kasir-1"
    private val owner = "owner-1"
    private val tabletA = "tabA"
    private val tabletB = "tabB"
    private val lima = 5 * 60_000L

    private lateinit var keranjang: KeranjangUseCase
    private lateinit var checkout: CheckoutUseCase
    private lateinit var so: SelfOrderUseCase

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Kedai", kodeStruk = "KDI", mode = ModeUsaha.FNB, createdAt = 1L, updatedAt = 1L)
        port.produk["kopi"] = Product(
            id = "kopi", outletId = "o1", categoryId = "k1", nama = "Kopi", hargaJual = 12_000,
            stokAwal = 10, stok = 10, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[owner] = User(id = owner, outletId = null, nama = "Pemilik", peran = Peran.OWNER, createdAt = 1L, updatedAt = 1L)
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        keranjang = KeranjangUseCase(port, jam)
        checkout = CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC })
        so = SelfOrderUseCase(port, checkout, keranjang, jam, zona = { ZoneOffset.UTC })
    }

    private suspend fun isiKeranjang(tablet: String, qty: Int = 2) {
        assertTrue(keranjang.tambahProduk("o1", SelfOrderUseCase.kasirKiosk(tablet), "kopi", izinkanStokMinus = false, jumlah = qty) is HasilKeranjang.Berhasil)
    }

    private suspend fun pesan(tablet: String = tabletA, prefiks: String = "A"): HasilBuatPesanan =
        so.buatPesanan("o1", tablet, prefiks, lima, izinkanStokMinus = false)

    @Test
    fun a_pesanan_menunggu_bayar_dengan_nomor_antrean_tanpa_potong_stok() = runBlocking {
        isiKeranjang(tabletA)
        val h = pesan() as HasilBuatPesanan.Berhasil
        val o = port.order.getValue(h.order.id)
        assertEquals(StatusOrder.AWAITING_PAYMENT, o.status)
        assertEquals(SumberPesanan.SELF_ORDER, o.sumber)
        assertEquals("A-001", o.nomorAntrean)
        assertEquals(24_000L, o.total)
        assertEquals(waktu + lima, o.kedaluwarsaPada)
        assertEquals(tabletA, o.perangkatSelfOrder)
        assertEquals(10, port.produk.getValue("kopi").stok)
        assertTrue(port.payment.isEmpty())
        // Pesanan + barisnya dikirim sync agar muncul di perangkat kasir.
        assertTrue(port.sync.any { it.entityType == PayloadSync.ORDER && it.entityId == o.id })
        assertTrue(port.sync.any { it.entityType == PayloadSync.ORDER_ITEM })
    }

    @Test
    fun b_satu_qr_aktif_per_tablet() = runBlocking {
        isiKeranjang(tabletA)
        val pertama = (pesan() as HasilBuatPesanan.Berhasil).order
        isiKeranjang(tabletA, 1)
        val kedua = pesan()
        assertTrue(kedua is HasilBuatPesanan.MasihAdaQrAktif)
        assertEquals(pertama.id, (kedua as HasilBuatPesanan.MasihAdaQrAktif).order.id)
        // Tablet lain tetap boleh punya QR aktif sendiri.
        isiKeranjang(tabletB, 1)
        assertTrue(pesan(tabletB, "B") is HasilBuatPesanan.Berhasil)
        // Setelah yang pertama dikonfirmasi, tablet A boleh membuat QR baru.
        assertTrue(so.konfirmasiKasir(pertama.id, kasir, false, 500_000) is HasilKonfirmasiPesanan.Berhasil)
        val ketiga = pesan() as HasilBuatPesanan.Berhasil
        assertEquals("A-002", ketiga.order.nomorAntrean)
    }

    @Test
    fun c_kedaluwarsa_membatalkan_tanpa_potong_stok_dan_membebaskan_tablet() = runBlocking {
        isiKeranjang(tabletA)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        waktu += lima - 1
        assertTrue(so.kedaluwarsakan("o1").isEmpty())
        assertNotNull(so.qrAktif("o1", tabletA))
        waktu += 1
        assertEquals(listOf(o.id), so.kedaluwarsakan("o1"))
        assertEquals(StatusOrder.EXPIRED, port.order.getValue(o.id).status)
        assertNull(so.qrAktif("o1", tabletA))
        assertEquals(10, port.produk.getValue("kopi").stok)
        // Pelanggan tidak bisa lagi menekan "sudah bayar" setelah kedaluwarsa.
        assertFalse(so.pelangganSudahBayar(o.id))
        // Tablet boleh membuat QR baru.
        isiKeranjang(tabletA, 1)
        assertTrue(pesan() is HasilBuatPesanan.Berhasil)
    }

    @Test
    fun d_qr_lewat_waktu_tidak_menghalangi_qr_baru_walau_belum_disapu() = runBlocking {
        isiKeranjang(tabletA)
        pesan()
        waktu += lima
        isiKeranjang(tabletA, 1)
        assertTrue(pesan() is HasilBuatPesanan.Berhasil)
    }

    @Test
    fun e_alur_sudah_bayar_lalu_kasir_konfirmasi_paid_dan_stok_terpotong() = runBlocking {
        isiKeranjang(tabletA)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        assertTrue(so.pelangganSudahBayar(o.id))
        assertEquals(StatusOrder.AWAITING_CASHIER_CONFIRM, port.order.getValue(o.id).status)
        waktu += 30_000

        val h = so.konfirmasiKasir(o.id, kasir, izinkanStokMinus = false, batasManual = 500_000)

        assertTrue(h is HasilKonfirmasiPesanan.Berhasil)
        val lunas = port.order.getValue(o.id)
        assertEquals(StatusOrder.PAID, lunas.status)
        assertEquals(kasir, lunas.kasirId)
        assertEquals("s1", lunas.shiftId)
        assertEquals(StatusVerifikasi.VERIFIED_MANUAL, lunas.statusVerifikasi)
        assertEquals(waktu, lunas.dikonfirmasiPada)
        assertEquals(kasir, lunas.dikonfirmasiOleh)
        assertEquals("A-001", lunas.nomorAntrean)
        assertNotNull(lunas.nomorStruk)
        val p = port.payment.values.single()
        assertEquals(MetodeBayar.QRIS, p.metode)
        assertEquals(Verifikasi.MANUAL, p.verifikasi)
        assertEquals(24_000L, p.jumlah)
        assertEquals(8, port.produk.getValue("kopi").stok)
        // Final: tidak bisa dikonfirmasi dua kali.
        assertEquals(HasilKonfirmasiPesanan.StatusTidakSah, so.konfirmasiKasir(o.id, kasir, false, 500_000))
        assertEquals(1, port.payment.size)
    }

    @Test
    fun f_dibatalkan_tidak_bisa_dikonfirmasi_dan_tidak_potong_stok() = runBlocking {
        isiKeranjang(tabletA)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        assertTrue(so.batalkan(o.id))
        assertEquals(StatusOrder.CANCELLED, port.order.getValue(o.id).status)
        assertEquals(HasilKonfirmasiPesanan.StatusTidakSah, so.konfirmasiKasir(o.id, kasir, false, 500_000))
        assertEquals(10, port.produk.getValue("kopi").stok)
        assertTrue(port.payment.isEmpty())
    }

    @Test
    fun g_kedaluwarsa_masuk_tinjauan_uang_ternyata_masuk_menjadi_paid() = runBlocking {
        isiKeranjang(tabletA)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        waktu += lima
        so.kedaluwarsakan("o1")

        assertTrue(so.konfirmasiKasir(o.id, kasir, false, 500_000) is HasilKonfirmasiPesanan.Berhasil)
        val lunas = port.order.getValue(o.id)
        assertEquals(StatusOrder.PAID, lunas.status)
        assertEquals(waktu, lunas.direkonsiliasiPada)
    }

    @Test
    fun h_kedaluwarsa_tidak_ada_pembayaran_tetap_expired_dan_ditinjau() = runBlocking {
        isiKeranjang(tabletA)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        waktu += lima
        so.kedaluwarsakan("o1")
        assertTrue(so.tandaiTidakAdaPembayaran(o.id, kasir))
        val x = port.order.getValue(o.id)
        assertEquals(StatusOrder.EXPIRED, x.status)
        assertEquals(waktu, x.direkonsiliasiPada)
        assertFalse(so.tandaiTidakAdaPembayaran(o.id, kasir))
        assertTrue(port.payment.isEmpty())
    }

    @Test
    fun i_konfirmasi_gagal_tanpa_shift_dibatalkan_seluruhnya() = runBlocking {
        port.shift.clear()
        isiKeranjang(tabletA)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order

        assertEquals(HasilKonfirmasiPesanan.TanpaShift, so.konfirmasiKasir(o.id, kasir, false, 500_000))
        val tetap = port.order.getValue(o.id)
        assertEquals(StatusOrder.AWAITING_PAYMENT, tetap.status)
        assertNull(tetap.statusVerifikasi)
        assertTrue(port.payment.isEmpty())
        assertEquals(10, port.produk.getValue("kopi").stok)
    }

    @Test
    fun j_di_atas_batas_manual_kasir_butuh_pin_manager() = runBlocking {
        isiKeranjang(tabletA, 5) // Rp60.000
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        assertEquals(HasilKonfirmasiPesanan.ButuhPersetujuanManager, so.konfirmasiKasir(o.id, kasir, false, batasManual = 50_000))
        assertTrue(port.payment.isEmpty())
        assertTrue(so.konfirmasiKasir(o.id, kasir, false, batasManual = 50_000, penyetujuId = owner) is HasilKonfirmasiPesanan.Berhasil)
    }

    @Test
    fun k_minta_qr_baru_menyalin_isi_pesanan_kedaluwarsa() = runBlocking {
        isiKeranjang(tabletA, 3)
        val lama = (pesan() as HasilBuatPesanan.Berhasil).order
        waktu += lima
        so.kedaluwarsakan("o1")
        assertTrue(so.salinKeKeranjang(lama.id, "o1", tabletA))
        val baru = (pesan() as HasilBuatPesanan.Berhasil).order
        assertEquals(36_000L, baru.total)
        assertEquals("A-002", baru.nomorAntrean)
        assertEquals(StatusOrder.EXPIRED, port.order.getValue(lama.id).status)
    }

    @Test
    fun l_keranjang_ditinggalkan_dibuang() = runBlocking {
        isiKeranjang(tabletA)
        assertTrue(so.buangKeranjang("o1", tabletA))
        assertNull(port.keranjangAktif("o1", SelfOrderUseCase.kasirKiosk(tabletA)))
        assertEquals(HasilBuatPesanan.KeranjangKosong, pesan())
    }

    @Test
    fun n_tidak_dikonfirmasi_dua_kali_bila_pembayaran_sudah_tersinkron() = runBlocking {
        isiKeranjang(tabletA)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        // Payment dari perangkat kasir lain sudah tiba lewat sync, Order lokal masih menunggu.
        port.payment["dari-kasir-lain"] = com.pospintar.app.data.Payment(
            id = "dari-kasir-lain", outletId = "o1", orderId = o.id, metode = MetodeBayar.QRIS, jumlah = o.total,
            status = com.pospintar.app.data.StatusBayar.SUCCESS, verifikasi = Verifikasi.MANUAL, createdAt = waktu, updatedAt = waktu,
        )
        assertEquals(HasilKonfirmasiPesanan.StatusTidakSah, so.konfirmasiKasir(o.id, kasir, false, 500_000))
        assertEquals(1, port.payment.size)
        assertEquals(10, port.produk.getValue("kopi").stok)
    }

    @Test
    fun o_uang_masuk_tetapi_stok_kurang_masuk_tinjauan_bukan_dibuang() = runBlocking {
        isiKeranjang(tabletA, 2)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        port.produk["kopi"] = port.produk.getValue("kopi").copy(stok = 1) // terjual di kasir sementara itu
        val h = so.konfirmasiKasir(o.id, kasir, izinkanStokMinus = false, batasManual = 500_000)
        assertEquals(HasilKonfirmasiPesanan.PerluTinjau(AlasanTinjauBayar.STOK_KURANG), h)
        val x = port.order.getValue(o.id)
        assertTrue(x.perluTinjauBayar)
        assertEquals(StatusOrder.OPEN, x.status)
        assertEquals(1, port.payment.size)
        assertEquals(1, port.produk.getValue("kopi").stok)
        // Tidak bisa dikonfirmasi ulang (uang sudah tercatat).
        assertEquals(HasilKonfirmasiPesanan.StatusTidakSah, so.konfirmasiKasir(o.id, kasir, false, 500_000))
    }

    @Test
    fun m_nomor_antrean_mulai_ulang_tiap_hari() = runBlocking {
        isiKeranjang(tabletA)
        val o = (pesan() as HasilBuatPesanan.Berhasil).order
        so.konfirmasiKasir(o.id, kasir, false, 500_000)
        waktu += 24L * 60 * 60 * 1000
        isiKeranjang(tabletA, 1)
        assertEquals("A-001", (pesan() as HasilBuatPesanan.Berhasil).order.nomorAntrean)
    }
}
