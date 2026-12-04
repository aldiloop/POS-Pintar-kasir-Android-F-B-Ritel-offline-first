package com.pospintar.app.sync

import androidx.room.withTransaction
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.repository.PayloadSync
import kotlinx.coroutines.flow.first

/**
 * Pendaftaran awal sync (T10A.10, R44-AC2): saat Owner mengaktifkan sinkronisasi untuk pertama
 * kali (setelah "Tes Koneksi" berhasil), semua data dalam cakupan (R43-AC7) didaftarkan ke
 * SyncQueue agar push pertama mengirim seluruh isi HP ini ke server.
 *
 * - Berjalan dalam satu transaksi; bila sudah ada antrean untuk record yang sama, tidak
 *   diduplikasi (idempotensi: aktivasi ulang tidak menggandakan antrean).
 * - Cakupan sama dengan pull: master, transaksi final (PAID/VOID/MERGED + item + payment),
 *   shift tertutup, pengeluaran, PO, mutasi stok, kas, ledger poin, audit, promo, voucher.
 *   Bill OPEN/HELD, status meja, hash PIN, dan kode pemulihan TIDAK didaftarkan (R43-AC7).
 * - Mengembalikan jumlah entri baru yang didaftarkan (untuk indikator progres di layar).
 */
class PendaftaranAwal(private val db: AppDatabase) {

    suspend fun daftarkanSemua(jamSekarang: Long): Int {
        var jumlah = 0
        db.withTransaction {
            val sudahAda = db.syncDao().ambilBatch(Int.MAX_VALUE)
                .map { it.entityType to it.entityId }.toSet()
            suspend fun antrekan(entri: com.pospintar.app.data.SyncQueue): Boolean {
                if (sudahAda.contains(entri.entityType to entri.entityId)) return false
                db.syncDao().antrekan(entri)
                jumlah++
                return true
            }
            for (outlet in db.outletDao().observeSemua().first()) {
                val outletId = outlet.id
                antrekan(PayloadSync.outlet(outlet, jamSekarang))
                for (user in db.userDao().ambilSemua()) {
                    if (user.outletId == null || user.outletId == outletId) {
                        antrekan(PayloadSync.pengguna(user, jamSekarang))
                    }
                }
                for (kategori in db.produkDao().ambilKategori(outletId)) {
                    antrekan(PayloadSync.kategori(kategori, jamSekarang))
                }
                for (produk in db.produkDao().daftarProduk(outletId)) {
                    antrekan(PayloadSync.produk(produk, jamSekarang))
                }
                for (meja in db.mejaDao().observeMeja(outletId).first()) {
                    antrekan(PayloadSync.meja(meja, jamSekarang))
                }
                for (pelanggan in db.pelangganDao().daftarPelanggan(outletId)) {
                    antrekan(PayloadSync.pelanggan(pelanggan, jamSekarang))
                }
                for (ledger in db.pelangganDao().daftarLedger(outletId)) {
                    antrekan(PayloadSync.ledger(ledger, jamSekarang))
                }
                for (promo in db.promoDao().observePromo(outletId).first()) {
                    antrekan(PayloadSync.promo(promo, jamSekarang))
                }
                for (voucher in db.promoDao().daftarVoucher(outletId)) {
                    antrekan(PayloadSync.voucher(voucher, jamSekarang))
                }
                for (supplier in db.pembelianDao().observeSupplier(outletId).first()) {
                    antrekan(PayloadSync.supplier(supplier, jamSekarang))
                }
                for (po in db.pembelianDao().observePo(outletId).first()) {
                    antrekan(PayloadSync.purchaseOrder(po, jamSekarang))
                    for (item in db.pembelianDao().ambilItemPo(po.id)) {
                        antrekan(PayloadSync.purchaseOrderItem(item, jamSekarang))
                    }
                }
                for (mutasi in db.stokDao().daftarMutasi(outletId)) {
                    antrekan(PayloadSync.mutasi(mutasi, jamSekarang))
                }
                for (shift in db.shiftDao().daftarShift(outletId)) {
                    antrekan(PayloadSync.shift(shift, jamSekarang))
                    for (kas in db.shiftDao().observeKas(shift.id).first()) {
                        antrekan(PayloadSync.kas(kas, jamSekarang))
                    }
                }
                for (pengeluaran in db.expenseDao().daftarExpense(outletId)) {
                    antrekan(PayloadSync.expense(pengeluaran, jamSekarang))
                }
                for (order in db.orderDao().daftarOrderFinal(outletId)) {
                    antrekan(PayloadSync.order(order, jamSekarang))
                    for (item in db.orderDao().ambilItem(order.id)) {
                        antrekan(PayloadSync.item(item, jamSekarang))
                    }
                    for (payment in db.orderDao().ambilPayment(order.id)) {
                        antrekan(PayloadSync.payment(payment, jamSekarang))
                    }
                }
                for (audit in db.auditDao().daftarAudit(outletId)) {
                    antrekan(PayloadSync.audit(audit, jamSekarang))
                }
            }
        }
        return jumlah
    }
}
