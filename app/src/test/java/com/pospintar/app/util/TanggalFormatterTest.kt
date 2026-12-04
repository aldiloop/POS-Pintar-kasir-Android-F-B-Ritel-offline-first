package com.pospintar.app.util

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TanggalFormatterTest {
    private val wib = ZoneId.of("Asia/Jakarta")

    private fun millis(th: Int, bl: Int, tg: Int, jam: Int, mnt: Int) =
        ZonedDateTime.of(th, bl, tg, jam, mnt, 0, 0, wib).toInstant().toEpochMilli()

    @Test fun contohSpec() {
        // R3-AC3: "4 Des 2024, 14.05"
        assertEquals("4 Des 2024, 14.05", TanggalFormatter.tanggalJam(millis(2024, 12, 4, 14, 5), wib))
    }

    @Test fun semuaBulan() {
        val harapan = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        for (b in 1..12) {
            assertEquals("1 ${harapan[b - 1]} 2025", TanggalFormatter.tanggal(LocalDate.of(2025, b, 1)))
        }
    }

    @Test fun jamDanNol() {
        assertEquals("00.00", TanggalFormatter.jam(millis(2024, 1, 1, 0, 0), wib))
        assertEquals("09.07", TanggalFormatter.jam(millis(2024, 1, 1, 9, 7), wib))
    }

    @Test fun zonaWaktuPerangkat() {
        // 2024-12-04 17:30 UTC = 5 Des 00.30 WIB
        val utc = ZonedDateTime.of(2024, 12, 4, 17, 30, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals("5 Des 2024, 00.30", TanggalFormatter.tanggalJam(utc, wib))
    }

    @Test fun formatMesin() {
        assertEquals("20241204", TanggalFormatter.yyyymmdd(LocalDate.of(2024, 12, 4)))
        assertEquals("20241204-1405", TanggalFormatter.yyyymmddHHmm(millis(2024, 12, 4, 14, 5), wib))
        assertEquals("4 Desember 2024", TanggalFormatter.tanggalPanjang(LocalDate.of(2024, 12, 4)))
    }
}
