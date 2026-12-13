package com.pospintar.app.ui.viewmodel

import com.pospintar.app.data.MetodeBayar
import com.pospintar.app.data.Order
import com.pospintar.app.data.Shift
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Logika layar bagian 1: tombol "Sudah cek" dan pengelompokan Cek Mutasi per shift. */
class KonfirmasiQrisLayarTest {
    @Test
    fun a_satu_tap_di_bawah_ambang_checklist_di_atas_ambang() {
        assertTrue(bolehSudahCekQris(perluChecklist = false, dicentang = emptySet(), sibuk = false))
        assertFalse(bolehSudahCekQris(perluChecklist = true, dicentang = setOf(PoinCekQris.NOMINAL), sibuk = false))
        assertTrue(bolehSudahCekQris(perluChecklist = true, dicentang = PoinCekQris.entries.toSet(), sibuk = false))
        // Sedang diproses: cegah klik ganda.
        assertFalse(bolehSudahCekQris(perluChecklist = false, dicentang = emptySet(), sibuk = true))
    }

    private fun o(id: String, shift: String?, dibayar: Long) =
        Order(id = id, outletId = "o1", shiftId = shift, total = 1, dibayarPada = dibayar, createdAt = 1, updatedAt = dibayar)

    private fun s(id: String, mulai: Long) = Shift(id = id, outletId = "o1", kasirId = "k-$id", mulai = mulai, modalAwal = 0, createdAt = 1, updatedAt = 1)

    @Test
    fun b_kelompok_per_shift_terbaru_dulu_isi_terlama_dulu() {
        val item = listOf(
            ItemCekMutasi(o("x2", "s1", 30), setOf(MetodeBayar.QRIS), true),
            ItemCekMutasi(o("x1", "s1", 10), setOf(MetodeBayar.QRIS), true),
            ItemCekMutasi(o("y1", "s2", 50), setOf(MetodeBayar.CARD), false),
            ItemCekMutasi(o("z1", null, 5), setOf(MetodeBayar.QRIS), true),
        )
        val k = kelompokkanPerShift(item, mapOf("s1" to s("s1", 1), "s2" to s("s2", 40)), mapOf("k-s1" to "Ani"))
        assertEquals(listOf("s2", "z1-tanpa", "s1"), k.map { it.shiftId ?: (it.item.first().order.id + "-tanpa") })
        assertEquals(listOf("x1", "x2"), k.last().item.map { it.order.id })
        assertEquals("Ani", k.last().namaKasir)
    }
}
