package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.util.Jam
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Regresi C3: transaksi ditahan yang sudah punya pembayaran (bagian tunai bayar terpisah,
 * QRIS menunggu, atau perluTinjauBayar) tidak boleh dihapus (VOID), agar uangnya tidak yatim.
 */
class HapusDitahanBayarTest {

    private lateinit var port: PortKasirMemori
    private lateinit var keranjang: KeranjangUseCase
    private val waktu = 1_700_000_000_000L
    private val kasir = "kasir-1"
    private val heldId = "held-1"

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.order[heldId] = Order(
            id = heldId, outletId = "o1", kasirId = kasir, status = StatusOrder.HELD, label = "Meja depan",
            subtotal = 50_000, total = 50_000, createdAt = waktu, updatedAt = waktu,
        )
        port.item["it-1"] = OrderItem(
            id = "it-1", outletId = "o1", orderId = heldId, productId = "p1", namaSnapshot = "Barang",
            hargaSnapshot = 50_000, hppSnapshot = 30_000, qty = 1, createdAt = waktu, updatedAt = waktu,
        )
        keranjang = KeranjangUseCase(port, jam = Jam { waktu })
    }

    private fun bayar(metode: MetodeBayar, status: StatusBayar, jumlah: Long, dikembalikanPada: Long? = null) {
        val id = "pay-${port.payment.size}"
        port.payment[id] = Payment(
            id = id, outletId = "o1", orderId = heldId, metode = metode, jumlah = jumlah, kembalian = 0,
            status = status, verifikasi = if (metode == MetodeBayar.CASH) Verifikasi.TUNAI else Verifikasi.MANUAL,
            dikembalikanPada = dikembalikanPada, createdAt = waktu, updatedAt = waktu,
        )
    }

    private fun assertTidakBerubah() {
        assertEquals(StatusOrder.HELD, port.order.getValue(heldId).status)
        assertTrue(port.audit.none { it.aksi == AksiAudit.HAPUS_HOLD })
        assertTrue(port.sync.isEmpty())
    }

    @Test
    fun ditahanDenganBayarTunaiSebagianDitolak() = runBlocking {
        bayar(MetodeBayar.CASH, StatusBayar.SUCCESS, 20_000)
        val h = keranjang.hapusDitahan(heldId, kasir)
        assertEquals(HasilKeranjang.SudahAdaPembayaran, h)
        assertTidakBerubah()
    }

    @Test
    fun ditahanDenganQrisMenungguDitolak() = runBlocking {
        bayar(MetodeBayar.QRIS, StatusBayar.PENDING, 50_000)
        assertEquals(HasilKeranjang.SudahAdaPembayaran, keranjang.hapusDitahan(heldId, kasir))
        assertTidakBerubah()
    }

    @Test
    fun ditahanPerluTinjauBayarDitolak() = runBlocking {
        port.order[heldId] = port.order.getValue(heldId).copy(perluTinjauBayar = true)
        assertEquals(HasilKeranjang.SudahAdaPembayaran, keranjang.hapusDitahan(heldId, kasir))
        assertTidakBerubah()
    }

    @Test
    fun cekHapusMenolakSebelumSnackbarTanpaMenulis() = runBlocking {
        bayar(MetodeBayar.CASH, StatusBayar.SUCCESS, 20_000)
        assertEquals(HasilKeranjang.SudahAdaPembayaran, keranjang.cekHapusDitahan(heldId))
        assertTidakBerubah()
        port.payment.clear()
        bayar(MetodeBayar.QRIS, StatusBayar.PENDING, 50_000)
        assertEquals(HasilKeranjang.SudahAdaPembayaran, keranjang.cekHapusDitahan(heldId))
        assertTidakBerubah()
    }

    @Test
    fun cekHapusMengizinkanDitahanTanpaBayar() = runBlocking {
        assertEquals(null, keranjang.cekHapusDitahan(heldId))
        assertEquals(HasilKeranjang.TidakDitemukan, keranjang.cekHapusDitahan("tidak-ada"))
        // Pemeriksaan baca-saja: status tetap HELD sampai hapusDitahan dijalankan.
        assertTidakBerubah()
    }

    @Test
    fun ditahanTanpaBayarTetapBisaDihapus() = runBlocking {
        assertEquals(HasilKeranjang.Berhasil(heldId), keranjang.hapusDitahan(heldId, kasir))
        assertEquals(StatusOrder.VOID, port.order.getValue(heldId).status)
        assertEquals(1, port.audit.count { it.aksi == AksiAudit.HAPUS_HOLD && it.refId == heldId })
    }

    @Test
    fun ditahanDenganBayarSudahDikembalikanAtauGagalTetapBisaDihapus() = runBlocking {
        bayar(MetodeBayar.CASH, StatusBayar.SUCCESS, 20_000, dikembalikanPada = waktu)
        bayar(MetodeBayar.QRIS, StatusBayar.FAILED, 30_000)
        assertEquals(HasilKeranjang.Berhasil(heldId), keranjang.hapusDitahan(heldId, kasir))
        assertEquals(StatusOrder.VOID, port.order.getValue(heldId).status)
    }
}
