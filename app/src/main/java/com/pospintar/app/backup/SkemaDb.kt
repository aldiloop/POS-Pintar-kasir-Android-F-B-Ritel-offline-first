package com.pospintar.app.backup

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Pembacaan skema dan isi tabel langsung dari SQLite (dipakai exporter dan validasi restore).
 * Semua tabel ikut, termasuk `room_master_table` (hash identitas skema Room), kecuali tabel
 * internal SQLite dan `android_metadata`.
 */
internal object SkemaDb {

    class Tabel(
        val nama: String,
        val ddl: String,
        val indeks: List<String>,
        val kolom: List<String>,
        /** Kolom primary key berurutan; kosong = urut rowid. */
        val pk: List<String>,
    ) {
        fun keSkema() = SkemaTabel(nama, ddl, indeks, kolom)
    }

    fun daftarTabel(db: SupportSQLiteDatabase): List<Tabel> {
        val nama = ArrayList<Pair<String, String>>()
        db.query(
            "SELECT name, sql FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND name <> 'android_metadata' AND sql IS NOT NULL ORDER BY name"
        ).use { c -> while (c.moveToNext()) nama.add(c.getString(0) to c.getString(1)) }
        return nama.map { (n, ddl) ->
            require(NamaSql.aman(n)) { "nama tabel tidak aman" }
            val kolom = ArrayList<String>()
            val pk = ArrayList<Pair<Int, String>>()
            db.query("PRAGMA table_info(${NamaSql.kutip(n)})").use { c ->
                val iNama = c.getColumnIndexOrThrow("name")
                val iPk = c.getColumnIndexOrThrow("pk")
                while (c.moveToNext()) {
                    val k = c.getString(iNama)
                    kolom.add(k)
                    val urutan = c.getInt(iPk)
                    if (urutan > 0) pk.add(urutan to k)
                }
            }
            val indeks = ArrayList<String>()
            db.query(
                "SELECT sql FROM sqlite_master WHERE type = 'index' AND tbl_name = ? AND sql IS NOT NULL ORDER BY name",
                arrayOf<Any?>(n),
            ).use { c -> while (c.moveToNext()) indeks.add(c.getString(0)) }
            Tabel(n, ddl, indeks, kolom, pk.sortedBy { it.first }.map { it.second })
        }
    }

    fun hitung(db: SupportSQLiteDatabase, t: Tabel): Long =
        db.query("SELECT COUNT(*) FROM ${NamaSql.kutip(t.nama)}").use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }

    /** Baca semua baris tabel dalam urutan deterministik (primary key), kolom sesuai [Tabel.kolom]. */
    inline fun bacaBaris(db: SupportSQLiteDatabase, t: Tabel, aksi: (Array<Any?>) -> Unit) {
        val kolom = t.kolom.joinToString(", ") { NamaSql.kutip(it) }
        val urut = if (t.pk.isEmpty()) "rowid" else t.pk.joinToString(", ") { NamaSql.kutip(it) }
        db.query("SELECT $kolom FROM ${NamaSql.kutip(t.nama)} ORDER BY $urut").use { c ->
            val n = t.kolom.size
            while (c.moveToNext()) {
                val nilai = arrayOfNulls<Any?>(n)
                for (i in 0 until n) nilai[i] = nilaiKolom(c, i)
                aksi(nilai)
            }
        }
    }

    fun nilaiKolom(c: Cursor, i: Int): Any? = when (c.getType(i)) {
        Cursor.FIELD_TYPE_NULL -> null
        Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
        Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
        Cursor.FIELD_TYPE_BLOB -> c.getBlob(i)
        else -> c.getString(i)
    }

    /** SHA-256 + jumlah record tabel dihitung ulang dari database (validasi restore, R38-AC8). */
    fun hashTabel(db: SupportSQLiteDatabase, t: Tabel): InfoTabel {
        val h = HashTabel(t.nama, t.kolom)
        bacaBaris(db, t) { h.tambah(it) }
        return h.hasil()
    }

    fun hitungSatu(db: SupportSQLiteDatabase, sql: String): Long? = try {
        db.query(sql).use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null }
    } catch (e: Exception) {
        null
    }

    /** Ringkasan untuk layar konfirmasi restore (R38-AC7). Toleran terhadap skema lama. */
    fun ringkasan(db: SupportSQLiteDatabase): RingkasanData {
        val outlet = ArrayList<String>()
        try {
            db.query("SELECT nama FROM outlets WHERE deletedAt IS NULL ORDER BY nama").use { c ->
                while (c.moveToNext()) outlet.add(c.getString(0))
            }
        } catch (e: Exception) {
            // Skema lain: ringkasan outlet dikosongkan.
        }
        return RingkasanData(
            outlet = outlet,
            jumlahTransaksi = hitungSatu(db, "SELECT COUNT(*) FROM orders WHERE status = 'PAID' AND deletedAt IS NULL") ?: 0L,
            jumlahProduk = hitungSatu(db, "SELECT COUNT(*) FROM products WHERE deletedAt IS NULL") ?: 0L,
            jumlahPelanggan = hitungSatu(db, "SELECT COUNT(*) FROM customers WHERE deletedAt IS NULL") ?: 0L,
            transaksiTerakhir = hitungSatu(db, "SELECT MAX(updatedAt) FROM orders"),
        )
    }
}

/** Ringkasan isi database untuk dibandingkan sebelum restore. */
data class RingkasanData(
    val outlet: List<String>,
    val jumlahTransaksi: Long,
    val jumlahProduk: Long,
    val jumlahPelanggan: Long,
    val transaksiTerakhir: Long?,
)
