package com.pospintar.app.printer

import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.util.PecahanKas
import com.pospintar.app.util.RupiahFormatter

/**
 * Ringkasan tutup kasir (R47-AC4) sebagai elemen struk: dipakai untuk cetak ESC/POS dan teks
 * yang dibagikan (satu sumber). Rumus: seharusnya = modal + tunai + kas masuk − kas keluar − retur.
 */
object CetakRingkasanShift {
    data class Data(
        val namaOutlet: String,
        val kasir: String?,
        val mulai: String,
        val selesai: String?,
        val modalAwal: Long,
        val penjualanTunai: Long,
        val kasMasuk: Long,
        val kasKeluar: Long,
        val retur: Long,
        val seharusnya: Long,
        val kasAkhir: Long?,
        val jumlahTransaksi: Int,
        val perMetode: List<Pair<MetodeBayar, Long>>,
        val pecahan: Map<Long, Int> = emptyMap(),
    )

    private fun rp(n: Long) = RupiahFormatter.format(n)

    fun label(m: MetodeBayar) = when (m) {
        MetodeBayar.CASH -> "Tunai"
        MetodeBayar.CARD -> "Kartu"
        MetodeBayar.EWALLET -> "E-Wallet"
        MetodeBayar.QRIS -> "QRIS"
    }

    fun elemen(d: Data): List<ElemenStruk> = buildList {
        add(ElemenStruk.Teks(d.namaOutlet, Rata.TENGAH, tebal = true))
        add(ElemenStruk.Teks("Tutup Kasir", Rata.TENGAH, tebal = true))
        add(ElemenStruk.Garis)
        d.kasir?.let { add(ElemenStruk.KiriKanan("Kasir", it)) }
        add(ElemenStruk.KiriKanan("Mulai", d.mulai))
        d.selesai?.let { add(ElemenStruk.KiriKanan("Selesai", it)) }
        add(ElemenStruk.KiriKanan("Transaksi", d.jumlahTransaksi.toString()))
        add(ElemenStruk.Garis)
        add(ElemenStruk.KiriKanan("Modal awal", rp(d.modalAwal)))
        add(ElemenStruk.KiriKanan("Penjualan tunai", "+" + rp(d.penjualanTunai)))
        add(ElemenStruk.KiriKanan("Kas masuk", "+" + rp(d.kasMasuk)))
        add(ElemenStruk.KiriKanan("Kas keluar", "-" + rp(d.kasKeluar)))
        if (d.retur > 0) add(ElemenStruk.KiriKanan("Retur/void tunai", "-" + rp(d.retur)))
        add(ElemenStruk.KiriKanan("Seharusnya", rp(d.seharusnya), tebal = true))
        d.kasAkhir?.let { akhir ->
            add(ElemenStruk.KiriKanan("Uang di laci", rp(akhir), tebal = true))
            val s = akhir - d.seharusnya
            add(ElemenStruk.KiriKanan("Selisih", (if (s > 0) "+" else if (s < 0) "-" else "") + rp(kotlin.math.abs(s)), tebal = true))
        }
        val nonTunai = d.perMetode.filter { it.first != MetodeBayar.CASH && it.second != 0L }
        if (nonTunai.isNotEmpty()) {
            add(ElemenStruk.Garis)
            add(ElemenStruk.Teks("Non-tunai (tidak di laci)"))
            nonTunai.forEach { (m, n) -> add(ElemenStruk.KiriKanan(label(m), rp(n))) }
        }
        val pecahan = d.pecahan.filterValues { it > 0 }
        if (pecahan.isNotEmpty()) {
            add(ElemenStruk.Garis)
            add(ElemenStruk.Teks("Pecahan uang"))
            PecahanKas.NOMINAL.filter { (pecahan[it] ?: 0) > 0 }.forEach { n ->
                val k = pecahan.getValue(n)
                add(ElemenStruk.KiriKanan("${rp(n)} x $k", rp(n * k)))
            }
            add(ElemenStruk.KiriKanan("Total pecahan", rp(PecahanKas.total(pecahan))))
        }
        add(ElemenStruk.Garis)
    }
}
