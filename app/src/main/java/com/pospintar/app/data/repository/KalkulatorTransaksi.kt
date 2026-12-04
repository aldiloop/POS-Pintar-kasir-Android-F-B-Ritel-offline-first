package com.pospintar.app.data.repository

import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.JenisPoin
import com.pospintar.app.data.Order
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.SettingsStore
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.util.Jam
import com.pospintar.app.util.LangkahPoin
import com.pospintar.app.util.PriceCalculator
import com.pospintar.app.util.idBaru
import com.pospintar.app.util.langkahB1g1
import com.pospintar.app.util.langkahMember
import com.pospintar.app.util.langkahVoucher
import com.pospintar.app.util.poinDiperoleh
import kotlinx.coroutines.flow.first

/*
 * Penyusun kalkulator harga per transaksi (T19–T20, R28–R31).
 *
 * Dipakai [KeranjangUseCase] (total keranjang di layar) dan [CheckoutUseCase] (total final
 * saat lunas) lewat pembangun yang sama, sehingga total yang tampil = total yang dibayar.
 * Aturan: B1G1 dari promo berlaku → diskon member (hanya bila pelanggan berstatus member) →
 * voucher (dari Order.voucherId) → poin (dari Order.poinDitukar, 0 = tidak tukar poin).
 * Poin yang ditukar dihitung dari potongan langkah poin: 1 poin = nilaiPoinRupiah.
 */

/** Konteks promo yang dibaca dari DB + SettingsStore untuk satu Order. */
data class KonteksPromo(
    val kalkulator: PriceCalculator,
    /** Langkah poin yang dipakai (agar CheckoutUseCase tahu berapa poin ditukar). */
    val langkahPoin: LangkahPoin,
    /** Poin yang diperoleh dari total transaksi (dihitung setelah total final diketahui). */
    val perRupiah: Long,
)

class KalkulatorTransaksi(
    private val db: AppDatabase,
    private val settings: SettingsStore,
    private val jam: Jam = Jam.SISTEM,
) {
    suspend fun bangun(order: Order): KonteksPromo {
        val sekarang = jam.sekarang()
        val promos = db.promoDao().ambilPromoBerlaku(order.outletId, sekarang)
        val produkPromo = promos.map { it.productId }.toSet()
        val customer = order.customerId?.let { db.pelangganDao().ambil(it) }
        val persenMember = if (customer?.member == true) settings.diskonMemberPersen.first() else 0
        val voucher = order.voucherId?.let { db.promoDao().ambilVoucherById(it) }
        val perRupiah = settings.poinPerRupiah.first()
        val nilaiPoin = settings.nilaiPoinRupiah.first()
        val maksPersen = settings.maksTukarPoinPersen.first()
        val poinTersedia = if (order.poinDitukar > 0 && customer != null) {
            db.pelangganDao().saldoPoin(customer.id)
        } else {
            0L
        }
        // poinDitukar di Order = jumlah poin yang ingin ditukar (diisi UI keranjang); langkah
        // poin memotong pemakaian ke saldo + batas 50% total.
        val langkahPoin = LangkahPoin(
            poinTersedia = minOf(poinTersedia, order.poinDitukar),
            nilaiPerPoin = nilaiPoin,
            maksPersen = maksPersen,
        )
        return KonteksPromo(
            kalkulator = PriceCalculator(
                promoB1g1 = langkahB1g1(produkPromo),
                diskonMember = langkahMember(persenMember),
                voucher = langkahVoucher(voucher, sekarang),
                poin = langkahPoin,
            ),
            langkahPoin = langkahPoin,
            perRupiah = perRupiah,
        )
    }

    /** Efek samping PAID yang dicatat dalam transaksi checkout yang sama (T19.2, T20.5).
     *  [konteks] HARUS instance yang sama dengan yang dipakai menghitung total transaksi
     *  (agar [LangkahPoin.poinDitukar] sudah terisi dari pemanggilan hitung). */
    suspend fun terapkanEfekLunas(port: PortKasir, order: Order, total: Long, konteks: KonteksPromo, t: Long) {
        val customerId = order.customerId ?: return
        // Poin diperoleh dari total final.
        val diperoleh = poinDiperoleh(total, konteks.perRupiah)
        if (diperoleh > 0) {
            val baris = PointLedger(
                id = idBaru(), outletId = order.outletId, customerId = customerId, orderId = order.id,
                jumlah = diperoleh, jenis = JenisPoin.EARN, createdAt = t, updatedAt = t,
            )
            port.tambahLedger(baris)
            port.antrekanSync(PayloadSync.ledger(baris, t))
        }
        // Poin yang ditukar (sudah dipotong dari total oleh kalkulator).
        val ditukar = konteks.langkahPoin.poinDitukar
        if (ditukar > 0) {
            val baris = PointLedger(
                id = idBaru(), outletId = order.outletId, customerId = customerId, orderId = order.id,
                jumlah = -ditukar, jenis = JenisPoin.REDEEM, createdAt = t, updatedAt = t,
            )
            port.tambahLedger(baris)
            port.antrekanSync(PayloadSync.ledger(baris, t))
        }
        // Kuota voucher bertambah (R31-AC4); saldo cache poin diperbarui.
        order.voucherId?.let { vid ->
            val v = port.ambilVoucherById(vid)
            if (v != null) port.simpanTerpakaiVoucher(vid, v.terpakai + 1, t)
        }
        val saldo = port.saldoPoin(customerId)
        db.pelangganDao().simpanCachePoin(customerId, saldo, t)
    }

    /** Pembalikan efek PAID saat void (T19.5, T20.5): poin diperoleh/ditukar dibatalkan,
     *  kuota voucher dikembalikan. Ledger REVERSAL dicatat agar saldo = Σ ledger tetap benar. */
    suspend fun batalkanEfekLunas(port: PortKasir, order: Order, t: Long) {
        val customerId = order.customerId
        if (customerId != null) {
            for (baris in port.daftarLedgerOrder(order.id)) {
                if (baris.jenis == JenisPoin.REVERSAL) continue
                val balik = PointLedger(
                    id = idBaru(), outletId = order.outletId, customerId = customerId, orderId = order.id,
                    jumlah = -baris.jumlah, jenis = JenisPoin.REVERSAL, createdAt = t, updatedAt = t,
                )
                port.tambahLedger(balik)
                port.antrekanSync(PayloadSync.ledger(balik, t))
            }
            val saldo = port.saldoPoin(customerId)
            db.pelangganDao().simpanCachePoin(customerId, saldo, t)
        }
        order.voucherId?.let { vid ->
            val v = port.ambilVoucherById(vid)
            if (v != null && v.terpakai > 0) port.simpanTerpakaiVoucher(vid, v.terpakai - 1, t)
        }
    }
}
