package com.pospintar.app.data.repository

import androidx.room.withTransaction
import com.pospintar.app.data.AksiAudit
import com.pospintar.app.data.AppDatabase
import com.pospintar.app.data.AuditLog
import com.pospintar.app.data.CashMovement
import com.pospintar.app.data.CicilanPiutang
import com.pospintar.app.data.JenisKas
import com.pospintar.app.data.JenisMutasiStok
import com.pospintar.app.data.Peran
import com.pospintar.app.data.Piutang
import com.pospintar.app.data.ProductPriceTier
import com.pospintar.app.data.StockMovement
import com.pospintar.app.data.SyncStatus
import com.pospintar.app.data.dao.BarisPiutang
import com.pospintar.app.data.dao.SetoranKonsinyasi
import com.pospintar.app.util.HargaGrosir
import com.pospintar.app.util.HitungPiutang
import com.pospintar.app.util.Jam
import com.pospintar.app.util.StockOpname
import com.pospintar.app.util.idBaru
import kotlinx.coroutines.flow.Flow

/** Grup modifier + opsinya untuk bottom sheet kasir (R48-AC1). */
data class GrupModifier(val grup: com.pospintar.app.data.ModifierGroup, val opsi: List<com.pospintar.app.data.ModifierOption>)

/** Isian form modifier: opsi = (nama, tambahan harga). */
data class IsianGrupModifier(val nama: String, val wajib: Boolean, val maksPilih: Int, val opsi: List<Pair<String, Long>>)

object ATURAN_MODIFIER {
    const val GRUP_MAKS = 5
    const val OPSI_MAKS = 10
    const val HARGA_MAKS = 1_000_000L
}

/** Satu baris hitungan stock opname (R47-AC3). */
data class EntriOpname(val productId: String, val stokFisik: Int, val alasan: String)

sealed interface HasilOpname {
    data class Berhasil(val jumlahProduk: Int) : HasilOpname
    data object AlasanWajib : HasilOpname
    data object StokTidakValid : HasilOpname
    /** Ada selisih besar dan pelaku bukan Pemilik: butuh PIN Pemilik (R47-AC3). */
    data object ButuhPinPemilik : HasilOpname
    data object TidakAdaPerubahan : HasilOpname
}

/**
 * Kontrol toko Tahap 2 (R47): piutang/kasbon + cicilan, harga grosir + satuan besar,
 * konsinyasi, dan stock opname. Semua tulis dalam satu transaksi Room per aksi.
 */
class TokoRepository(private val db: AppDatabase, private val jam: Jam = Jam.SISTEM) {
    private val dao = db.tokoDao()

    // ------------------------------------------------------------------ Piutang (R47-AC1)

    fun observePiutang(outletId: String, aktif: Boolean): Flow<List<BarisPiutang>> = dao.observePiutang(outletId, aktif)
    fun observeTotalPiutang(outletId: String): Flow<Long> = dao.observeTotalPiutang(outletId)
    fun observeCicilan(piutangId: String): Flow<List<CicilanPiutang>> = dao.observeCicilan(piutangId)
    suspend fun piutangAktifPelanggan(customerId: String): List<Piutang> = dao.piutangAktifPelanggan(customerId)
    fun observeKasbonAktifPelanggan(customerId: String): Flow<Long> = dao.observeKasbonAktifPelanggan(customerId)

    /**
     * Catat cicilan. [tunai] true: uang masuk laci, dicatat sebagai kas masuk shift terbuka
     * pelaku (ikut rekonsiliasi tutup kasir, R47-AC4). Tanpa shift terbuka, cicilan tunai
     * ditolak ([HitungPiutang.HasilCicilan.TanpaShift]) tanpa perubahan data.
     */
    suspend fun cicil(piutangId: String, jumlah: Long, tunai: Boolean, catatan: String?, userId: String?): HitungPiutang.HasilCicilan =
        db.withTransaction {
            val p = dao.ambilPiutang(piutangId)?.takeIf { it.dibatalkanPada == null }
                ?: return@withTransaction HitungPiutang.HasilCicilan.JumlahTidakValid
            // C4: cicilan tunai wajib masuk shift terbuka penerima; shift TIDAK dibuka otomatis
            // (R26-AC7 hanya untuk pelunasan penjualan). Dicek sebelum ada penulisan.
            val shift = if (tunai) userId?.let { db.shiftDao().ambilShiftTerbuka(p.outletId, it) } else null
            val h = HitungPiutang.cicil(p.sisaHutang, jumlah, tunai, adaShiftTerbuka = shift != null || !GuardShift.AKTIF)
            if (h !is HitungPiutang.HasilCicilan.Berhasil) return@withTransaction h
            val t = jam.sekarang()
            dao.upsertPiutang(p.copy(sisaHutang = h.sisaBaru, lunasPada = if (h.lunas) t else null, updatedAt = t))
            dao.insertCicilan(
                CicilanPiutang(
                    id = idBaru(), outletId = p.outletId, piutangId = p.id, jumlah = jumlah, tunai = tunai,
                    catatan = catatan?.trim()?.take(80)?.ifEmpty { null }, userId = userId, createdAt = t,
                )
            )
            if (tunai) {
                val kas = CashMovement(
                    id = idBaru(), outletId = p.outletId, shiftId = shift?.id, jenis = JenisKas.IN, jumlah = jumlah,
                    alasan = "Cicilan kasbon ${p.nomorStruk.orEmpty()}".trim().take(120), userId = userId, createdAt = t, updatedAt = t,
                )
                db.shiftDao().insertKas(kas)
                db.syncDao().antrekan(PayloadSync.kas(kas, t))
            }
            audit(p.outletId, userId, AksiAudit.CICILAN_PIUTANG, p.orderId, "jumlah=$jumlah; sisa=${h.sisaBaru}; tunai=$tunai", t)
            h
        }

    // ------------------------------------------------------------------ Grosir & satuan (R47-AC2)

    suspend fun tierProduk(productId: String): List<ProductPriceTier> = dao.tierProduk(productId)

    /**
     * Simpan satuan besar + tier grosir produk. [isi] ≤ 1 atau [satuanBesar] kosong mematikan
     * satuan besar. Tier lama diganti seluruhnya.
     */
    suspend fun simpanGrosir(
        productId: String,
        satuanDasar: String?,
        satuanBesar: String?,
        isi: Int,
        hargaBesar: Long,
        tier: List<HargaGrosir.Tier>,
    ): HasilSimpan = db.withTransaction {
        val p = db.produkDao().ambil(productId) ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        if (!HargaGrosir.valid(p.hargaJual, tier) || isi !in 0..HargaGrosir.ISI_MAKS || hargaBesar < 0) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        val aktifBesar = isi > 1 && !satuanBesar.isNullOrBlank()
        val t = jam.sekarang()
        val baru = p.copy(
            satuan = satuanDasar?.trim()?.take(20)?.ifEmpty { null } ?: p.satuan,
            satuanBesar = if (aktifBesar) satuanBesar!!.trim().take(20) else null,
            isiSatuanBesar = if (aktifBesar) isi else 0,
            hargaSatuanBesar = if (aktifBesar) hargaBesar else 0,
            updatedAt = t, syncStatus = SyncStatus.PENDING,
        )
        db.produkDao().upsert(baru)
        db.syncDao().antrekan(PayloadSync.produk(baru, t))
        dao.hapusTierProduk(productId)
        dao.insertTier(
            tier.sortedBy { it.minQty }.map {
                ProductPriceTier(idBaru(), p.outletId, productId, it.minQty, it.harga, t, t)
            }
        )
        HasilSimpan.Berhasil
    }

    // ------------------------------------------------------------------ Modifier (R48-AC1)

    fun observeProdukBermodifier(outletId: String): Flow<List<String>> = dao.observeProdukBermodifier(outletId)

    suspend fun modifierProduk(productId: String): List<GrupModifier> {
        val grup = dao.grupModifier(productId)
        if (grup.isEmpty()) return emptyList()
        val opsi = dao.opsiModifier(grup.map { it.id }).groupBy { it.groupId }
        return grup.map { g -> GrupModifier(g, opsi[g.id].orEmpty()) }.filter { it.opsi.isNotEmpty() }
    }

    /** Ganti seluruh modifier produk dalam satu transaksi. Grup tanpa nama/opsi diabaikan. */
    suspend fun simpanModifier(productId: String, isian: List<IsianGrupModifier>): HasilSimpan = db.withTransaction {
        val p = db.produkDao().ambil(productId) ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        val bersih = isian.map { g -> g.copy(nama = g.nama.trim().take(30), opsi = g.opsi.filter { it.first.isNotBlank() }) }
            .filter { it.nama.isNotEmpty() && it.opsi.isNotEmpty() }
        if (bersih.size > ATURAN_MODIFIER.GRUP_MAKS || bersih.any { g -> g.opsi.size > ATURAN_MODIFIER.OPSI_MAKS || g.opsi.any { it.second !in 0..ATURAN_MODIFIER.HARGA_MAKS } }) {
            return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
        }
        val t = jam.sekarang()
        dao.hapusOpsiProduk(productId)
        dao.hapusGrupProduk(productId)
        val grup = ArrayList<com.pospintar.app.data.ModifierGroup>()
        val opsi = ArrayList<com.pospintar.app.data.ModifierOption>()
        bersih.forEachIndexed { i, g ->
            val gid = idBaru()
            grup += com.pospintar.app.data.ModifierGroup(gid, p.outletId, productId, g.nama, g.wajib, g.maksPilih.coerceIn(1, g.opsi.size), i, t, t)
            g.opsi.forEachIndexed { j, (nama, harga) ->
                opsi += com.pospintar.app.data.ModifierOption(idBaru(), gid, nama.trim().take(30), harga, j, t, t)
            }
        }
        dao.insertGrup(grup)
        dao.insertOpsi(opsi)
        HasilSimpan.Berhasil
    }

    /** Simpan / hapus nama file foto produk (R48-AC1). Foto lokal, tidak ikut sync. */
    suspend fun aturFoto(productId: String, fotoPath: String?): HasilSimpan = db.withTransaction {
        val p = db.produkDao().ambil(productId) ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
        // updatedAt sengaja tidak diubah: foto bukan data sync, jangan menang LWW atas perubahan server.
        db.produkDao().upsert(p.copy(fotoPath = fotoPath))
        HasilSimpan.Berhasil
    }

    // ------------------------------------------------------------------ Konsinyasi (R47-AC3)

    /** Tandai barang titipan; [hargaSetor] disimpan di `hpp` (biaya barang = harga setor). */
    suspend fun simpanKonsinyasi(productId: String, aktif: Boolean, namaPenitip: String?, hargaSetor: Long): HasilSimpan =
        db.withTransaction {
            val p = db.produkDao().ambil(productId) ?: return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.TIDAK_DITEMUKAN)
            val penitip = namaPenitip?.trim()?.take(40)?.ifEmpty { null }
            if (aktif && penitip == null) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.NAMA_KOSONG)
            if (hargaSetor < 0) return@withTransaction HasilSimpan.Ditolak(HasilSimpan.Alasan.HARGA_TIDAK_VALID)
            val t = jam.sekarang()
            val baru = p.copy(
                isKonsinyasi = aktif, namaPenitip = if (aktif) penitip else null,
                hpp = if (aktif) hargaSetor else p.hpp, updatedAt = t, syncStatus = SyncStatus.PENDING,
            )
            db.produkDao().upsert(baru)
            db.syncDao().antrekan(PayloadSync.produk(baru, t))
            HasilSimpan.Berhasil
        }

    suspend fun setoranKonsinyasi(outletId: String, dari: Long, sampai: Long): List<SetoranKonsinyasi> =
        dao.setoranKonsinyasi(outletId, dari, sampai).map {
            SetoranKonsinyasi(it.namaPenitip ?: "-", it.qtyTerjual, it.totalJual, it.totalSetor)
        }

    // ------------------------------------------------------------------ Stock opname (R47-AC3)

    /**
     * Simpan hasil opname: stok tiap produk diset ke stok fisik lewat mutasi ADJUSTMENT. Selisih
     * dihitung terhadap stok di database saat disimpan. Selisih besar ([StockOpname.besar]) oleh
     * selain Pemilik wajib [penyetujuId] Pemilik aktif.
     */
    suspend fun simpanOpname(outletId: String, entri: List<EntriOpname>, userId: String, penyetujuId: String?): HasilOpname =
        db.withTransaction {
            if (entri.any { it.stokFisik < 0 || it.stokFisik > 1_000_000 }) return@withTransaction HasilOpname.StokTidakValid
            val produk = entri.mapNotNull { e -> db.produkDao().ambil(e.productId)?.takeIf { it.outletId == outletId && it.lacakStok }?.let { it to e } }
            val berubah = produk.filter { (p, e) -> StockOpname.selisih(p.stok, e.stokFisik) != 0 }
            if (berubah.isEmpty()) return@withTransaction HasilOpname.TidakAdaPerubahan
            if (berubah.any { (_, e) -> e.alasan.isBlank() }) return@withTransaction HasilOpname.AlasanWajib
            val pelaku = db.userDao().ambil(userId)
            val adaBesar = berubah.any { (p, e) -> StockOpname.besar(StockOpname.selisih(p.stok, e.stokFisik), p.hpp) }
            var disetujui: String? = null
            if (adaBesar && pelaku?.peran != Peran.OWNER) {
                val penyetuju = penyetujuId?.let { db.userDao().ambil(it) }
                if (penyetuju == null || penyetuju.peran != Peran.OWNER || !penyetuju.aktif || penyetuju.deletedAt != null) {
                    return@withTransaction HasilOpname.ButuhPinPemilik
                }
                disetujui = penyetuju.id
            }
            val t = jam.sekarang()
            var nilaiSelisih = 0L
            for ((p, e) in berubah) {
                val delta = StockOpname.selisih(p.stok, e.stokFisik)
                nilaiSelisih += delta * p.hpp
                val catatan = "Opname: ${e.alasan.trim()}".take(120)
                val m = StockMovement(
                    id = idBaru(), outletId = outletId, productId = p.id, jenis = JenisMutasiStok.ADJUSTMENT,
                    qty = delta, catatan = catatan, userId = userId, createdAt = t, updatedAt = t,
                )
                db.stokDao().insert(m)
                db.syncDao().antrekan(PayloadSync.mutasi(m, t))
                db.produkDao().tambahStok(p.id, delta, t)
                audit(outletId, userId, AksiAudit.PENYESUAIAN_STOK, p.id, "opname; ${p.stok}->${e.stokFisik}", t, alasan = catatan)
            }
            audit(
                outletId, userId, AksiAudit.STOCK_OPNAME, null,
                "produk=${berubah.size}; nilaiSelisih=$nilaiSelisih" + (disetujui?.let { "; disetujuiOleh=$it" } ?: ""), t,
            )
            HasilOpname.Berhasil(berubah.size)
        }

    private suspend fun audit(outletId: String, userId: String?, aksi: String, refId: String?, detail: String, t: Long, alasan: String? = null) {
        val log = AuditLog(
            id = idBaru(), outletId = outletId, userId = userId, aksi = aksi, refId = refId, alasan = alasan,
            detail = detail, waktu = t, createdAt = t, updatedAt = t,
        )
        db.auditDao().insert(log)
        db.syncDao().antrekan(PayloadSync.audit(log, t))
    }
}
