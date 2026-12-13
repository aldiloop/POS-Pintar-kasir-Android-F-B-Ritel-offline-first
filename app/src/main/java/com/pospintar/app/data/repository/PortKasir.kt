package com.pospintar.app.data.repository

import com.pospintar.app.data.CicilanPiutang
import com.pospintar.app.data.Piutang
import com.pospintar.app.data.ProductPriceTier
import androidx.room.withTransaction
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.BahanBaku
import com.pospintar.app.data.CashMovement
import com.pospintar.app.data.Category
import com.pospintar.app.data.Customer
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.OperasiSync
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Expense
import com.pospintar.app.data.Payment
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.Product
import com.pospintar.app.data.Promo
import com.pospintar.app.data.PurchaseOrder
import com.pospintar.app.data.PurchaseOrderItem
import com.pospintar.app.data.ResepItem
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.Supplier
import com.pospintar.app.data.SyncQueue
import com.pospintar.app.data.User
import com.pospintar.app.data.Voucher
import com.pospintar.app.util.JsonRingkas

/**
 * Akses data yang dibutuhkan alur kasir (keranjang, hold, checkout, void, retur).
 *
 * Use case ([KeranjangUseCase], [CheckoutUseCase]) hanya bergantung pada antarmuka ini sehingga
 * dapat diuji di JVM dengan implementasi in-memory, tanpa emulator. Implementasi aplikasi adalah
 * [RoomPortKasir]; [transaksi] memetakan ke `db.withTransaction` sehingga semua tulis di dalamnya
 * atomik (spec §2.2, T9.2).
 */
interface PortKasir {
    /** Jalankan [blok] atomik. Exception di dalam blok membatalkan semua tulis di dalamnya. */
    suspend fun <T> transaksi(blok: suspend () -> T): T

    suspend fun ambilOutlet(id: String): Outlet?
    suspend fun ambilUser(id: String): User?
    suspend fun ambilProduk(id: String): Product?

    suspend fun ambilOrder(id: String): Order?
    suspend fun keranjangAktif(outletId: String, kasirId: String): Order?
    suspend fun simpanOrder(order: Order)
    suspend fun jumlahOrderTerbukaPerMeja(tableId: String): Int
    /** Bill OPEN (tidak terhapus) pada meja, urut createdAt terlama dulu. */
    suspend fun orderTerbukaPerMeja(tableId: String): List<Order>
    /** Sub-bill (tidak terhapus) yang dipecah langsung dari order [splitDariId]. */
    suspend fun ambilOrderPecahan(splitDariId: String): List<Order>
    suspend fun ambilItem(orderId: String): List<OrderItem>
    suspend fun simpanItem(item: OrderItem)

    suspend fun ambilPayment(orderId: String): List<Payment>
    suspend fun tambahPayment(payment: Payment)
    suspend fun simpanPayment(payment: Payment)
    suspend fun ambilPaymentById(id: String): Payment?
    /** Payment PENDING yang punya gatewayOrderId (untuk lanjut verifikasi, T13A.4). */
    suspend fun daftarPaymentPendingGateway(): List<Payment>
    /** Payment manual SUCCESS yang punya gatewayOrderId (rekonsiliasi, T13A.10). */
    suspend fun daftarPaymentManualGateway(): List<Payment>

    suspend fun tambahMutasi(mutasi: StockMovement)
    suspend fun ubahStok(productId: String, delta: Int, waktu: Long)
    suspend fun tambahKas(kas: CashMovement)

    // --- Bahan baku / resep (HPP menu otomatis) ---
    suspend fun ambilBahan(id: String): BahanBaku?
    suspend fun ambilResep(productId: String): List<ResepItem>
    /** Ubah stok bahan sebesar [delta] (negatif = pemakaian saat penjualan). */
    suspend fun ubahStokBahan(id: String, delta: Double, waktu: Long)

    /** Nomor struk terakhir dengan [prefiks] (contoh `TPD-20241204-`) di outlet. */
    suspend fun nomorStrukTerakhir(outletId: String, prefiks: String): String?

    /** Shift terbuka milik kasir. Data shift diisi mulai T17. */
    suspend fun shiftTerbuka(outletId: String, kasirId: String): Shift?

    // --- Kontrol toko (R47) ---
    suspend fun ambilTier(productId: String): List<ProductPriceTier>
    suspend fun piutangOrder(orderId: String): Piutang?
    /** Piutang pelanggan yang belum lunas dan tidak dibatalkan (dasar batas kasbon). */
    suspend fun piutangAktifPelanggan(customerId: String): List<Piutang>
    suspend fun simpanPiutang(piutang: Piutang)
    suspend fun tambahCicilan(cicilan: CicilanPiutang)
    suspend fun jumlahCicilan(piutangId: String): Int
    suspend fun ambilCicilan(piutangId: String): List<CicilanPiutang>

    /** Shift terakhir yang sudah ditutup di outlet (modal awal shift otomatis). */
    suspend fun shiftTerakhirSelesai(outletId: String): Shift?

    /** Simpan shift baru (buka shift otomatis saat checkout). */
    suspend fun tambahShift(shift: Shift)

    // --- CRM / promo untuk checkout (T19–T20, R28, R31) ---
    suspend fun ambilCustomer(id: String): Customer?
    suspend fun ambilVoucherById(id: String): Voucher?
    suspend fun ambilPromoBerlaku(outletId: String, sekarang: Long): List<Promo>
    suspend fun saldoPoin(customerId: String): Long
    suspend fun tambahLedger(ledger: PointLedger)
    suspend fun daftarLedgerOrder(orderId: String): List<PointLedger>
    suspend fun simpanTerpakaiVoucher(id: String, terpakai: Int, waktu: Long)

    // --- Self-order (bagian 4) ---
    /** Pesanan self-order yang menunggu (AWAITING_PAYMENT / AWAITING_CASHIER_CONFIRM) di outlet. */
    suspend fun daftarSelfOrderMenunggu(outletId: String): List<Order>
    /** Nomor antrean terbesar dengan [prefiks] ("A-") yang dibuat sejak [sejak] (awal hari). */
    suspend fun nomorAntreanTerakhir(outletId: String, prefiks: String, sejak: Long): String?

    suspend fun antrekanSync(item: SyncQueue)
    suspend fun catatAudit(log: AuditLog)
}

class RoomPortKasir(private val db: AppDatabase) : PortKasir {
    override suspend fun <T> transaksi(blok: suspend () -> T): T = db.withTransaction { blok() }

    override suspend fun ambilOutlet(id: String) = db.outletDao().ambil(id)
    override suspend fun ambilUser(id: String) = db.userDao().ambil(id)
    override suspend fun ambilProduk(id: String) = db.produkDao().ambil(id)

    override suspend fun ambilOrder(id: String) = db.orderDao().ambilOrder(id)
    override suspend fun keranjangAktif(outletId: String, kasirId: String) = db.orderDao().keranjangAktif(outletId, kasirId)
    override suspend fun simpanOrder(order: Order) = db.orderDao().upsertOrder(order)
    override suspend fun jumlahOrderTerbukaPerMeja(tableId: String) = db.orderDao().jumlahOrderTerbukaPerMeja(tableId)
    override suspend fun orderTerbukaPerMeja(tableId: String) = db.orderDao().orderTerbukaPerMeja(tableId)
    override suspend fun ambilOrderPecahan(splitDariId: String) = db.orderDao().ambilOrderPecahan(splitDariId)
    override suspend fun ambilItem(orderId: String) = db.orderDao().ambilItem(orderId)
    override suspend fun simpanItem(item: OrderItem) = db.orderDao().upsertItem(item)

    override suspend fun ambilPayment(orderId: String) = db.orderDao().ambilPayment(orderId)
    override suspend fun tambahPayment(payment: Payment) = db.orderDao().insertPayment(payment)
    override suspend fun simpanPayment(payment: Payment) = db.orderDao().upsertPayment(payment)
    override suspend fun ambilPaymentById(id: String) = db.orderDao().ambilPaymentById(id)
    override suspend fun daftarPaymentPendingGateway() = db.orderDao().daftarPaymentPendingGateway()
    override suspend fun daftarPaymentManualGateway() = db.orderDao().daftarPaymentManualGateway()

    override suspend fun tambahMutasi(mutasi: StockMovement) = db.stokDao().insert(mutasi)
    override suspend fun ubahStok(productId: String, delta: Int, waktu: Long) = db.produkDao().tambahStok(productId, delta, waktu)
    override suspend fun tambahKas(kas: CashMovement) = db.shiftDao().insertKas(kas)

    override suspend fun ambilBahan(id: String) = db.bahanBakuDao().ambil(id)
    override suspend fun ambilResep(productId: String) = db.resepDao().ambilPerProduk(productId)
    override suspend fun ubahStokBahan(id: String, delta: Double, waktu: Long) = db.bahanBakuDao().tambahStok(id, delta, waktu)

    // Prefiks hanya berisi A–Z, 0–9, dan '-' (NomorStrukGenerator) sehingga aman sebagai pola LIKE.
    override suspend fun nomorStrukTerakhir(outletId: String, prefiks: String) =
        db.orderDao().nomorStrukTerakhir(outletId, "$prefiks%")

    override suspend fun shiftTerbuka(outletId: String, kasirId: String) = db.shiftDao().ambilShiftTerbuka(outletId, kasirId)
    override suspend fun ambilTier(productId: String) = db.tokoDao().tierProduk(productId)
    override suspend fun piutangOrder(orderId: String) = db.tokoDao().piutangOrder(orderId)
    override suspend fun piutangAktifPelanggan(customerId: String) = db.tokoDao().piutangAktifPelanggan(customerId)
    override suspend fun simpanPiutang(piutang: Piutang) = db.tokoDao().upsertPiutang(piutang)
    override suspend fun tambahCicilan(cicilan: CicilanPiutang) = db.tokoDao().insertCicilan(cicilan)
    override suspend fun jumlahCicilan(piutangId: String) = db.tokoDao().jumlahCicilan(piutangId)
    override suspend fun ambilCicilan(piutangId: String) = db.tokoDao().ambilCicilan(piutangId)
    override suspend fun shiftTerakhirSelesai(outletId: String) = db.shiftDao().ambilShiftTerakhirSelesai(outletId)
    override suspend fun tambahShift(shift: Shift) = db.shiftDao().insert(shift)

    override suspend fun ambilCustomer(id: String) = db.pelangganDao().ambil(id)
    override suspend fun ambilVoucherById(id: String) = db.promoDao().ambilVoucherById(id)
    override suspend fun ambilPromoBerlaku(outletId: String, sekarang: Long) = db.promoDao().ambilPromoBerlaku(outletId, sekarang)
    override suspend fun saldoPoin(customerId: String) = db.pelangganDao().saldoPoin(customerId)
    override suspend fun tambahLedger(ledger: PointLedger) = db.pelangganDao().insertLedger(ledger)
    override suspend fun daftarLedgerOrder(orderId: String) = db.pelangganDao().daftarLedgerOrder(orderId)
    override suspend fun simpanTerpakaiVoucher(id: String, terpakai: Int, waktu: Long) = db.promoDao().simpanTerpakai(id, terpakai, waktu)

    override suspend fun daftarSelfOrderMenunggu(outletId: String) = db.orderDao().daftarSelfOrderMenunggu(outletId)
    // Prefiks hanya huruf A–Z + '-' (AturanSelfOrder.prefiksValid) sehingga aman sebagai pola LIKE.
    override suspend fun nomorAntreanTerakhir(outletId: String, prefiks: String, sejak: Long) =
        db.orderDao().nomorAntreanTerakhir(outletId, "$prefiks%", sejak)

    override suspend fun antrekanSync(item: SyncQueue) {
        db.syncDao().antrekan(item)
    }

    override suspend fun catatAudit(log: AuditLog) = db.auditDao().insert(log)
}

/**
 * Payload entri SyncQueue untuk record kasir (T9.2, R9-AC2, R10-AC2). Hanya kolom data
 * transaksi; tidak pernah berisi hash PIN, kode pemulihan, token, atau nomor kartu (R43-AC7).
 * Format final ditetapkan di T10.1: nama entityType = nama tabel; payload = JSON datar semua
 * kolom data record (tanpa kolom turunan seperti cache `stok`, tanpa status meja/bill lokal).
 */
object PayloadSync {
    const val ORDER = "orders"
    const val ORDER_ITEM = "order_items"
    const val PAYMENT = "payments"
    const val STOCK_MOVEMENT = "stock_movements"
    const val CASH_MOVEMENT = "cash_movements"
    const val AUDIT_LOG = "audit_logs"

    fun entri(entityType: String, entityId: String, outletId: String, payload: String, waktu: Long) = SyncQueue(
        entityType = entityType, entityId = entityId, outletId = outletId, operasi = OperasiSync.UPSERT,
        payload = payload, updatedAt = waktu, createdAt = waktu,
    )

    fun order(o: Order, t: Long) = entri(
        ORDER, o.id, o.outletId,
        JsonRingkas().str("id", o.id).str("outletId", o.outletId).str("nomorStruk", o.nomorStruk)
            .str("tableId", o.tableId).str("customerId", o.customerId).str("shiftId", o.shiftId)
            .str("kasirId", o.kasirId).str("status", o.status.name).str("label", o.label)
            .num("subtotal", o.subtotal).num("diskon", o.diskon).num("total", o.total)
            .num("service", o.service).num("servicePersen", o.servicePersen.toLong())
            .num("pajak", o.pajak).num("pajakPersen", o.pajakPersen.toLong()).str("jenisPajak", o.jenisPajak.name)
            .num("pembulatan", o.pembulatan)
            .bool("perluCekMutasi", o.perluCekMutasi).num("dibayarPada", o.dibayarPada)
            .bool("perluTinjauBayar", o.perluTinjauBayar).str("alasanTinjauBayar", o.alasanTinjauBayar)
            // v13: jejak konfirmasi pembayaran. fotoBuktiPath sengaja TIDAK dikirim (berkas lokal, privasi).
            .str("statusVerifikasi", o.statusVerifikasi?.name).num("dikonfirmasiPada", o.dikonfirmasiPada)
            .str("dikonfirmasiOleh", o.dikonfirmasiOleh).num("direkonsiliasiPada", o.direkonsiliasiPada)
            // v14: self-order (pesanan menunggu dari tablet terlihat di perangkat kasir lewat sync).
            .str("sumber", o.sumber.name).str("nomorAntrean", o.nomorAntrean).num("kedaluwarsaPada", o.kedaluwarsaPada)
            .str("perangkatSelfOrder", o.perangkatSelfOrder).num("createdAt", o.createdAt)
            .str("alasanVoid", o.alasanVoid).num("updatedAt", o.updatedAt).selesai(),
        t,
    )

    fun item(i: OrderItem, t: Long) = entri(
        ORDER_ITEM, i.id, i.outletId,
        JsonRingkas().str("id", i.id).str("orderId", i.orderId).str("productId", i.productId)
            .str("namaSnapshot", i.namaSnapshot).num("hargaSnapshot", i.hargaSnapshot)
            .num("hppSnapshot", i.hppSnapshot).num("qty", i.qty).num("qtyRetur", i.qtyRetur)
            .num("diskonItem", i.diskonItem).str("catatan", i.catatan)
            .num("faktorSatuan", i.faktorSatuan).str("satuanSnapshot", i.satuanSnapshot)
            .str("modifierTeks", i.modifierTeks).str("modifierKunci", i.modifierKunci).num("updatedAt", i.updatedAt)
            .num("deletedAt", i.deletedAt).selesai(),
        t,
    )

    fun payment(p: Payment, t: Long) = entri(
        PAYMENT, p.id, p.outletId,
        JsonRingkas().str("id", p.id).str("orderId", p.orderId).str("metode", p.metode.name)
            .num("jumlah", p.jumlah).num("kembalian", p.kembalian).str("status", p.status.name)
            .str("verifikasi", p.verifikasi.name).str("dibuatOleh", p.dibuatOleh)
            .num("dikembalikanPada", p.dikembalikanPada).str("dikembalikanOleh", p.dikembalikanOleh)
            .num("updatedAt", p.updatedAt).selesai(),
        t,
    )

    fun mutasi(m: StockMovement, t: Long) = entri(
        STOCK_MOVEMENT, m.id, m.outletId,
        JsonRingkas().str("id", m.id).str("productId", m.productId).str("jenis", m.jenis.name)
            .num("qty", m.qty).str("refId", m.refId).str("catatan", m.catatan).str("userId", m.userId)
            .num("createdAt", m.createdAt).selesai(),
        t,
    )

    fun kas(k: CashMovement, t: Long) = entri(
        CASH_MOVEMENT, k.id, k.outletId,
        JsonRingkas().str("id", k.id).str("shiftId", k.shiftId).str("jenis", k.jenis.name)
            .num("jumlah", k.jumlah).str("alasan", k.alasan).str("refId", k.refId).str("userId", k.userId)
            .num("createdAt", k.createdAt).selesai(),
        t,
    )

    fun audit(a: AuditLog, t: Long) = entri(
        AUDIT_LOG, a.id, a.outletId,
        JsonRingkas().str("id", a.id).str("userId", a.userId).str("aksi", a.aksi).str("refId", a.refId)
            .str("alasan", a.alasan).str("detail", a.detail).num("waktu", a.waktu).selesai(),
        t,
    )

    // -- Builder T10.1: record master/CRM yang diubah di luar alur kasir. -----------------
    // Stok produk TIDAK ikut payload: stok = stokAwal + Σ StockMovement (R43-AC6), dan mutasi
    // sudah antre sendiri lewat [mutasi]. Status meja juga tidak ikut: lokal per perangkat
    // (R43-AC7) — yang disinkronkan hanya nomor/nama meja, bukan status/billAktifId.

    const val PRODUCT = "products"
    const val CATEGORY = "categories"
    const val TABLE = "dining_tables"
    const val OUTLET = "outlets"
    const val CUSTOMER = "customers"
    const val POINT_LEDGER = "point_ledger"
    const val USER = "users"

    /**
     * Payload pengguna: tanpa hash PIN / kode pemulihan — keduanya hanya di SecureStore (R43-AC7).
     * Owner punya `outletId` null (semua outlet); antrean memakai "" sebagai sentinel outlet.
     */
    fun pengguna(u: User, t: Long) = entri(
        USER, u.id, u.outletId ?: "",
        JsonRingkas().str("id", u.id).str("outletId", u.outletId).str("nama", u.nama)
            .str("peran", u.peran.name).bool("aktif", u.aktif).bool("pinDemo", u.pinDemo)
            .num("updatedAt", u.updatedAt).num("deletedAt", u.deletedAt).selesai(),
        t,
    )

    fun produk(p: Product, t: Long) = entri(
        PRODUCT, p.id, p.outletId,
        JsonRingkas().str("id", p.id).str("outletId", p.outletId).str("categoryId", p.categoryId)
            .str("nama", p.nama).str("sku", p.sku).str("barcode", p.barcode)
            .num("hargaJual", p.hargaJual).num("hpp", p.hpp).num("biayaLain", p.biayaLain)
            .num("biayaTenagaKerja", p.biayaTenagaKerja).num("biayaOverhead", p.biayaOverhead)
            .str("caraHitungHpp", p.caraHitungHpp.name).num("hasilBatchPorsi", p.hasilBatchPorsi)
            .num("stokAwal", p.stokAwal)
            .num("stokMinimum", p.stokMinimum).bool("lacakStok", p.lacakStok)
            .str("tipe", p.tipe.name).bool("aktif", p.aktif)
            .bool("isFavorit", p.isFavorit).str("satuan", p.satuan)
            .str("satuanBesar", p.satuanBesar).num("isiSatuanBesar", p.isiSatuanBesar).num("hargaSatuanBesar", p.hargaSatuanBesar)
            .bool("isKonsinyasi", p.isKonsinyasi).str("namaPenitip", p.namaPenitip)
            .num("updatedAt", p.updatedAt).num("deletedAt", p.deletedAt).selesai(),
        t,
    )

    fun kategori(k: Category, t: Long) = entri(
        CATEGORY, k.id, k.outletId,
        JsonRingkas().str("id", k.id).str("outletId", k.outletId).str("nama", k.nama)
            .num("urutan", k.urutan).num("updatedAt", k.updatedAt).num("deletedAt", k.deletedAt).selesai(),
        t,
    )

    fun meja(m: DiningTable, t: Long) = entri(
        TABLE, m.id, m.outletId,
        JsonRingkas().str("id", m.id).str("outletId", m.outletId).num("nomor", m.nomor)
            .str("nama", m.nama).num("updatedAt", m.updatedAt).num("deletedAt", m.deletedAt).selesai(),
        t,
    )

    fun outlet(o: Outlet, t: Long) = entri(
        OUTLET, o.id, o.id,
        JsonRingkas().str("id", o.id).str("nama", o.nama).str("alamat", o.alamat)
            .str("kodeStruk", o.kodeStruk).str("mode", o.mode.name)
            .num("servicePersen", o.servicePersen.toLong()).num("pajakPersen", o.pajakPersen.toLong())
            .str("jenisPajak", o.jenisPajak.name).num("pembulatan", o.pembulatan.toLong())
            .num("updatedAt", o.updatedAt).num("deletedAt", o.deletedAt).selesai(),
        t,
    )

    fun pelanggan(c: Customer, t: Long) = entri(
        CUSTOMER, c.id, c.outletId,
        JsonRingkas().str("id", c.id).str("outletId", c.outletId).str("nama", c.nama)
            .str("telepon", c.telepon).bool("member", c.member)
            .num("persetujuanPada", c.persetujuanPada).num("dianonimkanPada", c.dianonimkanPada)
            .num("updatedAt", c.updatedAt).num("deletedAt", c.deletedAt).selesai(),
        t,
    )

    fun ledger(l: PointLedger, t: Long) = entri(
        POINT_LEDGER, l.id, l.outletId,
        JsonRingkas().str("id", l.id).str("outletId", l.outletId).str("customerId", l.customerId)
            .str("orderId", l.orderId).num("jumlah", l.jumlah).str("jenis", l.jenis.name)
            .num("updatedAt", l.updatedAt).num("deletedAt", l.deletedAt).selesai(),
        t,
    )

    // -- Builder T10A.10: pendaftaran awal sync (initial push). ----------------------
    const val SUPPLIER = "suppliers"
    const val PURCHASE_ORDER = "purchase_orders"
    const val PURCHASE_ORDER_ITEM = "purchase_order_items"
    const val SHIFT = "shifts"
    const val EXPENSE = "expenses"
    const val PROMO = "promos"
    const val VOUCHER = "vouchers"

    fun supplier(s: Supplier, t: Long) = entri(
        SUPPLIER, s.id, s.outletId,
        JsonRingkas().str("id", s.id).str("outletId", s.outletId).str("nama", s.nama)
            .str("telepon", s.telepon).str("alamat", s.alamat).str("catatan", s.catatan)
            .num("updatedAt", s.updatedAt).num("deletedAt", s.deletedAt).selesai(),
        t,
    )

    fun purchaseOrder(p: PurchaseOrder, t: Long) = entri(
        PURCHASE_ORDER, p.id, p.outletId,
        JsonRingkas().str("id", p.id).str("outletId", p.outletId).str("supplierId", p.supplierId)
            .str("status", p.status.name).num("tanggal", p.tanggal).num("total", p.total)
            .str("catatan", p.catatan).num("diterimaPada", p.diterimaPada).num("dibayarPada", p.dibayarPada)
            .num("updatedAt", p.updatedAt).num("deletedAt", p.deletedAt).selesai(),
        t,
    )

    fun purchaseOrderItem(i: PurchaseOrderItem, t: Long) = entri(
        PURCHASE_ORDER_ITEM, i.id, i.outletId,
        JsonRingkas().str("id", i.id).str("outletId", i.outletId).str("poId", i.poId)
            .str("productId", i.productId).num("qtyPesan", i.qtyPesan).num("qtyDiterima", i.qtyDiterima)
            .num("hargaBeli", i.hargaBeli).num("updatedAt", i.updatedAt).num("deletedAt", i.deletedAt).selesai(),
        t,
    )

    fun shift(s: Shift, t: Long) = entri(
        SHIFT, s.id, s.outletId,
        JsonRingkas().str("id", s.id).str("outletId", s.outletId).str("kasirId", s.kasirId)
            .num("mulai", s.mulai).num("selesai", s.selesai).num("modalAwal", s.modalAwal)
            .num("kasAkhirTercatat", s.kasAkhirTercatat).num("kasAkhirSistem", s.kasAkhirSistem)
            .num("selisih", s.selisih).num("updatedAt", s.updatedAt).num("deletedAt", s.deletedAt).selesai(),
        t,
    )

    fun expense(e: Expense, t: Long) = entri(
        EXPENSE, e.id, e.outletId,
        JsonRingkas().str("id", e.id).str("outletId", e.outletId).str("kategori", e.kategori)
            .num("jumlah", e.jumlah).num("tanggal", e.tanggal).str("catatan", e.catatan)
            .str("userId", e.userId).num("updatedAt", e.updatedAt).num("deletedAt", e.deletedAt).selesai(),
        t,
    )

    fun promo(p: Promo, t: Long) = entri(
        PROMO, p.id, p.outletId,
        JsonRingkas().str("id", p.id).str("outletId", p.outletId).str("jenis", p.jenis.name)
            .str("productId", p.productId).num("mulai", p.mulai).num("selesai", p.selesai)
            .bool("aktif", p.aktif).num("updatedAt", p.updatedAt).num("deletedAt", p.deletedAt).selesai(),
        t,
    )

    fun voucher(v: Voucher, t: Long) = entri(
        VOUCHER, v.id, v.outletId,
        JsonRingkas().str("id", v.id).str("outletId", v.outletId).str("kode", v.kode)
            .str("jenis", v.jenis.name).num("nilai", v.nilai).num("minBelanja", v.minBelanja)
            .num("maksPotongan", v.maksPotongan).num("kuota", v.kuota)
            .num("berlakuSampai", v.berlakuSampai).bool("aktif", v.aktif)
            .num("updatedAt", v.updatedAt).num("deletedAt", v.deletedAt).selesai(),
        t,
    )
}
