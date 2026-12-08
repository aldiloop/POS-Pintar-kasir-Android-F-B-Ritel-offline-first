package com.pospintar.app.printer

import com.pospintar.app.data.OrderItem

/**
 * Tiket dapur (R48-AC1, mode F&B): item, qty, modifier, catatan — tanpa harga. Dicetak ke
 * printer struk yang sama (printer dapur terpisah tetap di luar cakupan).
 */
object TiketDapur {
    data class Baris(val nama: String, val qty: Int, val modifier: String?, val catatan: String?)

    fun dariItem(item: List<OrderItem>): List<Baris> = item
        .filter { it.deletedAt == null && it.qty - it.qtyRetur > 0 }
        .map { Baris(it.namaSnapshot, it.qty - it.qtyRetur, it.modifierTeks, it.catatan) }

    fun elemen(namaOutlet: String, judul: String?, waktu: String, baris: List<Baris>): List<ElemenStruk> = buildList {
        add(ElemenStruk.Teks("TIKET DAPUR", Rata.TENGAH, tebal = true, ganda = true))
        add(ElemenStruk.Teks(namaOutlet, Rata.TENGAH))
        judul?.takeIf { it.isNotBlank() }?.let { add(ElemenStruk.Teks(it, Rata.TENGAH, tebal = true)) }
        add(ElemenStruk.Teks(waktu, Rata.TENGAH))
        add(ElemenStruk.Garis)
        for (b in baris) {
            add(ElemenStruk.Teks("${b.qty}x ${b.nama}", tebal = true))
            b.modifier?.split(" • ")?.forEach { add(ElemenStruk.Teks("  + $it")) }
            b.catatan?.takeIf { it.isNotBlank() }?.let { add(ElemenStruk.Teks("  * $it")) }
        }
        add(ElemenStruk.Garis)
        add(ElemenStruk.KiriKanan("Total item", baris.sumOf { it.qty }.toString(), tebal = true))
    }
}
