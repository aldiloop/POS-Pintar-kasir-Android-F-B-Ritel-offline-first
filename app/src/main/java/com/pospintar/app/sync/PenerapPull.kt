package com.pospintar.app.sync

import androidx.room.withTransaction
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.CaraHitungHpp
import com.pospintar.app.data.CashMovement
import com.pospintar.app.data.Category
import com.pospintar.app.data.Customer
import com.pospintar.app.data.DiningTable
import com.pospintar.app.data.Expense
import com.pospintar.app.data.JenisKas
import com.pospintar.app.data.JenisMutasiStok
import com.pospintar.app.data.JenisPoin
import com.pospintar.app.data.JenisPromo
import com.pospintar.app.data.JenisVoucher
import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.JenisPajak
import com.pospintar.app.data.ModeUsaha
import com.pospintar.app.data.OperasiSync
import com.pospintar.app.data.Order
import com.pospintar.app.data.OrderItem
import com.pospintar.app.data.Outlet
import com.pospintar.app.data.Payment
import com.pospintar.app.data.Peran
import com.pospintar.app.data.PointLedger
import com.pospintar.app.data.Product
import com.pospintar.app.data.Promo
import com.pospintar.app.data.PurchaseOrder
import com.pospintar.app.data.PurchaseOrderItem
import com.pospintar.app.data.Shift
import com.pospintar.app.data.StatusBayar
import com.pospintar.app.data.StatusOrder
import com.pospintar.app.data.StatusVerifikasi
import com.pospintar.app.data.StatusPo
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.Supplier
import com.pospintar.app.data.SyncCursor
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.TipeProduk
import com.pospintar.app.data.User
import com.pospintar.app.data.Verifikasi
import com.pospintar.app.data.Voucher
import com.pospintar.app.data.repository.PayloadSync
import com.pospintar.app.net.JsonSederhana
import com.pospintar.app.util.BiayaTambahan

/** Hasil satu batch pull. */
data class HasilTerap(
    val diterapkan: Int,
    val dilewati: Int,
)

/**
 * Penerap pull sync (T10A.5–T10A.7, R43-AC4–AC7).
 *
 * - Satu batch pull diterapkan dalam satu `withTransaction` (R43-AC4); cursor disimpan
 *   hanya setelah batch tersimpan, jadi batch yang gagal tidak hilang.
 * - Tidak ada entri SyncQueue baru dari pull (R43-AC4): record hasil pull langsung SYNCED.
 * - LWW per record lewat [ConflictResolver]: pendatang menang hanya bila `updatedAt` lebih
 *   baru. Bila sama persis, versi lokal dipertahankan — kontrak pull (R43-AC1) tidak membawa
 *   `deviceId` per perubahan, sehingga tie-break outletId/deviceId dari spec tidak dapat
 *   dihitung dari field yang tersedia; edit berikutnya menaikkan `updatedAt` dan menyelesaikan
 *   konflik. Penyimpangan ini dicatat di laporan Batch 5.
 * - Payload dari server adalah subset kolom (lihat [PayloadSync]): field yang tidak ada di
 *   payload dipertahankan dari record lokal, dan record baru memakai nilai default entity.
 *   Yang tidak pernah diambil dari payload: cache `stok` produk, `status`/`billAktifId` meja,
 *   cache `poin` pelanggan, `terpakai` voucher — semuanya dihitung ulang dari data append-only
 *   setelah batch (R43-AC6).
 * - Cakupan (R43-AC7): master + transaksi final (PAID/VOID/MERGED) + shift tertutup +
 *   pengeluaran + PO + mutasi stok. Bill OPEN/HELD dan status meja tidak diterapkan.
 * - Tombstone (hapus lunak) mengikuti LWW yang sama dengan upsert: tombstone lama tidak
 *   menghapus record lokal yang lebih baru. Order, item order, dan pembayaran tidak pernah
 *   dihapus oleh pull (append-only, R43-AC6/F11). Aturan keputusan ada di [AturanPull].
 * - Isolasi outlet (R43-AC5): setiap perubahan (upsert, tombstone, dan sisipan append-only)
 *   wajib ber-outlet sama dengan outlet yang di-pull, dan record lokal yang sudah ada wajib
 *   ber-outlet sama; perubahan lain dilewati ([AturanPull.outletCocok]).
 * - Pengguna: pull tidak pernah membuat Owner, menaikkan peran, mengaktifkan kembali,
 *   memindahkan outlet, atau menghapus/menonaktifkan/menurunkan Owner lokal
 *   ([AturanPull.gabungPengguna], [AturanPull.bolehHapusPengguna]).
 * - Produk dengan angka harga/biaya/stok di luar rentang aman ditolak utuh, tidak dipotong
 *   ([AturanPull.produkAngkaValid]).
 */
class PenerapPull(private val db: AppDatabase) : PenyimpanPull {

    override suspend fun daftarOutletIds(): List<String> = db.outletDao().daftarId()

    override suspend fun ambilCursor(outletId: String): SyncCursor? = db.syncDao().ambilCursor(outletId)

    override suspend fun simpanCursor(outletId: String, cursor: String?, waktu: Long) {
        db.syncDao().simpanCursor(SyncCursor(outletId, cursor, waktu))
    }

    override suspend fun terapkan(outletId: String, batch: List<PerubahanSync>, jamSekarang: Long): HasilTerap {
        var diterapkan = 0
        var dilewati = 0
        val produkTerpengaruh = mutableSetOf<String>()
        val pelangganTerpengaruh = mutableSetOf<String>()
        val voucherTerpengaruh = mutableSetOf<String>()
        db.withTransaction {
            for (c in batch) {
                // Payload rusak/terlalu dalam dilewati per baris, tidak membatalkan seluruh batch (D4).
                val payload = JsonSederhana.parseObjekAman(c.payload)
                if (payload == null) {
                    dilewati++
                    continue
                }
                val ok = terapkanSatu(outletId, c, payload, produkTerpengaruh, pelangganTerpengaruh, voucherTerpengaruh)
                if (ok) diterapkan++ else dilewati++
            }
            // Hitung ulang nilai turunan dari data append-only (R43-AC6).
            for (productId in produkTerpengaruh) {
                val produk = db.produkDao().ambil(productId) ?: continue
                val stok = AturanPull.stokCache(produk.stokAwal, db.stokDao().totalMutasi(productId))
                db.produkDao().setStok(productId, stok, jamSekarang)
            }
            for (customerId in pelangganTerpengaruh) {
                val poin = db.pelangganDao().saldoPoin(customerId)
                db.pelangganDao().simpanCachePoin(customerId, poin, jamSekarang)
            }
            for (voucherId in voucherTerpengaruh) {
                val terpakai = db.promoDao().jumlahPakaiVoucher(voucherId)
                db.promoDao().simpanTerpakai(voucherId, terpakai, jamSekarang)
            }
        }
        return HasilTerap(diterapkan, dilewati)
    }

    private suspend fun terapkanSatu(
        ditarik: String,
        c: PerubahanSync,
        p: Map<String, Any?>,
        produkTerpengaruh: MutableSet<String>,
        pelangganTerpengaruh: MutableSet<String>,
        voucherTerpengaruh: MutableSet<String>,
    ): Boolean {
        // Tombstone: operasi DELETE atau payload membawa deletedAt.
        val hapus = c.operasi == OperasiSync.DELETE || JsonSederhana.num(p, "deletedAt") != null
        if (hapus) return tandaiHapus(ditarik, c)

        return when (c.entityType) {
            PayloadSync.PRODUCT -> terapkanProduk(ditarik, c, p, produkTerpengaruh)
            PayloadSync.CATEGORY -> terapkanKategori(ditarik, c, p)
            PayloadSync.TABLE -> terapkanMeja(ditarik, c, p)
            PayloadSync.OUTLET -> terapkanOutlet(ditarik, c, p)
            PayloadSync.CUSTOMER -> terapkanPelanggan(ditarik, c, p)
            PayloadSync.USER -> terapkanUser(ditarik, c, p)
            PayloadSync.ORDER -> terapkanOrder(ditarik, c, p, voucherTerpengaruh)
            PayloadSync.ORDER_ITEM -> terapkanItem(ditarik, c, p)
            PayloadSync.PAYMENT -> terapkanPayment(ditarik, c, p)
            PayloadSync.STOCK_MOVEMENT -> terapkanMutasi(ditarik, c, p, produkTerpengaruh)
            PayloadSync.CASH_MOVEMENT -> terapkanKas(ditarik, c, p)
            PayloadSync.POINT_LEDGER -> terapkanLedger(ditarik, c, p, pelangganTerpengaruh)
            PayloadSync.AUDIT_LOG -> terapkanAudit(ditarik, c, p)
            "suppliers" -> terapkanSupplier(ditarik, c, p)
            "purchase_orders" -> terapkanPo(ditarik, c, p)
            "purchase_order_items" -> terapkanItemPo(ditarik, c, p)
            "shifts" -> terapkanShift(ditarik, c, p)
            "expenses" -> terapkanExpense(ditarik, c, p)
            "promos" -> terapkanPromo(ditarik, c, p)
            "vouchers" -> terapkanVoucher(ditarik, c, p)
            else -> false // Tipe tak dikenal: lewati, jangan gagalkan batch.
        }
    }

    // -- Pembantu parse -------------------------------------------------------
    private fun s(p: Map<String, Any?>, k: String): String? = JsonSederhana.str(p, k)
    private fun n(p: Map<String, Any?>, k: String): Long? = JsonSederhana.num(p, k)
    private fun b(p: Map<String, Any?>, k: String): Boolean? = JsonSederhana.bool(p, k)
    /** Persen service/pajak dari server, dipotong ke 0..50 (R45). */
    private fun persen(p: Map<String, Any?>, k: String): Int? =
        n(p, k)?.coerceIn(0L, BiayaTambahan.PERSEN_MAKS.toLong())?.toInt()
    private fun jenisPajak(p: Map<String, Any?>): JenisPajak? =
        s(p, "jenisPajak")?.let { runCatching { JenisPajak.valueOf(it) }.getOrNull() }

    /** Isolasi outlet [AturanPull.outletCocok] untuk perubahan [c] dari pull outlet [ditarik]. */
    private fun cocok(ditarik: String, c: PerubahanSync, adaLokal: Boolean, outletLokal: String?): Boolean =
        AturanPull.outletCocok(c.entityType, c.entityId, ditarik, c.outletId, adaLokal, outletLokal)

    // -- Tombstone -----------------------------------------------------------
    /**
     * Hapus lunak dari server. Record lokal yang tidak ada dilewati; tombstone hanya diterapkan
     * bila outlet cocok ([AturanPull.outletCocok]) dan [AturanPull.bolehHapus] mengizinkan
     * (LWW, dan order/item/pembayaran tidak pernah dihapus oleh pull). Owner lokal tidak
     * pernah dihapus ([AturanPull.bolehHapusPengguna]).
     */
    private suspend fun tandaiHapus(ditarik: String, c: PerubahanSync): Boolean {
        val waktu = c.updatedAt
        fun boleh(outletLokal: String?, lokalUpdatedAt: Long) =
            cocok(ditarik, c, adaLokal = true, outletLokal = outletLokal) &&
                AturanPull.bolehHapus(c.entityType, lokalUpdatedAt, waktu)
        when (c.entityType) {
            PayloadSync.PRODUCT -> {
                val l = db.produkDao().ambil(c.entityId) ?: return false
                if (!boleh(l.outletId, l.updatedAt)) return false
                db.produkDao().upsert(l.copy(deletedAt = waktu, updatedAt = waktu, syncStatus = SyncStatus.SYNCED))
            }
            PayloadSync.CATEGORY -> {
                val l = db.produkDao().ambilKategoriById(c.entityId) ?: return false
                if (!boleh(l.outletId, l.updatedAt)) return false
                db.produkDao().upsertKategori(l.copy(deletedAt = waktu, updatedAt = waktu, syncStatus = SyncStatus.SYNCED))
            }
            PayloadSync.TABLE -> {
                val l = db.mejaDao().ambil(c.entityId) ?: return false
                if (!boleh(l.outletId, l.updatedAt)) return false
                db.mejaDao().upsert(l.copy(deletedAt = waktu, updatedAt = waktu, syncStatus = SyncStatus.SYNCED))
            }
            PayloadSync.OUTLET -> {
                val l = db.outletDao().ambil(c.entityId) ?: return false
                if (!boleh(l.id, l.updatedAt)) return false
                db.outletDao().upsert(l.copy(deletedAt = waktu, updatedAt = waktu, syncStatus = SyncStatus.SYNCED))
            }
            PayloadSync.CUSTOMER -> {
                val l = db.pelangganDao().ambil(c.entityId) ?: return false
                if (!boleh(l.outletId, l.updatedAt)) return false
                db.pelangganDao().upsert(l.copy(deletedAt = waktu, updatedAt = waktu, syncStatus = SyncStatus.SYNCED))
            }
            PayloadSync.USER -> {
                val l = db.userDao().ambil(c.entityId) ?: return false
                if (!boleh(l.outletId, l.updatedAt)) return false
                // Owner lokal tidak pernah dihapus lewat pull (cegah alur buat PIN Owner pertama).
                if (!AturanPull.bolehHapusPengguna(l)) return false
                db.userDao().upsert(l.copy(deletedAt = waktu, updatedAt = waktu, syncStatus = SyncStatus.SYNCED))
            }
            // Order, item order, pembayaran: tidak pernah dihapus oleh pull, sama dengan
            // AturanPull.bolehHapus (R43-AC6/AC7, F11). Tipe lain tanpa tombstone: lewati.
            else -> return false
        }
        return true
    }

    // -- Master --------------------------------------------------------------
    private suspend fun terapkanProduk(ditarik: String, c: PerubahanSync, p: Map<String, Any?>, produkTerpengaruh: MutableSet<String>): Boolean {
        val lokal = db.produkDao().ambil(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val nama = s(p, "nama") ?: lokal?.nama ?: return false
        val hargaJual = n(p, "hargaJual") ?: lokal?.hargaJual ?: 0
        val hpp = n(p, "hpp") ?: lokal?.hpp ?: 0
        val biayaLain = n(p, "biayaLain") ?: lokal?.biayaLain ?: 0
        val biayaTenagaKerja = n(p, "biayaTenagaKerja") ?: lokal?.biayaTenagaKerja ?: 0
        // Payload perangkat lama tidak punya biayaOverhead: biayaLain di sana
        // artinya sama (overhead), jadi dipakai sebagai fallback.
        val biayaOverhead = n(p, "biayaOverhead") ?: n(p, "biayaLain") ?: lokal?.biayaOverhead ?: 0
        val hargaSatuanBesar = n(p, "hargaSatuanBesar") ?: lokal?.hargaSatuanBesar ?: 0
        // Angka Int dibaca sebagai Long mentah dulu agar angka raksasa tidak terpotong `toInt`.
        val hasilBatchPorsi = n(p, "hasilBatchPorsi") ?: lokal?.hasilBatchPorsi?.toLong() ?: 0
        val stokAwal = n(p, "stokAwal") ?: lokal?.stokAwal?.toLong() ?: 0
        val stokMinimum = n(p, "stokMinimum") ?: lokal?.stokMinimum?.toLong() ?: 0
        // Angka di luar rentang aman: tolak utuh (dilewati), jangan dipotong diam-diam.
        if (!AturanPull.produkAngkaValid(
                hargaJual, hpp, biayaLain, biayaTenagaKerja, biayaOverhead, hargaSatuanBesar,
                stokAwal, stokMinimum, hasilBatchPorsi,
            )
        ) return false
        val produk = (lokal ?: Product(
            id = c.entityId, outletId = c.outletId, categoryId = s(p, "categoryId") ?: "",
            nama = nama, hargaJual = hargaJual, createdAt = c.updatedAt,
            updatedAt = c.updatedAt,
        )).copy(
            categoryId = s(p, "categoryId") ?: lokal?.categoryId ?: "",
            nama = nama,
            sku = s(p, "sku") ?: lokal?.sku,
            barcode = s(p, "barcode") ?: lokal?.barcode,
            hargaJual = hargaJual,
            hpp = hpp,
            biayaLain = biayaLain,
            biayaTenagaKerja = biayaTenagaKerja,
            biayaOverhead = biayaOverhead,
            // Payload perangkat lama tidak punya cara hitung batch: default per porsi.
            caraHitungHpp = s(p, "caraHitungHpp")?.let { runCatching { CaraHitungHpp.valueOf(it) }.getOrNull() }
                ?: lokal?.caraHitungHpp ?: CaraHitungHpp.PER_PORSI,
            hasilBatchPorsi = hasilBatchPorsi.toInt(),
            stokAwal = stokAwal.toInt(),
            stokMinimum = stokMinimum.toInt(),
            lacakStok = b(p, "lacakStok") ?: lokal?.lacakStok ?: true,
            tipe = s(p, "tipe")?.let { runCatching { TipeProduk.valueOf(it) }.getOrNull() } ?: lokal?.tipe ?: TipeProduk.RETAIL,
            aktif = b(p, "aktif") ?: lokal?.aktif ?: true,
            isFavorit = b(p, "isFavorit") ?: lokal?.isFavorit ?: false,
            satuan = s(p, "satuan") ?: lokal?.satuan,
            satuanBesar = s(p, "satuanBesar") ?: lokal?.satuanBesar,
            isiSatuanBesar = n(p, "isiSatuanBesar")?.toInt()?.coerceIn(0, 10_000) ?: lokal?.isiSatuanBesar ?: 0,
            hargaSatuanBesar = hargaSatuanBesar,
            isKonsinyasi = b(p, "isKonsinyasi") ?: lokal?.isKonsinyasi ?: false,
            namaPenitip = s(p, "namaPenitip") ?: lokal?.namaPenitip,
            updatedAt = c.updatedAt,
            syncStatus = SyncStatus.SYNCED,
            deletedAt = null,
        )
        db.produkDao().upsert(produk)
        produkTerpengaruh += c.entityId
        return true
    }

    private suspend fun terapkanKategori(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.produkDao().ambilKategoriById(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val nama = s(p, "nama") ?: lokal?.nama ?: return false
        db.produkDao().upsertKategori(
            (lokal ?: Category(id = c.entityId, outletId = c.outletId, nama = nama, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    nama = nama,
                    urutan = n(p, "urutan")?.toInt() ?: lokal?.urutan ?: 0,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanMeja(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.mejaDao().ambil(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val nomor = n(p, "nomor")?.toInt() ?: lokal?.nomor ?: return false
        val nama = s(p, "nama") ?: lokal?.nama ?: "Meja $nomor"
        db.mejaDao().upsert(
            (lokal ?: DiningTable(id = c.entityId, outletId = c.outletId, nomor = nomor, nama = nama, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    nomor = nomor, nama = nama,
                    // status + billAktifId tetap lokal (R43-AC7).
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanOutlet(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.outletDao().ambil(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.id)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val nama = s(p, "nama") ?: lokal?.nama ?: return false
        val kode = s(p, "kodeStruk") ?: lokal?.kodeStruk ?: return false
        db.outletDao().upsert(
            (lokal ?: Outlet(id = c.entityId, nama = nama, kodeStruk = kode, mode = ModeUsaha.RETAIL, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    nama = nama, alamat = s(p, "alamat") ?: lokal?.alamat, kodeStruk = kode,
                    mode = s(p, "mode")?.let { runCatching { ModeUsaha.valueOf(it) }.getOrNull() } ?: lokal?.mode ?: ModeUsaha.RETAIL,
                    servicePersen = persen(p, "servicePersen") ?: lokal?.servicePersen ?: 0,
                    pajakPersen = persen(p, "pajakPersen") ?: lokal?.pajakPersen ?: 0,
                    jenisPajak = jenisPajak(p) ?: lokal?.jenisPajak ?: JenisPajak.PB1,
                    pembulatan = n(p, "pembulatan")?.toInt()?.coerceIn(0, 1_000) ?: lokal?.pembulatan ?: 0,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanPelanggan(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.pelangganDao().ambil(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val nama = s(p, "nama") ?: lokal?.nama ?: return false
        // Anonimisasi dari perangkat lain wajib menghapus HP lokal juga (R49-AC2).
        val anonim = n(p, "dianonimkanPada") ?: lokal?.dianonimkanPada
        db.pelangganDao().upsert(
            (lokal ?: Customer(id = c.entityId, outletId = c.outletId, nama = nama, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    nama = nama, telepon = if (anonim != null) null else s(p, "telepon") ?: lokal?.telepon,
                    persetujuanPada = n(p, "persetujuanPada") ?: lokal?.persetujuanPada,
                    dianonimkanPada = anonim,
                    member = b(p, "member") ?: lokal?.member ?: false,
                    // poin cache dihitung ulang dari ledger setelah batch (R43-AC6).
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanUser(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.userDao().ambil(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val nama = s(p, "nama") ?: lokal?.nama ?: return false
        val peran = s(p, "peran")?.let { runCatching { Peran.valueOf(it) }.getOrNull() } ?: lokal?.peran ?: return false
        // Outlet pengguna baru diambil dari outlet perubahan (sudah dicek = outlet yang di-pull),
        // bukan dari payload; "" = sentinel Owner. Hak akses digabung oleh AturanPull (D3).
        val usulan = User(
            id = c.entityId, outletId = c.outletId.ifEmpty { null }, nama = nama, peran = peran,
            aktif = b(p, "aktif") ?: lokal?.aktif ?: true,
            pinDemo = b(p, "pinDemo") ?: false,
            createdAt = lokal?.createdAt ?: c.updatedAt, updatedAt = c.updatedAt,
            syncStatus = SyncStatus.SYNCED, deletedAt = null,
        )
        val simpan = AturanPull.gabungPengguna(lokal, usulan) ?: return false
        db.userDao().upsert(simpan)
        return true
    }

    private suspend fun terapkanSupplier(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.pembelianDao().ambilSupplier(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val nama = s(p, "nama") ?: lokal?.nama ?: return false
        db.pembelianDao().upsertSupplier(
            (lokal ?: Supplier(id = c.entityId, outletId = c.outletId, nama = nama, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    nama = nama, telepon = s(p, "telepon") ?: lokal?.telepon,
                    alamat = s(p, "alamat") ?: lokal?.alamat, catatan = s(p, "catatan") ?: lokal?.catatan,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanPromo(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.promoDao().ambilPromoById(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val productId = s(p, "productId") ?: lokal?.productId ?: return false
        db.promoDao().upsertPromo(
            (lokal ?: Promo(id = c.entityId, outletId = c.outletId, productId = productId, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    jenis = s(p, "jenis")?.let { runCatching { JenisPromo.valueOf(it) }.getOrNull() } ?: lokal?.jenis ?: JenisPromo.BUY1GET1,
                    productId = productId, mulai = n(p, "mulai") ?: lokal?.mulai,
                    selesai = n(p, "selesai") ?: lokal?.selesai, aktif = b(p, "aktif") ?: lokal?.aktif ?: false,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanVoucher(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.promoDao().ambilVoucherById(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val kode = s(p, "kode") ?: lokal?.kode ?: return false
        val jenis = s(p, "jenis")?.let { runCatching { JenisVoucher.valueOf(it) }.getOrNull() } ?: lokal?.jenis ?: return false
        db.promoDao().upsertVoucher(
            (lokal ?: Voucher(id = c.entityId, outletId = c.outletId, kode = kode, jenis = jenis, nilai = n(p, "nilai") ?: 0, kuota = n(p, "kuota")?.toInt() ?: 0, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    kode = kode, jenis = jenis, nilai = n(p, "nilai") ?: lokal?.nilai ?: 0,
                    minBelanja = n(p, "minBelanja") ?: lokal?.minBelanja ?: 0,
                    maksPotongan = n(p, "maksPotongan") ?: lokal?.maksPotongan,
                    kuota = n(p, "kuota")?.toInt() ?: lokal?.kuota ?: 0,
                    berlakuSampai = n(p, "berlakuSampai") ?: lokal?.berlakuSampai,
                    aktif = b(p, "aktif") ?: lokal?.aktif ?: true,
                    // terpakai dihitung ulang dari order PAID setelah batch (R43-AC6).
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    // -- Transaksi -----------------------------------------------------------
    private suspend fun terapkanOrder(ditarik: String, c: PerubahanSync, p: Map<String, Any?>, voucherTerpengaruh: MutableSet<String>): Boolean {
        val status = s(p, "status")?.let { runCatching { StatusOrder.valueOf(it) }.getOrNull() }
        // Hanya transaksi final yang disinkronkan (R43-AC7); bill OPEN/HELD tetap lokal.
        if (status == StatusOrder.OPEN || status == StatusOrder.HELD) return false
        val lokal = db.orderDao().ambilOrder(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        val statusFinal = status ?: lokal?.status ?: return false
        // LWW + aturan status self-order (bagian 4): PAID tidak ditimpa status mundur dari tablet,
        // dan PAID dari kasir menang atas EXPIRED/CANCELLED tablet walau lebih lama.
        if (!com.pospintar.app.selforder.bolehTerapkanOrderPull(lokal?.status, lokal?.updatedAt, statusFinal, c.updatedAt)) return false
        val order = (lokal ?: Order(id = c.entityId, outletId = c.outletId, createdAt = n(p, "createdAt") ?: c.updatedAt, updatedAt = c.updatedAt))
            .copy(
                nomorStruk = s(p, "nomorStruk") ?: lokal?.nomorStruk,
                tableId = s(p, "tableId") ?: lokal?.tableId,
                customerId = s(p, "customerId") ?: lokal?.customerId,
                shiftId = s(p, "shiftId") ?: lokal?.shiftId,
                kasirId = s(p, "kasirId") ?: lokal?.kasirId,
                status = statusFinal,
                label = s(p, "label") ?: lokal?.label,
                subtotal = n(p, "subtotal") ?: lokal?.subtotal ?: 0,
                diskonPromo = n(p, "diskonPromo") ?: lokal?.diskonPromo ?: 0,
                diskonMember = n(p, "diskonMember") ?: lokal?.diskonMember ?: 0,
                diskonVoucher = n(p, "diskonVoucher") ?: lokal?.diskonVoucher ?: 0,
                potonganPoin = n(p, "potonganPoin") ?: lokal?.potonganPoin ?: 0,
                diskon = n(p, "diskon") ?: lokal?.diskon ?: 0,
                total = n(p, "total") ?: lokal?.total ?: 0,
                service = n(p, "service") ?: lokal?.service ?: 0,
                servicePersen = persen(p, "servicePersen") ?: lokal?.servicePersen ?: 0,
                pajak = n(p, "pajak") ?: lokal?.pajak ?: 0,
                pajakPersen = persen(p, "pajakPersen") ?: lokal?.pajakPersen ?: 0,
                jenisPajak = jenisPajak(p) ?: lokal?.jenisPajak ?: JenisPajak.PB1,
                pembulatan = n(p, "pembulatan") ?: lokal?.pembulatan ?: 0,
                voucherId = s(p, "voucherId") ?: lokal?.voucherId,
                poinDitukar = n(p, "poinDitukar") ?: lokal?.poinDitukar ?: 0,
                catatan = s(p, "catatan") ?: lokal?.catatan,
                perluCekMutasi = b(p, "perluCekMutasi") ?: lokal?.perluCekMutasi ?: false,
                perluTinjauBayar = b(p, "perluTinjauBayar") ?: lokal?.perluTinjauBayar ?: false,
                alasanTinjauBayar = s(p, "alasanTinjauBayar") ?: lokal?.alasanTinjauBayar,
                statusVerifikasi = s(p, "statusVerifikasi")?.let { runCatching { StatusVerifikasi.valueOf(it) }.getOrNull() }
                    ?: lokal?.statusVerifikasi,
                dikonfirmasiPada = n(p, "dikonfirmasiPada") ?: lokal?.dikonfirmasiPada,
                dikonfirmasiOleh = s(p, "dikonfirmasiOleh") ?: lokal?.dikonfirmasiOleh,
                // Foto bukti hanya di perangkat yang memotret: tidak pernah dari pull.
                fotoBuktiPath = lokal?.fotoBuktiPath,
                direkonsiliasiPada = n(p, "direkonsiliasiPada") ?: lokal?.direkonsiliasiPada,
                sumber = s(p, "sumber")?.let { runCatching { com.pospintar.app.data.SumberPesanan.valueOf(it) }.getOrNull() }
                    ?: lokal?.sumber ?: com.pospintar.app.data.SumberPesanan.KASIR,
                nomorAntrean = s(p, "nomorAntrean") ?: lokal?.nomorAntrean,
                kedaluwarsaPada = n(p, "kedaluwarsaPada") ?: lokal?.kedaluwarsaPada,
                perangkatSelfOrder = s(p, "perangkatSelfOrder") ?: lokal?.perangkatSelfOrder,
                digabungKeId = s(p, "digabungKeId") ?: lokal?.digabungKeId,
                splitDariId = s(p, "splitDariId") ?: lokal?.splitDariId,
                dibayarPada = n(p, "dibayarPada") ?: lokal?.dibayarPada,
                alasanVoid = s(p, "alasanVoid") ?: lokal?.alasanVoid,
                updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
            )
        db.orderDao().upsertOrder(order)
        order.voucherId?.let { voucherTerpengaruh += it }
        return true
    }

    private suspend fun terapkanItem(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.orderDao().ambilItemById(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val orderId = s(p, "orderId") ?: lokal?.orderId ?: return false
        val productId = s(p, "productId") ?: lokal?.productId ?: return false
        val nama = s(p, "namaSnapshot") ?: lokal?.namaSnapshot ?: return false
        db.orderDao().upsertItem(
            (lokal ?: OrderItem(id = c.entityId, outletId = c.outletId, orderId = orderId, productId = productId, namaSnapshot = nama, hargaSnapshot = n(p, "hargaSnapshot") ?: 0, hppSnapshot = n(p, "hppSnapshot") ?: 0, qty = n(p, "qty")?.toInt() ?: 0, createdAt = n(p, "createdAt") ?: c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    orderId = orderId, productId = productId, namaSnapshot = nama,
                    hargaSnapshot = n(p, "hargaSnapshot") ?: lokal?.hargaSnapshot ?: 0,
                    hppSnapshot = n(p, "hppSnapshot") ?: lokal?.hppSnapshot ?: 0,
                    qty = n(p, "qty")?.toInt() ?: lokal?.qty ?: 0,
                    ronde = n(p, "ronde")?.toInt() ?: lokal?.ronde ?: 1,
                    rondeTerkirim = b(p, "rondeTerkirim") ?: lokal?.rondeTerkirim ?: false,
                    diskonItem = n(p, "diskonItem") ?: lokal?.diskonItem ?: 0,
                    catatan = s(p, "catatan") ?: lokal?.catatan,
                    qtyRetur = n(p, "qtyRetur")?.toInt() ?: lokal?.qtyRetur ?: 0,
                    faktorSatuan = n(p, "faktorSatuan")?.toInt()?.coerceAtLeast(1) ?: lokal?.faktorSatuan ?: 1,
                    satuanSnapshot = s(p, "satuanSnapshot") ?: lokal?.satuanSnapshot,
                    modifierTeks = s(p, "modifierTeks") ?: lokal?.modifierTeks,
                    modifierKunci = s(p, "modifierKunci") ?: lokal?.modifierKunci,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanPayment(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.orderDao().ambilPaymentById(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val orderId = s(p, "orderId") ?: lokal?.orderId ?: return false
        val metode = s(p, "metode")?.let { runCatching { MetodeBayar.valueOf(it) }.getOrNull() } ?: lokal?.metode ?: return false
        val verifikasi = s(p, "verifikasi")?.let { runCatching { Verifikasi.valueOf(it) }.getOrNull() } ?: lokal?.verifikasi ?: return false
        db.orderDao().upsertPayment(
            (lokal ?: Payment(id = c.entityId, outletId = c.outletId, orderId = orderId, metode = metode, jumlah = n(p, "jumlah") ?: 0, verifikasi = verifikasi, createdAt = n(p, "createdAt") ?: c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    orderId = orderId, metode = metode,
                    labelMetode = s(p, "labelMetode") ?: lokal?.labelMetode,
                    jumlah = n(p, "jumlah") ?: lokal?.jumlah ?: 0,
                    kembalian = n(p, "kembalian") ?: lokal?.kembalian ?: 0,
                    referensi = s(p, "referensi") ?: lokal?.referensi,
                    status = s(p, "status")?.let { runCatching { StatusBayar.valueOf(it) }.getOrNull() } ?: lokal?.status ?: StatusBayar.SUCCESS,
                    verifikasi = verifikasi,
                    penyedia = s(p, "penyedia")?.let { runCatching { com.pospintar.app.data.PenyediaGateway.valueOf(it) }.getOrNull() } ?: lokal?.penyedia,
                    gatewayOrderId = s(p, "gatewayOrderId") ?: lokal?.gatewayOrderId,
                    kedaluwarsaPada = n(p, "kedaluwarsaPada") ?: lokal?.kedaluwarsaPada,
                    empatDigitTerakhir = s(p, "empatDigitTerakhir") ?: lokal?.empatDigitTerakhir,
                    alasanManual = s(p, "alasanManual") ?: lokal?.alasanManual,
                    disetujuiOleh = s(p, "disetujuiOleh") ?: lokal?.disetujuiOleh,
                    dibuatOleh = s(p, "dibuatOleh") ?: lokal?.dibuatOleh,
                    dicekMutasiOleh = s(p, "dicekMutasiOleh") ?: lokal?.dicekMutasiOleh,
                    dicekMutasiPada = n(p, "dicekMutasiPada") ?: lokal?.dicekMutasiPada,
                    hasilCekMutasi = s(p, "hasilCekMutasi")?.let { runCatching { com.pospintar.app.data.HasilCekMutasi.valueOf(it) }.getOrNull() } ?: lokal?.hasilCekMutasi,
                    dikembalikanPada = n(p, "dikembalikanPada") ?: lokal?.dikembalikanPada,
                    dikembalikanOleh = s(p, "dikembalikanOleh") ?: lokal?.dikembalikanOleh,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanMutasi(ditarik: String, c: PerubahanSync, p: Map<String, Any?>, produkTerpengaruh: MutableSet<String>): Boolean {
        val ada = db.stokDao().ambil(c.entityId)
        if (!cocok(ditarik, c, ada != null, ada?.outletId)) return false
        if (ada != null) return true // Sudah ada: append-only, tidak ditimpa.
        val productId = s(p, "productId") ?: return false
        // Mutasi outlet ini tidak boleh mengubah stok produk outlet lain (R43-AC5).
        val produk = db.produkDao().ambil(productId)
        if (produk != null && produk.outletId != c.outletId) return false
        val jenis = s(p, "jenis")?.let { runCatching { JenisMutasiStok.valueOf(it) }.getOrNull() } ?: return false
        // qty dibaca sebagai Long mentah: angka di luar rentang ditolak, tidak dipotong `toInt`.
        val qty = n(p, "qty") ?: return false
        if (!AturanPull.mutasiQtyValid(qty)) return false
        db.stokDao().insert(
            StockMovement(
                id = c.entityId, outletId = c.outletId, productId = productId, jenis = jenis,
                qty = qty.toInt(), refId = s(p, "refId"),
                catatan = s(p, "catatan"), userId = s(p, "userId"),
                createdAt = n(p, "createdAt") ?: c.updatedAt, updatedAt = c.updatedAt,
                syncStatus = SyncStatus.SYNCED,
            )
        )
        produkTerpengaruh += productId
        return true
    }

    private suspend fun terapkanKas(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val ada = db.shiftDao().ambilKas(c.entityId)
        if (!cocok(ditarik, c, ada != null, ada?.outletId)) return false
        if (ada != null) return true
        val jenis = s(p, "jenis")?.let { runCatching { JenisKas.valueOf(it) }.getOrNull() } ?: return false
        db.shiftDao().insertKas(
            CashMovement(
                id = c.entityId, outletId = c.outletId, shiftId = s(p, "shiftId"),
                jenis = jenis, jumlah = n(p, "jumlah") ?: return false, alasan = s(p, "alasan") ?: "",
                refId = s(p, "refId"), userId = s(p, "userId"),
                createdAt = n(p, "createdAt") ?: c.updatedAt, updatedAt = c.updatedAt,
                syncStatus = SyncStatus.SYNCED,
            )
        )
        return true
    }

    private suspend fun terapkanLedger(ditarik: String, c: PerubahanSync, p: Map<String, Any?>, pelangganTerpengaruh: MutableSet<String>): Boolean {
        val ada = db.pelangganDao().ambilLedger(c.entityId)
        if (!cocok(ditarik, c, ada != null, ada?.outletId)) return false
        if (ada != null) return true
        val customerId = s(p, "customerId") ?: return false
        val jenis = s(p, "jenis")?.let { runCatching { JenisPoin.valueOf(it) }.getOrNull() } ?: return false
        db.pelangganDao().insertLedger(
            PointLedger(
                id = c.entityId, outletId = c.outletId, customerId = customerId, orderId = s(p, "orderId"),
                jumlah = n(p, "jumlah") ?: return false, jenis = jenis,
                createdAt = n(p, "createdAt") ?: c.updatedAt, updatedAt = c.updatedAt,
                syncStatus = SyncStatus.SYNCED,
            )
        )
        pelangganTerpengaruh += customerId
        return true
    }

    private suspend fun terapkanAudit(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val ada = db.auditDao().ambil(c.entityId)
        if (!cocok(ditarik, c, ada != null, ada?.outletId)) return false
        if (ada != null) return true
        db.auditDao().insert(
            AuditLog(
                id = c.entityId, outletId = c.outletId, userId = s(p, "userId"),
                aksi = s(p, "aksi") ?: return false, refId = s(p, "refId"),
                alasan = s(p, "alasan"), detail = s(p, "detail"),
                waktu = n(p, "waktu") ?: c.updatedAt, createdAt = n(p, "createdAt") ?: c.updatedAt,
                updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED,
            )
        )
        return true
    }

    private suspend fun terapkanPo(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.pembelianDao().ambilPo(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val supplierId = s(p, "supplierId") ?: lokal?.supplierId ?: return false
        db.pembelianDao().upsertPo(
            (lokal ?: PurchaseOrder(id = c.entityId, outletId = c.outletId, supplierId = supplierId, tanggal = n(p, "tanggal") ?: c.updatedAt, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    supplierId = supplierId,
                    status = s(p, "status")?.let { runCatching { StatusPo.valueOf(it) }.getOrNull() } ?: lokal?.status ?: StatusPo.DRAFT,
                    tanggal = n(p, "tanggal") ?: lokal?.tanggal ?: c.updatedAt,
                    total = n(p, "total") ?: lokal?.total ?: 0,
                    catatan = s(p, "catatan") ?: lokal?.catatan,
                    diterimaPada = n(p, "diterimaPada") ?: lokal?.diterimaPada,
                    dibayarPada = n(p, "dibayarPada") ?: lokal?.dibayarPada,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanItemPo(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.pembelianDao().ambilItemPoById(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val poId = s(p, "poId") ?: lokal?.poId ?: return false
        val productId = s(p, "productId") ?: lokal?.productId ?: return false
        db.pembelianDao().upsertItemPo(
            (lokal ?: PurchaseOrderItem(id = c.entityId, outletId = c.outletId, poId = poId, productId = productId, qtyPesan = n(p, "qtyPesan")?.toInt() ?: 0, hargaBeli = n(p, "hargaBeli") ?: 0, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    poId = poId, productId = productId,
                    qtyPesan = n(p, "qtyPesan")?.toInt() ?: lokal?.qtyPesan ?: 0,
                    qtyDiterima = n(p, "qtyDiterima")?.toInt() ?: lokal?.qtyDiterima,
                    hargaBeli = n(p, "hargaBeli") ?: lokal?.hargaBeli ?: 0,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanShift(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.shiftDao().ambilShift(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val kasirId = s(p, "kasirId") ?: lokal?.kasirId ?: return false
        db.shiftDao().upsert(
            (lokal ?: Shift(id = c.entityId, outletId = c.outletId, kasirId = kasirId, mulai = n(p, "mulai") ?: c.updatedAt, modalAwal = n(p, "modalAwal") ?: 0, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    kasirId = kasirId, mulai = n(p, "mulai") ?: lokal?.mulai ?: c.updatedAt,
                    selesai = n(p, "selesai") ?: lokal?.selesai,
                    modalAwal = n(p, "modalAwal") ?: lokal?.modalAwal ?: 0,
                    kasAkhirTercatat = n(p, "kasAkhirTercatat") ?: lokal?.kasAkhirTercatat,
                    kasAkhirSistem = n(p, "kasAkhirSistem") ?: lokal?.kasAkhirSistem,
                    selisih = n(p, "selisih") ?: lokal?.selisih,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }

    private suspend fun terapkanExpense(ditarik: String, c: PerubahanSync, p: Map<String, Any?>): Boolean {
        val lokal = db.expenseDao().ambil(c.entityId)
        if (!cocok(ditarik, c, lokal != null, lokal?.outletId)) return false
        if (!AturanPull.bolehTimpa(lokal?.updatedAt, c.updatedAt)) return false
        val kategori = s(p, "kategori") ?: lokal?.kategori ?: return false
        db.expenseDao().upsert(
            (lokal ?: Expense(id = c.entityId, outletId = c.outletId, kategori = kategori, jumlah = n(p, "jumlah") ?: 0, tanggal = n(p, "tanggal") ?: c.updatedAt, createdAt = c.updatedAt, updatedAt = c.updatedAt))
                .copy(
                    kategori = kategori, jumlah = n(p, "jumlah") ?: lokal?.jumlah ?: 0,
                    tanggal = n(p, "tanggal") ?: lokal?.tanggal ?: c.updatedAt,
                    catatan = s(p, "catatan") ?: lokal?.catatan,
                    userId = s(p, "userId") ?: lokal?.userId,
                    updatedAt = c.updatedAt, syncStatus = SyncStatus.SYNCED, deletedAt = null,
                )
        )
        return true
    }
}
