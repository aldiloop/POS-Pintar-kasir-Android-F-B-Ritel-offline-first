package com.pospintar.app.util

/**
 * Ekspor data pribadi satu pelanggan (R49-AC2, hak akses data subjek UU PDP) ke JSON atau CSV.
 * Murni JVM; file dibagikan lewat share sheet atas tindakan pengguna, tidak diunggah otomatis.
 */
object EksporPelanggan {
    data class Data(
        val nama: String,
        val telepon: String?,
        val member: Boolean,
        val poin: Long,
        val dibuatPada: String,
        val persetujuanPada: String?,
        val transaksi: List<Transaksi>,
        val riwayatPoin: List<Poin>,
        val piutang: List<Hutang>,
    )

    data class Transaksi(val nomorStruk: String?, val tanggal: String?, val status: String, val total: Long)
    data class Poin(val tanggal: String, val jenis: String, val jumlah: Long)
    data class Hutang(val nomorStruk: String?, val total: Long, val sisa: Long, val jatuhTempo: String?)

    private fun js(v: String?): String = if (v == null) "null" else buildString {
        append('"')
        for (c in v) when (c) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
        }
        append('"')
    }

    fun json(d: Data): String = buildString {
        append("{\n")
        append("  \"pelanggan\": {")
        append("\"nama\": ${js(d.nama)}, \"telepon\": ${js(d.telepon)}, \"member\": ${d.member}, \"poin\": ${d.poin}, ")
        append("\"dibuatPada\": ${js(d.dibuatPada)}, \"persetujuanPada\": ${js(d.persetujuanPada)}},\n")
        append("  \"transaksi\": [")
        append(d.transaksi.joinToString(", ") { "{\"nomorStruk\": ${js(it.nomorStruk)}, \"tanggal\": ${js(it.tanggal)}, \"status\": ${js(it.status)}, \"total\": ${it.total}}" })
        append("],\n  \"riwayatPoin\": [")
        append(d.riwayatPoin.joinToString(", ") { "{\"tanggal\": ${js(it.tanggal)}, \"jenis\": ${js(it.jenis)}, \"jumlah\": ${it.jumlah}}" })
        append("],\n  \"piutang\": [")
        append(d.piutang.joinToString(", ") { "{\"nomorStruk\": ${js(it.nomorStruk)}, \"total\": ${it.total}, \"sisa\": ${it.sisa}, \"jatuhTempo\": ${js(it.jatuhTempo)}}" })
        append("]\n}\n")
    }

    /** CSV satu file (pemisah `;`, BOM) dengan bagian per jenis data. */
    fun csv(d: Data): String = buildString {
        append('\uFEFF')
        appendLine("Data pelanggan")
        appendLine("Nama;${EksporCsv.csv(d.nama)}")
        appendLine("Telepon;${EksporCsv.csv(d.telepon.orEmpty())}")
        appendLine("Member;${if (d.member) "ya" else "tidak"}")
        appendLine("Poin;${d.poin}")
        appendLine("Terdaftar;${EksporCsv.csv(d.dibuatPada)}")
        appendLine("Persetujuan;${EksporCsv.csv(d.persetujuanPada.orEmpty())}")
        appendLine()
        appendLine("Transaksi")
        appendLine("No. struk;Tanggal;Status;Total")
        d.transaksi.forEach { appendLine("${EksporCsv.csv(it.nomorStruk.orEmpty())};${EksporCsv.csv(it.tanggal.orEmpty())};${it.status};${it.total}") }
        appendLine()
        appendLine("Riwayat poin")
        appendLine("Tanggal;Jenis;Jumlah")
        d.riwayatPoin.forEach { appendLine("${EksporCsv.csv(it.tanggal)};${it.jenis};${it.jumlah}") }
        appendLine()
        appendLine("Piutang")
        appendLine("No. struk;Total;Sisa;Jatuh tempo")
        d.piutang.forEach { appendLine("${EksporCsv.csv(it.nomorStruk.orEmpty())};${it.total};${it.sisa};${EksporCsv.csv(it.jatuhTempo.orEmpty())}") }
    }
}
