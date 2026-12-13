package com.pospintar.app.data.repository

import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.CashMovement
import com.pospintar.app.data.CicilanPiutang
import com.pospintar.app.data.Customer
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Piutang
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.Product
import com.pospintar.app.data.ProductPriceTier
import com.pospintar.app.data.Promo
import com.pospintar.app.data.ResepItem
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.SyncQueue
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.Voucher

/**
 * [PortKasir] in-memory untuk unit test JVM use case (tanpa Room/emulator).
 *
 * Semantik mengikuti [RoomPortKasir] dan query DAO-nya: item/payment yang `deletedAt` terisi
 * tidak dikembalikan, urutan item = ronde lalu createdAt, payment = createdAt, nomor struk
 * terakhir = terpanjang lalu terbesar, shift terbuka = `selesai` null. [transaksi] memulihkan
 * semua data bila blok melempar exception (meniru rollback `withTransaction`); transaksi
 * bersarang ikut transaksi terluar.
 */
class PortKasirMemori : PortKasir {
    val outlet = linkedMapOf<String, Outlet>()
    val user = linkedMapOf<String, User>()
    val produk = linkedMapOf<String, Product>()
    val order = linkedMapOf<String, Order>()
    val item = linkedMapOf<String, OrderItem>()
    val payment = linkedMapOf<String, Payment>()
    val bahan = linkedMapOf<String, BahanBaku>()
    val resep = mutableListOf<ResepItem>()
    val shift = linkedMapOf<String, Shift>()
    val tier = mutableListOf<ProductPriceTier>()
    val piutang = linkedMapOf<String, Piutang>()
    val cicilan = mutableListOf<CicilanPiutang>()
    val customer = linkedMapOf<String, Customer>()
    val voucher = linkedMapOf<String, Voucher>()
    val promo = mutableListOf<Promo>()
    val ledger = mutableListOf<PointLedger>()
    val mutasi = mutableListOf<StockMovement>()
    val kas = mutableListOf<CashMovement>()
    val audit = mutableListOf<AuditLog>()
    val sync = mutableListOf<SyncQueue>()

    private var kedalaman = 0

    override suspend fun <T> transaksi(blok: suspend () -> T): T {
        if (kedalaman > 0) return blok()
        val cadangan = Cadangan()
        kedalaman++
        try {
            return blok()
        } catch (e: Throwable) {
            cadangan.pulihkan()
            throw e
        } finally {
            kedalaman--
        }
    }

    /** Salinan dangkal semua koleksi; record adalah data class immutable sehingga cukup. */
    private inner class Cadangan {
        private val peta: List<Pair<MutableMap<String, Any>, Map<String, Any>>> =
            listOf(outlet, user, produk, order, item, payment, bahan, shift, piutang, customer, voucher)
                .map {
                    @Suppress("UNCHECKED_CAST")
                    val m = it as MutableMap<String, Any>
                    m to LinkedHashMap(m)
                }
        private val daftar: List<Pair<MutableList<Any>, List<Any>>> =
            listOf(resep, tier, cicilan, promo, ledger, mutasi, kas, audit, sync)
                .map {
                    @Suppress("UNCHECKED_CAST")
                    val l = it as MutableList<Any>
                    l to ArrayList(l)
                }

        fun pulihkan() {
            for ((m, isi) in peta) { m.clear(); m.putAll(isi) }
            for ((l, isi) in daftar) { l.clear(); l.addAll(isi) }
        }
    }

    override suspend fun ambilOutlet(id: String) = outlet[id]
    override suspend fun ambilUser(id: String) = user[id]
    override suspend fun ambilProduk(id: String) = produk[id]

    override suspend fun ambilOrder(id: String) = order[id]
    override suspend fun keranjangAktif(outletId: String, kasirId: String) = order.values
        .filter { it.outletId == outletId && it.kasirId == kasirId && it.status == StatusOrder.OPEN && it.deletedAt == null }
        .maxByOrNull { it.updatedAt }
    override suspend fun simpanOrder(order: Order) { this.order[order.id] = order }
    override suspend fun jumlahOrderTerbukaPerMeja(tableId: String) =
        order.values.count { it.tableId == tableId && it.status == StatusOrder.OPEN && it.deletedAt == null }
    override suspend fun orderTerbukaPerMeja(tableId: String) = order.values
        .filter { it.tableId == tableId && it.status == StatusOrder.OPEN && it.deletedAt == null }
        .sortedWith(compareBy({ it.createdAt }, { it.id }))
    override suspend fun ambilOrderPecahan(splitDariId: String) = order.values
        .filter { it.splitDariId == splitDariId && it.deletedAt == null }
    override suspend fun ambilItem(orderId: String) = item.values
        .filter { it.orderId == orderId && it.deletedAt == null }
        .sortedWith(compareBy({ it.ronde }, { it.createdAt }))
    override suspend fun simpanItem(item: OrderItem) { this.item[item.id] = item }

    override suspend fun ambilPayment(orderId: String) = payment.values
        .filter { it.orderId == orderId && it.deletedAt == null }
        .sortedBy { it.createdAt }
    override suspend fun tambahPayment(payment: Payment) {
        require(payment.id !in this.payment) { "payment ${payment.id} sudah ada" }
        this.payment[payment.id] = payment
    }
    override suspend fun simpanPayment(payment: Payment) { this.payment[payment.id] = payment }
    override suspend fun ambilPaymentById(id: String) = payment[id]
    override suspend fun daftarPaymentPendingGateway() = payment.values
        .filter { it.status == StatusBayar.PENDING && it.gatewayOrderId != null && it.deletedAt == null }
    override suspend fun daftarPaymentManualGateway() = payment.values
        .filter { it.status == StatusBayar.SUCCESS && it.verifikasi == Verifikasi.MANUAL && it.gatewayOrderId != null && it.deletedAt == null }

    override suspend fun tambahMutasi(mutasi: StockMovement) { this.mutasi += mutasi }
    override suspend fun ubahStok(productId: String, delta: Int, waktu: Long) {
        produk[productId]?.let { produk[productId] = it.copy(stok = it.stok + delta, updatedAt = waktu) }
    }
    override suspend fun tambahKas(kas: CashMovement) { this.kas += kas }

    override suspend fun ambilBahan(id: String) = bahan[id]
    override suspend fun ambilResep(productId: String) = resep.filter { it.productId == productId }
    override suspend fun ubahStokBahan(id: String, delta: Double, waktu: Long) {
        bahan[id]?.let { bahan[id] = it.copy(stok = it.stok + delta, updatedAt = waktu) }
    }

    override suspend fun nomorStrukTerakhir(outletId: String, prefiks: String) = order.values
        .filter { it.outletId == outletId && it.nomorStruk?.startsWith(prefiks) == true }
        .mapNotNull { it.nomorStruk }
        .sortedWith(compareByDescending<String> { it.length }.thenByDescending { it })
        .firstOrNull()

    override suspend fun shiftTerbuka(outletId: String, kasirId: String) = shift.values
        .firstOrNull { it.outletId == outletId && it.kasirId == kasirId && it.selesai == null && it.deletedAt == null }

    override suspend fun ambilTier(productId: String) = tier.filter { it.productId == productId }
    override suspend fun piutangOrder(orderId: String) = piutang.values.firstOrNull { it.orderId == orderId }
    override suspend fun piutangAktifPelanggan(customerId: String) = piutang.values
        .filter { it.customerId == customerId && it.sisaHutang > 0 && it.dibatalkanPada == null }
        .sortedBy { it.createdAt }
    override suspend fun simpanPiutang(piutang: Piutang) { this.piutang[piutang.id] = piutang }
    override suspend fun tambahCicilan(cicilan: CicilanPiutang) { this.cicilan += cicilan }
    override suspend fun jumlahCicilan(piutangId: String) = cicilan.count { it.piutangId == piutangId }
    override suspend fun ambilCicilan(piutangId: String) = cicilan.filter { it.piutangId == piutangId }.sortedBy { it.createdAt }
    override suspend fun shiftTerakhirSelesai(outletId: String) = shift.values
        .filter { it.outletId == outletId && it.selesai != null && it.deletedAt == null }
        .maxByOrNull { it.selesai!! }
    override suspend fun tambahShift(shift: Shift) { this.shift[shift.id] = shift }

    override suspend fun ambilCustomer(id: String) = customer[id]
    override suspend fun ambilVoucherById(id: String) = voucher[id]
    override suspend fun ambilPromoBerlaku(outletId: String, sekarang: Long): List<Promo> =
        error("tidak dipakai di uji")
    override suspend fun saldoPoin(customerId: String) = ledger.filter { it.customerId == customerId && it.deletedAt == null }.sumOf { it.jumlah }
    override suspend fun tambahLedger(ledger: PointLedger) { this.ledger += ledger }
    override suspend fun daftarLedgerOrder(orderId: String) = ledger.filter { it.orderId == orderId }
    override suspend fun simpanTerpakaiVoucher(id: String, terpakai: Int, waktu: Long) {
        voucher[id]?.let { voucher[id] = it.copy(terpakai = terpakai, updatedAt = waktu) }
    }

    override suspend fun daftarSelfOrderMenunggu(outletId: String) = order.values
        .filter {
            it.outletId == outletId && it.sumber == com.pospintar.app.data.SumberPesanan.SELF_ORDER && it.deletedAt == null &&
                it.status in setOf(StatusOrder.AWAITING_PAYMENT, StatusOrder.AWAITING_CASHIER_CONFIRM)
        }
        .sortedWith(compareBy({ it.createdAt }, { it.id }))

    override suspend fun nomorAntreanTerakhir(outletId: String, prefiks: String, sejak: Long) = order.values
        .filter { it.outletId == outletId && it.createdAt >= sejak && it.nomorAntrean?.startsWith(prefiks) == true }
        .mapNotNull { it.nomorAntrean }
        .maxWithOrNull(compareBy({ it.length }, { it }))

    override suspend fun antrekanSync(item: SyncQueue) { sync += item }
    override suspend fun catatAudit(log: AuditLog) { audit += log }
}
