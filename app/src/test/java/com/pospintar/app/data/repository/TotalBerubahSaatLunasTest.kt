package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.Customer
import com.pospintar.app.data.JenisMutasiStok
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.PenyediaGateway
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.payment.StatusGateway
import com.pospintar.app.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneOffset

/**
 * Regresi A1: [CheckoutUseCase.tandaiLunas] menghitung ulang total (di sini: persen pajak outlet
 * berubah saat bill masih terbuka). Order tidak boleh PAID bila pembayaran kurang dari total baru;
 * kasbon menjadikan sisanya piutang; total turun tetap PAID + AuditLog LEBIH_BAYAR.
 */
class TotalBerubahSaatLunasTest {

    private lateinit var port: PortKasirMemori
    private lateinit var checkout: CheckoutUseCase
    private lateinit var payment: PaymentUseCase
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu }

    private val kasir = "kasir-1"
    private val manager = "mgr-1"
    private val orderId = "ord-1"

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Barang", hargaJual = 100_000,
            stokAwal = 10, stok = 10, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[manager] = User(id = manager, outletId = "o1", nama = "Manager", peran = Peran.MANAGER, createdAt = 1L, updatedAt = 1L)
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        port.shift["s2"] = Shift(id = "s2", outletId = "o1", kasirId = manager, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
        port.customer["c1"] = Customer(id = "c1", outletId = "o1", nama = "Pelanggan", createdAt = 1L, updatedAt = 1L)
        checkout = CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC })
        payment = PaymentUseCase(port, checkout, jam = jam)
    }

    /** Order OPEN dengan total tersimpan [total] (1 item Rp100.000) — dihitung saat pajak lama. */
    private fun buatOrder(total: Long, pajak: Long = 0, pajakPersen: Int = 0, perluTinjau: Boolean = false) {
        port.order[orderId] = Order(
            id = orderId, outletId = "o1", kasirId = kasir, status = StatusOrder.OPEN,
            subtotal = 100_000, pajak = pajak, pajakPersen = pajakPersen, total = total,
            perluTinjauBayar = perluTinjau, createdAt = waktu, updatedAt = waktu,
        )
        port.item["it-1"] = OrderItem(
            id = "it-1", outletId = "o1", orderId = orderId, productId = "p1", namaSnapshot = "Barang",
            hargaSnapshot = 100_000, hppSnapshot = 50_000, qty = 1, createdAt = waktu, updatedAt = waktu,
        )
    }

    /** Pemilik mengubah pajak outlet selama bill terbuka. */
    private fun ubahPajak(persen: Int) {
        port.outlet["o1"] = port.outlet.getValue("o1").copy(pajakPersen = persen, updatedAt = waktu)
        waktu += 1_000
    }

    private fun order() = port.order.getValue(orderId)
    private fun sisa() = runBlocking { payment.sisaBayar(orderId) }
    private fun mutasiJual() = port.mutasi.filter { it.refId == orderId && it.jenis == JenisMutasiStok.SALE }
    private fun auditAksi(aksi: String) = port.audit.filter { it.aksi == aksi && it.refId == orderId }

    private suspend fun manual(jumlah: Long) = payment.konfirmasiManual(
        orderId, kasir, MetodeBayar.CARD, null, jumlah, ManualInput("REF1234", "1234", "Kartu EDC", null),
        penyetujuId = null, gatewayTersedia = false, batasManual = 500_000L,
    )

    /** Kondisi wajib setelah total naik: Order OPEN dengan total baru, tanpa struk/stok terpotong. */
    private fun pastikanTetapTerbuka() {
        val o = order()
        assertEquals(StatusOrder.OPEN, o.status)
        assertEquals(110_000L, o.total)
        assertEquals(10_000L, o.pajak)
        assertEquals(10, o.pajakPersen)
        assertNull(o.nomorStruk)
        assertNull(o.dibayarPada)
        assertFalse(o.perluTinjauBayar)
        assertEquals(10_000L, sisa())
        assertTrue(mutasiJual().isEmpty())
        assertEquals(10, port.produk.getValue("p1").stok)
        val log = auditAksi(AksiAudit.TOTAL_BERUBAH).single()
        assertEquals("totalLama=100000; totalBaru=110000; dibayar=100000", log.detail)
        assertTrue(port.sync.any { it.entityType == PayloadSync.AUDIT_LOG && it.entityId == log.id })
        assertTrue(port.sync.any { it.entityType == PayloadSync.ORDER && it.entityId == orderId && it.payload.contains("110000") })
    }

    private fun pastikanLunas() {
        val o = order()
        assertEquals(StatusOrder.PAID, o.status)
        assertEquals(110_000L, o.total)
        assertNotNull(o.nomorStruk)
        assertEquals(0L, sisa())
        assertEquals(1, mutasiJual().size)
        assertEquals(9, port.produk.getValue("p1").stok)
    }

    @Test
    fun a_konfirmasiManualSisaLamaTidakLunasBilaTotalNaik() = runBlocking {
        buatOrder(total = 100_000)
        ubahPajak(10)

        val h = manual(100_000)

        assertEquals(HasilManual.TotalBerubah(totalBaru = 110_000, sisa = 10_000), h)
        assertEquals(1, port.payment.values.count { it.status == StatusBayar.SUCCESS })
        pastikanTetapTerbuka()

        val lunas = payment.bayarTunaiSebagian(orderId, kasir, 10_000, izinkanStokMinus = false)
        assertTrue(lunas is HasilBayarSebagian.Berhasil && lunas.lunas)
        pastikanLunas()
    }

    @Test
    fun b_bayarTunaiSebagianTidakLunasBilaTotalNaik() = runBlocking {
        buatOrder(total = 100_000)
        ubahPajak(10)

        val h = payment.bayarTunaiSebagian(orderId, kasir, 100_000, izinkanStokMinus = false)

        assertEquals(HasilBayarSebagian.TotalBerubah(totalBaru = 110_000, sisa = 10_000), h)
        pastikanTetapTerbuka()

        val lunas = manual(10_000)
        assertEquals(HasilManual.Berhasil(lunas = true), lunas)
        pastikanLunas()
    }

    @Test
    fun c_gatewaySuksesTotalNaikOrderTetapTerbukaTanpaTinjauan() = runBlocking {
        buatOrder(total = 100_000)
        val qr = payment.buatPaymentQris(
            orderId, kasir, 100_000, "PP-ord-1-1", "qr", waktu + 900_000, PenyediaGateway.MIDTRANS,
        )!!
        ubahPajak(10)

        val diterima = payment.terapkanHasilGateway(qr.id, StatusGateway.SUCCESS, 100_000, kasir, izinkanStokMinus = false)

        assertTrue(diterima)
        val p = port.payment.getValue(qr.id)
        assertEquals(StatusBayar.SUCCESS, p.status)
        assertEquals(Verifikasi.GATEWAY, p.verifikasi)
        pastikanTetapTerbuka()
        assertTrue(auditAksi(AksiAudit.BAYAR_PERLU_TINJAU).isEmpty())

        // Sisa masih bisa ditagih karena Order tidak diblokir tinjauan.
        val lunas = payment.bayarTunaiSebagian(orderId, kasir, 10_000, izinkanStokMinus = false)
        assertTrue(lunas is HasilBayarSebagian.Berhasil && lunas.lunas)
        pastikanLunas()
    }

    @Test
    fun d_kasbonSisaSetelahHitungUlangMenjadiPiutang() = runBlocking {
        buatOrder(total = 100_000)
        val dp = payment.bayarTunaiSebagian(orderId, kasir, 40_000, izinkanStokMinus = false)
        assertTrue(dp is HasilBayarSebagian.Berhasil && !dp.lunas)
        ubahPajak(10)

        val h = payment.kasbon(orderId, kasir, "c1", jatuhTempo = null, izinkanStokMinus = false, batasKasbon = Long.MAX_VALUE)

        assertEquals(HasilKasbon.Berhasil(piutang = 70_000), h)
        pastikanLunasKasbon()
        val piutang = port.piutangOrder(orderId)!!
        assertEquals(70_000L, piutang.totalTagihan)
        assertEquals(70_000L, piutang.sisaHutang)
        assertTrue(auditAksi(AksiAudit.TOTAL_BERUBAH).isEmpty())
    }

    private fun pastikanLunasKasbon() {
        val o = order()
        assertEquals(StatusOrder.PAID, o.status)
        assertEquals(110_000L, o.total)
        assertNotNull(o.nomorStruk)
        assertEquals(1, mutasiJual().size)
    }

    @Test
    fun e_totalTurunTetapLunasDenganAuditLebihBayar() = runBlocking {
        ubahPajak(10)
        buatOrder(total = 110_000, pajak = 10_000, pajakPersen = 10)
        ubahPajak(0)

        val h = payment.bayarTunaiSebagian(orderId, kasir, 110_000, izinkanStokMinus = false)

        assertTrue(h is HasilBayarSebagian.Berhasil && h.lunas)
        val o = order()
        assertEquals(StatusOrder.PAID, o.status)
        assertEquals(100_000L, o.total)
        // Payment tidak diubah: uang yang diterima tetap tercatat utuh.
        val p = port.payment.values.single()
        assertEquals(110_000L, p.jumlah)
        assertEquals(0L, p.kembalian)
        val log = auditAksi(AksiAudit.LEBIH_BAYAR).single()
        assertEquals("lebih=10000; totalBaru=100000; dibayar=110000", log.detail)
        assertTrue(port.sync.any { it.entityType == PayloadSync.AUDIT_LOG && it.entityId == log.id })
        assertTrue(auditAksi(AksiAudit.TOTAL_BERUBAH).isEmpty())
    }

    @Test
    fun f_bayarTunaiPenuhTetapMemakaiTotalBaru() = runBlocking {
        buatOrder(total = 100_000)
        ubahPajak(10)

        assertEquals(HasilCheckout.UangKurang(110_000), checkout.bayarTunai(orderId, kasir, 105_000, izinkanStokMinus = false))
        assertTrue(port.payment.isEmpty())
        assertEquals(StatusOrder.OPEN, order().status)

        val h = checkout.bayarTunai(orderId, kasir, 120_000, izinkanStokMinus = false)

        assertTrue(h is HasilCheckout.Berhasil && h.kembalian == 10_000L)
        pastikanLunas()
        assertTrue(auditAksi(AksiAudit.TOTAL_BERUBAH).isEmpty())
        assertTrue(auditAksi(AksiAudit.LEBIH_BAYAR).isEmpty())
    }

    /** Payment tunai pelunasan (bukan DP) dari skenario DP + pelunasan. */
    private fun pelunasan() = port.payment.values.single { it.jumlah != 40_000L }

    /**
     * Review A1 v2 #1/#3: Payment pelunas yang kembaliannya dipakai antre dua kali dengan
     * `updatedAt` naik (last-write-wins tidak seri), satu AuditLog TOTAL_BERUBAH yang benar,
     * dan tidak ada snapshot Order OPEN sementara di antrean sync.
     */
    private fun pastikanJejakKembalianDipakai(detail: String) {
        val p = pelunasan()
        val antre = port.sync.filter { it.entityType == PayloadSync.PAYMENT && it.entityId == p.id }
        assertEquals(2, antre.size)
        assertTrue("updatedAt antre: ${antre.map { it.updatedAt }}", antre[1].updatedAt > antre[0].updatedAt)
        assertTrue(antre[1].payload, antre[1].payload.contains("\"updatedAt\":${p.updatedAt}"))
        assertTrue(p.updatedAt > p.createdAt)
        assertEquals(detail, auditAksi(AksiAudit.TOTAL_BERUBAH).single().detail)
    }

    private fun adaSnapshotOrderOpen() = port.sync.any {
        it.entityType == PayloadSync.ORDER && it.entityId == orderId && it.payload.contains("\"status\":\"OPEN\"")
    }

    @Test
    fun h_kelebihanTunaiMenutupKenaikanTotalPenuh() = runBlocking {
        // Review A1 #1: DP 40.000, pajak naik → total 110.000; tunai 70.000 untuk sisa lama 60.000.
        // Kelebihan 10.000 menutup kenaikan: lunas, tanpa kembalian, tidak ada tagihan lagi.
        buatOrder(total = 100_000)
        val dp = payment.bayarTunaiSebagian(orderId, kasir, 40_000, izinkanStokMinus = false)
        assertTrue(dp is HasilBayarSebagian.Berhasil && !dp.lunas)
        ubahPajak(10)

        val h = payment.bayarTunaiSebagian(orderId, kasir, 70_000, izinkanStokMinus = false)

        assertTrue("hasil: $h", h is HasilBayarSebagian.Berhasil && h.lunas && h.kembalian == 0L)
        val p = pelunasan()
        assertEquals(70_000L, p.jumlah)
        assertEquals(0L, p.kembalian)
        val syncTerakhir = port.sync.last { it.entityType == PayloadSync.PAYMENT && it.entityId == p.id }
        assertTrue(syncTerakhir.payload, syncTerakhir.payload.contains("\"kembalian\":0,"))
        pastikanLunas()
        assertTrue(auditAksi(AksiAudit.LEBIH_BAYAR).isEmpty())
        pastikanJejakKembalianDipakai("totalLama=100000; totalBaru=110000; dibayar=100000; kembalianDipakai=10000")
        assertFalse("tidak boleh ada snapshot Order OPEN sebelum PAID", adaSnapshotOrderOpen())
    }

    @Test
    fun i_kelebihanTunaiMenutupSebagianKenaikanTotal() = runBlocking {
        // Total naik 20.000 (pajak 20%), kelebihan uang hanya 10.000: kembalian 0, sisa 10.000.
        buatOrder(total = 100_000)
        payment.bayarTunaiSebagian(orderId, kasir, 40_000, izinkanStokMinus = false)
        ubahPajak(20)

        val h = payment.bayarTunaiSebagian(orderId, kasir, 70_000, izinkanStokMinus = false)

        assertEquals(HasilBayarSebagian.TotalBerubah(totalBaru = 120_000, sisa = 10_000, kembalianDipakai = 10_000), h)
        assertEquals(0L, pelunasan().kembalian)
        assertEquals(StatusOrder.OPEN, order().status)
        assertEquals(120_000L, order().total)
        assertEquals(10_000L, sisa())
        assertTrue(mutasiJual().isEmpty())
        pastikanJejakKembalianDipakai("totalLama=100000; totalBaru=120000; dibayar=100000; kembalianDipakai=10000")
    }

    @Test
    fun j_kelebihanTunaiLebihBesarDariKenaikanSisaJadiKembalian() = runBlocking {
        // Tunai 80.000 untuk sisa lama 60.000 (kelebihan 20.000), kenaikan 10.000 → kembalian 10.000.
        buatOrder(total = 100_000)
        payment.bayarTunaiSebagian(orderId, kasir, 40_000, izinkanStokMinus = false)
        ubahPajak(10)

        val h = payment.bayarTunaiSebagian(orderId, kasir, 80_000, izinkanStokMinus = false)

        assertTrue("hasil: $h", h is HasilBayarSebagian.Berhasil && h.lunas && h.kembalian == 10_000L)
        assertEquals(10_000L, pelunasan().kembalian)
        pastikanLunas()
        assertTrue(auditAksi(AksiAudit.LEBIH_BAYAR).isEmpty())
        pastikanJejakKembalianDipakai("totalLama=100000; totalBaru=110000; dibayar=100000; kembalianDipakai=10000")
        assertFalse("tidak boleh ada snapshot Order OPEN sebelum PAID", adaSnapshotOrderOpen())
    }

    @Test
    fun g_lanjutkanTinjauanDitolakBilaTotalNaik() = runBlocking {
        buatOrder(total = 100_000, perluTinjau = true)
        port.payment["pay-1"] = Payment(
            id = "pay-1", outletId = "o1", orderId = orderId, metode = MetodeBayar.QRIS, jumlah = 100_000,
            status = StatusBayar.SUCCESS, verifikasi = Verifikasi.GATEWAY, createdAt = waktu, updatedAt = waktu,
        )
        ubahPajak(10)

        assertEquals(HasilTinjauBayar.TidakBisaDilanjutkan, payment.lanjutkanPenjualanTinjauan(orderId, manager))

        val o = order()
        assertEquals(StatusOrder.OPEN, o.status)
        assertEquals(110_000L, o.total)
        assertTrue(o.perluTinjauBayar)
        assertNull(o.nomorStruk)
        assertTrue(mutasiJual().isEmpty())
    }
}
