# Daftar Tugas Implementasi — POS Pintar

Dokumen ini adalah rencana kerja untuk tahap implementasi berdasarkan `spec.md` (folder yang sama). **Pada Tahap 1 tidak ada tugas yang dikerjakan**; semua checkbox sengaja belum dicentang.

**Revisi 1** menambah tugas T4A (backup `.posbak`), T5A (kode pemulihan PIN Owner), T9A (printer Bluetooth), T10A (sync REST v1), dan T13A (verifikasi pembayaran gateway), serta sub-tugas SQLCipher di T1 dan T3. Nomor tugas lama sengaja tidak diubah agar referensi silang (contoh T9.7 → T17.6) tetap berlaku; tugas baru memakai sufiks huruf dan ditempatkan tepat setelah tugas yang menjadi prasyaratnya. Sub-tugas baru di tugas lama ditandai *(Rev. 1)*.

Cara membaca:
- **Bergantung pada**: tugas yang harus selesai lebih dulu.
- **Requirements**: nomor requirement di `spec.md` yang dipenuhi.
- **Kriteria selesai**: syarat agar tugas boleh dicentang.
- Satu tugas utama dicentang hanya jika semua sub-tugasnya dicentang dan kriteria selesainya terpenuhi.

Urutan mengikuti ketergantungan: setup (termasuk SQLCipher) → data → backup → login → kode pemulihan → POS kasir → checkout → printer → sync stub → sync REST → meja F&B → pembayaran → verifikasi gateway → inventory → laporan → karyawan/shift → multi-outlet → CRM/promo → keamanan → pengujian → build CI. Login PIN (T5) ditempatkan lebih awal karena checkout, hak akses, dan shift membutuhkan pengguna aktif. Bila tugas baru butuh sesuatu dari tugas yang lebih belakang (contoh guard peran Owner di T4A), sub-tugasnya disiapkan lebih dulu dan diaktifkan saat prasyaratnya selesai, seperti pola T9.7 → T17.6.

---

## T1 — Setup proyek dan perbaikan konfigurasi build
**Bergantung pada:** — · **Requirements:** R1, R35, R40 · Menangani temuan F1–F4 dan F7 di `spec.md` §6.1.

> Mengubah file Gradle yang ada harus dikonfirmasi pemilik proyek terlebih dahulu.

- [x] T1.1 Selaraskan versi Kotlin dan Compose Compiler (F1): pakai Compose Compiler `1.5.14` untuk Kotlin `1.9.24`, atau naik ke Kotlin 2.0.x + plugin compose + KSP yang cocok.
- [x] T1.2 Generate Gradle wrapper 8.7 (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) (F3).
- [x] T1.3 Buat `app/src/main/AndroidManifest.xml` minimal: `Application` kelas `PosPintarApp`, `MainActivity`, `allowBackup="false"`, `dataExtractionRules`, tema launcher.
- [x] T1.4 Buat `app/proguard-rules.pro` awal (F2) dengan aturan keep Room dan penghapusan `android.util.Log` di rilis.
- [x] T1.5 Hapus dependensi `zxing-android-embedded` dan pakai CameraX + `zxing:core` saja (F4).
- [x] T1.6 Tambahkan `room.schemaLocation` (folder `app/schemas/`) lewat argumen KSP.
- [x] T1.7 Tambahkan konfigurasi resource bahasa (`id` + default) untuk memperkecil APK.
- [x] T1.8 *(Rev. 1)* Tambah dependensi `net.zetetic:sqlcipher-android` (4.6.x) dan `androidx.sqlite:sqlite-ktx` (F7, R40).
- [x] T1.9 *(Rev. 1)* Set `ndk.abiFilters` rilis ke `armeabi-v7a` + `arm64-v8a`; debug menambah `x86_64` untuk emulator (R35-AC5).
- [x] T1.10 *(Rev. 1)* Implementasi awal `SecureStore` (EncryptedSharedPreferences, MasterKey AES256_GCM) dan `DatabaseKeyProvider`: kunci 32 byte `SecureRandom`, dibuat sekali, tidak di-hardcode, tidak dicatat di log (R40-AC2). T5.2 memakai ulang implementasi ini.
- [x] T1.11 *(Rev. 1)* Aturan keep SQLCipher (`net.zetetic.**`) di `proguard-rules.pro`, termasuk pemuatan native library `System.loadLibrary("sqlcipher")`.
- [ ] T1.12 *(Rev. 1)* Ukur dan catat ukuran APK rilis kosong + SQLCipher sebagai baseline anggaran ukuran (< 20 MB, R35-AC2); jika baseline > 12 MB, laporkan ke pemilik proyek sebelum lanjut.

**Kriteria selesai:** `./gradlew assembleDebug` dan `./gradlew assembleRelease` (unsigned) sukses di mesin lokal dan aplikasi kosong terbuka di emulator API 26 dan API 34; SQLCipher termuat di build rilis R8 tanpa crash; baseline ukuran APK tercatat; `grep` tidak menemukan kunci DB di source.

---

## T2 — Fondasi aplikasi: tema, navigasi, util, onboarding, mode
**Bergantung pada:** T1 · **Requirements:** R1, R2, R3, R4, R37, R40

- [x] T2.1 Tema Material 3 (warna, tipografi, bentuk) di `ui/theme`, terang + gelap mengikuti sistem.
- [x] T2.2 `AppContainer` (DI manual) di kelas `Application`: database, repository, DataStore, SecureStore.
- [x] T2.3 NavHost dan definisi rute di `ui/navigation`, termasuk kerangka guard peran (diisi di T5).
- [x] T2.4 Util: `RupiahFormatter` (`Rp12.500`, ringkas "1,2 jt"), formatter tanggal Indonesia, generator nomor struk.
- [x] T2.5 `strings.xml` Bahasa Indonesia; aturan lint agar tidak ada string UI hardcode.
- [x] T2.6 `SettingsStore` (DataStore Preferences): status onboarding, outlet aktif, mode, timeout sesi.
- [x] T2.7 Layar onboarding 3 langkah (jenis usaha → nama outlet → data demo/kosong) dengan indikator "Langkah X dari 3".
- [x] T2.8 Logika pergantian mode Ritel/F&B: layar utama berganti, peringatan jika ada bill terbuka.
- [x] T2.9 *(Rev. 1)* Kerangka layar keamanan setelah langkah 3: peringatan kunci database dengan centang "Saya mengerti" (R40-AC6) dan slot layar "Simpan Kode Pemulihan" (diisi di T5A); tautan "Sudah punya file backup? Pulihkan" di langkah 1 (R2-AC5, diisi di T4A).

**Kriteria selesai:** onboarding tampil sekali saja (tidak muncul lagi setelah aplikasi dibuka ulang); pergantian mode mengubah layar utama; unit test `RupiahFormatter` dan formatter tanggal lulus; onboarding tidak bisa selesai tanpa mencentang peringatan kunci database.

---

## T3 — Skema database Room
**Bergantung pada:** T1 · **Requirements:** R10, R18, R19, R37, R39, R40, R43 (dan dasar semua requirement data)

- [x] T3.1 Entity: `Outlet`, `User`, `Category`, `Product`, `StockMovement`, `DiningTable`.
- [x] T3.2 Entity: `Order`, `OrderItem`, `Payment`, `Shift`, `CashMovement`, `Expense`.
- [x] T3.3 Entity: `Supplier`, `PurchaseOrder`, `PurchaseOrderItem`, `Customer`, `Promo`, `Voucher`, `SyncQueue`, `SyncCursor`, `PointLedger`, `AuditLog`.
- [x] T3.4 Kolom standar di entity transaksional: `outletId`, `createdAt`, `updatedAt`, `syncStatus`, `deletedAt`; primary key UUID v4 `String` untuk entity yang disinkronkan (R43, temuan F10); uang bertipe `Long`. Kolom `Payment` lengkap sesuai §2.3 (status `EXPIRED`, `verifikasi`, `gatewayOrderId`, `empatDigitTerakhir`, `alasanManual`, `disetujuiOleh`, kolom cek mutasi) dan `Order.perluCekMutasi` (R39).
- [x] T3.5 Index dan constraint unik: barcode per outlet, nomor meja per outlet, kode voucher, nomor HP pelanggan, nomor struk.
- [x] T3.6 `TypeConverter` untuk enum dan DAO per agregat (query Flow untuk UI, fungsi suspend untuk tulis).
- [x] T3.7 `AppDatabase` versi 1 dengan ekspor skema; tanpa `fallbackToDestructiveMigration` di rilis.
- [x] T3.8 *(Rev. 1)* Buka `AppDatabase` lewat `SupportOpenHelperFactory` SQLCipher dengan kunci dari `DatabaseKeyProvider` (T1.10) di debug dan rilis (R40-AC1).
- [x] T3.9 *(Rev. 1)* `PlaintextDbMigrator`: deteksi header `SQLite format 3`, `sqlcipher_export` ke DB terenkripsi, bandingkan jumlah record per tabel, baru hapus file lama + `-wal`/`-shm`; gagal → file lama tetap ada dan dicoba lagi (R40-AC4).
- [x] T3.10 *(Rev. 1)* Layar "Database tidak dapat dibuka di HP ini" saat kunci tidak terbaca, dengan pilihan "Pulihkan dari file backup" (terhubung ke T4A) dan "Mulai dari kosong" (ketik `HAPUS`, file lama dipindahkan dulu) (R40-AC5).

**Kriteria selesai:** skema terekspor ke `app/schemas/`; instrumented test DAO (in-memory DB) untuk insert/query tiap entity lulus; tidak ada akses DB di main thread; instrumented test membuktikan file DB tidak berheader SQLite dan tidak memuat string "Air Mineral 600 ml" saat dibaca mentah; test migrasi DB tanpa enkripsi (data demo + 1.000 transaksi) lulus tanpa kehilangan record; kunci yang dihapus dari `SecureStore` memunculkan layar pemulihan, bukan crash atau hapus diam-diam.

---

## T4 — Repository dan seed data demo
**Bergantung pada:** T2, T3 · **Requirements:** R36, R19

- [x] T4.1 Repository per domain (Produk, Order, Meja, Inventory, Laporan, User, CRM) yang membungkus DAO dan `withTransaction`.
- [x] T4.2 `DemoSeeder`: 1 outlet "Toko Pintar Demo" (kode `TPD`), 4 meja, kategori.
- [x] T4.3 Seed 12 produk ritel dengan barcode EAN-13 sesuai tabel R36-AC3 (produk #8 di bawah stok minimum).
- [x] T4.4 Seed 8 menu F&B sesuai tabel R36-AC4 dan satu promo B1G1 nonaktif untuk "Es Teh Manis".
- [x] T4.5 Seed akun Owner (PIN 1234) dan Kasir (PIN 0000) melalui `PinHasher` (dibuat di T5.1; sementara boleh dipanggil lewat antarmuka).
- [x] T4.6 Penanda versi seed agar idempoten; fitur "Reset Data Demo" dengan konfirmasi ketik "RESET".

**Kriteria selesai:** test memastikan jumlah persis 1 outlet, 12 produk ritel, 8 menu, 4 meja, 2 akun; seed dua kali tidak menggandakan data; checksum semua barcode valid.

---

## T4A — Backup terenkripsi `.posbak`, restore, dan pengingat backup *(Rev. 1)*
**Bergantung pada:** T3, T4 (guard Owner diaktifkan setelah T5.6; notifikasi memakai pola izin T14.6) · **Requirements:** R38, R2, R25, R32, R33

- [x] T4A.1 `PosbakFormat`: penulis/pembaca header (magic `POSBAK`, versi, parameter KDF, salt, prefiks nonce) dan segmen AES-256-GCM 1 MiB dengan nonce prefiks + penghitung dan AAD header + nomor segmen + penanda segmen terakhir (R38-AC2, AC3).
- [x] T4A.2 KDF PBKDF2WithHmacSHA256 ≥ 600.000 iterasi dengan salt 16 byte; validasi password 8–128 karakter dan isian ganda yang harus sama (R38-AC1, AC2).
- [x] T4A.3 `BackupExporter`: alirkan semua tabel Room + hash PIN + hash kode pemulihan ke cipher tanpa file sementara tanpa enkripsi; tulis manifest berisi jumlah record dan SHA-256 per tabel + SHA-256 payload; kecualikan API key gateway, token sync, kunci DB (R38-AC3, AC4).
- [x] T4A.4 Simpan via SAF `ACTION_CREATE_DOCUMENT` dengan nama default `pospintar-<KODE>-<YYYYMMDD-HHmm>.posbak` dan opsi "Bagikan" via share sheet; tanpa izin penyimpanan (R38-AC5, R32-AC4).
- [x] T4A.5 `BackupRestorer`: buka via `ACTION_OPEN_DOCUMENT`, validasi berurutan (magic/versi → tag tiap segmen → SHA-256 → versi skema), pesan tunggal "Password salah atau file rusak" (R38-AC6).
- [x] T4A.6 Layar konfirmasi restore: ringkasan backup vs data saat ini, wajib ketik `PULIHKAN`, tawarkan "Buat backup data sekarang dulu" bila ada transaksi lebih baru (R38-AC7).
- [x] T4A.7 Restore atomik ke DB SQLCipher sementara, `PRAGMA integrity_check`, cocokkan jumlah/hash per tabel, lalu tukar dengan DB aktif; gagal → DB lama utuh dan file sementara dihapus. Setelah sukses: semua sesi keluar dan AuditLog "restore backup" (R38-AC8, AC9).
- [x] T4A.8 Layar Pengaturan → Backup & Pulihkan: waktu backup terakhir, jumlah transaksi sejak itu, teks "Aplikasi tidak mengunggah backup ke cloud secara otomatis" (R38-AC11); peringatan "File CSV tidak terenkripsi" pada ekspor CSV (R38-AC12, dipasang di T16.7).
- [x] T4A.9 `BackupReminderWorker` periodik harian + pemeriksaan setelah checkout: ambang N hari (default 1) dan M transaksi (default 50); notifikasi tanpa data sensitif atau banner dashboard bila izin ditolak; tunda 1 hari; mematikan butuh konfirmasi (R38-AC10).
- [x] T4A.10 Sambungkan tautan "Pulihkan" di onboarding (T2.9) dan tombol di layar kunci hilang (T3.10).
- [x] T4A.11 Batasi menu Backup & Pulihkan ke Owner dengan `RoleGuard` (aktif setelah T5.6) (R25).
- [x] T4A.12 Test: round-trip dataset kecil; uji negatif (password salah, 1 byte diubah, file dipotong, segmen ditukar, file bukan `.posbak`) tanpa perubahan data; skema lebih baru ditolak (R38-AC14).
- [x] T4A.13 Backup otomatis saat tutup shift: konfigurasi Owner (password di SecureStore + folder SAF persisten), `BackupOtomatisWorker` dijadwalkan setelah tutup shift, rotasi 7 file otomatis, status + notifikasi gagal, matikan dengan konfirmasi (R38-AC15). Uji di perangkat: tutup shift sebagai kasir → file muncul di folder dan bisa di-restore.

**Kriteria selesai:** semua test T4A.12 lulus; instrumented test volume 10.000 transaksi (dijalankan penuh di T22.8) lulus dengan jumlah record + SHA-256 per tabel + laporan bulan uji identik; tidak ada file tanpa enkripsi di `cacheDir`/`filesDir` selama dan sesudah backup/restore (diperiksa di test); restore tanpa mengetik `PULIHKAN` tidak mengubah data.

---

## T5 — Login PIN, sesi, dan hak akses per peran
**Bergantung pada:** T4, T1.10 · **Requirements:** R25, R33

- [x] T5.1 `PinHasher`: PBKDF2WithHmacSHA256, salt 16 byte, ≥ 100.000 iterasi, perbandingan waktu-konstan.
- [x] T5.2 Pakai ulang `SecureStore` dari T1.10 untuk hash PIN (MasterKey AES256_GCM); tambah API simpan/baca hash per pengguna.
- [x] T5.3 Layar login: daftar pengguna aktif + papan angka PIN 4–6 digit.
- [x] T5.4 Penguncian setelah 5 kali salah (30 detik, lalu berlipat ganda).
- [x] T5.5 `SessionManager`: pengguna aktif, kunci otomatis saat tidak aktif (default 5 menit) tanpa kehilangan keranjang.
- [x] T5.6 Matriks izin (`Permission` enum + `RoleGuard`) di ViewModel/Repository dan guard navigasi sesuai tabel R25-AC2.
- [x] T5.7 Dialog "Persetujuan PIN Manager" yang dapat dipakai ulang untuk aksi terbatas kasir.
- [x] T5.8 Banner "Ganti PIN demo" di dashboard Owner selama PIN demo belum diganti.

**Kriteria selesai:** unit test hash dan penguncian lulus; kasir tidak bisa membuka rute admin lewat navigasi langsung (diuji); PIN tidak tersimpan dalam bentuk asli di file mana pun (diperiksa dengan membaca isi file prefs dan DB di test).

---

## T5A — Kode pemulihan untuk reset PIN Owner *(Rev. 1)*
**Bergantung pada:** T5, T2.9 · **Requirements:** R41, R2, R25, R33

- [x] T5A.1 `RecoveryCodeGenerator`: 12 karakter Crockford Base32 dari `SecureRandom`, format `XXXX-XXXX-XXXX`; normalisasi input (huruf besar/kecil, spasi, tanda hubung, O→0, I/L→1) (R41-AC1, AC4).
- [x] T5A.2 Simpan hanya hash PBKDF2WithHmacSHA256 (salt 16 byte, ≥ 100.000 iterasi) per Owner di `SecureStore`; bersihkan buffer kode setelah layar ditutup (R41-AC3).
- [x] T5A.3 Layar "Simpan Kode Pemulihan" (sekali tampil, `FLAG_SECURE`, tombol Cetak/Bagikan, ketik ulang 4 karakter terakhir) di slot onboarding T2.9 dan saat Owner baru dibuat (R41-AC1, AC2). Tombol Cetak memakai T9A bila sudah ada, sementara share sheet.
- [x] T5A.4 Alur "Lupa PIN Owner?" di layar login: pilih Owner → kode → PIN baru dua kali (4–6 digit, tolak 1234/0000) → konfirmasi (R41-AC4).
- [x] T5A.5 Penguncian 5 kali salah: 5 menit, berlipat ganda sampai 24 jam, penghitung persisten (R41-AC5).
- [x] T5A.6 Kode sekali pakai + buat ulang otomatis setelah dipakai; Pengaturan → Keamanan "Buat ulang kode" dengan PIN Owner (R41-AC6, AC7).
- [x] T5A.7 AuditLog untuk reset PIN dan buat ulang kode tanpa isi kode; tolak penggunaan untuk akun Manager/Kasir (R41-AC8, AC9).

**Kriteria selesai:** unit test generator (alfabet, panjang, normalisasi), hash, penguncian, dan sekali pakai lulus; test membaca file prefs dan DB tidak menemukan kode dalam bentuk asli; UI test alur lupa PIN berhasil mereset PIN Owner dan kode lama ditolak sesudahnya.

---

## T6 — Katalog produk kasir: grid, cari, kategori
**Bergantung pada:** T5 · **Requirements:** R5, R4

- [x] T6.1 Layar kasir dengan `LazyVerticalGrid` adaptif (≥ 3 kolom di ponsel potret).
- [x] T6.2 Chip kategori + chip "Semua".
- [x] T6.3 Pencarian nama/SKU/barcode dengan debounce 300 ms (query Room `LIKE` ber-index).
- [x] T6.4 Indikator stok, label "Habis", badge "B1G1" (badge diaktifkan setelah T20).

**Kriteria selesai:** dengan 1.000 produk uji, hasil cari tampil ≤ 300 ms setelah berhenti mengetik; filter kategori benar (UI test Compose).

---

## T7 — Scan barcode kamera
**Bergantung pada:** T6 · **Requirements:** R6, R32

- [x] T7.1 Komponen `BarcodeScanner` Compose: CameraX Preview + ImageAnalysis + decoder ZXing (`MultiFormatReader`) untuk EAN-13/8, UPC-A/E, Code 128, QR.
- [x] T7.2 Permintaan izin `CAMERA` hanya saat layar scan dibuka, dengan rasional dan fallback input manual.
- [x] T7.3 Mode scan beruntun dengan debounce 1,5 detik per kode, bunyi/getar singkat.
- [x] T7.4 Penanganan barcode tidak dikenal ("Tambah sebagai produk baru" untuk Owner/Manager).
- [x] T7.5 Unbind kamera saat layar ditutup/background; komponen dipakai ulang di form produk.

**Kriteria selesai:** uji manual di perangkat fisik: barcode demo (dicetak/ditampilkan di layar lain) terbaca dan masuk keranjang; menolak izin tidak membuat crash; analyzer diuji unit dengan gambar barcode contoh.

---

## T8 — Keranjang dan hold/resume
**Bergantung pada:** T6 · **Requirements:** R7, R8

- [x] T8.1 `CartViewModel` berbasis Order `OPEN` di Room (bertahan dari kill proses).
- [x] T8.2 Ubah qty (tambah/kurang/ketik), hapus baris dengan konfirmasi, catatan per item.
- [x] T8.3 Validasi stok terhadap pengaturan "Izinkan stok minus".
- [x] T8.4 `PriceCalculator` murni (tanpa Android) dengan urutan R31-AC5; pada tahap ini hanya subtotal, langkah promo disiapkan sebagai titik ekstensi.
- [x] T8.5 Hold dengan label, daftar transaksi ditahan, lanjutkan (tawarkan tahan keranjang aktif), void dengan log audit.

**Kriteria selesai:** keranjang tetap ada setelah proses aplikasi dimatikan paksa; stok tidak berubah selama `HELD`; unit test `PriceCalculator` dan alur hold/resume lulus.

---

## T9 — Checkout, struk, void, dan retur
**Bergantung pada:** T8 · **Requirements:** R9, R19, R15 (tunai)

- [x] T9.1 Layar checkout dengan pembayaran tunai (tombol nominal cepat, kembalian).
- [x] T9.2 `CheckoutUseCase` atomik: Order `PAID`, Payment, `StockMovement SALE`, entri `SyncQueue` dalam satu `withTransaction`.
- [x] T9.3 Nomor struk `KODE-YYYYMMDD-NNNN` berurutan per hari per outlet.
- [x] T9.4 Tampilan struk dan berbagi sebagai teks/gambar lewat share sheet (FileProvider, tanpa izin penyimpanan).
- [x] T9.5 Void transaksi `PAID` (Owner/Manager atau PIN Manager) yang mengembalikan stok dan mencatat alasan.
- [x] T9.6 Retur sebagian item: `StockMovement RETURN` + arus kas keluar.
- [x] T9.7 Guard "harus ada shift terbuka" (pemeriksaan disiapkan di sini, data shift diaktifkan di T17).

**Kriteria selesai:** instrumented test membuktikan checkout gagal di tengah tidak meninggalkan data setengah jadi; stok berkurang tepat sesuai qty; nomor struk unik pada 100 transaksi berurutan.

---

## T9A — Printer thermal Bluetooth ESC/POS *(Rev. 1)*
**Bergantung pada:** T9, T5.6 · **Requirements:** R42, R32, R9, R39 (label struk)

- [x] T9A.1 `EscPosBuilder` murni (tanpa Android): init `ESC @`, perataan, tebal, ukuran ganda, feed, potong `GS V`, QR native `GS ( k` model 2, raster `GS v 0`, transliterasi ke ASCII/CP437 (R42-AC4–AC6).
- [x] T9A.2 `ReceiptRenderer`: tata letak 32 kolom (58 mm) dan 48 kolom (80 mm), pembungkusan nama, kolom Rupiah rata kanan, baris potongan, pembayaran, label "BELUM TERVERIFIKASI GATEWAY — CEK MUTASI"/"DEMO", label "SALINAN" untuk cetak ulang (R42-AC4, AC8, R39-AC10).
- [x] T9A.3 Deklarasi manifest `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN` (`neverForLocation`), `BLUETOOTH` (`maxSdkVersion="30"`), `uses-feature bluetooth required=false`; permintaan runtime hanya di Pengaturan → Printer atau saat Cetak pertama (R32-AC1, AC5).
- [x] T9A.4 Layar Pengaturan → Printer (Owner/Manager): daftar perangkat terpasang; pencarian hanya di Android 12+; tombol ke `Settings.ACTION_BLUETOOTH_SETTINGS`; simpan printer, lebar kertas, potong, cetak otomatis di DataStore; "Tes Cetak" (R42-AC1, AC2, R32-AC6).
- [x] T9A.5 `PrinterManager`: RFCOMM SPP UUID standar di `Dispatchers.IO`, timeout 8 detik, tutup socket setelah cetak (R42-AC3).
- [x] T9A.6 Integrasi checkout: cetak setelah `PAID` tersimpan (opsi otomatis), tidak memblokir checkout; dialog gagal dengan "Coba Lagi" dan "Bagikan Struk" (R42-AC7, R9-AC4).
- [x] T9A.7 Cetak ulang dari riwayat transaksi dan opsi cetak QRIS tagihan (dipakai T13A/T13.4) (R42-AC6, AC8).
- [ ] T9A.8 Unit test golden byte untuk struk 58 mm dan 80 mm, nama panjang, karakter non-ASCII, perintah QR (R42-AC9).

**Kriteria selesai:** unit test T9A.8 lulus; uji manual dengan printer thermal Bluetooth 58 mm generik di Android 8–11 (perangkat terpasang saja) dan Android 12+ mencetak struk terbaca; mematikan printer di tengah cetak menampilkan fallback share sheet tanpa mengubah status transaksi; menolak izin Bluetooth tidak mengganggu fitur lain; manifest tidak memuat izin lokasi.

---

## T10 — Kasir offline dan antrean sync WorkManager
**Bergantung pada:** T9 · **Requirements:** R10

- [x] T10.1 Penulisan `SyncQueue` + `syncStatus = PENDING` di semua repository yang mengubah data transaksional.
- [x] T10.2 Antarmuka `SyncApi`, implementasi `NoOpSyncApi` (rilis) dan `FakeSyncApi` (test).
- [x] T10.3 `SyncWorker` unik: periodik 15 menit + one-time setelah checkout, constraint `CONNECTED`, backoff eksponensial.
- [x] T10.4 Penanganan hasil: sukses → `SYNCED` + hapus antrean; gagal → `percobaan++` + pesan error tanpa data sensitif.
- [x] T10.5 Indikator online/offline di app bar (ConnectivityManager callback) dan info pending/sync terakhir di Pengaturan.

**Kriteria selesai:** test WorkManager (`work-testing`) dengan `FakeSyncApi` membuktikan transisi `PENDING → SYNCED`; dengan `NoOpSyncApi` record tetap `PENDING` dan tidak ada data terhapus; transaksi berjalan normal dalam mode pesawat.

---

## T10A — Sinkronisasi REST v1 dan pengaturan backend *(Rev. 1)*
**Bergantung pada:** T10, T3.4 (UUID, `deletedAt`, `SyncCursor`, `PointLedger`), T5.6 · **Requirements:** R43, R44, R10, R9 (nomor struk), R33, R34

- [x] T10A.1 `HttpClient` internal di paket `net` (`HttpURLConnection`, HTTPS saja, timeout, JSON `org.json`, tanpa log header/body); dipakai ulang oleh T13A.
- [x] T10A.2 `RestSyncApi`: `GET /v1/health`, `POST /v1/sync/push` (batch 200), `GET /v1/sync/pull` (cursor, limit 500) dengan header `Authorization: Bearer` dan `X-Device-Id` (R43-AC1).
- [x] T10A.3 Pemilih implementasi `SyncApi`: `RestSyncApi` bila URL + token ada, selain itu `NoOpSyncApi` (R10-AC5, R44-AC3).
- [x] T10A.4 Alur `SyncWorker`: push lalu pull per outlet; penanganan `accepted`/`rejected`, 401/403 berhenti dengan status "Token ditolak server", 5xx/timeout backoff (R43-AC2, AC3).
- [x] T10A.5 Penerapan pull dalam `withTransaction` per batch tanpa membuat entri `SyncQueue`; simpan `SyncCursor` setelah batch tersimpan (R43-AC4).
- [x] T10A.6 `ConflictResolver` LWW (`updatedAt`, tie-break `outletId` lalu `deviceId`), isolasi outlet, tombstone `deletedAt` (R43-AC5).
- [x] T10A.7 Data append-only disisipkan saja; hitung ulang stok, saldo poin (`PointLedger`), dan kuota voucher terpakai setelah pull (R43-AC6, R28-AC7).
- [x] T10A.8 Filter cakupan data: master + transaksi final; bill `OPEN`/`HELD` dan status meja tidak dikirim; hash PIN dan hash kode pemulihan tidak pernah masuk payload; akun karyawan baru di perangkat lain butuh PIN diatur Owner (R43-AC7).
- [x] T10A.9 `deviceId` UUID + kode perangkat 2 karakter; sisipkan ke nomor struk saat sync aktif (R43-AC10, R9-AC3).
- [x] T10A.10 Layar Pengaturan → Sinkronisasi (Owner): URL `https://` wajib, token tersamar di `SecureStore` (4 karakter terakhir), kode perangkat, "Tes Koneksi" + selisih jam, aktifkan hanya setelah tes sukses, push awal dengan progres, hapus konfigurasi → kembali ke NoOp tanpa hapus data (R44-AC1–AC3).
- [x] T10A.11 Status jujur: teks "Sinkronisasi antar perangkat belum aktif…" + tombol "Buat Backup" (T4A) saat belum dikonfigurasi; status, waktu sync per outlet, pending, ditolak, "Sinkronkan Sekarang" saat aktif; peringatan jam HP > 5 menit (R44-AC4, AC5, R43-AC9).
- [x] T10A.12 Network security config `cleartextTrafficPermitted="false"` di rilis; token/URL tidak pernah di log atau pesan error (R44-AC6, AC7).
- [x] T10A.13 `FakeSyncServer` in-memory untuk test (bukan untuk rilis).

**Kriteria selesai:** test dengan `FakeSyncServer` dan dua klien lulus untuk push/pull, tiga kasus konflik LWW, tombstone, idempotensi kirim ulang, 401, 500 + backoff, dan isolasi outlet (R43-AC12); test penjualan offline 3 + 4 unit di dua perangkat menghasilkan stok awal − 7 di keduanya; payload push tidak memuat hash PIN (diperiksa di test); UI test status "belum aktif" dan "Berhasil" lulus (R44-AC8); mode pesawat tetap bisa transaksi penuh; grep tidak menemukan URL server atau token di source.

---

## T11 — Meja F&B, bill per meja, dan ronde
**Bergantung pada:** T9 · **Requirements:** R11, R12, R4

- [x] T11.1 CRUD meja (Owner/Manager) dengan validasi nomor unik dan larangan hapus meja terisi.
- [x] T11.2 Grid kartu meja: status Kosong/Terisi, total berjalan, durasi.
- [x] T11.3 Buka bill di meja kosong / buka bill berjalan di meja terisi.
- [x] T11.4 Tambah ronde, pengelompokan item per ronde, "Simpan Ronde".
- [x] T11.5 Pengurangan item ronde terkirim memerlukan PIN Manager + log audit.
- [x] T11.6 Pindah bill ke meja lain; mode "Bawa Pulang" tanpa meja.
- [x] T11.7 Checkout bill meja memakai `CheckoutUseCase` dan mengosongkan meja.

**Kriteria selesai:** status meja selalu konsisten dengan bill (diuji untuk buka, tambah ronde, pindah, lunas, void); bill bertahan setelah restart perangkat.

---

## T12 — Merge bill dan split bill
**Bergantung pada:** T11 · **Requirements:** R13, R14

- [x] T12.1 `MergeBillUseCase` atomik: pindahkan item, bill asal `MERGED` + referensi, meja asal Kosong.
- [x] T12.2 Split per item (termasuk sebagian qty) menjadi sub-bill yang dibayar terpisah.
- [x] T12.3 Split bagi rata N orang (2–20) dengan sisa pembulatan di bagian pertama.
- [x] T12.4 Meja kosong hanya setelah semua bagian lunas; laporan menghitung satu penjualan dengan banyak pembayaran.

**Kriteria selesai:** unit test: jumlah semua bagian split = total persis untuk berbagai N dan total ganjil; merge 3 bill menghasilkan total yang benar; tidak ada penggandaan omzet di laporan.

---

## T13 — Metode pembayaran, QRIS dinamis, dan antarmuka gateway
**Bergantung pada:** T9, T5 · **Requirements:** R15, R16, R17, R33

- [x] T13.1 Metode Kartu dan E-Wallet (pilihan label). Form konfirmasi manual beserta syaratnya dikerjakan di T13A.5–T13A.7.
- [x] T13.2 Pembayaran campuran (split tender) dan aktif/nonaktif metode per outlet.
- [x] T13.3 `QrisPayloadBuilder`: parser TLV EMVCo, ubah tag 01 → `12`, sisipkan tag 54 nominal, hitung ulang CRC16-CCITT tag 63.
- [x] T13.4 Renderer QR dengan ZXing (`QRCodeWriter`) ke `ImageBitmap`, tampilan nominal, nama merchant, hitung mundur kedaluwarsa.
- [x] T13.5 Antarmuka `PaymentGateway` (`buatQris`, `cekStatus`, `batalkan`) + `MidtransGatewayStub` dan `XenditGatewayStub` tanpa panggilan jaringan (untuk test dan Mode Demo). Implementasi nyata di T13A.1.
- [x] T13.6 Pengaturan → Pembayaran (khusus Owner): penyedia, sandbox/production, Server/Secret Key tersamar disimpan di `SecureStore`, tampil hanya 4 karakter terakhir, tombol hapus, "Tes Koneksi" (validasi format di sini; panggilan nyata di T13A.2).
- [x] T13.7 Prioritas sumber QR: gateway → QRIS statis + nominal → Mode Demo berlabel "DEMO — bukan pembayaran sungguhan".

**Kriteria selesai:** unit test `QrisPayloadBuilder` dengan vektor uji (CRC cocok, tag 54 benar); tidak ada string key/secret di source (grep bersih); pembayaran campuran tunai + QRIS demo menghasilkan Order `PAID` (konfirmasi demo mengikuti aturan manual setelah T13A).

---

## T13A — Verifikasi pembayaran otomatis gateway dan konfirmasi manual terbatas *(Rev. 1)*
**Bergantung pada:** T13, T10A.1 (`HttpClient`), T5.7 (dialog PIN Manager), T9A.2 (label struk cetak) · **Requirements:** R39, R15, R16, R17, R25, R33

- [x] T13A.1 `MidtransGateway` dan `XenditGateway` nyata via `HttpClient`: buat QRIS, cek status, batal; timeout 10 detik; hanya URL dasar publik sebagai konstanta (R17-AC1, AC4).
- [x] T13A.2 "Tes Koneksi" nyata (satu panggilan baca) dengan pesan bahasa sehari-hari; peringatan key saat disimpan (R17-AC2, AC7).
- [x] T13A.3 Fungsi pemetaan status penyedia → `PENDING`/`SUCCESS`/`FAILED`/`EXPIRED`; status tak dikenal tetap `PENDING` (R17-AC6).
- [x] T13A.4 `PaymentVerifier`: polling 3 detik (2 menit pertama) lalu 5 detik, backoff error jaringan hingga 30 detik, cek terakhir setelah kedaluwarsa, validasi `gatewayOrderId` + nominal persis, batal lalu cek ulang; lanjut saat aplikasi dibuka lagi + worker WorkManager hingga 24 jam (R39-AC1–AC3, AC5).
- [x] T13A.5 `PaymentUseCase`: Order `PAID` hanya dari tunai, gateway `SUCCESS`, atau manual sah; tolak konfirmasi manual untuk QRIS gateway selama jalur utama tersedia; arahkan E-Wallet ke QRIS gateway bila tersedia (R39-AC4, AC6, R15-AC3, AC4).
- [x] T13A.6 Form konfirmasi manual: nomor referensi (≥ 4 karakter), 4 digit terakhir, alasan dari daftar (Lainnya → teks wajib); tombol nonaktif sampai lengkap; tanpa nomor kartu lengkap (R39-AC7).
- [x] T13A.7 Batas nominal (default > Rp500.000, Owner atur Rp0–Rp100.000.000) dihitung dari total manual per Order; persetujuan PIN Manager/Owner via dialog T5.7, PIN kasir ditolak (R39-AC8).
- [x] T13A.8 AuditLog konfirmasi manual, `verifikasi = MANUAL`/`DEMO`, `Order.perluCekMutasi = true`; label "BELUM TERVERIFIKASI GATEWAY — CEK MUTASI"/"DEMO" di layar, teks struk, dan cetakan (R39-AC9, AC10).
- [x] T13A.9 Laporan "Perlu Cek Mutasi" + tandai "Sudah dicek di mutasi"/"Tidak ditemukan" (Owner/Manager) + hitungan di dashboard Owner (R39-AC11).
- [x] T13A.10 Rekonsiliasi otomatis saat kembali online untuk pembayaran manual yang punya `gatewayOrderId` (R39-AC12).
- [x] T13A.11 Unit test vektor V1–V16 dengan `FakePaymentGateway` dan jam palsu (R39-AC13).

**Kriteria selesai:** semua vektor V1–V16 lulus (termasuk sukses, gagal, expired, manual fallback, dan batas nominal); uji manual di sandbox Midtrans atau Xendit memakai key sandbox milik owner (tidak di-commit) menghasilkan Order `PAID` hanya setelah status gateway `SUCCESS`; mode pesawat memunculkan jalur manual dengan semua syaratnya; grep tidak menemukan key/secret di source; log rilis tidak memuat payload pembayaran.

---

## T14 — Inventory: produk, kategori, stok, low-stock alert
**Bergantung pada:** T9, T7 · **Requirements:** R18, R19, R20

- [x] T14.1 Daftar dan form produk (CRUD, nonaktif/arsip, hapus permanen hanya tanpa riwayat) dengan validasi R18-AC3.
- [x] T14.2 Isi barcode via scan (pakai ulang `BarcodeScanner`) atau manual; tolak barcode duplikat.
- [x] T14.3 CRUD kategori dengan urutan dan larangan hapus kategori berisi produk.
- [x] T14.4 Penyesuaian stok / stok opname (`ADJUSTMENT` wajib alasan) dan riwayat mutasi per produk dengan filter.
- [x] T14.5 Badge "Stok Menipis" dan kartu di dashboard.
- [x] T14.6 Notifikasi lokal sekali per kejadian melewati batas; izin `POST_NOTIFICATIONS` diminta hanya saat diaktifkan di Pengaturan.

**Kriteria selesai:** unit test invarian stok (stok = awal + Σ mutasi) untuk kombinasi jual/retur/pasok/penyesuaian; notifikasi tidak berulang untuk produk yang sama sampai stok pulih.

---

## T15 — Supplier dan Purchase Order
**Bergantung pada:** T14 · **Requirements:** R21, R20

- [x] T15.1 CRUD supplier.
- [x] T15.2 Form PO (supplier, item, qty, harga beli, total) dengan alur status `DRAFT → ORDERED → RECEIVED / CANCELLED`.
- [x] T15.3 "Terima Barang" atomik: qty diterima, `StockMovement PURCHASE`, opsi perbarui HPP.
- [x] T15.4 "Buat PO" dari daftar stok menipis; bagikan PO sebagai teks.
- [x] T15.5 Catat pembayaran PO sebagai arus kas keluar.

**Kriteria selesai:** menerima PO menambah stok tepat sesuai qty diterima; PO `RECEIVED` terkunci dari perubahan (diuji).

---

## T16 — Laporan dan grafik
**Bergantung pada:** T9, T12, T15 · **Requirements:** R22, R23, R24

- [x] T16.1 Query agregasi SQL di DAO: omzet, HPP, laba kotor, pengeluaran, laba bersih per periode/outlet.
- [x] T16.2 CRUD pengeluaran operasional (`Expense`) dengan kategori.
- [x] T16.3 Arus kas: kas masuk per metode, kas keluar (pengeluaran, PO, retur, kas keluar shift), saldo bersih.
- [x] T16.4 Filter periode (hari ini, minggu ini Senin–Minggu, bulan ini, kustom) dan filter outlet.
- [x] T16.5 Top 10 produk terlaris (urut qty/omzet).
- [x] T16.6 Komponen grafik batang Compose Canvas (per hari, per jam) dengan label Rupiah ringkas dan `contentDescription`.
- [x] T16.7 Bagikan laporan sebagai teks dan ekspor CSV via share sheet, dengan peringatan "File CSV tidak terenkripsi" (R38-AC12).

**Kriteria selesai:** unit test terhadap dataset tetap mencocokkan omzet, laba kotor, laba bersih dengan hitungan manual; status `VOID/HELD/OPEN/MERGED` tidak terhitung; laporan bulanan 10.000 transaksi tampil ≤ 2 detik.

---

## T17 — Karyawan dan shift kasir
**Bergantung pada:** T5, T9 · **Requirements:** R25, R26

- [x] T17.1 Kelola karyawan: tambah, nonaktifkan, reset PIN, ubah peran (aturan minimal satu Owner aktif; Manager hanya kelola Kasir).
- [x] T17.2 Buka shift dengan modal awal; satu shift terbuka per kasir per outlet.
- [x] T17.3 Kas masuk/keluar non-penjualan dengan alasan.
- [x] T17.4 Tutup shift: input kas akhir, hitung kas seharusnya dan selisih sesuai rumus R26-AC3; tolak jika ada transaksi `OPEN` di luar bill meja.
- [x] T17.5 Ringkasan shift per metode pembayaran yang dapat dibagikan; riwayat shift untuk Owner/Manager.
- [x] T17.6 Aktifkan guard "harus ada shift terbuka" di checkout (dari T9.7).
- [x] T17.7 Buka shift otomatis saat transaksi pertama lunas (modal dari kas akhir shift terakhir) + ubah modal awal dengan audit (R26-AC7).
- [x] T17.8 Pengingat tutup shift pada jam pilihan: pop-up konfirmasi (Tutup / Nanti 30 menit) + notifikasi WorkManager; tanpa tutup otomatis (R26-AC8). Uji di perangkat.

**Kriteria selesai:** unit test rumus selisih (lebih, kurang, pas) termasuk retur tunai dan kas keluar; checkout ditolak tanpa shift terbuka.

---

## T18 — Multi-outlet, dashboard, dan outlet switcher
**Bergantung pada:** T16, T17, T10A · **Requirements:** R27, R43, R44

- [x] T18.1 CRUD outlet (nama, alamat, kode struk, mode) khusus Owner.
- [x] T18.2 Outlet switcher di app bar (Owner, Manager multi-outlet) yang memperbarui `SettingsStore` dan memuat ulang data.
- [x] T18.3 Dashboard Owner: omzet hari ini, jumlah transaksi, laba kotor, stok menipis per outlet + total gabungan.
- [x] T18.4 Audit semua query transaksional agar difilter `outletId`.
- [x] T18.5 *(Rev. 1)* Dashboard dan laporan "Semua Outlet" memakai data outlet dari perangkat lain yang sudah tersinkron, dengan label "Data per [waktu sync terakhir]" per outlet (R27-AC4, AC6).
- [x] T18.6 *(Rev. 1)* Bila sync belum aktif, dashboard menampilkan "Sinkronisasi antar perangkat belum aktif — data outlet lain tidak terlihat" + tombol ke backup (R27-AC4, R44-AC4).

**Kriteria selesai:** test isolasi: transaksi di outlet A tidak muncul di kasir/laporan outlet B; total gabungan dashboard = jumlah per outlet; dengan `FakeSyncServer`, transaksi outlet B dari perangkat lain muncul di dashboard Owner setelah sync dan totalnya cocok; tanpa sync, pesan "belum aktif" tampil dan tidak ada angka perkiraan.

---

## T19 — CRM: pelanggan, poin loyalty, diskon member
**Bergantung pada:** T9 · **Requirements:** R28, R29

- [x] T19.1 CRUD pelanggan (nomor HP unik) dan pemilihan/penambahan cepat dari keranjang.
- [x] T19.2 Perolehan poin saat `PAID` (default 1 poin / Rp10.000, rasio dapat diatur), dicatat sebagai `PointLedger`; saldo = Σ ledger (R28-AC7).
- [x] T19.3 Penukaran poin (default 1 poin = Rp100, maks 50% total) sebagai langkah 5 `PriceCalculator`.
- [x] T19.4 Diskon member persen per outlet sebagai langkah 3 `PriceCalculator`, tidak berlaku pada item gratis B1G1.
- [x] T19.5 Void membatalkan poin diperoleh dan mengembalikan poin dipakai; riwayat poin per pelanggan.

**Kriteria selesai:** unit test perolehan/penukaran/pembatalan poin lulus; nomor HP pelanggan tidak pernah muncul di log.

---

## T20 — Promo Buy 1 Get 1 dan voucher
**Bergantung pada:** T19 · **Requirements:** R30, R31

- [x] T20.1 CRUD promo B1G1 per produk dengan periode dan status aktif; badge "B1G1" di grid.
- [x] T20.2 Langkah 2 `PriceCalculator`: setiap 2 unit → 1 gratis, baris "Promo B1G1" di keranjang dan struk.
- [x] T20.3 CRUD voucher (nominal/persen, minimal belanja, maks potongan, kuota, kedaluwarsa, kode tidak peka huruf besar/kecil).
- [x] T20.4 Validasi voucher dengan alasan penolakan yang jelas; satu voucher per transaksi (langkah 4).
- [x] T20.5 Kuota voucher bertambah saat `PAID`, dikembalikan saat void.

**Kriteria selesai:** unit test kombinasi B1G1 + member + voucher + poin mengikuti urutan R31-AC5 dan total tidak pernah negatif; voucher kedaluwarsa/kuota habis ditolak.

---

## T21 — Hardening keamanan
**Bergantung pada:** T13A, T17, T20, T4A, T5A, T9A, T10A · **Requirements:** R32, R33, R34, R35, R38, R40, R41, R44

- [x] T21.1 Audit manifest: hanya `CAMERA` (required=false), `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN` (`neverForLocation`), `BLUETOOTH` (`maxSdkVersion="30"`); tidak ada `BLUETOOTH_ADMIN`, izin lokasi, kontak, penyimpanan, SMS, telepon (R32-AC1).
- [x] T21.2 `dataExtractionRules`/`fullBackupContent` mengecualikan DB dan prefs terenkripsi; `allowBackup="false"`.
- [x] T21.3 Wrapper `SafeLog` (nonaktif di rilis) dan ganti semua pemanggilan log langsung; aturan R8 `-assumenosideeffects` untuk `android.util.Log`.
- [ ] T21.4 Lengkapi `proguard-rules.pro` (Room, SQLCipher, ZXing, model sync/payment) dan uji build rilis.
- [x] T21.5 Skrip pemindaian secret (pola Midtrans/Xendit/kunci privat, token Bearer, URL server sync) untuk dijalankan lokal dan di CI.
- [x] T21.6 Pastikan pesan error ke pengguna tidak menampilkan stack trace; tinjau semua `catch`.
- [x] T21.7 Checklist review manual: tidak ada data sensitif di `toString()` entity yang mungkin tercatat.
- [ ] T21.8 *(Rev. 1)* Verifikasi di perangkat: file DB terenkripsi (R40-AC3), tidak ada salinan DB/backup tanpa enkripsi di penyimpanan aplikasi, `SecureStore` tidak memuat kode pemulihan atau PIN dalam bentuk asli (R41-AC3).
- [ ] T21.9 *(Rev. 1)* Verifikasi network security config menolak HTTP polos di rilis dan pesan error sync/gateway tidak membocorkan token/header (R44-AC6, AC7).

**Kriteria selesai:** pemindaian secret bersih; `adb logcat` selama login, checkout, simpan API key, sync, backup/restore, dan reset PIN via kode pemulihan di build rilis tidak memuat PIN/key/token/kode pemulihan/password backup/nomor HP; APK rilis hasil R8 lulus smoke test termasuk SQLCipher.

---

## T22 — Pengujian menyeluruh
**Bergantung pada:** T1–T21 (termasuk T4A, T5A, T9A, T10A, T13A) · **Requirements:** semua (fokus R37, R38, R39, R40, R43)

- [ ] T22.1 Unit test JVM: `PriceCalculator`, `QrisPayloadBuilder`, `PinHasher`, split bill, rumus shift, laporan, formatter, `RecoveryCodeGenerator`, `EscPosBuilder`, `PosbakFormat`, `ConflictResolver`, `PaymentVerifier` (V1–V16).
- [ ] T22.2 Instrumented test Room: transaksi atomik checkout/merge/split/terima PO, invarian stok, isolasi outlet.
- [ ] T22.3 Test WorkManager untuk `SyncWorker` (dengan `FakeSyncApi` dan `FakeSyncServer`), `BackupReminderWorker`, dan worker cek pembayaran tertunda.
- [ ] T22.4 UI test Compose untuk alur kritis: onboarding → login → jual ritel; F&B buka meja → ronde → split → bayar; tutup shift.
- [ ] T22.5 Uji performa dengan SQLCipher aktif: cold start, cari 1.000 produk, laporan 10.000 transaksi (R37, R40-AC7).
- [ ] T22.6 Uji manual perangkat fisik (API 26 dan API 34): scan kamera, mode pesawat, kill proses, font besar, cetak printer Bluetooth, restore di HP kedua.
- [ ] T22.7 Android Lint tanpa error (termasuk `HardcodedText`, `MissingPermission`).
- [ ] T22.8 *(Rev. 1)* Instrumented test volume backup/restore 10.000 transaksi: jumlah record + SHA-256 per tabel, laporan bulan uji, dan 100 transaksi acak cocok; backup dan restore masing-masing ≤ 60 detik (R38-AC13).
- [ ] T22.9 *(Rev. 1)* Test sync dua perangkat end-to-end dengan `FakeSyncServer`: offline → transaksi di kedua perangkat → online → data dan stok konsisten (R43-AC6, AC12).
- [ ] T22.10 *(Rev. 1)* Uji migrasi DB tanpa enkripsi → SQLCipher dan skenario kunci hilang di perangkat fisik (R40-AC4, AC5).

**Kriteria selesai:** semua test lulus; tidak ada error lint; seluruh kriteria penerimaan R1–R44 di `spec.md` tercentang pada checklist uji manual.

---

## T23 — Build APK via GitHub Actions
**Bergantung pada:** T1, T21, T22 · **Requirements:** R34, R35

- [ ] T23.1 Workflow `.github/workflows/android.yml`: trigger push/PR ke `main` dan `workflow_dispatch`.
- [ ] T23.2 Job: checkout, JDK 17 (Temurin), `gradle/actions/setup-gradle` dengan cache, validasi wrapper.
- [ ] T23.3 Langkah pemindaian secret (dari T21.5) sebelum build; gagal jika ada temuan.
- [ ] T23.4 Jalankan `lint`, `testDebugUnitTest`, `assembleDebug`, `assembleRelease`.
- [ ] T23.5 Signing rilis dari GitHub Secrets (keystore base64, alias, password); jika secret tidak tersedia, hasilkan APK rilis unsigned tanpa gagal.
- [ ] T23.6 Laporkan ukuran APK dan gagalkan build jika APK rilis ≥ 20 MB (batas Revisi 1, R35-AC2); laporkan juga ukuran `libsqlcipher.so` per ABI.
- [ ] T23.7 Unggah APK debug dan rilis sebagai artifact.
- [ ] T23.8 Izin token workflow minimal (`permissions: contents: read`).

**Kriteria selesai:** workflow hijau di GitHub, artifact APK dapat diunduh dan terpasang di perangkat; tidak ada secret di file workflow.

---

## T24 — Verifikasi akhir dan dokumentasi rilis
**Bergantung pada:** T23 · **Requirements:** R1, R2, R35, R36, R38, R41, R43

- [ ] T24.1 Pasang APK rilis dari artifact CI di perangkat bersih; jalankan onboarding dengan data demo.
- [ ] T24.2 Verifikasi data demo (12 produk ritel, 8 menu, 4 meja, 1 outlet, login Owner 1234 / Kasir 0000).
- [ ] T24.3 Catat ukuran APK final dan hasil smoke test.
- [x] T24.4 Tulis `README.md`: cara build, cara isi API key gateway di Pengaturan (bukan di kode), cara backup/restore `.posbak`, pentingnya kode pemulihan, kontrak API sync lengkap dengan contoh JSON (R43-AC1), daftar printer yang diuji, dan batasan v1.0 (§5.2).
- [x] T24.5 Tandai requirement yang lulus di `spec.md` dan catat sisa pekerjaan untuk tahap berikutnya.

**Kriteria selesai:** APK rilis < 20 MB, semua alur utama (termasuk backup/restore, cetak struk, verifikasi QRIS sandbox, dan sync dengan server uji) berjalan di perangkat fisik, README tersedia.

---

## Ringkasan

| Tugas | Area | Requirements |
|---|---|---|
| T1 | Setup proyek & build, SQLCipher | R1, R35, R40 |
| T2 | Fondasi, onboarding, mode | R1–R4, R37, R40 |
| T3 | Skema Room + enkripsi + migrasi | R10, R18, R19, R37, R39, R40, R43 |
| T4 | Repository & seed demo | R36, R19 |
| T4A | Backup `.posbak` & restore *(Rev. 1)* | R38, R2, R25, R32, R33 |
| T5 | Login PIN & peran | R25, R33 |
| T5A | Kode pemulihan PIN Owner *(Rev. 1)* | R41, R2, R25, R33 |
| T6 | Katalog kasir | R5, R4 |
| T7 | Scan barcode | R6, R32 |
| T8 | Keranjang & hold | R7, R8 |
| T9 | Checkout & struk | R9, R19, R15 |
| T9A | Printer Bluetooth ESC/POS *(Rev. 1)* | R42, R32, R9, R39 |
| T10 | Offline & sync (antrean + stub) | R10 |
| T10A | Sync REST v1 & pengaturan backend *(Rev. 1)* | R43, R44, R10, R9, R33, R34 |
| T11 | Meja F&B & ronde | R11, R12, R4 |
| T12 | Merge & split bill | R13, R14 |
| T13 | Pembayaran & QRIS | R15, R16, R17, R33 |
| T13A | Verifikasi gateway & konfirmasi manual *(Rev. 1)* | R39, R15, R16, R17, R25, R33 |
| T14 | Inventory & low-stock | R18, R19, R20 |
| T15 | Supplier & PO | R21, R20 |
| T16 | Laporan & grafik | R22, R23, R24 |
| T17 | Karyawan & shift | R25, R26 |
| T18 | Multi-outlet | R27, R43, R44 |
| T19 | CRM & member | R28, R29 |
| T20 | Promo & voucher | R30, R31 |
| T21 | Hardening keamanan | R32–R35, R38, R40, R41, R44 |
| T22 | Pengujian | Semua |
| T23 | GitHub Actions | R34, R35 |
| T24 | Verifikasi akhir | R1, R2, R35, R36, R38, R41, R43 |

---

## T25 — Service charge dan pajak per outlet *(Rev. 2)*
**Requirements:** R45, R31, R22, R42, R43

- [x] T25.1 Kolom service/pajak di `outlets` dan `orders` + `MIGRASI_6_7` (R45-AC3, AC7).
- [x] T25.2 `PriceCalculator`: tahap service lalu pajak setelah potongan; diterapkan di keranjang, bill meja, gabung/split, checkout (R45-AC2, AC3).
- [x] T25.3 Edit outlet: service %, pajak %, PB1/PPN dengan audit (R45-AC1).
- [x] T25.4 Baris service/pajak di keranjang, checkout, struk (R45-AC4); poin dari tagihan sebelum biaya (R45-AC5).
- [x] T25.5 Laporan + CSV: omzet tanpa pajak, pajak & service bersih retur (R45-AC6); sync outlet/order (R43).
- [ ] T25.6 Uji di perangkat: outlet service 5% + PB1 10%, transaksi Rp100.000 → total Rp115.500; retur sebagian; laporan pajak.

---

## T26 — Kasir Tahap 1 *(Rev. 2)*
**Requirements:** R46, R8, R42, R18

- [x] T26.1 `MIGRASI_7_8`: `isFavorit` + `satuan` di `products`; sync produk (R46-AC7).
- [x] T26.2 Parser CSV/XLSX + validasi + layar Impor Produk dengan pratinjau; simpan satu transaksi (R46-AC1). Unit test: CSV 50 item, XLSX, format angka, baris bermasalah.
- [x] T26.3 Item cepat non-SKU di kasir & keranjang (R46-AC2).
- [x] T26.4 Favorit: menu produk + baris Favorit kasir (R46-AC3).
- [x] T26.5 Pesanan ditahan: lencana jumlah, Batalkan 1 ketukan dengan Urungkan (R46-AC4).
- [x] T26.6 Kirim struk via WhatsApp tanpa simpan nomor (R46-AC5). Unit test normalisasi nomor.
- [x] T26.7 Printer: Tes Cetak Struk, profil kertas, panduan Bluetooth (R46-AC6).
- [ ] T26.8 Uji di perangkat: transaksi normal; tahan → lanjutkan → bayar; impor CSV 50 item; semua alur dalam mode pesawat.

---

## T27 — Kontrol Toko Tahap 2 *(Rev. 2)*
**Requirements:** R47, R26, R19, R39

- [x] T27.1 `MIGRASI_8_9` + entitas `ProductPriceTier`, `Piutang`, `CicilanPiutang` + `TokoDao`/`TokoRepository` (R47-AC5).
- [x] T27.2 Kasbon di checkout + sheet pelanggan; Kelola → Piutang (total, jatuh tempo, cicilan, Tagih WA); void/retur kasbon (R47-AC1).
- [x] T27.3 Grosir bertingkat + satuan besar (mode Ritel), harga otomatis di keranjang, stok satuan dasar (R47-AC2).
- [x] T27.4 Stock Opname dengan PIN Pemilik + konsinyasi + laporan setoran (R47-AC3).
- [x] T27.5 Sheet Tutup Kasir: rincian rumus, pecahan, selisih, cetak/bagikan ringkasan (R47-AC4).
- [x] T27.6 Unit test aturan murni (`KontrolTokoTest`).
- [ ] T27.7 Uji di perangkat (mode pesawat): beli grosir + dus → stok terpotong konversi; kasbon → cicil → lunas; opname (selisih besar dengan PIN Pemilik); tutup kasir + cetak.

---

## T28 — Operasional Cepat Tahap 3 *(Rev. 2)*
**Requirements:** R48, R16, R39, R45, R9

- [x] T28.1 `MIGRASI_9_10` + `ModifierGroup`/`ModifierOption`; editor modifier, sheet modifier kasir, foto produk, tiket dapur (R48-AC1).
- [x] T28.2 Unggah gambar QRIS statis + validasi CRC; QRIS dinamis offline + banner + nominal = sisa (R48-AC2).
- [x] T28.3 Split bayar + pembulatan outlet (R48-AC3).
- [x] T28.4 Sheet retur/tukar dengan PIN Pemilik; barcode gun HID di kasir (R48-AC4).
- [x] T28.5 Unit test `OperasionalTest` (QR dinamis dirender lalu dibaca balik dengan nominal pas, modifier, pembulatan, HID, tiket dapur).
- [ ] T28.6 Uji di perangkat: QRIS offline dipindai aplikasi bank (nominal pas), split Tunai+QRIS, retur sebagian, modifier mode resto, barcode gun USB/Bluetooth.

---

## T29 — Kepatuhan, Migrasi & Dukungan Tahap 4 *(Rev. 2)*
**Requirements:** R49, R38, R28, R22

- [x] T29.1 `SimulasiPph` + Kelola → Laporan Pajak (Orang Pribadi/Badan, omzet usaha lain, progress Rp500 juta, rincian per bulan, disclaimer) (R49-AC1).
- [x] T29.2 `MIGRASI_10_11` (`persetujuanPada`, `dianonimkanPada`); centang persetujuan di form pelanggan + sheet kasir; detail pelanggan dengan ekspor JSON/CSV dan anonimkan (+ sync, audit, tolak bila kasbon aktif) (R49-AC2).
- [x] T29.3 `PaketBackup` `.posbackup` (data + foto + printer + manifest SHA-256), layar Kelola → Backup & Pulihkan, integrasi alur pulihkan (R49-AC3).
- [x] T29.4 Bantuan (tutorial, WhatsApp Support + jam layanan, Apa yang Baru) di Pengaturan dan lembar Akun (R49-AC4).
- [x] T29.5 Unit test `KepatuhanTest` (batas Rp500 juta, Badan, omzet lain, escaping JSON/CSV) dan `PaketBackupTest` (round-trip, byte diubah, manifest hilang, entri ganda, password salah, path traversal).
- [ ] T29.6 Isi nomor WhatsApp Support, jam layanan, dan link video YouTube di `res/values/dukungan.xml` sebelum rilis.
- [ ] T29.7 Uji di perangkat: buat `.posbackup` → reset data/instal ulang → pulihkan → cek transaksi, stok, foto, printer; anonimkan pelanggan lalu cek total Laporan tidak berubah; simulasi pajak di sekitar Rp500 juta.

---

## T30 — Adaptive Layout HP & Tablet *(Rev. 2)*
**Requirements:** R50, R5, R7

- [x] T30.1 `material3-window-size-class`, `UkuranLayar` + `LocalUkuranLayar` di `MainActivity`; Manifest tanpa paksaan orientasi (R50-AC1).
- [x] T30.2 `RailNavigasiUtama` ≥ 600 dp, bottom nav di Compact (R50-AC2).
- [x] T30.3 Split-pane kasir: `PanelKeranjang` + `KatalogKasir(tampilBilahKeranjang = false)` (R50-AC3).
- [x] T30.4 `DaftarDetail` untuk Riwayat, Produk, Piutang; Laporan dua kolom; `AdaptiveSheetOrDialog` untuk Modifier, Item Cepat, Split Bayar, PIN, menu Kelola/Akun, cicilan; batas lebar 720 dp (R50-AC4).
- [x] T30.5 Unit test `UkuranLayarTest`; tangkapan emulator `TangkapLayarAdaptifTest` (360×640 dp & 1024×768 dp) diperiksa manual (R50-AC5).
- [ ] T30.6 Uji di tablet fisik: rotasi saat transaksi berjalan, split-screen, keyboard fisik/barcode gun di split-pane.

