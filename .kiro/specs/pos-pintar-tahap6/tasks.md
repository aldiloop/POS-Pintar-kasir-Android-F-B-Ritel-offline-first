# Tasks — POS Pintar Tahap 6 (R51–R60)

Acuan: `requirements.md` dan `design.md` di folder ini. Dasar kode: branch `tahap5-adaptif`.

Aturan untuk semua tugas:
- Satu kelompok tugas = satu branch dan satu PR ke `tahap5-adaptif`, sampai rantai PR #4–#9 di-merge ke `main`.
- Sebelum PR: `./gradlew lint testDemoDebugUnitTest testProdDebugUnitTest assembleDemoDebug`, `scripts/cek-string-hardcode.sh`, `scripts/pindai-secret.sh`. Untuk tugas yang menyentuh database, androidTest dijalankan lewat workflow emulator (Task 0.4) dan hasilnya dilampirkan di PR.
- Teks UI baru masuk `res/values/strings.xml`.
- Setiap tulis lintas tabel dikerjakan di dalam `withTransaction`.

---

## T0 — Persiapan

- [ ] 0.1 Buat branch `tahap6-persiapan` dari `tahap5-adaptif`. Pastikan CI hijau di commit dasar dan catat hasilnya.
- [ ] 0.2 androidTest `SyncKompatibilitasTest`: `PenerapPull` menerima `entityType` tidak dikenal dan field payload tambahan tanpa gagal, dan batch lain tetap diterapkan. _(design §6.5)_
- [ ] 0.3 Commit skema Room v12 (`app/schemas/…/12.json`, dari build KSP) dan tambahkan `androidTestImplementation("androidx.room:room-testing:2.6.1")`. _(design §2, P7)_
- [ ] 0.4 Workflow manual `android-test.yml` (`workflow_dispatch`, emulator API 30) yang menjalankan `connectedDemoDebugAndroidTest`, memakai pola emulator dari `tangkapan-adaptif.yml`. Hasilnya diunggah sebagai artifact.
- [ ] 0.5 Kirim pertanyaan Q1–Q6 (`requirements.md`) ke Pemilik. Nilai usulan dipakai sampai ada jawaban.

## T1 — Bug tampilan dan stok (R51) · P0

- [ ] 1.1 `ProdukScreens.kt`: produk `lacakStok = false` menampilkan "Tanpa stok" (string `produk_tanpa_stok`), bukan "Stok: 0". _(R51-1)_
- [ ] 1.2 `KatalogKasir.kt` `KartuProduk`: kartu habis tidak bisa diketuk bila stok minus tidak diizinkan, plus `semantics { disabled() }`. `izinkanStokMinus` diteruskan dari `CartViewModel`. _(R51-2)_
- [ ] 1.3 `KomponenAdaptif.kt` `AdaptiveSheetOrDialog`: judul jadi header tetap di luar area gulir. Cek lembar Kelola, Akun, PIN, Item Cepat, dan Split Bayar di 360×640 dp lewat `tangkapan-adaptif.yml`. _(R51-3)_
- [ ] 1.4 `BarNavigasi.kt`: ikon Shift & Karyawan menjadi `Icons.Filled.Badge`. _(R51-4)_
- [ ] 1.5 `HitungHppViewModel`/`HitungHppScreen`: state `sedangMenyimpan`, tombol "Simpan ke produk" nonaktif selama proses. Unit test: dua panggilan beruntun hanya menyimpan sekali. _(R51-5)_
- [ ] 1.6 Coba ulang "8. Ringkasan" ganda di APK dari CI. Tulis hasilnya di PR. Kode diubah hanya bila bisa diulang. _(R51-6)_

## T2 — Laporan setelah retur (R52) · P0

- [ ] 2.1 `LaporanDao.totalHpp`: pakai `(oi.qty - oi.qtyRetur)`. _(R52-1)_
- [ ] 2.2 `topProdukQty`/`topProdukOmzet`: qty dan omzet bersih retur, dan buang hasil ≤ 0 dengan `HAVING`. _(R52-2)_
- [ ] 2.3 Samakan query setoran konsinyasi (R47-AC3) dengan rumus qty bersih. _(R52-3)_
- [ ] 2.4 androidTest `LaporanReturTest`: jual 3, retur 1 → HPP = 2 × hpp; terlaris qty = 2; omzet tidak berubah dari perilaku sekarang. _(P4)_
- [ ] 2.5 Tambah entri "Apa yang Baru": laba kotor sekarang sudah dikurangi HPP barang retur.

## T3 — Jejak kas dan penampil audit (R53) · P0

- [ ] 3.1 `HakAkses.kt`: `KAS_KELUAR_BESAR` (Kasir = PIN Manager) dan `LIHAT_JEJAK` (Owner saja). Perbarui `RoleGuardTest`. _(design §5.1)_
- [ ] 3.2 `SettingsStore.batasKasKeluar` (default 100.000) dan isiannya di layar Pembayaran (Owner). _(R53-2)_
- [ ] 3.3 `AksiAudit`: `KAS_MASUK`, `KAS_KELUAR`, `STOK_TERBUANG`, `UBAH_JENIS_ORDER`, `UBAH_ATURAN_KOMISI`.
- [ ] 3.4 `ShiftRepository.catatKas(…, penyetujuId)`: cek izin di atas batas, AuditLog di transaksi yang sama, dan hasil `ButuhPersetujuanManager`. _(R53-1, R53-2)_
- [ ] 3.5 `ShiftViewModel`/`ShiftScreens`: tampilkan `DialogPersetujuanManager` lalu ulangi pencatatan dengan penyetuju.
- [ ] 3.6 androidTest `KasKeluarTest`: Kasir di atas batas tanpa penyetuju ditolak, tanpa baris kas dan audit; dengan Manager berhasil dan audit berisi penyetuju; di bawah batas langsung berhasil. _(P6)_
- [ ] 3.7 `AuditDao.cari(...)`, `JejakAktivitasViewModel`, `JejakAktivitasScreen`, `Rute.JEJAK_AKTIVITAS` (izin `LIHAT_JEJAK`), dengan filter periode dan aksi. _(R53-3, R53-4)_
- [ ] 3.8 Unit test pemetaan aksi ke label: aksi tidak dikenal tampil apa adanya dan tidak crash.

## T4 — Jenis order (R54) · P1

- [ ] 4.1 Entity `OrderType`, `OrderTypePrice`, kolom `orders.jenisOrderId/jenisOrderNama`, DAO, `MIGRASI_12_13`, `VERSI = 13`, dan skema 13.json. _(design §6.1)_
- [ ] 4.2 androidTest migrasi 12→13: data order lama utuh, kolom baru NULL. _(P7)_
- [ ] 4.3 `util/HargaJenisOrder.kt` dan unit test properti P1 (1.000 kasus ber-seed): TIDAK_ADA, PERSEN, NOMINAL, harga khusus, pembulatan naik, modifier, satuan besar.
- [ ] 4.4 `KeranjangUseCase`: harga jenis order sebelum fallback grosir, plus `gantiJenisOrder(orderId, jenisId)` atomik dengan hitung ulang item. _(R54-4, R54-5)_
- [ ] 4.5 Order baru memakai jenis default, dan order meja memakai jenis `untukMeja` (`KasirRepository`, `BillMejaUseCase`). Gabung bill mengikuti bill tujuan (`MergeSplitUseCase`). _(R54-3)_
- [ ] 4.6 androidTest `JenisOrderTest`: ganti jenis di OPEN menghitung ulang harga; order PAID tidak berubah; outlet tanpa jenis order sama dengan perilaku lama. _(P5, R54-8)_
- [ ] 4.7 UI keranjang: baris "Jenis order" + lembar pilihan, hanya tampil bila ada jenis aktif.
- [ ] 4.8 UI Pengaturan → Jenis Order (CRUD + pratinjau harga) dan bagian "Harga per jenis order" di form produk. AuditLog `UBAH_JENIS_ORDER`. _(R54-1, R54-2)_
- [ ] 4.9 Struk: baris jenis order di `ReceiptRenderer`, dan perbarui `ReceiptGoldenTest`. _(R54-6)_
- [ ] 4.10 Laporan per jenis order (query + kartu + ekspor CSV). _(R54-7)_
- [ ] 4.11 Sync: `PayloadSync` (2 tipe baru + field order), `PenerapPull`, `SyncWorker.tandaiSynced`, dan uji di `SyncPayloadTest`/`PenerapPullTest`. _(R54-9)_

## T5 — Pelayan dan komisi (R55) · P1

- [ ] 5.1 Kolom `order_items.pelayanId`, entity `CommissionRule`, `CommissionEntry`, DAO, `MIGRASI_13_14`, `VERSI = 14`, skema 14.json, dan androidTest migrasi 13→14. _(design §7.1, P7)_
- [ ] 5.2 `util/HitungKomisi.kt` dan unit test properti P2: pemilihan aturan produk → kategori → default; batas 0..dasar; Σ EARN + REVERSAL = 0 untuk urutan retur acak.
- [ ] 5.3 `CheckoutUseCase`: EARN di `tandaiLunas`, REVERSAL di `void` dan `retur`, `tukar` tanpa perubahan. Semua di transaksi yang sama. _(R55-4, R55-5)_
- [ ] 5.4 androidTest `KomisiTest`: tunai, QRIS manual, bill meja, split bayar → EARN benar; void → total 0; retur 1 dari 3 → sepertiga dibalik; item tanpa pelayan → tidak ada baris. _(R55-7)_
- [ ] 5.5 `Permission.KELOLA_KOMISI` (Owner) dan layar Pengaturan → Komisi dengan AuditLog `UBAH_ATURAN_KOMISI`. _(R55-2)_
- [ ] 5.6 UI keranjang dan bill meja: chip "Pelayan" per item, default pelayan terakhir di memori sesi. _(R55-1)_
- [ ] 5.7 Laporan komisi per pelayan dengan ekspor CSV. _(R55-6)_
- [ ] 5.8 Sync: 2 tipe baru + field `pelayanId` di payload `order_items`, beserta testnya.

## T6 — Stok terbuang (R56) · P2

- [ ] 6.1 Kolom `stock_movements.kategori` dan `hppSnapshot`, `MIGRASI_14_15`, `VERSI = 15`, skema 15.json, dan androidTest migrasi 14→15.
- [ ] 6.2 `TokoRepository.catatStokTerbuang(...)` atomik dengan AuditLog `STOK_TERBUANG`. Payload sync `stock_movements` ditambah 2 field. _(design §8.2)_
- [ ] 6.3 androidTest: stok berkurang, `stok == stokAwal + Σ mutasi` (P3), Kasir ditolak, qty ≤ 0 ditolak.
- [ ] 6.4 UI Produk ⋮ → "Catat Stok Terbuang", dan kartu laporan "Stok terbuang Rp…". _(R56-1, R56-3)_

## T7 — UI Kasir dan Produk (R57, R58) · P2

- [ ] 7.1 Komponen `TombolIkonBerlabel` di `Komponen.kt`, dipakai untuk Scan, Tahan, dan Riwayat. _(R57-1)_
- [ ] 7.2 Badge jumlah di keranjang pada `KartuProduk`. _(R57-2)_
- [ ] 7.3 `ChipItemCepat` diubah ke gaya `AssistChip`. _(R57-3)_
- [ ] 7.4 Produk: tanpa tombol kembali dari tab/rail, plus FAB tambah produk dengan padding bawah daftar. _(R58-1, R58-2)_
- [ ] 7.5 Produk: pencarian dan filter kategori di `InventoriViewModel`, plus unit test filter. _(R58-3)_
- [ ] 7.6 Produk: tampilkan margin %, dengan unit test rumus (hpp 0, harga 0, margin negatif). _(R58-4)_
- [ ] 7.7 Tangkapan layar 360×640 dp dan 1024×768 dp lewat `tangkapan-adaptif.yml`, dilampirkan di PR.

## T8 — HPP (R59) · P2

- [ ] 8.1 `PemilihJumlah` (−/+ dan field) menggantikan chip jumlah produksi. _(R59-1)_
- [ ] 8.2 Teks penjelasan margin/markup dengan contoh dari angka pengguna. _(R59-2)_
- [ ] 8.3 `BahanBakuRepository.simpanBahan`: hitung ulang HPP produk pemakai saat harga berubah, dan kembalikan jumlah produk. Harga jual tidak disentuh. _(R59-3)_
- [ ] 8.4 Snackbar "HPP N produk diperbarui". _(R59-4)_
- [ ] 8.5 androidTest `HppOtomatisTest`: ubah harga bahan → `products.hpp` berubah, `hargaJual` tetap, produk lain tidak tersentuh.

## T9 — Menu Kelola dikelompokkan (R60) · P2

- [ ] 9.1 `LembarLainnya` memakai `KelompokMenu` dengan judul kelompok. Kelompok kosong disembunyikan, dan Jejak Aktivitas masuk Toko & Karyawan.
- [ ] 9.2 Cek tampilan per peran (Owner, Manager, Kasir) di mode Ritel dan F&B lewat tangkapan layar.

## T10 — Penutup

- [ ] 10.1 Perbarui `README.md` (fitur baru, batas kas keluar) dan "Apa yang Baru".
- [ ] 10.2 Tambahkan R51–R60 ke tabel status di `.kiro/specs/pos-pintar/spec.md` §9, dengan hasil uji yang benar-benar dijalankan.
- [ ] 10.3 Laporan akhir dalam bahasa Indonesia sederhana: masalah, perbaikan, bukti uji, risiko tersisa.

---

## Urutan dan ketergantungan

```
T0 ─┬─ T1, T2, T3 (P0, bisa paralel)
    ├─ T4 (v13) ── T5 (v14) ── T6 (v15)   (berurutan karena nomor migrasi)
    └─ T7, T8, T9 (UI, bisa paralel; T9 setelah 3.7)
T10 setelah semuanya
```

## Ketertelusuran

| Requirement | Tugas |
|---|---|
| R51 | 1.1–1.6 |
| R52 | 2.1–2.5 |
| R53 | 3.1–3.8 |
| R54 | 4.1–4.11 |
| R55 | 5.1–5.8 |
| R56 | 6.1–6.4 |
| R57 | 7.1–7.3, 7.7 |
| R58 | 7.4–7.7 |
| R59 | 8.1–8.5 |
| R60 | 9.1–9.2 |
