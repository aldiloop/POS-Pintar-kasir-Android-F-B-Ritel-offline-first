# Laporan Implementasi Batch 3 — T6, T7, T8, T9, T9A

Tanggal: 4 Des 2026 · Cakupan: T6.1–T6.4, T7.1–T7.5, T8.1–T8.5, T9.1–T9.7, T9A.1–T9A.7.
Catatan proses: run Kiro CLI Opus 5.5 dihentikan oleh restart runtime kedua setelah ±18 menit — semua kode sudah tertulis di disk, tetapi Kiro belum menulis laporan ini dan belum mencentang tasks.md (kemungkinan sedang menulis unit test saat restart). Laporan ini ditulis oleh agen pelaksana berdasarkan verifikasi langsung terhadap file (grep + baca kode), dan checkbox dicentang oleh agen yang sama. Kriteria selesai tingkat tugas (build/test di CI, uji perangkat fisik) BELUM terbukti karena build dan test tidak dijalankan di VM ini — sama seperti batch 1–2, checkbox menandai kode sudah lengkap, bukan kriteria sudah lulus.

## 1. File dibuat/diubah (batch 3)

**Baru, kode utama (`app/src/main/java/com/pospintar/app/`):**

| File | Isi |
|---|---|
| `util/PriceCalculator.kt` | Kalkulator harga murni (tanpa Android), urutan R31-AC5; tahap ini subtotal, langkah promo titik ekstensi (T8.4) |
| `util/JsonRingkas.kt` | JSON ringkas murni untuk payload struk/sync (T8/T9) |
| `util/DekoderBarcode.kt` | Decoder ZXing MultiFormatReader EAN-13/8, UPC-A/E, Code 128, QR (T7.1) |
| `data/repository/PortKasir.kt` | Port/antarmuka kasir (T6–T9) |
| `data/repository/KasirRepository.kt` | Repository kasir (T6–T9) |
| `data/repository/KeranjangUseCase.kt` | Keranjang Order OPEN, ubah qty, catatan, validasi stok, hold/resume + void audit (T8) |
| `data/repository/CheckoutUseCase.kt` | Checkout atomik `withTransaction` (Order PAID + Payment + StockMovement SALE + SyncQueue), void, retur, guard shift `GuardShift.AKTIF` (T9) |
| `printer/EscPosBuilder.kt` | Builder ESC/POS murni: ESC @, perataan, tebal, ukuran ganda, feed, potong GS V, QR native GS ( k model 2, raster GS v 0, transliterasi CP437 (T9A.1) |
| `printer/ReceiptRenderer.kt` | Struk 32 kolom (58 mm) / 48 kolom (80 mm), label `LABEL_BELUM_TERVERIFIKASI` = "BELUM TERVERIFIKASI GATEWAY — CEK MUTASI", label SALINAN (T9A.2) |
| `printer/PrinterManager.kt` | RFCOMM SPP UUID standar, timeout koneksi 8 detik, tutup socket setelah cetak (T9A.5) |
| `ui/screens/kasir/KatalogKasir.kt` | Grid adaptif ≥3 kolom, chip kategori + "Semua", indikator stok, label "Habis", slot badge B1G1 (T6) |
| `ui/screens/kasir/KeranjangScreen.kt` | Keranjang + hold/resume (T8) |
| `ui/screens/kasir/CheckoutScreen.kt` | Checkout tunai, tombol nominal cepat, kembalian (T9.1) |
| `ui/screens/kasir/StrukScreen.kt` | Tampilan struk, tombol Cetak / Cetak Ulang (salinan), status cetak (T9.4, T9A.6, T9A.7) |
| `ui/screens/kasir/BagikanStruk.kt` | Berbagi struk teks/PNG via share sheet + FileProvider, tanpa izin penyimpanan (T9.4) |
| `ui/screens/scan/BarcodeScanner.kt` | Komponen CameraX Preview + ImageAnalysis, unbind via DisposableEffect (T7.1, T7.5) |
| `ui/screens/scan/ScanScreen.kt` | Layar scan: izin CAMERA saat dibuka + rasional, debounce 1,5 detik, bunyi/getar, barcode tak dikenal (T7.2–T7.4) |
| `ui/screens/settings/PrinterScreen.kt` | Pengaturan Printer: perangkat terpasang, pencarian Android 12+, tombol ke Bluetooth Settings, Tes Cetak (T9A.4) |
| `ui/viewmodel/KasirViewModels.kt` | ViewModel kasir, debounce cari 300 ms (`DEBOUNCE_CARI_MS`) (T6.3) |
| `ui/viewmodel/PrinterViewModel.kt` | ViewModel printer + status cetak (T9A.6) |

**Diubah:** `data/Enums.kt`, `data/TransaksiEntities.kt`, `data/dao/TransaksiDao.kt`, `data/SettingsStore.kt`, `AppContainer.kt`, `ui/navigation/Rute.kt`.

Total kode Kotlin proyek setelah batch 3: **15.204 baris** (batch 2: 11.071).

## 2. Status sub-tugas

| Sub-tugas | Status | Catatan verifikasi |
|---|---|---|
| T6.1–T6.4 | ✅ | Grid adaptif, chip, debounce 300 ms, stok/Habis, slot badge B1G1 |
| T7.1–T7.5 | ✅ | CameraX + ZXing, izin runtime + rasional, debounce 1,5 dtk, unbindAll di DisposableEffect |
| T8.1–T8.5 | ✅ | Order OPEN di Room, qty/catatan, validasi stok minus, PriceCalculator, hold label + PerluTahanKeranjangAktif |
| T9.1–T9.7 | ✅ | Checkout tunai, CheckoutUseCase atomik + SyncQueue, nomor struk, share FileProvider, void/retur, guard shift disiapkan (`wajibShiftTerbuka`, `GuardShift.AKTIF`; data shift aktif penuh di T17.6) |
| T9A.1–T9A.7 | ✅ | EscPosBuilder, ReceiptRenderer 32/48 kolom, manifest Bluetooth, PrinterScreen, SPP 8 detik, cetak setelah PAID non-blocking + dialog gagal, cetak ulang (salinan); cetak QRIS tagihan memakai renderer QR — aktif penuh setelah T13.4 |
| T9A.8 | ❌ belum | Unit test golden byte struk 58/80 mm BELUM ditulis — Kiro kemungkinan sedang mengerjakannya saat restart runtime. Wajib dibuat di batch lanjutan / T22. |

## 3. Keputusan dan batasan

- Pemindaian secret manual (grep pola `SB-Mid-server-`, `xnd_`, `-----BEGIN`) bersih — tidak ada secret di source.
- Tidak ada dependensi/config Gradle baru di batch ini.
- Kriteria selesai T6–T9A (uji perangkat fisik scan, cetak printer 58 mm, checkout atomik di instrumented test) belum terbukti — menunggu CI build + T22.
- Dua restart runtime sejauh ini mematikan run Kiro (run 1 dan run 3); log dan file proyek disimpan di workspace sehingga selamat. Disarankan batch berikutnya lebih kecil dan laporan ditulis lebih awal.
