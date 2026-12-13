package com.pospintar.app.data.repository

import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.HasilCekMutasi
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Product
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StatusVerifikasi
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.util.Jam
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Bagian 1: konfirmasi QRIS statis sederhana + transisi status pembayaran
 * (VERIFIED_MANUAL / VERIFIED_AUTO / PENDING_VERIFICATION) + rekonsiliasi.
 */
class KonfirmasiQrisStatisTest {
    private lateinit var port: PortKasirMemori
    private var waktu = 1_700_000_000_000L
    private val jam = Jam { waktu }
    private val kasir = "kasir-1"
    private val owner = "owner-1"
    private val ambang = 50_000L

    @Before
    fun siapkan() {
        port = PortKasirMemori()
        port.outlet["o1"] = Outlet(id = "o1", nama = "Toko Uji", kodeStruk = "TST", mode = ModeUsaha.RETAIL, createdAt = 1L, updatedAt = 1L)
        port.produk["p1"] = Product(
            id = "p1", outletId = "o1", categoryId = "k1", nama = "Barang", hargaJual = 10_000,
            stokAwal = 100, stok = 100, tipe = TipeProduk.RETAIL, createdAt = 1L, updatedAt = 1L,
        )
        port.user[kasir] = User(id = kasir, outletId = "o1", nama = "Kasir", peran = Peran.CASHIER, createdAt = 1L, updatedAt = 1L)
        port.user[owner] = User(id = owner, outletId = null, nama = "Pemilik", peran = Peran.OWNER, createdAt = 1L, updatedAt = 1L)
        port.shift["s1"] = Shift(id = "s1", outletId = "o1", kasirId = kasir, mulai = 1L, modalAwal = 0, createdAt = 1L, updatedAt = 1L)
    }

    private fun buatOrder(id: String, qty: Int) {
        val total = 10_000L * qty
        port.order[id] = Order(id = id, outletId = "o1", kasirId = kasir, status = StatusOrder.OPEN, subtotal = total, total = total, createdAt = waktu, updatedAt = waktu)
        port.item["it-$id"] = OrderItem(
            id = "it-$id", outletId = "o1", orderId = id, productId = "p1", namaSnapshot = "Barang",
            hargaSnapshot = 10_000, hppSnapshot = 4_000, qty = qty, createdAt = waktu, updatedAt = waktu,
        )
    }

    private fun useCase() = PaymentUseCase(port, CheckoutUseCase(port, jam = jam, zona = { ZoneOffset.UTC }), jam = jam)

    private suspend fun konfirmasi(
        id: String,
        cara: CaraKonfirmasiQris,
        checklist: Boolean = false,
        foto: String? = null,
        gatewayTersedia: Boolean = false,
        penyetuju: String? = null,
    ): HasilManual {
        val jumlah = port.order.getValue(id).total
        return useCase().konfirmasiQrisStatis(
            id, kasir, jumlah, KonfirmasiQris(cara, checklist, foto), penyetuju,
            gatewayTersedia = gatewayTersedia, batasManual = 500_000, ambangChecklist = ambang,
        )
    }

    @Test
    fun a_nominal_kecil_satu_tap_tanpa_checklist_langsung_lunas_terverifikasi() = runBlocking {
        buatOrder("o-kecil", 3) // Rp30.000 ≤ ambang
        val h = konfirmasi("o-kecil", CaraKonfirmasiQris.SUDAH_CEK, checklist = false)

        assertEquals(HasilManual.Berhasil(lunas = true), h)
        val o = port.order.getValue("o-kecil")
        assertEquals(StatusOrder.PAID, o.status)
        assertEquals(StatusVerifikasi.VERIFIED_MANUAL, o.statusVerifikasi)
        assertFalse(o.perluCekMutasi)
        assertEquals(waktu, o.dikonfirmasiPada)
        assertEquals(kasir, o.dikonfirmasiOleh)
        assertEquals("s1", o.shiftId)
        val p = port.payment.values.single()
        assertEquals(MetodeBayar.QRIS, p.metode)
        assertEquals(Verifikasi.MANUAL, p.verifikasi)
        assertNull(p.referensi)
        assertNull(p.empatDigitTerakhir)
        assertTrue(port.audit.any { it.aksi == AksiAudit.KONFIRMASI_MANUAL && it.refId == "o-kecil" })
    }

    @Test
    fun b_nominal_besar_tanpa_checklist_ditolak_tanpa_menulis_apa_pun() = runBlocking {
        buatOrder("o-besar", 6) // Rp60.000 > ambang
        val h = konfirmasi("o-besar", CaraKonfirmasiQris.SUDAH_CEK, checklist = false)

        assertEquals(HasilManual.InputTidakLengkap, h)
        assertTrue(port.payment.isEmpty())
        assertEquals(StatusOrder.OPEN, port.order.getValue("o-besar").status)
        assertEquals(100, port.produk.getValue("p1").stok)
    }

    @Test
    fun c_nominal_besar_dengan_checklist_tiga_poin_lunas() = runBlocking {
        buatOrder("o-besar", 6)
        val h = konfirmasi("o-besar", CaraKonfirmasiQris.SUDAH_CEK, checklist = true, foto = "bukti-o-besar-1.jpg")

        assertEquals(HasilManual.Berhasil(lunas = true), h)
        val o = port.order.getValue("o-besar")
        assertEquals(StatusVerifikasi.VERIFIED_MANUAL, o.statusVerifikasi)
        assertEquals("bukti-o-besar-1.jpg", o.fotoBuktiPath)
        assertEquals(94, port.produk.getValue("p1").stok)
    }

    @Test
    fun d_verifikasi_nanti_langsung_tersimpan_pending_dan_perlu_cek_mutasi() = runBlocking {
        buatOrder("o-nanti", 8)
        // Checklist tidak wajib untuk "Verifikasi nanti", walau di atas ambang.
        val h = konfirmasi("o-nanti", CaraKonfirmasiQris.VERIFIKASI_NANTI)

        assertEquals(HasilManual.Berhasil(lunas = true), h)
        val o = port.order.getValue("o-nanti")
        assertEquals(StatusOrder.PAID, o.status)
        assertEquals(StatusVerifikasi.PENDING_VERIFICATION, o.statusVerifikasi)
        assertTrue(o.perluCekMutasi)
        assertNull(o.direkonsiliasiPada)
    }

    @Test
    fun e_kasir_boleh_mencocokkan_qris_pending_menjadi_verified_manual() = runBlocking {
        buatOrder("o-nanti", 2)
        konfirmasi("o-nanti", CaraKonfirmasiQris.VERIFIKASI_NANTI)
        waktu += 60_000

        assertTrue(useCase().tandaiCekMutasi("o-nanti", kasir, HasilCekMutasi.SUDAH_DICEK))
        val o = port.order.getValue("o-nanti")
        assertEquals(StatusVerifikasi.VERIFIED_MANUAL, o.statusVerifikasi)
        assertFalse(o.perluCekMutasi)
        assertEquals(waktu, o.direkonsiliasiPada)
        assertEquals(HasilCekMutasi.SUDAH_DICEK, port.payment.values.single().hasilCekMutasi)
        // Status terverifikasi tidak bisa dicocokkan ulang / turun lagi.
        assertFalse(useCase().tandaiCekMutasi("o-nanti", owner, HasilCekMutasi.TIDAK_DITEMUKAN))
    }

    @Test
    fun f_tidak_ditemukan_tetap_pending_tetapi_sudah_direkonsiliasi() = runBlocking {
        buatOrder("o-nanti", 2)
        konfirmasi("o-nanti", CaraKonfirmasiQris.VERIFIKASI_NANTI)
        // Kasir tidak boleh menandai "tidak ditemukan" (menutup sendiri transaksinya dari daftar).
        assertFalse(useCase().tandaiCekMutasi("o-nanti", kasir, HasilCekMutasi.TIDAK_DITEMUKAN))
        assertTrue(port.order.getValue("o-nanti").perluCekMutasi)

        assertTrue(useCase().tandaiCekMutasi("o-nanti", owner, HasilCekMutasi.TIDAK_DITEMUKAN))
        val o = port.order.getValue("o-nanti")
        assertEquals(StatusVerifikasi.PENDING_VERIFICATION, o.statusVerifikasi)
        assertFalse(o.perluCekMutasi)
        assertEquals(waktu, o.direkonsiliasiPada)
    }

    @Test
    fun g_kasir_tidak_boleh_mencocokkan_konfirmasi_manual_kartu() = runBlocking {
        buatOrder("o-kartu", 2)
        useCase().konfirmasiManual(
            "o-kartu", kasir, MetodeBayar.CARD, null, 20_000, ManualInput("REF1234", "1234", "Kartu EDC", null),
            penyetujuId = null, gatewayTersedia = false, batasManual = 500_000,
        )
        assertEquals(StatusVerifikasi.PENDING_VERIFICATION, port.order.getValue("o-kartu").statusVerifikasi)

        assertFalse(useCase().tandaiCekMutasi("o-kartu", kasir, HasilCekMutasi.SUDAH_DICEK))
        assertTrue(port.order.getValue("o-kartu").perluCekMutasi)
        assertTrue(useCase().tandaiCekMutasi("o-kartu", owner, HasilCekMutasi.SUDAH_DICEK))
        assertEquals(StatusVerifikasi.VERIFIED_MANUAL, port.order.getValue("o-kartu").statusVerifikasi)
    }

    @Test
    fun h_konfirmasi_banyak_sekaligus_menghitung_yang_berhasil() = runBlocking {
        for (id in listOf("a", "b", "c")) {
            buatOrder(id, 1)
            konfirmasi(id, CaraKonfirmasiQris.VERIFIKASI_NANTI)
        }
        buatOrder("tunai", 1) // tidak perlu cek mutasi → tidak dihitung

        val n = useCase().tandaiCekMutasiBanyak(listOf("a", "b", "c", "tunai", "a"), owner, HasilCekMutasi.SUDAH_DICEK)

        assertEquals(3, n)
        assertTrue(listOf("a", "b", "c").all { port.order.getValue(it).statusVerifikasi == StatusVerifikasi.VERIFIED_MANUAL })
        assertEquals(3, port.audit.count { it.aksi == AksiAudit.CEK_MUTASI })
    }

    @Test
    fun i_verifikasi_otomatis_hanya_untuk_pending_qris_nominal_sama() = runBlocking {
        buatOrder("o-auto", 2)
        konfirmasi("o-auto", CaraKonfirmasiQris.VERIFIKASI_NANTI)

        assertFalse(useCase().verifikasiOtomatis("o-auto", 19_999, "com.bank"))
        assertTrue(useCase().verifikasiOtomatis("o-auto", 20_000, "com.bank"))
        val o = port.order.getValue("o-auto")
        assertEquals(StatusVerifikasi.VERIFIED_AUTO, o.statusVerifikasi)
        assertFalse(o.perluCekMutasi)
        assertTrue(port.audit.any { it.aksi == AksiAudit.VERIFIKASI_OTOMATIS })
        // Sudah terverifikasi: notifikasi kedua tidak mengubah apa pun.
        assertFalse(useCase().verifikasiOtomatis("o-auto", 20_000, "com.bank"))
    }

    @Test
    fun j_konfirmasi_otomatis_dari_layar_qr_tercatat_verified_auto() = runBlocking {
        buatOrder("o-qr", 9)
        // OTOMATIS tidak butuh checklist (dipicu notifikasi yang cocok tepat satu QR).
        val h = useCase().konfirmasiQrisStatis(
            "o-qr", kasir, 90_000, KonfirmasiQris(CaraKonfirmasiQris.OTOMATIS, sumberOtomatis = "com.bank"), null,
            gatewayTersedia = false, batasManual = 500_000, ambangChecklist = ambang,
        )
        assertEquals(HasilManual.Berhasil(lunas = true), h)
        assertEquals(StatusVerifikasi.VERIFIED_AUTO, port.order.getValue("o-qr").statusVerifikasi)
    }

    @Test
    fun k_aturan_lama_tetap_gateway_tersedia_dan_batas_manual_butuh_pin() = runBlocking {
        buatOrder("o-gw", 1)
        assertEquals(HasilManual.ManualDitolakGatewayTersedia, konfirmasi("o-gw", CaraKonfirmasiQris.SUDAH_CEK, gatewayTersedia = true))

        buatOrder("o-pin", 60) // Rp600.000 > batas manual Rp500.000
        assertEquals(HasilManual.ButuhPersetujuanManager, konfirmasi("o-pin", CaraKonfirmasiQris.SUDAH_CEK, checklist = true))
        assertEquals(HasilManual.ButuhPersetujuanManager, konfirmasi("o-pin", CaraKonfirmasiQris.VERIFIKASI_NANTI))
        assertTrue(port.payment.isEmpty())
        assertEquals(
            HasilManual.Berhasil(lunas = true),
            konfirmasi("o-pin", CaraKonfirmasiQris.SUDAH_CEK, checklist = true, penyetuju = owner),
        )
    }

    @Test
    fun l_nama_foto_tidak_valid_diabaikan() = runBlocking {
        buatOrder("o-foto", 1)
        konfirmasi("o-foto", CaraKonfirmasiQris.SUDAH_CEK, foto = "../../databases/pospintar.db")
        assertNull(port.order.getValue("o-foto").fotoBuktiPath)
    }

    @Test
    fun m_pembayaran_kartu_pending_tidak_tertutup_oleh_qris_terverifikasi() = runBlocking {
        // Split bayar: kartu manual (pending) lalu sisa lewat QRIS "sudah cek".
        buatOrder("o-split", 4)
        port.payment["kartu"] = Payment(
            id = "kartu", outletId = "o1", orderId = "o-split", metode = MetodeBayar.CARD, jumlah = 10_000,
            status = StatusBayar.SUCCESS, verifikasi = Verifikasi.MANUAL, createdAt = waktu, updatedAt = waktu,
        )
        port.order["o-split"] = port.order.getValue("o-split").copy(perluCekMutasi = true, statusVerifikasi = StatusVerifikasi.PENDING_VERIFICATION)
        val h = useCase().konfirmasiQrisStatis(
            "o-split", kasir, 30_000, KonfirmasiQris(CaraKonfirmasiQris.SUDAH_CEK), null,
            gatewayTersedia = false, batasManual = 500_000, ambangChecklist = ambang,
        )
        assertEquals(HasilManual.Berhasil(lunas = true), h)
        val o = port.order.getValue("o-split")
        assertTrue(o.perluCekMutasi)
        assertEquals(StatusVerifikasi.PENDING_VERIFICATION, o.statusVerifikasi)
    }
}
