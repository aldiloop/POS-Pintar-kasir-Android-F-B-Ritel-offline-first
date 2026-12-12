package com.pospintar.app.data.repository

import com.pospintar.app.data.JenisPajak
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Payment
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.dao.RingkasanDitahan
import com.pospintar.app.printer.BarisNominal
import com.pospintar.app.printer.DataStruk
import com.pospintar.app.printer.ItemStruk
import com.pospintar.app.printer.LabelVerifikasi
import com.pospintar.app.printer.PembayaranStruk
import com.pospintar.app.util.Jam
import com.pospintar.app.util.TanggalFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Label tampilan yang dipakai saat menyusun [DataStruk]; diisi dari strings.xml oleh ViewModel. */
data class LabelStruk(
    val tunai: String,
    val kartu: String,
    val eWallet: String,
    val qris: String,
    val potonganPromo: String,
    val diskonMember: String,
    val voucher: String,
    val poin: String,
    val footer: String?,
    /** Format label service, contoh "Service %1$d%%" (R45). */
    val service: String = "Service %1\$d%%",
    /** Format label pajak: %1$s = PB1/PPN, %2$d = persen (R45). */
    val pajak: String = "%1\$s %2\$d%%",
    val namaPb1: String = "PB1",
    val namaPpn: String = "PPN",
    val pembulatan: String = "Pembulatan",
)

/**
 * Repository alur kasir (T6–T9): keranjang, hold/resume, checkout, void, retur, dan data struk.
 * Aturan bisnis ada di [KeranjangUseCase] dan [CheckoutUseCase] (dapat diuji di JVM); kelas ini
 * menambahkan query Flow untuk UI (R19-AC3: tampilan diperbarui otomatis).
 */
class KasirRepository(
    private val db: AppDatabase,
    jam: Jam = Jam.SISTEM,
    /** Kode perangkat 2 karakter bila sync aktif (T10A.9, R43-AC10, R9-AC3); null bila tidak aktif. */
    kodePerangkat: () -> String? = { null },
    /** SettingsStore untuk rasio promo/poin (T19–T20); null = checkout subtotal saja. */
    settingsStore: SettingsStore? = null,
    /** Masa aktivasi masih memperbolehkan penjualan baru (prod); default true. */
    bolehPenjualanBaru: suspend () -> Boolean = { true },
) {
    private val port = RoomPortKasir(db)
    private val kalkulatorTransaksi = settingsStore?.let { KalkulatorTransaksi(db, it) }
    /** Dipakai juga oleh bill meja dan gabung/split agar totalnya sama dengan checkout (B1). */
    val pembangunKalkulator: (suspend (Order) -> KonteksPromo)? =
        kalkulatorTransaksi?.let { it::bangun }
    val keranjang = KeranjangUseCase(port, jam, pembangunKalkulator = pembangunKalkulator)
    val checkout = CheckoutUseCase(
        port, jam, kodePerangkat = kodePerangkat,
        pembangunKalkulator = pembangunKalkulator, kalkulatorTransaksi = kalkulatorTransaksi,
        bukaShiftOtomatis = { settingsStore?.bukaShiftOtomatis?.first() ?: false },
        bolehPenjualanBaru = bolehPenjualanBaru,
    )

    fun observeKeranjangAktif(outletId: String, kasirId: String): Flow<Order?> =
        db.orderDao().observeKeranjangAktif(outletId, kasirId)

    fun observeOrder(id: String): Flow<Order?> = db.orderDao().observeOrder(id)
    fun observeItem(orderId: String): Flow<List<OrderItem>> = db.orderDao().observeItem(orderId)
    fun observePayment(orderId: String): Flow<List<Payment>> = db.orderDao().observePayment(orderId)
    fun observeDitahan(outletId: String): Flow<List<RingkasanDitahan>> = db.orderDao().observeRingkasanDitahan(outletId)
    fun observeRiwayat(outletId: String, batas: Int = 100): Flow<List<Order>> = db.orderDao().observeRiwayat(outletId, batas)

    suspend fun ambilProdukByBarcode(outletId: String, barcode: String) =
        db.produkDao().ambilByBarcode(outletId, barcode.trim())

    /** Susun data struk dari Order PAID/VOID (T9.4, T9A.2). [salinan] = cetak ulang (R42-AC8). */
    suspend fun dataStruk(orderId: String, label: LabelStruk, salinan: Boolean): DataStruk? {
        val o = db.orderDao().ambilOrder(orderId) ?: return null
        val nomor = o.nomorStruk ?: return null
        val outlet = db.outletDao().ambil(o.outletId) ?: return null
        val kasir = o.kasirId?.let { db.userDao().ambil(it)?.nama }
        val meja = o.tableId?.let { db.mejaDao().ambil(it)?.nama }
        val items = db.orderDao().ambilItem(o.id)
        val bayar = db.orderDao().ambilPayment(o.id).filter { it.status == StatusBayar.SUCCESS }
        return DataStruk(
            namaOutlet = outlet.nama,
            alamatOutlet = outlet.alamat,
            nomorStruk = nomor,
            waktu = TanggalFormatter.tanggalJam(o.dibayarPada ?: o.updatedAt),
            kasir = kasir,
            meja = meja,
            item = items.map {
                ItemStruk(
                    nama = it.namaSnapshot + (it.satuanSnapshot?.takeIf { _ -> it.faktorSatuan > 1 }?.let { sat -> " ($sat isi ${it.faktorSatuan})" } ?: ""),
                    qty = it.qty, harga = it.hargaSnapshot,
                    subtotal = (it.hargaSnapshot * it.qty - it.diskonItem).coerceAtLeast(0),
                    // Modifier tampil sebagai catatan item di struk (R48-AC1).
                    catatan = listOfNotNull(it.modifierTeks, it.catatan).joinToString(" • ").ifEmpty { null }, qtyRetur = it.qtyRetur,
                )
            },
            subtotal = o.subtotal,
            potongan = listOf(
                BarisNominal(label.potonganPromo, o.diskonPromo),
                BarisNominal(label.diskonMember, o.diskonMember),
                BarisNominal(label.voucher, o.diskonVoucher),
                BarisNominal(label.poin, o.potonganPoin),
            ).filter { it.jumlah > 0 },
            biaya = listOf(
                BarisNominal(String.format(java.util.Locale.ROOT, label.service, o.servicePersen), o.service),
                BarisNominal(
                    String.format(
                        java.util.Locale.ROOT, label.pajak,
                        if (o.jenisPajak == JenisPajak.PPN) label.namaPpn else label.namaPb1, o.pajakPersen,
                    ),
                    o.pajak,
                ),
                BarisNominal(label.pembulatan, o.pembulatan),
            ).filter { it.jumlah != 0L },
            total = o.total,
            pembayaran = bayar.map {
                PembayaranStruk(
                    label = it.labelMetode ?: when (it.metode) {
                        MetodeBayar.CASH -> label.tunai
                        MetodeBayar.CARD -> label.kartu
                        MetodeBayar.EWALLET -> label.eWallet
                        MetodeBayar.QRIS -> label.qris
                    },
                    jumlah = it.jumlah,
                    // R39-AC10: label dari kolom verifikasi; logika verifikasi gateway di T13A.
                    verifikasi = when (it.verifikasi) {
                        Verifikasi.MANUAL -> LabelVerifikasi.BELUM_TERVERIFIKASI
                        Verifikasi.DEMO -> LabelVerifikasi.DEMO
                        else -> LabelVerifikasi.TIDAK_ADA
                    },
                )
            },
            kembalian = bayar.sumOf { it.kembalian },
            salinan = salinan,
            dibatalkan = o.status == StatusOrder.VOID,
            footer = label.footer,
        )
    }
}
