package com.pospintar.app.sync

import com.pospintar.app.data.Peran
import com.pospintar.app.data.User
import com.pospintar.app.data.repository.PayloadSync

/**
 * Aturan keputusan pull sync (R43-AC5, R43-AC6, R43-AC7, F11) yang dipakai [PenerapPull].
 *
 * Murni Kotlin tanpa Android/Room agar dapat diuji unit test JVM. [PenerapPull] hanya
 * mengambil record lokal lalu bertanya ke objek ini apakah perubahan dari server boleh
 * diterapkan.
 */
object AturanPull {

    /**
     * Tipe transaksi keuangan yang tidak pernah dihapus oleh pull:
     * - bill OPEN/HELD hanya lokal (R43-AC7), jadi tidak ada tombstone sah dari perangkat lain;
     * - transaksi final (PAID/VOID/MERGED) beserta item dan pembayarannya append-only
     *   (R43-AC6, F11): koreksi lewat VOID/retur, bukan hapus.
     */
    private val TIPE_TANPA_HAPUS = setOf(PayloadSync.ORDER, PayloadSync.ORDER_ITEM, PayloadSync.PAYMENT)

    /**
     * true bila pendatang boleh menimpa lokal: lokal belum ada, atau `updatedAt` pendatang
     * lebih baru. Bila sama persis, lokal dipertahankan (lihat penyimpangan di [ConflictResolver]).
     */
    fun bolehTimpa(lokalUpdatedAt: Long?, pendatangUpdatedAt: Long): Boolean =
        lokalUpdatedAt == null || pendatangUpdatedAt > lokalUpdatedAt

    /**
     * true bila tombstone (hapus lunak) dari server boleh diterapkan ke record lokal.
     * - Order, item order, dan pembayaran: selalu false (lihat [TIPE_TANPA_HAPUS]).
     * - Tipe lain: mengikuti LWW yang sama dengan upsert ([bolehTimpa]); tombstone lama tidak
     *   menghapus record lokal yang diubah lebih baru.
     */
    fun bolehHapus(entityType: String, lokalUpdatedAt: Long, pendatangUpdatedAt: Long): Boolean {
        if (entityType in TIPE_TANPA_HAPUS) return false
        return bolehTimpa(lokalUpdatedAt, pendatangUpdatedAt)
    }

    // -- Isolasi outlet (D3, R43-AC5) -------------------------------------------

    /**
     * Tipe yang sah memakai outlet "" (semua outlet): USER untuk Owner ([PayloadSync.pengguna]
     * memakai "" bila `outletId` null) dan AUDIT_LOG untuk aksi karyawan Owner
     * (`audit.catat(target.outletId ?: "", ...)` di Repositori). Audit hanya disisipkan
     * (append-only), tidak pernah menimpa data outlet lain.
     */
    private val TIPE_GLOBAL = setOf(PayloadSync.USER, PayloadSync.AUDIT_LOG)

    /**
     * true bila perubahan boleh diterapkan menurut isolasi outlet (data outlet A tidak pernah
     * menimpa outlet B, R43-AC5):
     * - [outletPerubahan] wajib sama dengan outlet yang sedang di-pull ([outletDitarik]),
     *   kecuali [TIPE_GLOBAL] dengan outlet "" (sentinel semua outlet);
     * - entitas OUTLET hanya boleh mengubah outlet yang sedang di-pull ([entityId] = [outletDitarik]);
     * - bila record lokal ada ([adaLokal]), outlet lokalnya wajib sama dengan [outletPerubahan].
     *   Untuk USER, outlet lokal null (Owner) setara dengan "". Untuk OUTLET, isi [outletLokal]
     *   dengan id outlet lokal.
     */
    fun outletCocok(
        entityType: String,
        entityId: String,
        outletDitarik: String,
        outletPerubahan: String,
        adaLokal: Boolean,
        outletLokal: String?,
    ): Boolean {
        val global = entityType in TIPE_GLOBAL && outletPerubahan.isEmpty()
        if (!global && outletPerubahan != outletDitarik) return false
        if (entityType == PayloadSync.OUTLET && entityId != outletDitarik) return false
        if (adaLokal && (outletLokal ?: "") != outletPerubahan) return false
        return true
    }

    // -- Pengguna (D3) ------------------------------------------------------------

    private fun tingkat(peran: Peran): Int = when (peran) {
        Peran.OWNER -> 3
        Peran.MANAGER -> 2
        Peran.CASHIER -> 1
    }

    /**
     * Gabungkan pengguna dari pull ([usulan], sudah lolos LWW dan isolasi outlet) dengan record
     * [lokal]. Mengembalikan pengguna yang disimpan, atau null bila perubahan dilewati.
     *
     * Aturan paling aman, karena pull tidak boleh menjadi jalan menaikkan hak akses (Owner yang
     * tidak ada atau tanpa PIN membuka alur buat PIN Owner pertama di AuthRepository):
     * - Pengguna baru: peran OWNER ditolak; MANAGER/CASHIER wajib punya outlet (bukan null/"");
     *   `pinDemo` selalu false (PIN tidak pernah disinkronkan).
     * - Pengguna lama: peran hanya boleh tetap atau turun (OWNER > MANAGER > CASHIER), tidak
     *   pernah naik. Owner lokal tetap OWNER dan status aktifnya tidak diubah. `aktif` hanya
     *   boleh berubah true → false (penonaktifan); aktif kembali dari pull diabaikan. Outlet,
     *   `pinDemo`, dan status hapus lunak tetap nilai lokal. Nama boleh diperbarui.
     * - Bila sebagian perubahan ditolak (peran, aktif, atau pemulihan dari hapus lunak tidak
     *   diterapkan), `updatedAt` dan `syncStatus` tetap nilai lokal. Dengan begitu record lokal
     *   tidak mengaku sudah sama dengan versi server, dan edit server berikutnya yang lebih baru
     *   tetap bisa diterapkan.
     */
    fun gabungPengguna(lokal: User?, usulan: User): User? {
        if (lokal == null) {
            if (usulan.peran == Peran.OWNER) return null
            if (usulan.outletId.isNullOrEmpty()) return null
            return usulan.copy(pinDemo = false, deletedAt = null)
        }
        val gabung = if (lokal.peran == Peran.OWNER) {
            lokal.copy(nama = usulan.nama)
        } else {
            val peran = if (tingkat(usulan.peran) <= tingkat(lokal.peran)) usulan.peran else lokal.peran
            lokal.copy(nama = usulan.nama, peran = peran, aktif = lokal.aktif && usulan.aktif)
        }
        val adaYangDitolak = gabung.peran != usulan.peran || gabung.aktif != usulan.aktif || lokal.deletedAt != null
        return if (adaYangDitolak) {
            gabung // updatedAt + syncStatus lokal (sudah dari lokal.copy).
        } else {
            gabung.copy(updatedAt = usulan.updatedAt, syncStatus = usulan.syncStatus)
        }
    }

    /** true bila tombstone pull boleh menghapus pengguna [lokal]: Owner lokal tidak pernah dihapus. */
    fun bolehHapusPengguna(lokal: User): Boolean = lokal.peran != Peran.OWNER

    // -- Angka produk (D3) --------------------------------------------------------

    /**
     * Batas atas nominal uang per produk dari pull (Rp 10 miliar). Sengaja jauh di atas batas
     * impor CSV (BatasImpor.HARGA_MAKS = Rp 100 juta) karena form produk hanya menolak harga
     * negatif; batas ini hanya menolak angka rusak/tidak masuk akal.
     */
    const val HARGA_MAKS = 10_000_000_000L

    /**
     * Batas atas stok awal, stok minimum, dan hasil batch dari pull, serta batas nilai mutlak
     * `qty` satu mutasi stok dari pull ([mutasiQtyValid]). Di atas batas impor CSV
     * (BatasImpor.STOK_MAKS = 1 juta) karena form produk menerima angka sampai batas Int; tetap
     * di bawah batas Int agar satu angka tidak terpotong `toInt`. Jumlah banyak mutasi masih
     * bisa melewati batas Int, karena itu cache stok dihitung lewat [stokCache].
     */
    const val STOK_MAKS = 1_000_000_000L

    /**
     * true bila `qty` mutasi stok dari pull (Long mentah, sebelum `toInt`) berada di rentang
     * -[STOK_MAKS]..[STOK_MAKS]. Mutasi di luar rentang ditolak utuh (dilewati), tidak dipotong.
     */
    fun mutasiQtyValid(qty: Long): Boolean = qty in -STOK_MAKS..STOK_MAKS

    /**
     * Cache stok produk = stokAwal + Σ mutasi, dibatasi ke rentang Int agar tidak "berputar"
     * menjadi angka berlawanan tanda bila jumlahnya melewati batas Int.
     */
    fun stokCache(stokAwal: Int, totalMutasi: Long): Int =
        (stokAwal.toLong() + totalMutasi).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()

    /**
     * true bila semua angka produk dari pull berada dalam rentang aman. Nilai Int dikirim
     * sebagai Long mentah (sebelum `toInt`) agar angka raksasa tidak terpotong menjadi angka
     * lain yang kebetulan valid. Batas bawah 0: form produk hanya menerima digit (tanpa minus).
     * Produk yang tidak valid ditolak utuh (tidak dipotong), supaya harga tidak berubah diam-diam.
     */
    fun produkAngkaValid(
        hargaJual: Long,
        hpp: Long,
        biayaLain: Long,
        biayaTenagaKerja: Long,
        biayaOverhead: Long,
        hargaSatuanBesar: Long,
        stokAwal: Long,
        stokMinimum: Long,
        hasilBatchPorsi: Long,
    ): Boolean {
        val uang = listOf(hargaJual, hpp, biayaLain, biayaTenagaKerja, biayaOverhead, hargaSatuanBesar)
        val jumlah = listOf(stokAwal, stokMinimum, hasilBatchPorsi)
        return uang.all { it in 0..HARGA_MAKS } && jumlah.all { it in 0..STOK_MAKS }
    }
}
