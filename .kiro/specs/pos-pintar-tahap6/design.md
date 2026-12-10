# Design — POS Pintar Tahap 6 (R51–R63)

Dasar kode: branch `tahap5-adaptif` (commit `6006cb8`, Room `VERSI = 12`). Semua path relatif ke `app/src/main/java/com/pospintar/app/`.

## 1. Prinsip yang dipakai

Semua prinsip ini sudah berlaku di proyek (spec.md §2.2), lalu ditegaskan untuk tahap ini:

- **Lapisan tetap**: UI (Compose) → ViewModel → Repository/UseCase → DAO. Aturan bisnis dan cek izin ada di Repository/UseCase. UI hanya menyembunyikan atau menonaktifkan tombol.
- **Uang** disimpan sebagai `Long` Rupiah. Persen baru disimpan dalam **basis poin** (`Int`, 1% = 100) supaya tidak ada `Double` pada uang. Pembulatan ke bawah, mengikuti R45-AC2, kecuali pembulatan naik yang dipilih eksplisit (R54-AC1).
- **Atomik**: setiap tulis lintas tabel lewat `PortKasir.transaksi { }` / `db.withTransaction { }`, termasuk antrean sync dan AuditLog.
- **Append-only untuk jejak uang dan stok**: `stock_movements`, `cash_movements`, `audit_logs`, dan ledger komisi baru tidak pernah di-update atau dihapus. Pembatalan dicatat sebagai baris baru (`REVERSAL`).
- **Kompatibel dengan versi lama**: tidak menambah nilai pada enum yang sudah ikut sync (`JenisMutasiStok`, `StatusOrder`, `MetodeBayar`), karena `Converters` memakai `valueOf` dan perangkat versi lama bisa crash saat menerima nilai yang tidak dikenal. Informasi baru disimpan di kolom nullable atau tabel baru.
- **Migrasi eksplisit** tanpa `fallbackToDestructiveMigration`. Pola kolom baru: `@ColumnInfo(defaultValue = …)` + `ALTER TABLE … DEFAULT …`. Setiap `val MIGRASI_x_y` dideklarasikan sebelum array `MIGRASI` (`data/AppDatabase.kt:309`).
- **Teks UI** di `res/values/strings.xml`. CI menolak teks hardcode (`scripts/cek-string-hardcode.sh`).

## 2. Rencana migrasi database

| Versi | Requirement | Isi |
|---|---|---|
| 12 → 13 | R54 | tabel `order_types`, `order_type_prices`; kolom `orders.jenisOrderId`, `orders.jenisOrderNama` |
| 13 → 14 | R55 | kolom `order_items.pelayanId`; tabel `commission_rules`, `commission_ledger` |
| 14 → 15 | R56 | kolom `stock_movements.kategori`, `stock_movements.hppSnapshot` |
| 15 → 16 | R61 | kolom `order_items.diskonItemPersen`, `orders.diskonManual`, `orders.diskonManualPersen` |
| 16 → 17 | R62 | kolom `purchase_orders.jatuhTempo`; tabel `pembayaran_po` |
| 17 → 18 | R63 | tabel `absensi` |

R51, R52, R53, R57–R60 tidak mengubah skema. Setiap migrasi masuk PR-nya sendiri, berurutan, supaya mudah direview dan dibatalkan.

**Nomor versi final mengikuti urutan merge, bukan tabel ini.** Bila sesi lain (mis. PR #15) atau fitur lain lebih dulu menaikkan `VERSI`, migrasi berikutnya memakai nomor setelahnya. Satu PR tidak boleh mengubah migrasi yang sudah di-merge.

`app/schemas/` belum ada di repo walau `exportSchema = true`. Task 0.3 meng-commit JSON skema v12 sebagai dasar uji migrasi.

---

## 3. R51 — Bug tampilan dan stok

| AC | Lokasi | Perubahan |
|---|---|---|
| 1 | `ui/screens/inventori/ProdukScreens.kt` (baris stok di LazyColumn, ±232) | Bila `!p.lacakStok`, tampilkan string baru `produk_tanpa_stok`, bukan `produk_stok`. |
| 2 | `ui/screens/kasir/KatalogKasir.kt` `KartuProduk` (±280–326) | `bisaDiketuk = !(habis && !izinkanStokMinus)`. Pakai `Modifier.clickable(enabled = …)` dan `semantics { disabled() }`. `izinkanStokMinus` diteruskan dari `CartViewModel`, yang sudah membacanya dari `SettingsStore`. Domain tidak diubah. |
| 3 | `ui/adaptif/KomponenAdaptif.kt` `AdaptiveSheetOrDialog` (±62–105) | Judul dipindah keluar dari `Column(verticalScroll)`, menjadi header tetap di atas area gulir dengan `padding(top = 8.dp)`. Berlaku otomatis untuk Kelola, Akun, PIN, dan lembar lain. |
| 4 | `ui/navigation/BarNavigasi.kt` `LembarLainnya` | Shift & Karyawan memakai `Icons.Filled.Badge`. Pelanggan tetap `Group`. |
| 5 | `ui/viewmodel/HitungHppViewModel.kt` + `HitungHppScreen.kt` bottomBar | Tambah `sedangMenyimpan` di state. `simpanKeProduk` keluar lebih awal bila sedang menyimpan. Tombol `enabled = bisaSimpan && !sedangMenyimpan`. |
| 6 | — | Cek di HP. Tidak ada perubahan kode kecuali masalahnya bisa diulang. |

## 4. R52 — Laba kotor dan produk terlaris setelah retur

Lokasi: `data/dao/TransaksiDao.kt` (`LaporanDao`).

- `totalHpp`: `SUM(oi.hppSnapshot * oi.qty)` → `SUM(oi.hppSnapshot * (oi.qty - oi.qtyRetur))`.
- `topProdukQty` / `topProdukOmzet`: qty → `SUM((oi.qty - oi.qtyRetur) * oi.faktorSatuan)`, omzet → `SUM(oi.hargaSnapshot * (oi.qty - oi.qtyRetur))`. Hasil ≤ 0 disaring dengan `HAVING`.
- Query HPP konsinyasi (R47-AC3) yang memakai `qty − qtyRetur` dicek ulang supaya rumusnya sama.

**Batasan yang dicatat di laporan**: HPP retur dikurangkan pada periode tanggal **jual**, sedangkan uang retur dikurangkan pada tanggal **retur** (`cash_movements.createdAt`). Retur lintas periode bisa membuat laba per periode sedikit bergeser, tapi totalnya tetap benar. Retur per item belum punya waktu sendiri. Kolom waktu retur per item bisa ditambah nanti bila dibutuhkan.

## 5. R53 — Jejak kas dan penampil audit

### 5.1 Repository

`ShiftRepository.catatKas` (`data/repository/Repositori.kt:1021`) diberi parameter baru `penyetujuId: String?`:

```
catatKas(shiftId, jenis, jumlah, alasan, userId, penyetujuId):
  validasi lama (jumlah > 0, alasan, shift terbuka)
  pelaku = users.ambil(userId)
  if jenis == OUT && jumlah > settings.batasKasKeluar:
      if RoleGuard.cek(pelaku.peran, KAS_KELUAR_BESAR) != DIIZINKAN:
          penyetuju = users.ambil(penyetujuId) aktif && RoleGuard.bolehMenyetujui(peran)
          else -> HasilShift.ButuhPersetujuanManager
  insert CashMovement + antre sync           (sudah ada)
  audit.catat(KAS_MASUK | KAS_KELUAR, refId = kas.id,
              alasan, detail = "jumlah=…;penyetuju=…")   (baru, transaksi yang sama)
```

- `Permission.KAS_KELUAR_BESAR` ditambahkan ke `data/HakAkses.kt`: Owner/Manager `DIIZINKAN`, Kasir `BUTUH_PIN_MANAGER`. Permission hanya enum lokal dan tidak ikut sync, jadi aman ditambah.
- `HasilShift.ButuhPersetujuanManager` ditambahkan. `ShiftViewModel` membuka `DialogPersetujuanManager` yang sudah ada (`ui/screens/auth/AkunScreens.kt:227`), lalu memanggil ulang dengan `penyetujuId`.
- `SettingsStore.batasKasKeluar` (key `batas_kas_keluar`, default `100_000L`) diatur Pemilik di layar Pembayaran, di sebelah `batas_manual`.
- `AksiAudit` mendapat `KAS_MASUK`, `KAS_KELUAR`, `STOK_TERBUANG`, `UBAH_JENIS_ORDER`, `UBAH_ATURAN_KOMISI`. Nilainya `String`, jadi aman untuk versi lama.

### 5.2 Layar Jejak Aktivitas

- `AuditDao`: query baru `cari(outletId, dari, sampai, aksi: String?, batas, offset)` dengan index `(outletId, waktu)` yang sudah ada.
- Rute baru `Rute.JEJAK_AKTIVITAS` dengan izin baru `Permission.LIHAT_JEJAK` (hanya Owner).
- `JejakAktivitasViewModel` memetakan `userId` ke nama dan menerjemahkan `aksi` ke string resource. Aksi yang tidak dikenal tampil apa adanya.
- `JejakAktivitasScreen` berisi daftar dengan filter periode (memakai ulang `PeriodeLaporan`) dan filter aksi. Di layar Expanded memakai `DaftarDetail`.
- Kolom `detail` sudah dijamin tanpa data sensitif (R34). Layar ini hanya menampilkan `aksi`, waktu, pelaku, penyetuju, alasan, dan detail.

## 6. R54 — Jenis order

### 6.1 Data (v13)

```kotlin
@Entity(tableName = "order_types", indices = [Index(value = ["outletId", "nama"], unique = true)])
data class OrderType(
    @PrimaryKey val id: String, val outletId: String,
    val nama: String, val urutan: Int = 0, val aktif: Boolean = true,
    val isDefault: Boolean = false, val untukMeja: Boolean = false,
    val penyesuaian: String = "TIDAK_ADA",   // TIDAK_ADA | PERSEN | NOMINAL (String, bukan enum: aman lintas versi)
    val nilai: Long = 0,                     // basis poin untuk PERSEN, Rupiah untuk NOMINAL
    val kelipatanBulat: Long = 0,            // 0 | 100 | 500 | 1000, pembulatan naik
    createdAt, updatedAt, syncStatus, deletedAt   // kolom standar
)

@Entity(tableName = "order_type_prices",
        indices = [Index(value = ["orderTypeId", "productId"], unique = true)])
data class OrderTypePrice(@PrimaryKey val id: String, val outletId: String,
    val orderTypeId: String, val productId: String, val harga: Long, /* kolom standar */)
```

Kolom `orders.jenisOrderId TEXT NULL` dan `orders.jenisOrderNama TEXT NULL`. NULL berarti tanpa jenis order, sama dengan perilaku sekarang (R54-AC8).

### 6.2 Hitung harga (logika murni, bisa diuji unit)

File baru `util/HargaJenisOrder.kt`:

```
hargaUnit(hargaDasar, tambahanModifier, jenis, hargaKhusus?):
  if jenis == null || jenis.penyesuaian == TIDAK_ADA && hargaKhusus == null -> null   // pakai jalur lama (grosir)
  dasar = hargaKhusus ?: hargaDasar
  basis = dasar + tambahanModifier
  hasil = when penyesuaian:
      PERSEN  -> basis + floor(basis * nilai / 10_000)
      NOMINAL -> basis + nilai
      else    -> basis
  return bulatNaik(max(hasil, 0), kelipatanBulat)
```

- Hasil `null` berarti `KeranjangUseCase.hargaUnit` memakai jalur lama (`HargaGrosir.hargaSatuanDasar`). Dengan begitu grosir hanya berlaku tanpa penyesuaian (R54-AC5, Q5).
- Item cepat (`cepat-…`) tidak disesuaikan, karena harganya diketik kasir.
- Penyesuaian dihitung per satuan dasar. Untuk satuan besar: `hargaSatuanBesar` atau `faktor × harga`, lalu penyesuaian diterapkan pada hasil itu.
- Perhitungan memakai `Long` (BigInteger bila perlu) supaya tidak overflow.

### 6.3 Alur

- `KeranjangUseCase`:
  - `tambahProduk`/`ubahQty` membaca `order.jenisOrderId` dan memanggil `HargaJenisOrder` sebelum fallback ke grosir.
  - Fungsi baru `gantiJenisOrder(orderId, jenisId)` dalam satu transaksi: cek order `OPEN`, set `jenisOrderId/Nama`, hitung ulang `hargaSnapshot` semua item non-cepat, lalu antre sync order dan item.
- Pembuatan order baru (`KasirRepository`/`BillMejaUseCase`) memakai jenis `isDefault`, atau `untukMeja` bila order punya `tableId`.
- `CheckoutUseCase.tandaiLunas` tidak berubah. Harga sudah dibekukan di `hargaSnapshot`, dan total dihitung ulang dari snapshot seperti sekarang.
- Gabung bill (`MergeSplitUseCase`): order hasil gabung memakai jenis order bill tujuan. Item dari bill lain dihitung ulang. Ini dicatat di AuditLog `GABUNG_BILL` yang sudah ada.

### 6.4 UI

- Keranjang (`ui/screens/kasir/KeranjangScreen.kt`, dekat baris pelanggan ±189): baris "Jenis order: <nama> ›" membuka `AdaptiveSheetOrDialog` berisi daftar jenis aktif. Baris ini hanya tampil bila outlet punya jenis order.
- Struk (`printer/ReceiptRenderer.kt`): satu baris jenis order di bawah nomor struk, bila tidak NULL. Golden test di `ReceiptGoldenTest` diperbarui.
- Pengaturan → Jenis Order (izin `KELOLA_INVENTORI`): CRUD jenis order dengan pratinjau "Kopi Rp20.000 → Rp24.000". Harga khusus per produk diatur di form produk, bagian "Harga per jenis order".
- Laporan: kartu "Per jenis order" (omzet, jumlah transaksi) dari query `GROUP BY COALESCE(jenisOrderNama, '-')` pada order `PAID`, dikurangi retur sebanding.

### 6.5 Sync dan backup

- `PayloadSync.ORDER_TYPE = "order_types"`, `ORDER_TYPE_PRICE = "order_type_prices"`, beserta builder-nya.
- Payload `orders` ditambah `jenisOrderId`, `jenisOrderNama`.
- Cabang baru di `PenerapPull.terapkanSatu` dan lookup versi lokal, serta `SyncWorker.tandaiSynced` plus query DAO `tandaiSynced`.
- Perangkat versi lama melewati `entityType` yang tidak dikenal (`PenerapPull.kt:148`, `else -> false`). Field payload tambahan pada entity lama juga diabaikan karena `terapkanX` hanya membaca field yang dikenalnya. Ini diuji ulang di Task 0.2.
- Backup otomatis ikut, karena `SkemaDb.daftarTabel` membaca `sqlite_master`.

## 7. R55 — Pelayan dan komisi

### 7.1 Data (v14)

- `order_items.pelayanId TEXT NULL`.

```kotlin
@Entity(tableName = "commission_rules",
        indices = [Index(value = ["outletId", "cakupan", "refId"], unique = true)])
data class CommissionRule(@PrimaryKey val id: String, val outletId: String,
    val cakupan: String,          // PRODUK | KATEGORI | DEFAULT
    val refId: String = "",       // productId / categoryId / "" untuk DEFAULT
    val jenis: String,            // PERSEN | NOMINAL
    val nilai: Long,              // basis poin (PERSEN) atau Rupiah per unit (NOMINAL)
    val aktif: Boolean = true, /* kolom standar */)

@Entity(tableName = "commission_ledger",
        indices = [Index("orderId"), Index("pelayanId"), Index(value = ["outletId", "createdAt"])])
data class CommissionEntry(@PrimaryKey val id: String, val outletId: String,
    val orderId: String, val orderItemId: String, val pelayanId: String,
    val jumlah: Long,             // positif untuk EARN, negatif untuk REVERSAL
    val jenis: String,            // EARN | REVERSAL (String)
    val qty: Int,                 // qty yang mendasari baris ini
    /* kolom standar */)
```

Total komisi pelayan = Σ `jumlah`, mengikuti pola `point_ledger`.

### 7.2 Hitung komisi (logika murni)

File baru `util/HitungKomisi.kt`:

```
pilihAturan(item, produk, aturan): produk -> kategori -> default (aktif saja)
dasarBaris(item, order) = PriceCalculator.proporsi(
        hargaSnapshot*qty - diskonItem, order.totalSebelumServicePajak, order.subtotal)
komisi(aturan, dasar, qty) = when jenis:
    PERSEN  -> floor(dasar * nilai / 10_000)
    NOMINAL -> nilai * qty
    hasil dibatasi 0..dasar
reversal(earn, qtyRetur, qtyAwal) = -floor(earn.jumlah * qtyRetur / qtyAwal)
    retur terakhir menutup sisanya, supaya Σ = 0 saat semua qty diretur
```

`order.totalSebelumServicePajak = order.total − order.service − order.pajak − order.pembulatan`. Keempatnya kolom snapshot yang sudah ada di `orders` (`TransaksiEntities.kt:43–61`).

### 7.3 Titik integrasi (semua di dalam transaksi yang sudah ada)

| Kejadian | Lokasi | Aksi komisi |
|---|---|---|
| Lunas | `CheckoutUseCase.tandaiLunas` (±181), setelah `kurangiStokBahan` | `EARN` per item ber-pelayan yang punya aturan |
| Void | `CheckoutUseCase.void` (±313) | `REVERSAL` = −Σ per item |
| Retur | `CheckoutUseCase.retur` (±360) | `REVERSAL` sebanding qty retur |
| Tukar | `CheckoutUseCase.tukar` (±457) | tidak ada |

Bill meja, QRIS, dan split bayar melewati `tandaiLunas`, jadi ikut otomatis. Ini diverifikasi dengan androidTest.

### 7.4 UI dan izin

- Keranjang: baris item mendapat chip "Pelayan: <nama>". Ketuk untuk memilih dari karyawan aktif di outlet. Default memakai pelayan terakhir yang disimpan di `CartViewModel` (memori sesi, tidak disimpan ke disk).
- Pengaturan → Komisi: izin baru `Permission.KELOLA_KOMISI` (hanya Owner, Q6). Perubahan aturan ditulis ke AuditLog `UBAH_ATURAN_KOMISI` (nilai lama → baru).
- Laporan → Komisi: izin `LAPORAN_OUTLET_SENDIRI`. Daftar pelayan dengan total bersih dan jumlah item, plus ekspor CSV lewat `util/EksporCsv.kt`.

### 7.5 Sync

`commission_rules` dan `commission_ledger` didaftarkan seperti §6.5. Payload `order_items` ditambah `pelayanId`. Ledger bersifat append-only, sehingga tidak ada konflik LWW (last-write-wins).

## 8. R56 — Stok terbuang

### 8.1 Data (v15)

- `stock_movements.kategori TEXT NULL`. NULL berarti perilaku lama. `TERBUANG` untuk fitur ini. Opname dan tukar boleh mulai mengisi `OPNAME`/`TUKAR` untuk data baru. Data lama tidak diubah.
- `stock_movements.hppSnapshot INTEGER NULL`: HPP per satuan dasar saat mutasi dibuat.

### 8.2 Repository

`TokoRepository.catatStokTerbuang(outletId, productId, qty, alasan, catatan, userId)`:
- cek `RoleGuard.pastikan(KELOLA_INVENTORI)` dan produk `lacakStok`
- dalam satu transaksi: insert `StockMovement(jenis = ADJUSTMENT, qty = -qty, kategori = "TERBUANG", hppSnapshot = p.hpp, catatan = "<alasan>: <catatan>")`, lalu `tambahStok`, antre sync, dan AuditLog `STOK_TERBUANG`
- menolak qty ≤ 0. Stok boleh jadi minus hanya bila `izinkanStokMinus` aktif, sama dengan aturan jual.

### 8.3 UI dan laporan

- Produk ⋮ → "Catat Stok Terbuang" berupa `AdaptiveSheetOrDialog`: pilih produk, qty, chip alasan.
- Laporan: "Stok terbuang Rp…" = `SUM(-qty * COALESCE(hppSnapshot, 0))` untuk `kategori = 'TERBUANG'` pada periode.

## 9. R57–R60 — UI/UX

| Req | Lokasi | Perubahan |
|---|---|---|
| R57-1 | `KatalogKasir.kt` ±168–177 | Ganti `IconButton` dengan komponen kecil `TombolIkonBerlabel(ikon, label)` (kolom ikon + `labelSmall`, min 48 dp) di `ui/screens/Komponen.kt`. Label: `kasir_aksi_scan`/`_tahan`/`_riwayat`. |
| R57-2 | `KartuProduk` | `jumlahDiKeranjang: Int` dari `CartViewModel` (map productId → Σ qty), ditampilkan sebagai `Badge` di pojok kartu. |
| R57-3 | `ChipItemCepat` (`ItemCepat.kt`) | Ganti dari `FilterChip`/outline ke `AssistChip` dengan ikon +, diberi jarak sebelum chip kategori. |
| R58-1 | `ProdukScreens.kt` ±153 dan `PosNavHost.kt` | Parameter `onKembali: (() -> Unit)?`. Bernilai null bila dibuka dari tab/rail, sehingga ikon tidak tampil. |
| R58-2 | `ProdukScreens.kt` ±196 | `Scaffold(floatingActionButton = { FloatingActionButton(...) })`. Tombol lebar dihapus. Daftar diberi `contentPadding(bottom = 88.dp)` supaya baris terakhir tidak tertutup FAB. |
| R58-3 | `ProdukScreens.kt` + `InventoriViewModels.kt` | `OutlinedTextField` cari plus chip kategori. Filter di ViewModel (`combine` flow produk + query). Pencarian SQL di `ProdukDao` (`nama LIKE`, `sku`, `barcode`) memakai query kasir bila sudah ada. |
| R58-4 | baris produk | `margin% = (hargaJual - hpp) * 100 / hargaJual` (integer) bila `hpp > 0 && hargaJual > 0`. Merah bila < 0. |
| R59-1 | `HitungHppScreen.kt` ±287–307 | Hapus `BarisChip(JUMLAH_CEPAT)`. Ganti dengan `PemilihJumlah(nilai, onUbah)`: tombol −/+ dan field angka di tengah, minimal 1. `vm.setJumlahProduksi` tetap. |
| R59-2 | bagian 6 | Teks bantuan dinamis, contoh: "Margin 30%: dari harga jual Rp10.000, untung Rp3.000" dan "Markup 30%: modal Rp7.000 + 30% = Rp9.100", dari angka pengguna. |
| R59-3 | `BahanBakuRepository.simpanBahan` (±51) | Bila `hargaPerSatuan` berubah dari nilai lama: untuk setiap `productId` di `resep_item` yang memakai bahan itu, panggil `perbaruiHppDariResep` (sudah ada, ±187) dalam transaksi yang sama. Kembalikan `HasilSimpan.Berhasil(produkDiperbarui: Int)`. |
| R59-4 | `BahanBakuViewModels.kt` | Snackbar "HPP %1$d produk diperbarui" bila > 0. |
| R60 | `BarNavigasi.kt` `LembarLainnya` | Data menu dijadikan `List<KelompokMenu(judul, item)>`. Item disaring dengan guard yang sama, lalu kelompok kosong dibuang. Judul kelompok `titleSmall` + `HorizontalDivider`. Jejak Aktivitas (R53) masuk kelompok Toko & Karyawan. |

Semua perubahan UI memakai komponen Material 3 dan `AdaptiveSheetOrDialog` yang sudah ada, tanpa dependency baru.

## 9a. R61 — Diskon manual

### Data (v16)

- `order_items.diskonItemPersen INTEGER NULL` (basis poin). NULL berarti diskon item diisi Rupiah, atau tidak ada diskon.
- `orders.diskonManual INTEGER NOT NULL DEFAULT 0` (Rupiah, snapshot hasil hitung) dan `orders.diskonManualPersen INTEGER NULL` (basis poin).
- Komentar `Order.diskon` diperbarui menjadi "jumlah lima kolom". `diskon` = promo + member + voucher + **manual** + poin.

`diskonItem` sudah ada sejak v1 tapi belum pernah diisi UI. Semua data lama bernilai 0, jadi tidak ada data lama yang berubah arti.

### Hitung

- **Diskon item**: `BarisHarga.nilai` sudah memakai `harga*qty − diskonItem` (`util/PriceCalculator.kt:27`). Bila `diskonItemPersen` terisi, `KeranjangUseCase` menghitung `diskonItem = floor(harga*qty*persen/10_000)` setiap kali qty atau harga berubah. Semua lewat `ubahQty`/`tambahProduk`/`gantiJenisOrder`.
- **Diskon transaksi**: `PriceCalculator` mendapat parameter `diskonManual: LangkahPotongan` yang dipanggil **setelah `voucher` dan sebelum `poin`**. Komentar "Urutan pemanggilan … R31-AC5" diperbarui ke urutan baru. Langkahnya:
  ```
  LangkahPotongan { _, sisa -> persen?.let { floor(sisa * it / 10_000) } ?: nominal }
  ```
  `coerceIn(0, sisa)` dari `PriceCalculator` mencegah nilai negatif.
- `KalkulatorTransaksi.bangun` membaca `order.diskonManual/diskonManualPersen`. Order yang tidak punya diskon manual menghasilkan langkah `TIDAK_ADA`, sehingga angka order lama sama persis.

### Batas dan izin

- `Permission.DISKON_MANUAL_BESAR`: Owner/Manager `DIIZINKAN`, Kasir `BUTUH_PIN_MANAGER`.
- `SettingsStore.batasDiskonKasir` (basis poin, default `1_000` = 10%) diatur Pemilik di Pengaturan → Pembayaran.
- Fungsi murni `util/BatasDiskon.kt`:
  ```
  melebihi(diskonRp, dasarRp, batasBp) = diskonRp * 10_000 > dasarRp * batasBp
  ```
  Dicek dua kali: per baris (`diskonItem` vs `harga*qty`) dan per transaksi (Σ diskonItem + diskonManual vs subtotal sebelum diskon). Ini menutup celah memecah diskon ke banyak baris.
- `KeranjangUseCase.aturDiskonItem(itemId, nilai, persen?, pelakuId, penyetujuId?)` dan `aturDiskonTransaksi(orderId, …)`:
  - order harus `OPEN`
  - bila melebihi batas dan pelaku tidak berizin, kembalikan `HasilKeranjang.ButuhPersetujuanManager`. UI lalu membuka `DialogPersetujuanManager` yang sudah ada.
  - simpan, antre sync, dan AuditLog `DISKON_MANUAL` dalam satu transaksi.
- `CheckoutUseCase.tandaiLunas` tidak perlu cek ulang batas. Diskon sudah tervalidasi saat diatur, dan harga dihitung ulang dari snapshot. Total yang dihitung ulang tetap memakai diskon tersimpan.

### UI

- Keranjang: ketuk baris item → lembar "Diskon item" (pilihan % / Rp, field angka, chip cepat 5/10/15%). Di bawah ringkasan ada tombol "Diskon transaksi". Nilai efektif dan sisa batas tampil sebelum disimpan.
- Struk (`ReceiptRenderer`): baris "Diskon" di bawah item dan "Diskon transaksi" di ringkasan, bila > 0. Golden test diperbarui.
- Laporan: kartu "Diskon manual" (total, per kasir), diambil dari `orders.diskonManual` + Σ `order_items.diskonItem` pada order `PAID`.

### Sync

Field baru masuk payload `orders` dan `order_items`. Perangkat lama mengabaikannya, tapi tetap menerima `total` yang benar karena total disimpan sebagai snapshot.

## 9b. R62 — Hutang ke supplier

### Data (v17)

```kotlin
// kolom baru: purchase_orders.jatuhTempo INTEGER NULL
@Entity(tableName = "pembayaran_po", indices = [Index("poId"), Index(value = ["outletId", "createdAt"])])
data class PembayaranPo(@PrimaryKey val id: String, val outletId: String, val poId: String,
    val jumlah: Long, val caraBayar: String,   // TUNAI | TRANSFER (String)
    val catatan: String?, val userId: String?, val kasId: String?,   // id CashMovement terkait
    val createdAt: Long, val updatedAt: Long, val deletedAt: Long? = null)
```

Polanya meniru `cicilan_piutang` (R47). Seperti tabel piutang, `pembayaran_po` belum ikut sync REST v1 tapi ikut backup. Status lunas tetap tersinkron lewat `purchase_orders.dibayarPada`.

### Aturan

- `sisaHutang(po) = if (po.dibayarPada != null) 0 else po.total − Σ pembayaran_po.jumlah`. Ini fungsi murni di `util/KontrolToko.kt` (objek baru `HitungHutangSupplier`) dan diuji unit.
- `PembelianRepository.terimaBarang(…, bayar, jatuhTempo)`: jalur `bayar = true` tetap sama seperti sekarang. Jalur `bayar = false` menyimpan `jatuhTempo`.
- `PembelianRepository.bayarHutang(poId, jumlah, caraBayar, catatan, userId)` dalam satu transaksi:
  1. `RoleGuard.pastikan(KELOLA_INVENTORI)`.
  2. PO harus `RECEIVED` dan `1 ≤ jumlah ≤ sisa`.
  3. Insert `CashMovement(OUT, shiftId = null, refId = po.id, alasan = "Bayar PO <id8>")`. Formatnya sama dengan `terimaBarang`, jadi query `totalBayarPo` (`alasan LIKE 'Bayar PO %'`) di arus kas langsung benar tanpa diubah.
  4. Insert `PembayaranPo`.
  5. Bila sisa jadi 0, isi `dibayarPada` lalu upsert dan antre sync PO.
  6. AuditLog `BAYAR_HUTANG_SUPPLIER`.
- `shiftId = null` disengaja, supaya pembayaran supplier tidak terbaca sebagai retur di Tutup Kasir. Query `returShift` menghitung kas OUT ber-`refId`, tapi hanya yang punya `shiftId`.

### UI

- Dialog Terima Barang: bila "Bayar sekarang" tidak dicentang, tampil pilihan jatuh tempo.
- Kelola → Stok → "Hutang Supplier" (izin `KELOLA_INVENTORI`): total di atas, daftar per supplier lalu per PO, label "Lewat tempo" merah, dan lembar "Bayar" (nominal, cara bayar, catatan). Di layar Expanded memakai `DaftarDetail` seperti Piutang.

## 9c. R63 — Absensi

### Data (v18)

```kotlin
@Entity(tableName = "absensi",
        indices = [Index(value = ["outletId", "userId", "keluar"]), Index(value = ["outletId", "masuk"])])
data class Absensi(@PrimaryKey val id: String, val outletId: String, val userId: String,
    val masuk: Long, val keluar: Long? = null,
    val dikoreksiOleh: String? = null, val catatan: String? = null,
    val createdAt: Long, val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING, val deletedAt: Long? = null)
```

### Aturan

- `AbsensiRepository.masuk(outletId, userId, pin)` / `pulang(...)`:
  - verifikasi lewat `LayananPin.verifikasi` (lockout ikut berlaku)
  - `masuk` ditolak bila masih ada absensi terbuka; `pulang` ditolak bila tidak ada
  - simpan dan antre sync dalam satu transaksi
- `koreksi(absensiId, masukBaru, keluarBaru, alasan, pelakuId)`:
  - izin baru `Permission.KELOLA_ABSENSI` (Owner/Manager)
  - `keluar > masuk`, durasi ≤ 24 jam
  - simpan `dikoreksiOleh` dan AuditLog `KOREKSI_ABSENSI` dengan detail nilai lama → baru
- Fungsi murni `util/HitungAbsensi.kt`: jam kerja per karyawan per periode. Absensi lintas tengah malam dihitung ke tanggal masuk, dan absensi terbuka tidak ikut dijumlah.
- Sync: `PayloadSync.ABSENSI = "absensi"`, dengan cabang di `PenerapPull` dan `SyncWorker.tandaiSynced`. LWW (last-write-wins) cukup, karena satu baris hanya diubah saat pulang atau dikoreksi.

### UI

- Lembar Akun: tombol "Absen masuk" / "Absen pulang" (status hari ini) → `DialogPin` milik pengguna aktif. Pengguna lain bisa absen dari daftar karyawan dengan PIN-nya sendiri.
- `ShiftViewModel.bukaShift`: setelah berhasil, bila kasir belum absen, tampil tawaran "Absen masuk sekarang?".
- Kelola → Toko & Karyawan → "Absensi" (izin `KELOLA_ABSENSI`): rekap per karyawan, detail harian, dan tombol koreksi. Teks batasan jam HP tampil di bawah judul.

## 10. Keamanan dan integritas

- Izin baru (`KAS_KELUAR_BESAR`, `LIHAT_JEJAK`, `KELOLA_KOMISI`, `DISKON_MANUAL_BESAR`, `KELOLA_ABSENSI`) dicek di repository/UseCase, dan matriksnya diuji di `RoleGuardTest`.
- Diskon manual tidak bisa melewati batas dengan dipecah per baris, karena batas transaksi dicek atas Σ diskon (§9a).
- Komisi, jenis order, dan stok terbuang tidak menyentuh pembayaran atau gateway.
- Harga selalu dihitung ulang dari data lokal di UseCase. Tidak ada harga dari UI yang dipercaya begitu saja.
- Ledger dan AuditLog ditulis dalam transaksi yang sama dengan aksi utamanya. Bila salah satu gagal, semuanya dibatalkan.
- Tidak ada data pribadi baru. Nama pelayan adalah data karyawan yang sudah ada.

## 11. Correctness properties (diuji)

Unit test JUnit 4. Proyek tidak punya library property-based testing, jadi properti diuji dengan loop data acak ber-seed tetap (`kotlin.random.Random(42)`, 1.000 kasus) tanpa dependency baru.

| # | Properti | Jenis uji |
|---|---|---|
| P1 | `HargaJenisOrder`: `TIDAK_ADA` tanpa harga khusus → `null`. PERSEN/NOMINAL tidak pernah < basis untuk nilai ≥ 0. Hasil selalu kelipatan `kelipatanBulat`. | unit |
| P2 | `HitungKomisi`: 0 ≤ komisi ≤ dasar. Σ(EARN + semua REVERSAL) = 0 bila semua qty diretur, untuk urutan retur apa pun. | unit |
| P3 | Setelah lunas → retur sebagian → void ditolak: `stok == stokAwal + Σ mutasi`. | androidTest |
| P4 | `totalHpp` = Σ hppSnapshot × (qty − qtyRetur). Laba kotor tidak berubah bila retur 0. | androidTest |
| P5 | Ganti jenis order pada `OPEN` tidak mengubah order `PAID` mana pun. | androidTest |
| P6 | Kas keluar > batas oleh Kasir tanpa penyetuju → ditolak, tanpa baris `cash_movements` dan tanpa audit. | androidTest |
| P8 | `BatasDiskon`: tidak ada kombinasi diskon baris yang lolos batas transaksi bila Σ-nya melebihi batas. Total ≥ 0 untuk diskon apa pun. Order tanpa diskon manual punya total identik dengan kalkulator lama. | unit |
| P9 | `HitungHutangSupplier`: sisa ≥ 0. Σ pembayaran ≤ total. PO lama (`dibayarPada` terisi) sisa = 0. | unit + androidTest |
| P10 | Bayar hutang tidak mengubah `kasAkhirSistem` shift mana pun, tapi menambah `totalBayarPo` di arus kas. | androidTest |
| P11 | `HitungAbsensi`: jam kerja ≥ 0. Absensi terbuka tidak dijumlah. Koreksi tidak menghapus baris. | unit |
| P7 | Migrasi 12→…→18 mempertahankan seluruh baris dan nilai kolom lama. | androidTest (`MigrationTestHelper`; butuh `androidTestImplementation("androidx.room:room-testing")`, versi sama dengan Room 2.6.1, hanya untuk test) |

Catatan CI: workflow `android.yml` hanya menjalankan unit test. AndroidTest dijalankan lewat workflow emulator manual (Task 0.4). Hasilnya dilampirkan di PR sebagai bukti uji.

## 12. Risiko

| Risiko | Mitigasi |
|---|---|
| Sesi lain sedang memperbaiki pembayaran di PR #15 (`perbaikan-tahap-a-pembayaran`), yang mengubah `CheckoutUseCase.kt`, `PaymentUseCase.kt`, `KasirViewModels.kt`, `Enums.kt`, `strings.xml`. | Tugas yang menyentuh file itu (T3.3, T4.4–4.5, T5.3, T11) baru dimulai setelah #15 di-merge, lalu branch diperbarui dari `tahap5-adaptif`. Tugas lain boleh jalan lebih dulu. Lihat aturan koordinasi di `tasks.md`. |
| Rantai PR #4–#9 belum merge ke `main`. Pekerjaan Tahap 6 ikut tertahan. | Branch kerja dibuat dari `tahap5-adaptif` dengan PR ke `tahap5-adaptif`. Rebase bila rantai di-merge. |
| Perangkat versi lama menerima entity atau kolom baru lewat sync | Hanya kolom nullable, tabel baru, dan nilai String. `PenerapPull` sudah melewati tipe yang tidak dikenal. Diuji ulang di Task 0.2. |
| Perubahan harga karena jenis order membingungkan kasir | Jenis order tampil di keranjang dan struk. Pratinjau harga di pengaturan. Default NULL = perilaku lama. |
| Laporan laba bergeser setelah R52 | Dicatat di changelog "Apa yang Baru": angka laba kini dikurangi HPP barang retur. |
