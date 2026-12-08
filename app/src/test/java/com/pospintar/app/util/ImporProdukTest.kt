package com.pospintar.app.util

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Impor produk CSV/XLSX (R46-AC1). */
class ImporProdukTest {

    private fun validasi(teks: String, nama: Set<String> = emptySet(), barcode: Set<String> = emptySet()) =
        ImporProduk.validasi(PembacaTabel.bacaCsv(teks), nama, barcode)

    @Test
    fun `csv 50 item valid semua`() {
        val csv = buildString {
            append('\uFEFF')
            appendLine("nama;kategori;harga_jual;harga_modal;stok;barcode;satuan;produk_favorit")
            for (i in 1..50) appendLine("Produk $i;Kategori ${i % 5};${1000 * i};${500 * i};${i};89900000${"%05d".format(i)};pcs;${if (i % 10 == 0) "ya" else "tidak"}")
        }
        val h = validasi(csv)
        assertEquals(emptyList<String>(), h.kolomHilang)
        assertEquals(emptyList<GalatImpor>(), h.galat)
        assertEquals(50, h.valid.size)
        val p10 = h.valid[9]
        assertEquals("Produk 10", p10.nama)
        assertEquals(10_000L, p10.hargaJual)
        assertEquals(5_000L, p10.hargaModal)
        assertEquals(10, p10.stok)
        assertEquals("8990000000010", p10.barcode)
        assertEquals("pcs", p10.satuan)
        assertTrue(p10.favorit)
        assertEquals(11, p10.nomorBaris)
    }

    @Test
    fun `template bisa dibaca ulang tanpa galat`() {
        val h = validasi(ImporProduk.templateCsv())
        assertEquals(2, h.valid.size)
        assertEquals(0, h.galat.size)
        assertNull("stok kosong = tidak dilacak", h.valid[0].stok)
        assertEquals("089686010947", h.valid[1].barcode)
    }

    @Test
    fun `pemisah koma dan tanda petik`() {
        val csv = "nama,harga_jual,kategori\n\"Teh \"\"Manis\"\", Es\",\"5.000\",Minuman\r\nRoti,\"Rp 12.500\",\n"
        val h = validasi(csv)
        assertEquals(0, h.galat.size)
        assertEquals("Teh \"Manis\", Es", h.valid[0].nama)
        assertEquals(5_000L, h.valid[0].hargaJual)
        assertEquals(12_500L, h.valid[1].hargaJual)
        assertEquals(ImporProduk.KATEGORI_DEFAULT, h.valid[1].kategori)
    }

    @Test
    fun `baris bermasalah dilaporkan dengan nomor baris`() {
        val csv = """
            nama;harga_jual;stok;barcode;produk_favorit
            ;1000;;;
            Kopi;abc;;;
            Teh;2000;-1;;
            Susu;3000;;111;
            Susu Coklat;3000;;111;
            Gula;4000;;;mungkin
            Sudah Ada;1000;;;
            Barcode Lama;1000;;999;
            kopi susu;1000;;;
            Kopi Susu;1000;;;
        """.trimIndent()
        val h = validasi(csv, nama = setOf("sudah ada"), barcode = setOf("999"))
        val alasan = h.galat.associate { it.nomorBaris to it.alasan }
        assertEquals(AlasanGalatImpor.NAMA_KOSONG, alasan[2])
        assertEquals(AlasanGalatImpor.HARGA_JUAL_TIDAK_VALID, alasan[3])
        assertEquals(AlasanGalatImpor.STOK_TIDAK_VALID, alasan[4])
        assertEquals(AlasanGalatImpor.BARCODE_GANDA_DI_FILE, alasan[6])
        assertEquals(AlasanGalatImpor.FAVORIT_TIDAK_VALID, alasan[7])
        assertEquals(AlasanGalatImpor.NAMA_SUDAH_ADA, alasan[8])
        assertEquals(AlasanGalatImpor.BARCODE_SUDAH_ADA, alasan[9])
        assertEquals(AlasanGalatImpor.NAMA_SUDAH_ADA, alasan[11])
        assertEquals(listOf("Susu", "kopi susu"), h.valid.map { it.nama })
    }

    @Test
    fun `kolom wajib hilang`() {
        val h = validasi("produk;harga\nKopi;1000\n")
        assertEquals(listOf("nama", "harga_jual"), h.kolomHilang)
        assertEquals(0, h.valid.size)
    }

    @Test
    fun `angka rupiah berbagai format`() {
        assertEquals(25_000L, ImporProduk.angkaBulat("25000"))
        assertEquals(25_000L, ImporProduk.angkaBulat("25.000"))
        assertEquals(25_000L, ImporProduk.angkaBulat("Rp 25.000"))
        assertEquals(25_000L, ImporProduk.angkaBulat("25,000"))
        assertEquals(25_000L, ImporProduk.angkaBulat("25000.0"))
        assertEquals(25_000L, ImporProduk.angkaBulat("25.000,00"))
        assertEquals(1_500_000L, ImporProduk.angkaBulat("1.500.000"))
        assertEquals(25_000L, ImporProduk.angkaBulat("2.5E4"))
        assertNull(ImporProduk.angkaBulat("25000,50"))
        assertNull(ImporProduk.angkaBulat("dua ribu"))
        assertNull(ImporProduk.angkaBulat(""))
    }

    @Test
    fun `xlsx shared string inline dan angka`() {
        val xlsx = buatXlsx(
            sheet = """
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>
                <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1" t="s"><v>2</v></c><c r="D1" t="s"><v>3</v></c></row>
                <row r="2"><c r="A2" t="inlineStr"><is><t>Kopi</t></is></c><c r="B2"><v>18000</v></c><c r="C2"><v>8.99123456789E12</v></c><c r="D2" t="b"><v>1</v></c></row>
                <row r="4"><c r="A4" t="s"><v>4</v></c><c r="B4"><v>3500.0</v></c></row>
                </sheetData></worksheet>
            """.trimIndent(),
            shared = listOf("nama", "harga_jual", "barcode", "produk_favorit", "Indomie"),
        )
        val tabel = PembacaTabel.bacaXlsx(ByteArrayInputStream(xlsx))
        val h = ImporProduk.validasi(tabel, emptySet(), emptySet())
        assertEquals(0, h.galat.size)
        assertEquals(2, h.valid.size)
        assertEquals("Kopi", h.valid[0].nama)
        assertEquals(18_000L, h.valid[0].hargaJual)
        assertEquals("8991234567890", h.valid[0].barcode)
        assertTrue(h.valid[0].favorit)
        assertEquals("Indomie", h.valid[1].nama)
        assertEquals(3_500L, h.valid[1].hargaJual)
        assertEquals(4, h.valid[1].nomorBaris)
    }

    @Test(expected = FileImporTidakValid::class)
    fun `xlsx dengan doctype ditolak`() {
        val xlsx = buatXlsx(
            sheet = "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><worksheet><sheetData><row r=\"1\"><c><v>&e;</v></c></row></sheetData></worksheet>",
            shared = emptyList(),
        )
        PembacaTabel.bacaXlsx(ByteArrayInputStream(xlsx))
    }

    private fun buatXlsx(sheet: String, shared: List<String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun tulis(nama: String, isi: String) {
                z.putNextEntry(ZipEntry(nama)); z.write(isi.toByteArray()); z.closeEntry()
            }
            tulis(
                "xl/workbook.xml",
                "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
                    "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
                    "<sheets><sheet name=\"Produk\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>",
            )
            tulis(
                "xl/_rels/workbook.xml.rels",
                "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                    "<Relationship Id=\"rId1\" Type=\"worksheet\" Target=\"worksheets/sheet1.xml\"/></Relationships>",
            )
            tulis(
                "xl/sharedStrings.xml",
                "<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
                    shared.joinToString("") { "<si><t>$it</t></si>" } + "</sst>",
            )
            tulis("xl/worksheets/sheet1.xml", sheet)
        }
        return out.toByteArray()
    }
}
