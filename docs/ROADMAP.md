# Roadmap POS Pintar: pekerjaan yang belum dikerjakan

Dokumen ini merangkum semua pekerjaan yang sudah direncanakan tetapi belum selesai, supaya bisa dilanjutkan dari JetBrains Air atau alat lain tanpa membaca ulang seluruh riwayat.

Disusun dari: `.kiro/specs/pos-pintar/tasks.md`, `.kiro/specs/pos-pintar/spec.md` bagian 9, `.kiro/logs/impl-batch6-report.md` dan `impl-batch7-report.md`, serta PR terbuka (#14, #24, #25, #26) dan branch `spec-tahap6`. Status per 12 Desember 2026.

Aturan kerja agent ada di `AGENTS.md` (root repo).

## Ringkasan posisi proyek

- Stage 1 sampai 5 dan cabang `perbaikan-tahap-a` sampai `f` sudah masuk `main`. Fitur aktivasi bermasa berlaku, HPP produk resep, dan batas kasbon juga sudah masuk `main`.
- CI GitHub Actions (workflow `Android`) hijau pada commit terbaru `main` (run 11 Des 2026). CI mencakup pindai secret, cek teks hardcode, lint, unit test, build debug dan rilis, serta batas ukuran APK 20 MB.
- `.kiro/specs/pos-pintar/tasks.md`: 222 sub-tugas bercentang, 33 belum. Sebagian besar yang belum butuh perangkat fisik atau emulator.
- Dua PR spesifikasi/desain masih terbuka (lihat Prioritas 3 dan 4).

Catatan: beberapa centang di `tasks.md` sudah usang (lihat bagian "Centang yang perlu diperbarui").

## Prioritas 1: Verifikasi di perangkat (butuh HP Android fisik)

Belum ada satu pun pengujian di perangkat nyata. Ini risiko terbesar sebelum APK dijual. Checklist lengkap ada di `.kiro/specs/pos-pintar/apk-size-baseline.md`.

| ID | Pekerjaan | Kriteria selesai |
|---|---|---|
| T24.1 | Pasang APK rilis dari artifact CI di HP bersih, jalankan onboarding data demo | Aplikasi terbuka tanpa crash |
| T24.2 | Cek data demo: 12 produk ritel, 8 menu, 4 meja, 1 outlet, login Owner 1234 dan Kasir 0000 | Semua sesuai |
| T24.3 | Catat ukuran APK final dan hasil smoke test | Angka ada di `docs/ukuran-apk-baseline.md` |
| T9A.8 | Uji printer Bluetooth 58 mm dan 80 mm. Golden test `ReceiptGoldenTest` sudah ada, cetak nyata belum | Struk tercetak benar, termasuk nama panjang dan karakter non-ASCII |
| T21.8 | Verifikasi file database terenkripsi, tidak ada salinan tanpa enkripsi, `SecureStore` tidak menyimpan PIN atau kode pemulihan asli (R40-AC3, R41-AC3) | Bukti dari perangkat |
| T21.9 | Verifikasi network security config menolak HTTP polos di rilis dan pesan error tidak membocorkan token (R44-AC6, AC7) | Bukti dari perangkat |
| T22.6 | Uji manual API 26 dan API 34: scan kamera, mode pesawat, matikan paksa proses, font besar, printer, restore di HP kedua | Semua alur lolos |
| T22.10 | Migrasi database tanpa enkripsi ke SQLCipher, dan skenario kunci hilang (R40-AC4, AC5) | Data utuh atau pesan jelas |
| T22.5 | Performa dengan SQLCipher: cold start, cari 1.000 produk, laporan 10.000 transaksi | Sesuai R37 dan R40-AC7 |
| T25.6 | Outlet service 5% + PB1 10%, transaksi Rp100.000 harus Rp115.500, retur sebagian, laporan pajak | Angka cocok |
| T26.8 | Transaksi normal, tahan lalu lanjutkan lalu bayar, impor CSV 50 item, semua dalam mode pesawat | Lolos |
| T27.7 | Beli grosir + dus (stok terpotong konversi), kasbon lalu cicil lalu lunas, opname, tutup kasir + cetak | Lolos |
| T28.6 | QRIS offline dipindai aplikasi bank (nominal pas), split Tunai+QRIS, retur sebagian, modifier resto, barcode gun | Lolos |
| T29.7 | Buat `.posbackup`, reset data, pulihkan, cek transaksi dan stok, simulasi pajak sekitar Rp500 juta | Data cocok |
| T30.6 | Tablet fisik: rotasi saat transaksi, split-screen, keyboard fisik | Tidak ada data hilang |

Uji gateway QRIS live (Midtrans/Xendit sandbox) untuk R17 dan R39 juga belum pernah dijalankan. Perlu akun sandbox milik Owner.

## Prioritas 2: Test otomatis yang belum lengkap

Test ini bisa dikerjakan agent tanpa HP, memakai CI atau workflow emulator.

| ID | Pekerjaan |
|---|---|
| T22.1 | Unit test JVM sudah ditulis tetapi centang belum diberikan. Lengkapi daftar: `PriceCalculator`, `QrisPayloadBuilder`, `PinHasher`, split bill, rumus shift, laporan, formatter, `RecoveryCodeGenerator`, `EscPosBuilder`, `PosbakFormat`, `ConflictResolver`, `PaymentVerifier` (V1 sampai V16) |
| T22.2 | Instrumented test Room: checkout, merge, split, terima PO, invarian stok, isolasi outlet (sebagian ada di `IsolasiOutletTest`) |
| T22.3 | Test WorkManager untuk `SyncWorker`, `BackupReminderWorker`, worker pembayaran tertunda. Perlu menambah dependensi `work-testing` |
| T22.4 | UI test Compose: onboarding, login, jual ritel; F&B buka meja, ronde, split, bayar; tutup shift |
| T22.7 | Android Lint tanpa error (CI sudah menjalankan lint, cek hasilnya lalu centang) |
| T22.8 | Test volume backup/restore 10.000 transaksi, masing-masing maksimal 60 detik (test sudah ada, belum dijalankan di emulator) |
| T22.9 | Test sync dua perangkat dengan `FakeSyncServer` (test sudah ada, belum dijalankan) |

Syarat yang perlu dikerjakan lebih dulu: workflow emulator manual `android-test.yml` (tugas 0.4 di Tahap 6) supaya instrumented test bisa dijalankan di CI.

## Centang yang perlu diperbarui

Pekerjaan ini kecil dan hanya dokumen. Verifikasi dulu dengan melihat hasil CI, lalu centang di `tasks.md`.

- **T23.1 sampai T23.8** (workflow CI): `.github/workflows/android.yml` sudah ada dan run terbaru berhasil. Kemungkinan besar semuanya sudah terpenuhi. Cek satu per satu terhadap isi workflow (misalnya T23.8 `permissions: contents: read`, T23.6 laporan ukuran `libsqlcipher.so`).
- **T21.4** (`proguard-rules.pro`): build rilis lulus di CI. Cek isi aturan Room, SQLCipher, ZXing, model sync/payment, lalu uji rilis di perangkat (menyatu dengan T24.1).
- **T1.12** (baseline ukuran APK): `docs/ukuran-apk-baseline.md` masih berisi perkiraan (12,9 sampai 15,2 MB). Ambil angka nyata dari artifact CI dan ganti. Bila di atas 12 MB, laporkan ke Owner sesuai tugas.
- **T29.6**: isi nomor WhatsApp Support, jam layanan, dan link video di `res/values/dukungan.xml`. Ini butuh data dari Owner.

## Prioritas 3: Tahap 6 (R51 sampai R63), sudah direncanakan, belum ada kode

Dokumen ada di PR #14 (branch `spec-tahap6`, folder `.kiro/specs/pos-pintar-tahap6/`): `requirements.md`, `design.md`, `tasks.md`. PR ini belum di-merge.

Perubahan yang perlu dilakukan pada rencana itu karena kondisi sudah berubah:

- Dasar kode di dokumen adalah `tahap5-adaptif`. Branch itu sudah masuk `main`, jadi gunakan `main` sebagai dasar semua branch dan PR.
- Peringatan "tunggu PR #15" sudah tidak berlaku. PR itu sudah masuk `main`. Tugas bertanda 🔒 boleh dikerjakan.
- Nomor versi Room diambil dari `VERSI` terbaru saat mengerjakan, bukan dari tabel di desain.

Urutan yang disarankan oleh rencana itu, dengan tambahan penyesuaian:

| Urutan | Tugas | Isi singkat | Level |
|---|---|---|---|
| 1 | T0 | Persiapan: test kompatibilitas sync, skema Room v12, workflow emulator, kirim pertanyaan Q1 sampai Q6 ke Owner | Persiapan |
| 2 | T1 (R51) | Bug tampilan dan stok: "Tanpa stok", kartu habis, header lembar, ikon, tombol simpan HPP ganda | P0 |
| 3 | T2 (R52) | Laba kotor dan produk terlaris setelah retur harus dikurangi barang retur | P0 |
| 4 | T3 (R53) | Jejak kas masuk/keluar, batas kas keluar butuh PIN Manager, layar Jejak Aktivitas | P0 |
| 5 | T12 (R62) | Hutang ke supplier | P1 |
| 6 | T4 (R54) | Jenis order dan harga per kanal (misalnya ojol) | P1, 🔒 |
| 7 | T5 (R55) | Pelayan dan komisi | P1, 🔒 |
| 8 | T11 (R61) | Diskon manual per item dan per transaksi dengan batas Kasir 10% | P1, 🔒 |
| 9 | T6 (R56) | Stok terbuang | P2 |
| 10 | T13 (R63) | Absensi sederhana | P2 |
| 11 | T7, T8, T9 | UI Kasir dan Produk, HPP otomatis, menu Kelola dikelompokkan | P2 |
| 12 | T10 | Penutup: README, tabel status spec, laporan akhir | Penutup |

Keputusan bisnis yang menunggu jawaban Owner (nilai usulan dipakai sampai dijawab):

| Kode | Pertanyaan | Usulan |
|---|---|---|
| Q1 | Batas kas keluar yang butuh PIN Manager | Rp100.000 |
| Q2 | Jenis order bawaan untuk outlet baru | Tidak ada |
| Q3 | Dasar komisi | Setelah diskon, sebelum service dan pajak |
| Q4 | Komisi saat retur | Dibalik sebanding qty retur |
| Q5 | Harga grosir di jenis order berpenyesuaian | Tidak berlaku |
| Q6 | Siapa yang boleh mengatur komisi | Hanya Owner |

Tugas yang mengubah aturan uang (diskon, komisi, batas kas) wajib mendapat persetujuan Owner sebelum merge.

## Prioritas 4: Penerapan desain Google Stitch

Dokumen desain: `docs/desain-stitch-pos-pintar.md` di branch `desain-stitch` (belum di `main`). Hanya tampilan, tanpa perubahan aturan bisnis.

PR yang sudah dibuat dan masih terbuka, saling bertumpuk:

| PR | Isi | Status |
|---|---|---|
| #24 | Tema dan komponen dasar (base: `main`) | CI hijau, belum dicek visual di HP |
| #25 | Layar Kasir dan Keranjang (base: `desain-tema-dasar`) | CI hijau, belum dicek visual di HP |
| #26 | Layar Checkout, QRIS, Struk (base: `desain-kasir-keranjang`) | CI hijau, belum dicek visual di HP |

Langkah: Owner mencoba APK `pos-pintar-demo-debug` dari run CI masing-masing PR (termasuk tema gelap), lalu merge berurutan #24, #25, #26. Setelah #24 digabung, arahkan base #25 ke `main` (dan seterusnya).

Layar yang belum dikerjakan, satu PR per layar: Login, Meja, Produk, Kelola + Akun, HPP, Laporan.

Keputusan Owner yang tertunda dari PR #26: desain Stitch punya fitur di Checkout yang belum ada di aplikasi (stepper 3 langkah, toggle Member, diskon total Rp atau %, catatan pesanan). Fitur ini menyentuh aturan diskon dan nominal uang, jadi sengaja tidak dibuat. Diskon manual sudah punya rencana sendiri di R61 (Tahap 6), sebaiknya digabungkan di sana.

## Prioritas 5: Batasan v1.0 yang diketahui

Dari README bagian "Batasan v1.0". Bukan bug, tetapi belum ada:

- QRIS live memerlukan API key gateway. Tanpa itu hanya QRIS statis dengan konfirmasi manual.
- Tidak ada webhook gateway (memakai polling), printer USB atau Wi-Fi, dan Kitchen Display System.
- Tidak ada server sync bawaan (Owner menyediakan sendiri) dan tidak ada backup cloud otomatis.
- Bill meja terbuka dan status meja tidak tersinkron antar perangkat.
- Tidak ada e-Faktur, varian/BOM, multi-gudang, login cloud, dan iOS.

## Risiko yang masih terbuka

1. **Belum ada uji di perangkat nyata.** CI hijau membuktikan aplikasi bisa dibangun dan unit test lulus, bukan bahwa kasir bisa dipakai di toko.
2. **Instrumented test belum pernah dijalankan di CI.** Test Room dan sync ada di kode tetapi belum ada workflow yang menjalankannya.
3. **Aktivasi dan signing.** ID perangkat berubah bila kunci tanda tangan APK diganti. Pasang signing rilis sebelum menjual (lihat README bagian Kode aktivasi).
4. **Kunci gateway QRIS disimpan di HP.** Dicatat sebagai risiko F8 di `spec.md`. Server Key tetap bisa diambil bila HP di-root atau dicuri.
5. **Jam HP.** Masa berlaku aktivasi bergantung pada jam HP (batasan sudah ada di README).
6. **Kunci privat aktivasi** hanya ada di laptop Owner. Bila hilang, semua kode baru tidak bisa dibuat. Simpan cadangan.

## Urutan kerja yang disarankan (ringkas)

1. Perbarui centang usang dan baseline APK dari CI (kecil, hanya dokumen).
2. Selesaikan T0 Tahap 6 (workflow emulator, skema Room), lalu jalankan instrumented test yang sudah ada.
3. Owner mengetes APK demo dari PR #24 sampai #26, lalu merge desain Stitch.
4. Kerjakan Tahap 6 mulai P0 (T1, T2, T3), satu branch dan satu PR per kelompok tugas.
5. Owner melakukan uji perangkat (Prioritas 1) memakai checklist, paralel dengan langkah 2 sampai 4.
