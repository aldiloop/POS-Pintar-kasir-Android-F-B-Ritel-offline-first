package com.pospintar.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.pospintar.app.data.CashMovement
import com.pospintar.app.data.Expense
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusOrder
import kotlinx.coroutines.flow.Flow

/** Baris daftar transaksi ditahan (R8-AC2): label, waktu, jumlah item, total. */
data class RingkasanDitahan(
    val id: String,
    val label: String?,
    val updatedAt: Long,
    val total: Long,
    val jumlahItem: Int,
)

/** Kas masuk bersih satu metode pembayaran (T16, R23-AC2). */
data class KasPerMetode(val metode: com.pospintar.app.data.MetodeBayar, val total: Long)

/** Satu baris produk terlaris (T16, R24-AC1). */
data class ProdukTerlaris(val productId: String, val nama: String, val qty: Long, val omzet: Long)

/** Omzet satu hari untuk grafik batang (T16, R24-AC2). Tanggal format `yyyy-MM-dd`. */
data class OmzetHarian(val tanggal: String, val omzet: Long)

/** Omzet satu jam untuk grafik per jam (T16.6, R24-AC2). Jam 0–23 waktu perangkat. */
/** Omzet per sumber pesanan (bagian 4). */
data class OmzetPerSumber(val sumber: com.pospintar.app.data.SumberPesanan, val jumlah: Int, val omzet: Long)

data class OmzetPerJam(val jam: Int, val omzet: Long)

@Dao
interface OrderDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrder(order: Order)

    @Upsert
    suspend fun upsertOrder(order: Order)

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun ambilOrder(id: String): Order?

    @Query("SELECT * FROM orders WHERE id = :id")
    fun observeOrder(id: String): Flow<Order?>

    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND status = :status AND deletedAt IS NULL " +
            "ORDER BY updatedAt DESC"
    )
    fun observePerStatus(outletId: String, status: StatusOrder): Flow<List<Order>>

    /** Bill/transaksi yang masih terbuka (OPEN atau HELD), untuk peringatan ganti mode (R4-AC4). */
    @Query(
        "SELECT COUNT(*) FROM orders WHERE outletId = :outletId AND status IN ('OPEN', 'HELD') " +
            "AND deletedAt IS NULL AND (tableId IS NOT NULL OR status = 'HELD' OR subtotal > 0)"
    )
    suspend fun jumlahBillTerbuka(outletId: String): Int

    /**
     * Nomor struk terakhir dengan prefiks tertentu (contoh `TPD-20241204-%`). Diurutkan panjang lalu
     * leksikografis agar urutan > 9999 tetap benar (T9.3).
     */
    @Query(
        "SELECT nomorStruk FROM orders WHERE outletId = :outletId AND nomorStruk LIKE :pola " +
            "ORDER BY LENGTH(nomorStruk) DESC, nomorStruk DESC LIMIT 1"
    )
    suspend fun nomorStrukTerakhir(outletId: String, pola: String): String?

    /** Transaksi PAID semua outlet sejak waktu tertentu (pengingat backup, R38-AC10/AC11). */
    @Query("SELECT COUNT(*) FROM orders WHERE status = 'PAID' AND deletedAt IS NULL AND dibayarPada > :sejak")
    suspend fun jumlahDibayarSejak(sejak: Long): Int

    @Query("SELECT COUNT(*) FROM orders WHERE status = 'PAID' AND deletedAt IS NULL AND dibayarPada > :sejak")
    fun observeJumlahDibayarSejak(sejak: Long): Flow<Int>

    /**
     * Keranjang aktif kasir (T8.1, R7-AC6): Order OPEN tanpa meja milik kasir ini. Bertahan dari
     * kill proses karena tersimpan di Room. Order yang sudah dibayar lewat gateway tetapi menunggu
     * tinjauan (perluTinjauBayar, H-03) tidak dipakai lagi sebagai keranjang.
     */
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND kasirId = :kasirId AND status = 'OPEN' " +
            "AND tableId IS NULL AND perluTinjauBayar = 0 AND deletedAt IS NULL ORDER BY updatedAt DESC LIMIT 1"
    )
    suspend fun keranjangAktif(outletId: String, kasirId: String): Order?

    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND kasirId = :kasirId AND status = 'OPEN' " +
            "AND tableId IS NULL AND perluTinjauBayar = 0 AND deletedAt IS NULL ORDER BY updatedAt DESC LIMIT 1"
    )
    fun observeKeranjangAktif(outletId: String, kasirId: String): Flow<Order?>

    @Query(
        "SELECT o.id AS id, o.label AS label, o.updatedAt AS updatedAt, o.total AS total, " +
            "COALESCE((SELECT SUM(i.qty) FROM order_items i WHERE i.orderId = o.id AND i.deletedAt IS NULL), 0) " +
            "AS jumlahItem FROM orders o WHERE o.outletId = :outletId AND o.status = 'HELD' " +
            "AND o.deletedAt IS NULL ORDER BY o.updatedAt DESC"
    )
    fun observeRingkasanDitahan(outletId: String): Flow<List<RingkasanDitahan>>

    /** Riwayat transaksi selesai (PAID/VOID) terbaru, untuk cetak ulang/void/retur (T9A.7). */
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND status IN ('PAID', 'VOID') " +
            "AND nomorStruk IS NOT NULL AND deletedAt IS NULL ORDER BY dibayarPada DESC LIMIT :batas"
    )
    fun observeRiwayat(outletId: String, batas: Int): Flow<List<Order>>

    // --- Item ---
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND status IN ('PAID', 'VOID', 'MERGED') AND deletedAt IS NULL"
    )
    suspend fun daftarOrderFinal(outletId: String): List<Order>

    /** Order OPEN tanpa meja milik kasir (T17.4): tutup shift ditolak bila masih ada. */
    @Query(
        "SELECT COUNT(*) FROM orders WHERE outletId = :outletId AND kasirId = :kasirId AND status = 'OPEN' " +
            "AND tableId IS NULL AND deletedAt IS NULL"
    )
    suspend fun jumlahOpenTanpaMeja(outletId: String, kasirId: String): Int

    /** Jumlah bill OPEN pada satu meja (T12.4: meja kosong hanya bila tidak ada sisa bill). */
    @Query("SELECT COUNT(*) FROM orders WHERE tableId = :tableId AND status = 'OPEN' AND deletedAt IS NULL")
    suspend fun jumlahOrderTerbukaPerMeja(tableId: String): Int

    /** Bill OPEN pada satu meja, terlama dulu (B3: billAktifId dialihkan ke sisa sub-bill). */
    @Query("SELECT * FROM orders WHERE tableId = :tableId AND status = 'OPEN' AND deletedAt IS NULL ORDER BY createdAt, id")
    suspend fun orderTerbukaPerMeja(tableId: String): List<Order>

    /** Sub-bill hasil split langsung dari [splitDariId] (B4: batas manual per keluarga split). */
    @Query("SELECT * FROM orders WHERE splitDariId = :splitDariId AND deletedAt IS NULL")
    suspend fun ambilOrderPecahan(splitDariId: String): List<Order>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId AND deletedAt IS NULL ORDER BY ronde, createdAt")
    fun observeItem(orderId: String): Flow<List<OrderItem>>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId AND deletedAt IS NULL ORDER BY ronde, createdAt")
    suspend fun ambilItem(orderId: String): List<OrderItem>

    @Upsert
    suspend fun upsertItem(item: OrderItem)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItemSemua(item: List<OrderItem>)

    // --- Pembayaran ---
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPayment(payment: Payment)

    @Upsert
    suspend fun upsertPayment(payment: Payment)

    @Query("SELECT * FROM payments WHERE orderId = :orderId AND deletedAt IS NULL ORDER BY createdAt")
    fun observePayment(orderId: String): Flow<List<Payment>>

    @Query("SELECT * FROM payments WHERE orderId = :orderId AND deletedAt IS NULL ORDER BY createdAt")
    suspend fun ambilPayment(orderId: String): List<Payment>

    /**
     * Tandai SYNCED setelah push sukses (T10.4). Guard `updatedAt` + `PENDING` agar edit yang
     * terjadi sesudah antrean dibuat tidak salah tertandai SYNCED.
     */
    @Query("UPDATE orders SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiOrderSynced(id: String, updatedAt: Long)

    @Query("UPDATE order_items SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiItemSynced(id: String, updatedAt: Long)

    @Query("UPDATE payments SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiPaymentSynced(id: String, updatedAt: Long)

    /** Cek keberadaan baris/pembayaran (append-only): pull hanya insert bila belum ada (T10A.7). */
    @Query("SELECT * FROM order_items WHERE id = :id")
    suspend fun ambilItemById(id: String): OrderItem?

    @Query("SELECT * FROM payments WHERE id = :id")
    suspend fun ambilPaymentById(id: String): Payment?

    /** Payment PENDING (gateway) yang belum selesai — verifikasi dilanjutkan (T13A.4). */
    @Query("SELECT * FROM payments WHERE status = 'PENDING' AND gatewayOrderId IS NOT NULL AND deletedAt IS NULL")
    suspend fun daftarPaymentPendingGateway(): List<Payment>

    /** Payment manual yang punya gatewayOrderId — rekonsiliasi otomatis (T13A.10). */
    @Query("SELECT * FROM payments WHERE status = 'SUCCESS' AND verifikasi = 'MANUAL' AND gatewayOrderId IS NOT NULL AND deletedAt IS NULL")
    suspend fun daftarPaymentManualGateway(): List<Payment>

    // --- Konfirmasi QRIS + foto bukti (v13) ---
    /** Transaksi shift ini yang pembayarannya masih menunggu dicocokkan (peringatan tutup shift). */
    @Query("SELECT COUNT(*) FROM orders WHERE shiftId = :shiftId AND perluCekMutasi = 1 AND deletedAt IS NULL")
    fun observeJumlahPerluCekMutasiShift(shiftId: String): Flow<Int>

    /** Semua Order yang masih menyimpan foto bukti + data untuk aturan retensi. */
    @Query(
        "SELECT o.id AS orderId, o.outletId AS outletId, o.fotoBuktiPath AS nama, o.statusVerifikasi AS statusVerifikasi, " +
            "o.dikonfirmasiPada AS dikonfirmasiPada, o.direkonsiliasiPada AS direkonsiliasiPada, o.createdAt AS createdAt, " +
            "(o.shiftId IS NULL OR s.selesai IS NOT NULL) AS shiftDitutup " +
            "FROM orders o LEFT JOIN shifts s ON s.id = o.shiftId WHERE o.fotoBuktiPath IS NOT NULL"
    )
    suspend fun daftarFotoBukti(): List<com.pospintar.app.payment.FotoBuktiTercatat>

    /**
     * Lepas referensi berkas foto setelah berkasnya dihapus. Kolom lokal: updatedAt tidak diubah
     * (tidak memicu sync, fotoBuktiPath memang tidak disinkronkan).
     */
    @Query("UPDATE orders SET fotoBuktiPath = NULL WHERE id = :orderId AND fotoBuktiPath = :nama")
    suspend fun lepasFotoBukti(orderId: String, nama: String)

    // --- Self-order (v14) ---
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND sumber = 'SELF_ORDER' " +
            "AND status IN ('AWAITING_PAYMENT', 'AWAITING_CASHIER_CONFIRM') AND deletedAt IS NULL ORDER BY createdAt, id"
    )
    suspend fun daftarSelfOrderMenunggu(outletId: String): List<Order>

    /** Pesanan self-order menunggu konfirmasi, terlama dulu (layar kasir). */
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND sumber = 'SELF_ORDER' " +
            "AND status IN ('AWAITING_PAYMENT', 'AWAITING_CASHIER_CONFIRM') AND deletedAt IS NULL ORDER BY createdAt, id"
    )
    fun observeSelfOrderMenunggu(outletId: String): Flow<List<Order>>

    /** Self-order kedaluwarsa yang belum ditinjau (pelanggan mungkin sudah membayar). */
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND sumber = 'SELF_ORDER' AND status = 'EXPIRED' " +
            "AND direkonsiliasiPada IS NULL AND deletedAt IS NULL ORDER BY createdAt"
    )
    fun observeSelfOrderKedaluwarsa(outletId: String): Flow<List<Order>>

    @Query(
        "SELECT nomorAntrean FROM orders WHERE outletId = :outletId AND nomorAntrean LIKE :pola AND createdAt >= :sejak " +
            "ORDER BY LENGTH(nomorAntrean) DESC, nomorAntrean DESC LIMIT 1"
    )
    suspend fun nomorAntreanTerakhir(outletId: String, pola: String, sejak: Long): String?

    /** Kandidat deteksi notifikasi: transaksi "Verifikasi nanti" yang dikonfirmasi dalam rentang ini. */
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND statusVerifikasi = 'PENDING_VERIFICATION' " +
            "AND perluCekMutasi = 1 AND direkonsiliasiPada IS NULL AND deletedAt IS NULL " +
            "AND dikonfirmasiPada BETWEEN :dari AND :sampai"
    )
    suspend fun daftarPendingVerifikasi(outletId: String, dari: Long, sampai: Long): List<Order>
}

@Dao
interface ShiftDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(shift: Shift)

    @Upsert
    suspend fun upsert(shift: Shift)

    @Query(
        "SELECT * FROM shifts WHERE outletId = :outletId AND kasirId = :kasirId AND selesai IS NULL " +
            "AND deletedAt IS NULL LIMIT 1"
    )
    suspend fun ambilShiftTerbuka(outletId: String, kasirId: String): Shift?

    /** Shift berdasarkan id (judul kelompok per shift di Cek Mutasi). */
    @Query("SELECT * FROM shifts WHERE id IN (:ids)")
    suspend fun ambilBanyak(ids: List<String>): List<Shift>

    @Query(
        "SELECT * FROM shifts WHERE outletId = :outletId AND kasirId = :kasirId AND selesai IS NULL " +
            "AND deletedAt IS NULL LIMIT 1"
    )
    fun observeShiftTerbuka(outletId: String, kasirId: String): Flow<Shift?>

    @Query("SELECT * FROM shifts WHERE outletId = :outletId AND deletedAt IS NULL ORDER BY mulai DESC")
    fun observeRiwayat(outletId: String): Flow<List<Shift>>

    /** Shift terakhir yang sudah ditutup di outlet; kas akhirnya jadi modal shift otomatis. */
    @Query(
        "SELECT * FROM shifts WHERE outletId = :outletId AND selesai IS NOT NULL AND deletedAt IS NULL " +
            "ORDER BY selesai DESC LIMIT 1"
    )
    suspend fun ambilShiftTerakhirSelesai(outletId: String): Shift?

    /** Semua shift terbuka di HP ini (pengingat tutup shift saat aplikasi tertutup). */
    @Query("SELECT * FROM shifts WHERE selesai IS NULL AND deletedAt IS NULL")
    suspend fun daftarShiftTerbuka(): List<Shift>

    @Query("SELECT * FROM shifts WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun daftarShift(outletId: String): List<Shift>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertKas(kas: CashMovement)

    @Query("UPDATE cash_movements SET syncStatus = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt AND syncStatus = 'PENDING'")
    suspend fun tandaiKasSynced(id: String, updatedAt: Long)

    @Query("SELECT * FROM cash_movements WHERE shiftId = :shiftId AND deletedAt IS NULL ORDER BY createdAt")
    fun observeKas(shiftId: String): Flow<List<CashMovement>>

    @Query("SELECT * FROM shifts WHERE id = :id")
    suspend fun ambilShift(id: String): Shift?

    @Query("SELECT * FROM cash_movements WHERE id = :id")
    suspend fun ambilKas(id: String): CashMovement?

    // --- Agregasi tutup shift (T17.4, R26-AC3) ---
    /**
     * Uang tunai yang diterima di laci selama shift = Σ (jumlah − kembalian) Payment CASH SUCCESS,
     * termasuk transaksi yang kemudian di-void: uangnya memang masuk di shift ini. Uang yang
     * dikembalikan karena void/retur dikurangkan lewat [returShift] di shift pelaku void/retur (C1).
     */
    @Query(
        "SELECT COALESCE(SUM(p.jumlah - p.kembalian), 0) FROM payments p JOIN orders o ON o.id = p.orderId " +
            "WHERE o.shiftId = :shiftId AND p.metode = 'CASH' AND p.status = 'SUCCESS' " +
            "AND p.dikembalikanPada IS NULL AND p.deletedAt IS NULL AND o.deletedAt IS NULL"
    )
    suspend fun tunaiBersihShift(shiftId: String): Long

    /** Kas masuk/keluar non-penjualan shift (refId null; retur punya refId dan dipisah). */
    @Query(
        "SELECT COALESCE(SUM(jumlah), 0) FROM cash_movements WHERE shiftId = :shiftId AND jenis = 'IN' " +
            "AND refId IS NULL AND deletedAt IS NULL"
    )
    suspend fun kasMasukShift(shiftId: String): Long

    @Query(
        "SELECT COALESCE(SUM(jumlah), 0) FROM cash_movements WHERE shiftId = :shiftId AND jenis = 'OUT' " +
            "AND refId IS NULL AND deletedAt IS NULL"
    )
    suspend fun kasKeluarShift(shiftId: String): Long

    /**
     * Uang retur dan void tunai yang keluar dari laci selama shift (CashMovement OUT ber-refId
     * Order; alasan berawalan "Retur " atau "Void "), C1.
     */
    @Query(
        "SELECT COALESCE(SUM(jumlah), 0) FROM cash_movements WHERE shiftId = :shiftId AND jenis = 'OUT' " +
            "AND refId IS NOT NULL AND deletedAt IS NULL"
    )
    suspend fun returShift(shiftId: String): Long

    /** Penjualan bersih per metode selama shift (T17.5); transaksi VOID tidak dihitung (C1). */
    @Query(
        "SELECT p.metode AS metode, COALESCE(SUM(p.jumlah - p.kembalian), 0) AS total FROM payments p " +
            "JOIN orders o ON o.id = p.orderId WHERE o.shiftId = :shiftId AND p.status = 'SUCCESS' " +
            "AND p.dikembalikanPada IS NULL AND p.deletedAt IS NULL AND o.deletedAt IS NULL " +
            "AND o.status != 'VOID' GROUP BY p.metode"
    )
    suspend fun penjualanPerMetodeShift(shiftId: String): List<KasPerMetode>

    /** Jumlah transaksi PAID selama shift (T17.5). */
    @Query("SELECT COUNT(*) FROM orders WHERE shiftId = :shiftId AND status = 'PAID' AND deletedAt IS NULL")
    suspend fun jumlahTransaksiShift(shiftId: String): Int
}

@Dao
interface ExpenseDao {
    @Upsert
    suspend fun upsert(expense: Expense)

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun ambil(id: String): Expense?

    @Query("SELECT * FROM expenses WHERE outletId = :outletId AND deletedAt IS NULL")
    suspend fun daftarExpense(outletId: String): List<Expense>

    @Query(
        "SELECT * FROM expenses WHERE outletId = :outletId AND tanggal BETWEEN :dari AND :sampai " +
            "AND deletedAt IS NULL ORDER BY tanggal DESC"
    )
    fun observeRentang(outletId: String, dari: Long, sampai: Long): Flow<List<Expense>>

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun hapus(id: String)
}

/** Query agregasi laporan di SQL, bukan di memori (R23-AC5). Rentang waktu inklusif. */
@Dao
interface LaporanDao {
    /**
     * Σ total Order PAID sebelum retur (R22-AC1, AC4), masih termasuk pajak. Retur dan pajak
     * (R45: pajak titipan, bukan pendapatan) dikurangkan di [com.pospintar.app.data.repository.LaporanRepository].
     */
    @Query(
        "SELECT COALESCE(SUM(total), 0) FROM orders WHERE outletId = :outletId AND status = 'PAID' " +
            "AND deletedAt IS NULL AND dibayarPada BETWEEN :dari AND :sampai"
    )
    suspend fun omzet(outletId: String, dari: Long, sampai: Long): Long

    @Query(
        "SELECT COUNT(*) FROM orders WHERE outletId = :outletId AND status = 'PAID' " +
            "AND deletedAt IS NULL AND dibayarPada BETWEEN :dari AND :sampai"
    )
    suspend fun jumlahTransaksi(outletId: String, dari: Long, sampai: Long): Int

    /**
     * Σ (hppSnapshot × (qty − qtyRetur)) item terjual (R22-AC2): unit yang sudah diretur tidak
     * lagi dihitung sebagai HPP, sejalan dengan omzet yang dikurangi retur. hppSnapshot per unit
     * jual, jadi tidak dikali faktorSatuan. Catatan: pengurangan HPP mengikuti tanggal jual
     * (dibayarPada), sedangkan pengurangan omzet karena retur mengikuti tanggal retur.
     */
    @Query(
        "SELECT COALESCE(SUM(oi.hppSnapshot * (oi.qty - oi.qtyRetur)), 0) FROM order_items oi " +
            "JOIN orders o ON o.id = oi.orderId " +
            "WHERE o.outletId = :outletId AND o.status = 'PAID' AND o.deletedAt IS NULL " +
            "AND oi.deletedAt IS NULL AND o.dibayarPada BETWEEN :dari AND :sampai"
    )
    suspend fun totalHpp(outletId: String, dari: Long, sampai: Long): Long

    @Query(
        "SELECT COALESCE(SUM(jumlah), 0) FROM expenses WHERE outletId = :outletId " +
            "AND deletedAt IS NULL AND tanggal BETWEEN :dari AND :sampai"
    )
    suspend fun totalPengeluaran(outletId: String, dari: Long, sampai: Long): Long

    @Query(
        "SELECT COUNT(*) FROM orders WHERE outletId = :outletId AND perluCekMutasi = 1 AND deletedAt IS NULL"
    )
    fun observeJumlahPerluCekMutasi(outletId: String): Flow<Int>

    // --- T16: retur, arus kas, produk terlaris, grafik (R22–R24) ---
    /** Total uang retur tunai periode (CashMovement OUT berawalan "Retur ", R22-AC1). */
    @Query(
        "SELECT COALESCE(SUM(jumlah), 0) FROM cash_movements WHERE outletId = :outletId AND jenis = 'OUT' " +
            "AND alasan LIKE 'Retur %' AND deletedAt IS NULL AND createdAt BETWEEN :dari AND :sampai"
    )
    suspend fun totalRetur(outletId: String, dari: Long, sampai: Long): Long

    /** Σ pajak transaksi PAID periode (R45, laporan pajak). */
    @Query(
        "SELECT COALESCE(SUM(pajak), 0) FROM orders WHERE outletId = :outletId AND status = 'PAID' " +
            "AND deletedAt IS NULL AND dibayarPada BETWEEN :dari AND :sampai"
    )
    suspend fun totalPajak(outletId: String, dari: Long, sampai: Long): Long

    /** Σ service charge transaksi PAID periode (R45). */
    @Query(
        "SELECT COALESCE(SUM(service), 0) FROM orders WHERE outletId = :outletId AND status = 'PAID' " +
            "AND deletedAt IS NULL AND dibayarPada BETWEEN :dari AND :sampai"
    )
    suspend fun totalService(outletId: String, dari: Long, sampai: Long): Long

    /**
     * Bagian pajak dari uang retur periode (R45): uang retur sudah proporsional terhadap total
     * Order, jadi bagian pajaknya = jumlah × pajak / total Order (dibulatkan ke bawah). Satu retur
     * bisa tercatat dua baris (tunai dan non-tunai, C2) dengan refId dan createdAt yang sama;
     * baris itu dijumlahkan dulu agar pembulatan tetap sekali per retur.
     */
    @Query(
        "SELECT COALESCE(SUM(bagian), 0) FROM (SELECT SUM(cm.jumlah) * o.pajak / o.total AS bagian " +
            "FROM cash_movements cm JOIN orders o ON o.id = cm.refId WHERE cm.outletId = :outletId AND cm.jenis = 'OUT' " +
            "AND cm.alasan LIKE 'Retur %' AND cm.deletedAt IS NULL AND o.total > 0 " +
            "AND cm.createdAt BETWEEN :dari AND :sampai GROUP BY cm.refId, cm.createdAt, o.pajak, o.total)"
    )
    suspend fun pajakRetur(outletId: String, dari: Long, sampai: Long): Long

    /** Bagian service dari uang retur periode (R45), dihitung seperti [pajakRetur]. */
    @Query(
        "SELECT COALESCE(SUM(bagian), 0) FROM (SELECT SUM(cm.jumlah) * o.service / o.total AS bagian " +
            "FROM cash_movements cm JOIN orders o ON o.id = cm.refId WHERE cm.outletId = :outletId AND cm.jenis = 'OUT' " +
            "AND cm.alasan LIKE 'Retur %' AND cm.deletedAt IS NULL AND o.total > 0 " +
            "AND cm.createdAt BETWEEN :dari AND :sampai GROUP BY cm.refId, cm.createdAt, o.service, o.total)"
    )
    suspend fun serviceRetur(outletId: String, dari: Long, sampai: Long): Long

    /** Kas masuk bersih per metode pembayaran dari transaksi PAID periode (R23-AC2). */
    @Query(
        "SELECT p.metode AS metode, COALESCE(SUM(p.jumlah - p.kembalian), 0) AS total FROM payments p " +
            "JOIN orders o ON o.id = p.orderId WHERE o.outletId = :outletId AND o.status = 'PAID' " +
            "AND o.deletedAt IS NULL AND p.status = 'SUCCESS' AND p.dikembalikanPada IS NULL AND p.deletedAt IS NULL " +
            "AND o.dibayarPada BETWEEN :dari AND :sampai GROUP BY p.metode"
    )
    suspend fun kasMasukPerMetode(outletId: String, dari: Long, sampai: Long): List<KasPerMetode>

    /** Total pembayaran PO pada periode (arus kas keluar, R21-AC5). */
    @Query(
        "SELECT COALESCE(SUM(jumlah), 0) FROM cash_movements WHERE outletId = :outletId AND jenis = 'OUT' " +
            "AND alasan LIKE 'Bayar PO %' AND deletedAt IS NULL AND createdAt BETWEEN :dari AND :sampai"
    )
    suspend fun totalBayarPo(outletId: String, dari: Long, sampai: Long): Long

    /** Kas keluar shift non-penjualan periode (R23-AC2). */
    @Query(
        "SELECT COALESCE(SUM(jumlah), 0) FROM cash_movements WHERE outletId = :outletId AND jenis = 'OUT' " +
            "AND refId IS NULL AND deletedAt IS NULL AND createdAt BETWEEN :dari AND :sampai"
    )
    suspend fun totalKasKeluarShift(outletId: String, dari: Long, sampai: Long): Long

    /**
     * 10 produk terlaris periode, diurutkan qty (R24-AC1). Unit yang diretur dikeluarkan:
     * qty = Σ (qty − qtyRetur) × faktorSatuan (satuan dasar); omzet = nilai baris sisa setelah
     * diskon item, yaitu harga × sisa − (diskonItem − diskonItem × qtyRetur / qty). Bagian diskon
     * yang dikurangkan saat retur sama dengan rumus retur di CheckoutUseCase (pembulatan ke bawah).
     * Baris yang sudah diretur penuh tidak dihitung (juga mencegah pembagian dengan qty = 0).
     * Diskon tingkat transaksi (promo, member, voucher, poin) tidak dibagi ke produk.
     */
    @Query(
        "SELECT oi.productId AS productId, p.nama AS nama, " +
            "COALESCE(SUM((oi.qty - oi.qtyRetur) * oi.faktorSatuan), 0) AS qty, " +
            "COALESCE(SUM(oi.hargaSnapshot * (oi.qty - oi.qtyRetur) - " +
            "(oi.diskonItem - oi.diskonItem * oi.qtyRetur / oi.qty)), 0) AS omzet FROM order_items oi " +
            "JOIN orders o ON o.id = oi.orderId JOIN products p ON p.id = oi.productId " +
            "WHERE o.outletId = :outletId AND o.status = 'PAID' AND o.deletedAt IS NULL " +
            "AND oi.deletedAt IS NULL AND oi.qty > oi.qtyRetur AND o.dibayarPada BETWEEN :dari AND :sampai " +
            "GROUP BY oi.productId, p.nama ORDER BY qty DESC LIMIT 10"
    )
    suspend fun topProdukQty(outletId: String, dari: Long, sampai: Long): List<ProdukTerlaris>

    /** 10 produk terlaris periode, diurutkan omzet (R24-AC1); rumus qty/omzet sama dengan [topProdukQty]. */
    @Query(
        "SELECT oi.productId AS productId, p.nama AS nama, " +
            "COALESCE(SUM((oi.qty - oi.qtyRetur) * oi.faktorSatuan), 0) AS qty, " +
            "COALESCE(SUM(oi.hargaSnapshot * (oi.qty - oi.qtyRetur) - " +
            "(oi.diskonItem - oi.diskonItem * oi.qtyRetur / oi.qty)), 0) AS omzet FROM order_items oi " +
            "JOIN orders o ON o.id = oi.orderId JOIN products p ON p.id = oi.productId " +
            "WHERE o.outletId = :outletId AND o.status = 'PAID' AND o.deletedAt IS NULL " +
            "AND oi.deletedAt IS NULL AND oi.qty > oi.qtyRetur AND o.dibayarPada BETWEEN :dari AND :sampai " +
            "GROUP BY oi.productId, p.nama ORDER BY omzet DESC LIMIT 10"
    )
    suspend fun topProdukOmzet(outletId: String, dari: Long, sampai: Long): List<ProdukTerlaris>

    /** Omzet per hari periode untuk grafik batang (R24-AC2). */
    @Query(
        "SELECT date(dibayarPada / 1000, 'unixepoch', 'localtime') AS tanggal, " +
            "COALESCE(SUM(total - pajak), 0) AS omzet FROM orders WHERE outletId = :outletId AND status = 'PAID' " +
            "AND deletedAt IS NULL AND dibayarPada BETWEEN :dari AND :sampai GROUP BY tanggal ORDER BY tanggal"
    )
    suspend fun omzetPerHari(outletId: String, dari: Long, sampai: Long): List<OmzetHarian>

    /** Omzet per jam hari ini untuk grafik per jam (T16.6, R24-AC2). */
    @Query(
        "SELECT CAST(strftime('%H', dibayarPada / 1000, 'unixepoch', 'localtime') AS INTEGER) AS jam, " +
            "COALESCE(SUM(total - pajak), 0) AS omzet FROM orders WHERE outletId = :outletId AND status = 'PAID' " +
            "AND deletedAt IS NULL AND dibayarPada BETWEEN :dari AND :sampai GROUP BY jam ORDER BY jam"
    )
    suspend fun omzetPerJam(outletId: String, dari: Long, sampai: Long): List<OmzetPerJam>

    /** Omzet + jumlah transaksi PAID per sumber pesanan (kasir / self-order), bagian 4. */
    @Query(
        "SELECT sumber AS sumber, COUNT(*) AS jumlah, COALESCE(SUM(total - pajak), 0) AS omzet FROM orders " +
            "WHERE outletId = :outletId AND status = 'PAID' AND deletedAt IS NULL AND dibayarPada BETWEEN :dari AND :sampai " +
            "GROUP BY sumber"
    )
    suspend fun omzetPerSumber(outletId: String, dari: Long, sampai: Long): List<OmzetPerSumber>

    /** Daftar transaksi yang perlu dicek mutasinya (T13A.9). */
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND perluCekMutasi = 1 AND deletedAt IS NULL ORDER BY dibayarPada DESC"
    )
    fun observePerluCekMutasi(outletId: String): Flow<List<Order>>

    /** Transaksi yang uang gateway-nya sudah diterima tetapi perlu ditinjau (H-03, M-08). */
    @Query(
        "SELECT * FROM orders WHERE outletId = :outletId AND perluTinjauBayar = 1 AND deletedAt IS NULL ORDER BY updatedAt DESC"
    )
    fun observePerluTinjauBayar(outletId: String): Flow<List<Order>>
}
