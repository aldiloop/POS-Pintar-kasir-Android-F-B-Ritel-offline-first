package com.pospintar.app.meja

import com.pospintar.app.data.repository.MergeSplitUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Uji bagi rata (T12.3, R14-AC3): jumlah bagian persis sama dengan total, sisa di bagian pertama. */
class BagiRataTest {

    @Test
    fun jumlahBagianSamaPersisDenganTotal() {
        for (total in listOf(0L, 1L, 10L, 25_000L, 99_999L, 1_000_001L)) {
            for (n in 2..20) {
                val bagian = MergeSplitUseCase.bagiRata(total, n)
                assertEquals(n, bagian.size)
                assertEquals(total, bagian.sum())
            }
        }
    }

    @Test
    fun sisaPembulatanDiBagianPertama() {
        // 100.000 / 3 = 33.333 sisa 1 → bagian pertama 33.334.
        assertEquals(listOf(33_334L, 33_333L, 33_333L), MergeSplitUseCase.bagiRata(100_000, 3))
        // 25.000 / 2 = 12.500 pas, tanpa sisa.
        assertEquals(listOf(12_500L, 12_500L), MergeSplitUseCase.bagiRata(25_000, 2))
        // Total 1 rupiah dibagi 2 orang → bagian pertama 1, kedua 0.
        assertEquals(listOf(1L, 0L), MergeSplitUseCase.bagiRata(1, 2))
    }

    @Test
    fun jumlahOrangDiLuarBatasDitolak() {
        assertThrows(IllegalArgumentException::class.java) { MergeSplitUseCase.bagiRata(10_000, 1) }
        assertThrows(IllegalArgumentException::class.java) { MergeSplitUseCase.bagiRata(10_000, 21) }
    }
}
