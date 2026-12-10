package com.pospintar.app.util

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.math.BigDecimal
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/*
 * Impor produk dari CSV/XLSX (R46-AC1). Murni JVM tanpa Android agar bisa diuji, dan tanpa
 * pustaka tambahan (APK < 20 MB): XLSX dibaca langsung sebagai ZIP + XML (sheet pertama).
 */

/** Batas agar file besar / zip bomb tidak membuat aplikasi kehabisan memori. */
object BatasImpor {
    const val UKURAN_FILE_MAKS = 5L * 1024 * 1024
    const val ENTRI_ZIP_MAKS = 20L * 1024 * 1024
    const val BARIS_MAKS = 5_000
    const val NAMA_MAKS = 60
    const val KATEGORI_MAKS = 40
    const val SATUAN_MAKS = 20
    const val BARCODE_MAKS = 48
    const val HARGA_MAKS = 100_000_000L
    const val STOK_MAKS = 1_000_000L
}

class FileImporTidakValid(pesan: String) : Exception(pesan)

/** Pembaca tabel mentah: setiap baris = daftar sel teks. Indeks 0 = baris 1 (header). */
object PembacaTabel {

    /** CSV dengan pemisah otomatis (`;`, `,`, atau tab), tanda petik RFC 4180, dan BOM UTF-8. */
    fun bacaCsv(teks: String): List<List<String>> {
        val isi = teks.removePrefix("\uFEFF")
        val pemisah = tebakPemisah(isi.lineSequence().firstOrNull { it.isNotBlank() } ?: "")
        val hasil = ArrayList<List<String>>()
        var baris = ArrayList<String>()
        val sel = StringBuilder()
        var dalamPetik = false
        var i = 0
        while (i < isi.length) {
            val c = isi[i]
            when {
                dalamPetik && c == '"' && i + 1 < isi.length && isi[i + 1] == '"' -> { sel.append('"'); i++ }
                c == '"' && (dalamPetik || sel.isEmpty()) -> dalamPetik = !dalamPetik
                !dalamPetik && c == pemisah -> { baris.add(sel.toString()); sel.clear() }
                !dalamPetik && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && i + 1 < isi.length && isi[i + 1] == '\n') i++
                    baris.add(sel.toString()); sel.clear()
                    hasil.add(baris); baris = ArrayList()
                    if (hasil.size > BatasImpor.BARIS_MAKS + 1) throw FileImporTidakValid("terlalu banyak baris")
                }
                else -> sel.append(c)
            }
            i++
        }
        if (sel.isNotEmpty() || baris.isNotEmpty()) { baris.add(sel.toString()); hasil.add(baris) }
        return hasil
    }

    private fun tebakPemisah(header: String): Char =
        listOf(';', ',', '\t').maxByOrNull { p -> header.count { it == p } }?.takeIf { p -> header.contains(p) } ?: ';'

    /** XLSX: sheet pertama sesuai urutan workbook. Sel kosong diisi "". */
    fun bacaXlsx(input: InputStream): List<List<String>> {
        val entri = HashMap<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            var e = zip.nextEntry
            var total = 0L
            while (e != null) {
                val nama = e.name.trimStart('/')
                if (!e.isDirectory && (nama.startsWith("xl/") && nama.endsWith(".xml") || nama.endsWith(".rels"))) {
                    val data = bacaTerbatas(zip)
                    total += data.size
                    if (total > BatasImpor.ENTRI_ZIP_MAKS * 2) throw FileImporTidakValid("isi XLSX terlalu besar")
                    entri[nama] = data
                }
                e = zip.nextEntry
            }
        }
        val pathSheet = sheetPertama(entri) ?: throw FileImporTidakValid("sheet tidak ditemukan")
        val shared = entri["xl/sharedStrings.xml"]?.let { teksBersama(it) } ?: emptyList()
        val doc = xml(entri[pathSheet] ?: throw FileImporTidakValid("sheet tidak ditemukan"))
        val hasil = ArrayList<MutableList<String>>()
        val rows = doc.getElementsByTagNameNS("*", "row")
        for (ri in 0 until rows.length) {
            val row = rows.item(ri) as Element
            val nomor = row.getAttribute("r").toIntOrNull() ?: (hasil.size + 1)
            if (nomor > BatasImpor.BARIS_MAKS + 1) throw FileImporTidakValid("terlalu banyak baris")
            while (hasil.size < nomor) hasil.add(ArrayList())
            val target = hasil[nomor - 1]
            val cells = row.getElementsByTagNameNS("*", "c")
            for (ci in 0 until cells.length) {
                val c = cells.item(ci) as Element
                val kolom = indeksKolom(c.getAttribute("r")) ?: target.size
                if (kolom > 200) continue
                while (target.size < kolom) target.add("")
                val nilai = nilaiSel(c, shared)
                if (target.size == kolom) target.add(nilai) else target[kolom] = nilai
            }
        }
        return hasil
    }

    private fun bacaTerbatas(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (total > BatasImpor.ENTRI_ZIP_MAKS) throw FileImporTidakValid("isi XLSX terlalu besar")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun xml(data: ByteArray): org.w3c.dom.Document {
        val f = DocumentBuilderFactory.newInstance()
        f.isNamespaceAware = true
        f.isExpandEntityReferences = false
        // Tolak DTD/entitas eksternal (XXE). Tidak semua parser mendukung fitur ini.
        runCatching { f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { f.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { f.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        return try {
            f.newDocumentBuilder().parse(data.inputStream())
        } catch (e: Exception) {
            throw FileImporTidakValid("XML XLSX rusak")
        }
    }

    private fun sheetPertama(entri: Map<String, ByteArray>): String? {
        val wb = entri["xl/workbook.xml"]?.let { xml(it) }
        val rels = entri["xl/_rels/workbook.xml.rels"]?.let { xml(it) }
        if (wb != null && rels != null) {
            val sheet = wb.getElementsByTagNameNS("*", "sheet").item(0) as? Element
            val rid = sheet?.let { s ->
                (0 until s.attributes.length).map { s.attributes.item(it) }
                    .firstOrNull { it.localName == "id" || it.nodeName.endsWith(":id") }?.nodeValue
            }
            val daftar = rels.getElementsByTagNameNS("*", "Relationship")
            for (i in 0 until daftar.length) {
                val r = daftar.item(i) as Element
                if (r.getAttribute("Id") == rid) {
                    val t = r.getAttribute("Target").removePrefix("/")
                    val path = if (t.startsWith("xl/")) t else "xl/$t"
                    if (entri.containsKey(path)) return path
                }
            }
        }
        return entri.keys.filter { it.startsWith("xl/worksheets/") && it.endsWith(".xml") }.minOrNull()
    }

    private fun teksBersama(data: ByteArray): List<String> {
        val doc = xml(data)
        val si = doc.getElementsByTagNameNS("*", "si")
        return (0 until si.length).map { gabungT(si.item(it) as Element) }
    }

    /** Gabungan semua `<t>` di bawah elemen (rich text), tanpa teks fonetik `<rPh>`. */
    private fun gabungT(e: Element): String {
        val sb = StringBuilder()
        val t = e.getElementsByTagNameNS("*", "t")
        for (i in 0 until t.length) {
            val n = t.item(i)
            if (n.parentNode?.localName == "rPh") continue
            sb.append(n.textContent)
        }
        return sb.toString()
    }

    private fun nilaiSel(c: Element, shared: List<String>): String {
        val tipe = c.getAttribute("t")
        val v = c.getElementsByTagNameNS("*", "v").item(0)?.textContent
        return when (tipe) {
            "s" -> v?.trim()?.toIntOrNull()?.let { shared.getOrNull(it) } ?: ""
            "inlineStr" -> (c.getElementsByTagNameNS("*", "is").item(0) as? Element)?.let { gabungT(it) } ?: ""
            "str", "b", "e" -> v ?: ""
            // Angka: 25000.0 → 25000, 8.99123456789E12 → 8991234567890.
            else -> v?.trim()?.let { mentah ->
                runCatching { BigDecimal(mentah).stripTrailingZeros().toPlainString() }.getOrDefault(mentah)
            } ?: ""
        }
    }

    /** "C5" → 2. */
    private fun indeksKolom(ref: String): Int? {
        val huruf = ref.takeWhile { it.isLetter() }.uppercase()
        if (huruf.isEmpty()) return null
        return huruf.fold(0) { acc, ch -> acc * 26 + (ch - 'A' + 1) } - 1
    }
}

/** Baris produk hasil validasi, siap disimpan. [stok] null = stok tidak dilacak. */
data class BarisImpor(
    val nomorBaris: Int,
    val nama: String,
    val kategori: String,
    val hargaJual: Long,
    val hargaModal: Long,
    val stok: Int?,
    val barcode: String?,
    val satuan: String?,
    val favorit: Boolean,
)

enum class AlasanGalatImpor {
    NAMA_KOSONG, NAMA_TERLALU_PANJANG, HARGA_JUAL_TIDAK_VALID, HARGA_MODAL_TIDAK_VALID, STOK_TIDAK_VALID,
    BARCODE_TIDAK_VALID, BARCODE_GANDA_DI_FILE, BARCODE_SUDAH_ADA, NAMA_SUDAH_ADA, FAVORIT_TIDAK_VALID,
}

data class GalatImpor(val nomorBaris: Int, val alasan: AlasanGalatImpor)

data class HasilValidasiImpor(
    val valid: List<BarisImpor>,
    val galat: List<GalatImpor>,
    /** Kolom wajib yang tidak ada di header; bila tidak kosong, tidak ada baris yang diproses. */
    val kolomHilang: List<String>,
)

object ImporProduk {
    val KOLOM = listOf("nama", "kategori", "harga_jual", "harga_modal", "stok", "barcode", "satuan", "produk_favorit")
    val KOLOM_WAJIB = listOf("nama", "harga_jual")
    const val KATEGORI_DEFAULT = "Umum"

    /** Template CSV (pemisah `;` + BOM agar langsung rapi di Excel Indonesia). */
    fun templateCsv(): String = buildString {
        append('\uFEFF')
        appendLine(KOLOM.joinToString(";"))
        appendLine("Kopi Susu Gula Aren;Minuman;18000;7000;;;gelas;ya")
        appendLine("Indomie Goreng;Makanan Instan;3500;2800;48;089686010947;bungkus;tidak")
    }

    /**
     * Validasi tabel mentah. [namaAda] (huruf kecil) dan [barcodeAda] = produk yang sudah ada di
     * outlet; baris yang sama dilewati sebagai galat agar impor ulang tidak membuat duplikat.
     */
    fun validasi(tabel: List<List<String>>, namaAda: Set<String>, barcodeAda: Set<String>): HasilValidasiImpor {
        val header = tabel.firstOrNull()?.map { normalHeader(it) } ?: emptyList()
        val hilang = KOLOM_WAJIB.filter { it !in header }
        if (hilang.isNotEmpty()) return HasilValidasiImpor(emptyList(), emptyList(), hilang)
        fun idx(k: String) = header.indexOf(k)
        val iNama = idx("nama"); val iKat = idx("kategori"); val iJual = idx("harga_jual"); val iModal = idx("harga_modal")
        val iStok = idx("stok"); val iBarcode = idx("barcode"); val iSatuan = idx("satuan"); val iFav = idx("produk_favorit")

        val valid = ArrayList<BarisImpor>()
        val galat = ArrayList<GalatImpor>()
        val namaDiFile = HashSet<String>()
        val barcodeDiFile = HashSet<String>()
        for (r in 1 until tabel.size) {
            val sel = tabel[r]
            fun ambil(i: Int) = if (i < 0) "" else sel.getOrNull(i)?.trim().orEmpty()
            if (sel.all { it.isBlank() }) continue
            val nomor = r + 1
            fun gagal(a: AlasanGalatImpor) { galat.add(GalatImpor(nomor, a)) }

            val nama = ambil(iNama).replace(Regex("\\s+"), " ")
            if (nama.isEmpty()) { gagal(AlasanGalatImpor.NAMA_KOSONG); continue }
            if (nama.length > BatasImpor.NAMA_MAKS) { gagal(AlasanGalatImpor.NAMA_TERLALU_PANJANG); continue }
            val namaKunci = nama.lowercase()
            if (namaKunci in namaAda || namaKunci in namaDiFile) { gagal(AlasanGalatImpor.NAMA_SUDAH_ADA); continue }

            val jual = angkaBulat(ambil(iJual))
            if (jual == null || jual < 0 || jual > BatasImpor.HARGA_MAKS) { gagal(AlasanGalatImpor.HARGA_JUAL_TIDAK_VALID); continue }
            val modalMentah = ambil(iModal)
            val modal = if (modalMentah.isEmpty()) 0L else angkaBulat(modalMentah)
            if (modal == null || modal < 0 || modal > BatasImpor.HARGA_MAKS) { gagal(AlasanGalatImpor.HARGA_MODAL_TIDAK_VALID); continue }
            val stokMentah = ambil(iStok)
            val stok = if (stokMentah.isEmpty()) null else angkaBulat(stokMentah)
            if (stokMentah.isNotEmpty() && (stok == null || stok < 0 || stok > BatasImpor.STOK_MAKS)) {
                gagal(AlasanGalatImpor.STOK_TIDAK_VALID); continue
            }
            val barcode = barcode(ambil(iBarcode))
            if (barcode == "") { gagal(AlasanGalatImpor.BARCODE_TIDAK_VALID); continue }
            if (barcode != null) {
                if (barcode in barcodeAda) { gagal(AlasanGalatImpor.BARCODE_SUDAH_ADA); continue }
                if (barcode in barcodeDiFile) { gagal(AlasanGalatImpor.BARCODE_GANDA_DI_FILE); continue }
            }
            val favorit = favorit(ambil(iFav)) ?: run { gagal(AlasanGalatImpor.FAVORIT_TIDAK_VALID); null } ?: continue

            namaDiFile += namaKunci
            barcode?.let { barcodeDiFile += it }
            valid.add(
                BarisImpor(
                    nomorBaris = nomor,
                    nama = nama,
                    kategori = ambil(iKat).take(BatasImpor.KATEGORI_MAKS).ifEmpty { KATEGORI_DEFAULT },
                    hargaJual = jual,
                    hargaModal = modal,
                    stok = stok?.toInt(),
                    barcode = barcode,
                    satuan = ambil(iSatuan).take(BatasImpor.SATUAN_MAKS).ifEmpty { null },
                    favorit = favorit,
                )
            )
        }
        return HasilValidasiImpor(valid, galat, emptyList())
    }

    private fun normalHeader(h: String) =
        h.removePrefix("\uFEFF").trim().lowercase().replace(Regex("[\\s-]+"), "_")

    /**
     * Angka bulat dari teks Rupiah/stok: "Rp 25.000", "25000", "25,000", "25000.0", "2.5E4".
     * Pemisah terakhir yang diikuti 1–2 digit dianggap desimal dan harus nol; null bila tidak valid.
     */
    fun angkaBulat(teks: String): Long? {
        var s = teks.trim().replace("\u00A0", "").replace(" ", "")
        if (s.startsWith("Rp", ignoreCase = true)) s = s.substring(2)
        if (s.isEmpty()) return null
        if (Regex("^-?\\d+(\\.\\d+)?[eE][+-]?\\d+$").matches(s)) {
            val bd = runCatching { BigDecimal(s) }.getOrNull() ?: return null
            return runCatching { bd.longValueExact() }.getOrNull()
        }
        if (!Regex("^-?[0-9.,]+$").matches(s)) return null
        val negatif = s.startsWith("-")
        s = s.removePrefix("-")
        val pos = maxOf(s.lastIndexOf('.'), s.lastIndexOf(','))
        if (pos >= 0 && s.length - pos - 1 in 1..2) {
            val pecahan = s.substring(pos + 1)
            if (pecahan.any { it != '0' }) return null
            s = s.substring(0, pos)
        }
        val digit = s.replace(".", "").replace(",", "")
        if (digit.isEmpty() || digit.length > 15) return null
        val n = digit.toLongOrNull() ?: return null
        return if (negatif) -n else n
    }

    /** null = kosong; "" = tidak valid. Notasi ilmiah Excel dikembalikan ke digit penuh. */
    private fun barcode(teks: String): String? {
        if (teks.isEmpty()) return null
        var s = teks.trim()
        if (Regex("^\\d+(\\.\\d+)?[eE][+-]?\\d+$").matches(s)) {
            s = runCatching { BigDecimal(s).toBigIntegerExact().toString() }.getOrNull() ?: return ""
        }
        s = s.removeSuffix(".0")
        if (s.length > BatasImpor.BARCODE_MAKS || s.any { it.isWhitespace() || it.isISOControl() }) return ""
        return s
    }

    private fun favorit(teks: String): Boolean? = when (teks.trim().lowercase()) {
        "", "tidak", "t", "0", "false", "n", "no", "bukan" -> false
        "ya", "y", "1", "true", "yes", "favorit", "v", "x", "✓" -> true
        else -> null
    }
}
