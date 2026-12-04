Kamu adalah implementor POS Pintar Tahap 2. Kerjakan di ~/workspace/pos-pintar/ mengikuti .kiro/specs/pos-pintar/spec.md (44 requirements R1-R44) dan tasks.md (29 tugas, 212 sub-tugas). Bahasa kode/komentar dan UI: Bahasa Indonesia.

BACA DULU: .kiro/logs/impl-batch1-report.md dan .kiro/logs/impl-batch2-report.md — T1-T5A sudah selesai (63 checkbox tercentang). Patuhi batasan yang dicatat di sana, terutama:
- RoleGuard.izinkanTanpaSesi = false (jangan diubah lagi).
- PriceCalculator sudah ada sebagai titik ekstensi (T8.4): subtotal saja, langkah promo disiapkan.
- SyncQueue belum diisi repository (T10.1) — T9.2 tetap menulis entri SyncQueue saat checkout sesuai spec.
- Guard "harus ada shift terbuka" (T9.7): data shift baru ada di T17 — siapkan pemeriksaan di checkout, aktifkan penuh di T17.6. Jangan buat modul shift di batch ini.
- Label struk "BELUM TERVERIFIKASI GATEWAY — CEK MUTASI" (R39/T13A) belum ada implementasi gateway — sediakan sebagai parameter/label di struk dan printer, logika verifikasinya di T13A.

BATCH INI: kerjakan HANYA T6, T7, T8, T9, T9A. Jangan kerjakan T10 dst. Jangan ubah spec.md.

ATURAN PENTING:
- JANGAN jalankan ./gradlew assemble / build / test lokal di VM ini (RAM VM pernah gagal, Gradle disconnect). Tulis kode saja, periksa konsistensi dengan membaca file. Build APK dilakukan nanti via GitHub Actions (T23).
- Jangan hardcode API key, secret, token, keystore, URL server, password, PIN. Jangan klaim QRIS live.
- Jangan ubah nomor requirement di spec.md.
- PENTING — alur kerja: setelah semua kode selesai, LANGSUNG tulis laporan dan centang checkbox tasks.md. Verifikasi baca-saja maksimal SATU putaran singkat, jangan berputar-putar review berulang dan jangan web search kecuali benar-benar perlu. Batch sebelumnya kehabisan waktu di fase review.

T6 — Katalog produk kasir: grid, cari, kategori (R5, R4):
- T6.1 Layar kasir LazyVerticalGrid adaptif (>= 3 kolom potret).
- T6.2 Chip kategori + chip "Semua".
- T6.3 Pencarian nama/SKU/barcode debounce 300 ms (query Room LIKE ber-index).
- T6.4 Indikator stok, label "Habis", badge "B1G1" (badge diaktifkan setelah T20 — siapkan slotnya, jangan kerjakan T20).

T7 — Scan barcode kamera (R6, R32):
- T7.1 Komponen BarcodeScanner Compose: CameraX Preview + ImageAnalysis + decoder ZXing MultiFormatReader untuk EAN-13/8, UPC-A/E, Code 128, QR.
- T7.2 Minta izin CAMERA hanya saat layar scan dibuka, dengan rasional dan fallback input manual.
- T7.3 Mode scan beruntun debounce 1,5 detik per kode, bunyi/getar singkat.
- T7.4 Barcode tidak dikenal: "Tambah sebagai produk baru" (Owner/Manager) atau "Tutup".
- T7.5 Unbind kamera saat layar ditutup/background; komponen dipakai ulang di form produk (T14.2 nanti — cukup buat komponennya reusable).

T8 — Keranjang dan hold/resume (R7, R8):
- T8.1 CartViewModel berbasis Order OPEN di Room (bertahan dari kill proses).
- T8.2 Ubah qty (tambah/kurang/ketik), hapus baris dengan konfirmasi, catatan per item.
- T8.3 Validasi stok terhadap pengaturan "Izinkan stok minus".
- T8.4 PriceCalculator murni (tanpa Android) dengan urutan R31-AC5; pada tahap ini hanya subtotal, langkah promo sebagai titik ekstensi (sudah ada dari batch 1 — lengkapi bila perlu, jangan duplikat).
- T8.5 Hold dengan label, daftar transaksi ditahan, lanjutkan (tawarkan tahan keranjang aktif), void dengan log audit.

T9 — Checkout, struk, void, dan retur (R9, R19, R15 tunai):
- T9.1 Layar checkout dengan pembayaran tunai (tombol nominal cepat, kembalian).
- T9.2 CheckoutUseCase atomik: Order PAID, Payment, StockMovement SALE, entri SyncQueue dalam satu withTransaction.
- T9.3 Nomor struk KODE-YYYYMMDD-NNNN berurutan per hari per outlet (pakai NomorStrukGenerator yang sudah ada).
- T9.4 Tampilan struk dan berbagi sebagai teks/gambar lewat share sheet (FileProvider, tanpa izin penyimpanan).
- T9.5 Void transaksi PAID (Owner/Manager atau PIN Manager) yang mengembalikan stok dan mencatat alasan.
- T9.6 Retur sebagian item: StockMovement RETURN + arus kas keluar.
- T9.7 Guard "harus ada shift terbuka" — siapkan pemeriksaan (data shift diaktifkan di T17).

T9A — Printer thermal Bluetooth ESC/POS (R42, R32, R9, R39):
- T9A.1 EscPosBuilder murni (tanpa Android): init ESC @, perataan, tebal, ukuran ganda, feed, potong GS V, QR native GS ( k model 2, raster GS v 0, transliterasi ke ASCII/CP437.
- T9A.2 ReceiptRenderer: tata letak 32 kolom (58 mm) dan 48 kolom (80 mm), pembungkusan nama, kolom Rupiah rata kanan, baris potongan, pembayaran, label "BELUM TERVERIFIKASI GATEWAY — CEK MUTASI"/"DEMO", label "SALINAN" untuk cetak ulang.
- T9A.3 Deklarasi manifest BLUETOOTH_CONNECT, BLUETOOTH_SCAN (neverForLocation), BLUETOOTH (maxSdkVersion 30), uses-feature bluetooth required=false; permintaan runtime hanya di Pengaturan -> Printer atau saat Cetak pertama.
- T9A.4 Layar Pengaturan -> Printer (Owner/Manager): daftar perangkat terpasang; pencarian hanya Android 12+; tombol ke Settings.ACTION_BLUETOOTH_SETTINGS; simpan printer, lebar kertas, potong, cetak otomatis di DataStore; "Tes Cetak".
- T9A.5 PrinterManager: RFCOMM SPP UUID standar di Dispatchers.IO, timeout 8 detik, tutup socket setelah cetak.
- T9A.6 Integrasi checkout: cetak setelah PAID tersimpan (opsi otomatis), tidak memblokir checkout; dialog gagal dengan "Coba Lagi" dan "Bagikan Struk".
- T9A.7 Cetak ulang dari riwayat transaksi dan opsi cetak QRIS tagihan (dipakai T13A/T13.4).
- T9A.8 Unit test JVM golden byte untuk struk 58 mm dan 80 mm, nama panjang, karakter non-ASCII, perintah QR.
- Juga unit test JVM untuk PriceCalculator, split-bill tidak perlu di batch ini (split di T12) — fokus: PriceCalculator (subtotal + urutan), CheckoutUseCase atomik (pakai Fake/in-memory bila perlu, tanpa emulator).

SELESAI BATCH: tulis laporan singkat di .kiro/logs/impl-batch3-report.md: file yang dibuat/diubah (path + jumlah baris), sub-tugas T6.1-T9A.8 yang selesai, yang belum/tidak bisa dan alasannya, keputusan desain, dan apa yang harus dicek di CI build. Lalu centang checkbox sub-tugas yang selesai di tasks.md (ubah "- [ ]" menjadi "- [x]" HANYA untuk sub-tugas batch ini yang benar-benar selesai).
