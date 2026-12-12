# Spesifikasi Produk — POS Pintar

| Atribut | Nilai |
|---|---|
| Nama aplikasi | POS Pintar |
| Package / applicationId | `com.pospintar.app` (debug: `com.pospintar.app.debug`) |
| Versi target | 1.0.0 (versionCode 1) |
| Status dokumen | Tahap 2 — implementasi Batch 6 selesai (kode, belum dikompilasi CI); riwayat di bagian 8, status per requirement di bagian 9 |
| Bahasa UI | Bahasa Indonesia |
| Dokumen terkait | `tasks.md` (folder yang sama) |

---

## 1. Gambaran Produk

POS Pintar adalah aplikasi kasir (Point of Sale) Android native untuk UMKM Indonesia. Satu aplikasi melayani dua jenis usaha:

- **Mode Ritel**: toko kelontong, minimarket, toko kosmetik. Fokus pada scan barcode, stok, dan transaksi cepat.
- **Mode F&B**: warung makan, kafe, kedai kopi. Fokus pada meja, bill terbuka, ronde pesanan, merge dan split bill.

Mode dapat diganti kapan saja di Pengaturan (per outlet), tanpa reinstall dan tanpa kehilangan data. Kedua mode memakai database, katalog, laporan, dan modul pembayaran yang sama.

### 1.1 Prinsip produk

1. **Offline-first.** Semua transaksi tersimpan lokal di Room lebih dulu. Koneksi internet hanya dibutuhkan untuk sinkronisasi antar perangkat (R43) dan pembayaran/verifikasi gateway (R39).
2. **Ringan.** Target APK rilis < 20 MB (naik dari < 15 MB pada Revisi 1 karena library native SQLCipher, lihat R35 dan R40). Tanpa Firebase, tanpa SDK iklan, tanpa library grafik berat, tanpa ML Kit, tanpa library HTTP pihak ketiga.
3. **Ramah pemula.** Onboarding 3 langkah, istilah sehari-hari, tombol besar, angka dalam format Rupiah.
4. **Aman secara default.** Izin minimal, database terenkripsi penuh (SQLCipher), PIN dan token terenkripsi, tanpa secret di kode.
5. **Jujur soal data.** Data hanya ada di HP sampai pengguna membuat backup file (R38) atau mengaktifkan sinkronisasi ke server miliknya (R43). Aplikasi tidak pernah mengklaim backup cloud otomatis.

### 1.2 Pengguna sasaran

| Peran | Deskripsi | Kebutuhan utama |
|---|---|---|
| Owner (Pemilik) | Pemilik usaha, bisa punya lebih dari satu outlet | Laporan laba, kontrol karyawan, pengaturan pembayaran |
| Manager | Kepala toko/shift | Kelola produk, stok, PO, promo, lihat laporan outlet |
| Kasir | Karyawan operasional | Transaksi cepat, buka/tutup shift |

### 1.3 Glosarium

| Istilah | Arti |
|---|---|
| Cart / Keranjang | Daftar item yang sedang dibeli sebelum checkout |
| Hold | Menyimpan keranjang sementara untuk dilanjutkan nanti |
| Bill terbuka | Tagihan meja F&B yang belum dibayar |
| Ronde | Satu gelombang pesanan tambahan pada bill yang sama |
| HPP | Harga Pokok Penjualan (modal per item) |
| Omzet | Total penjualan bersih setelah diskon, sebelum dikurangi HPP |
| PO | Purchase Order (pesanan pembelian ke supplier) |
| QRIS dinamis | Kode QR pembayaran yang memuat nominal transaksi tertentu |
| Stub | Implementasi kerangka (antarmuka + implementasi kosong/simulasi) tanpa koneksi nyata |
| Sync status | Penanda per record: `PENDING` (belum terkirim) atau `SYNCED` (sudah terkirim) |
| File backup `.posbak` | File backup database POS Pintar yang dienkripsi AES-256-GCM dengan password pilihan Owner (R38) |
| SAF | Storage Access Framework: pemilih file sistem Android untuk menyimpan/membuka file di folder pilihan pengguna (termasuk Google Drive bila aplikasinya terpasang) tanpa izin penyimpanan |
| SQLCipher | Ekstensi SQLite yang mengenkripsi seluruh file database (R40) |
| Kode pemulihan | Kode 12 karakter yang dibuat saat onboarding untuk mereset PIN Owner yang lupa (R41) |
| Verifikasi gateway | Konfirmasi status pembayaran langsung dari Midtrans/Xendit lewat polling `PaymentGateway.cekStatus` (R39) |
| Konfirmasi manual | Penandaan "sudah dibayar" oleh kasir tanpa verifikasi gateway; hanya jalur cadangan dengan syarat ketat (R39) |
| ESC/POS | Bahasa perintah standar printer struk thermal (R42) |
| Last-write-wins (LWW) | Aturan konflik sync: versi record dengan `updatedAt` terbaru yang dipakai (R43) |

---

## 2. Stack Teknis dan Arsitektur

### 2.1 Stack

| Area | Pilihan | Catatan |
|---|---|---|
| Bahasa | Kotlin (JVM target 17) | Sesuai `app/build.gradle.kts` |
| UI | Jetpack Compose + Material 3 | Navigation Compose untuk routing |
| Database lokal | Room 2.6.x + KSP | Sumber kebenaran tunggal (offline-first) |
| Enkripsi database | SQLCipher for Android (`net.zetetic:sqlcipher-android` 4.6.x) + `androidx.sqlite` via `SupportOpenHelperFactory` | Enkripsi penuh file DB (R40); menambah ±5–7 MB pada APK universal 2 ABI |
| Preferensi | DataStore Preferences | Pengaturan non-sensitif (mode, outlet aktif, onboarding, printer terpilih) |
| Penyimpanan sensitif | `androidx.security:security-crypto` (EncryptedSharedPreferences, MasterKey AES256-GCM) dibungkus antarmuka `SecureStore` | Hash PIN, hash kode pemulihan, kunci database, token sync, API key gateway |
| Kriptografi backup | `javax.crypto` bawaan platform (AES/GCM/NoPadding, PBKDF2WithHmacSHA256, SHA-256) | Tanpa library tambahan (R38) |
| Jaringan | `HttpURLConnection` bawaan platform dibungkus `HttpClient` internal, JSON dengan `org.json` bawaan | Untuk gateway (R39) dan sync REST (R43); hanya HTTPS |
| Printer | Bluetooth Classic RFCOMM/SPP bawaan platform + builder ESC/POS internal | Tanpa SDK printer pihak ketiga (R42) |
| Background | WorkManager | Antrean sync, pengecekan stok minimum, pengingat backup, cek ulang pembayaran gateway tertunda |
| Kamera | CameraX (camera2, lifecycle, view) | Preview + ImageAnalysis |
| Decoder barcode | ZXing core | Ringan, tanpa Google Play Services |
| Grafik | Compose Canvas (buatan sendiri) | Tanpa library chart eksternal |
| Async | Kotlin Coroutines + Flow | |
| DI | Manual (AppContainer) | Menghindari Hilt/Dagger demi ukuran dan kesederhanaan |
| minSdk / targetSdk / compileSdk | 26 / 34 / 34 | |
| Build rilis | R8 minify + shrinkResources aktif | |
| CI | GitHub Actions | Build APK debug + rilis (tanpa keystore di repo) |

### 2.2 Arsitektur

Pola MVVM + repository, satu modul `:app`, mengikuti paket yang sudah ada:

```
com.pospintar.app
├── data/            Entity Room, AppDatabase, konverter, seed demo
│   ├── dao/         DAO per agregat
│   ├── repository/  Repository (logika bisnis tingkat data, transaksi DB)
│   └── crypto/      DatabaseKeyProvider, migrasi DB tanpa enkripsi → SQLCipher
├── backup/          Format .posbak, BackupExporter, BackupRestorer, BackupReminderWorker
├── net/             HttpClient (HttpURLConnection), helper JSON
├── payment/         PaymentMethod, QrisGenerator, PaymentGateway (Midtrans/Xendit + stub), PaymentVerifier
├── printer/         PrinterManager (Bluetooth SPP), EscPosBuilder, ReceiptRenderer
├── sync/            SyncWorker, SyncApi (antarmuka), RestSyncApi, NoOpSyncApi, ConflictResolver
├── ui/
│   ├── theme/       Tema Material 3, warna, tipografi
│   ├── navigation/  NavHost, rute, guard peran
│   ├── screens/     Layar Compose per fitur
│   └── viewmodel/   ViewModel per layar
└── util/            Format Rupiah, kalkulator harga, hash PIN, kode pemulihan, logger aman
```

Paket `backup/`, `net/`, `printer/`, dan `data/crypto/` adalah paket baru dari Revisi 1.

Aturan arsitektur:

- UI tidak mengakses DAO langsung. UI → ViewModel → Repository → DAO.
- Semua operasi yang mengubah lebih dari satu tabel (checkout, retur, terima PO, merge/split bill) berjalan dalam satu `withTransaction` Room agar atomik.
- Semua nilai uang disimpan sebagai `Long` dalam satuan Rupiah penuh. Tidak ada `Float`/`Double` untuk uang.
- Waktu disimpan sebagai epoch millis (`Long`), ditampilkan dalam zona waktu perangkat.
- Setiap entity transaksional memiliki `outletId`, `createdAt`, `updatedAt`, `syncStatus`, dan `deletedAt` (penanda hapus lunak untuk sync).
- Primary key entity yang disinkronkan berupa UUID v4 (`String`), bukan auto-increment, agar unik lintas perangkat (R43). Ini ditetapkan sejak skema versi 1.
- Database Room selalu dibuka lewat SQLCipher dengan kunci dari `DatabaseKeyProvider` (R40). Tidak ada jalur yang membuka DB tanpa enkripsi di rilis.
- Kode jaringan (gateway, sync) hanya berjalan di luar main thread dan tidak pernah menjadi syarat transaksi tunai atau konfirmasi manual.

### 2.3 Model data inti (ringkas)

| Entity | Field penting |
|---|---|
| `Outlet` | id, nama, alamat, mode (`RETAIL`/`FNB`) |
| `User` | id, nama, peran (`OWNER`/`MANAGER`/`CASHIER`), outletId (null = semua outlet untuk owner), aktif |
| `Category` | id, outletId, nama, urutan |
| `Product` | id, outletId, categoryId, nama, sku, barcode (unik per outlet, opsional), hargaJual, hpp, stok, stokMinimum, lacakStok, tipe (`RETAIL`/`MENU`), aktif |
| `StockMovement` | id, productId, jenis (`SALE`/`RETURN`/`PURCHASE`/`ADJUSTMENT`), qty (+/-), refId, catatan |
| `DiningTable` | id, outletId, nomor, status (`EMPTY`/`OCCUPIED`), billAktifId |
| `Order` (bill/transaksi) | id, outletId, nomorStruk, tableId?, customerId?, shiftId, kasirId, status (`OPEN`/`HELD`/`PAID`/`VOID`/`MERGED`), subtotal, diskon, total, catatan, perluCekMutasi (true jika ada pembayaran konfirmasi manual yang belum dicek, R39) |
| `OrderItem` | id, orderId, productId, namaSnapshot, hargaSnapshot, hppSnapshot, qty, ronde, diskonItem |
| `Payment` | id, orderId, metode (`CASH`/`CARD`/`EWALLET`/`QRIS`), jumlah, kembalian, referensi, status (`PENDING`/`SUCCESS`/`FAILED`/`EXPIRED`), verifikasi (`TUNAI`/`GATEWAY`/`MANUAL`/`DEMO`), penyedia (`MIDTRANS`/`XENDIT`/null), gatewayOrderId, empatDigitTerakhir, alasanManual, disetujuiOleh (userId), dicekMutasiOleh, dicekMutasiPada |
| `Supplier` | id, nama, telepon, alamat |
| `PurchaseOrder` / `PurchaseOrderItem` | id, supplierId, status (`DRAFT`/`ORDERED`/`RECEIVED`/`CANCELLED`), item, qty, hargaBeli |
| `Expense` | id, outletId, kategori, jumlah, tanggal, catatan (untuk laba bersih & arus kas) |
| `Shift` | id, kasirId, outletId, mulai, selesai, modalAwal, kasAkhirTercatat, kasAkhirSistem, selisih |
| `CashMovement` | id, shiftId, jenis (`IN`/`OUT`), jumlah, alasan |
| `Customer` | id, nama, telepon (unik), member, poin |
| `Promo` | id, outletId, jenis (`BUY1GET1`), productId, mulai, selesai, aktif |
| `Voucher` | id, kode (unik), jenis (`NOMINAL`/`PERSEN`), nilai, minBelanja, maksPotongan, kuota, terpakai, berlakuSampai |
| `SyncQueue` | id, entityType, entityId, operasi (`UPSERT`/`DELETE`), payload JSON, updatedAt, percobaan, terakhirError |
| `SyncCursor` | outletId, cursorPull terakhir, waktuSyncTerakhir (R43) |
| `PointLedger` | id, customerId, orderId, jumlah (+/-), jenis (`EARN`/`REDEEM`/`REVERSAL`) — saldo poin = Σ ledger, agar aman disinkronkan (R43) |
| `AuditLog` | id, outletId, userId, aksi (contoh void, hapus hold, kurangi item ronde, konfirmasi manual pembayaran, reset PIN via kode pemulihan, restore backup), refId, alasan, waktu |

---

## 3. Requirements

Format setiap requirement: deskripsi singkat, lalu **Kriteria penerimaan (AC)** yang dapat diuji. Kata "HARUS" berarti wajib untuk versi 1.0.

### A. Platform dan Pengalaman Umum

#### R1 — Platform dan stack teknis
Aplikasi dibangun native Android dengan stack pada bagian 2.1.

**AC:**
1. Aplikasi terpasang dan berjalan di Android 8.0 (API 26) sampai Android 14 (API 34).
2. Seluruh UI dibuat dengan Jetpack Compose Material 3; tidak ada layout XML untuk layar (kecuali resource wajib seperti tema launcher).
3. Tidak ada dependensi Firebase, SDK iklan, ML Kit, atau library grafik pihak ketiga.
4. Build rilis memakai R8 minify dan shrinkResources (lihat R35).

#### R2 — Onboarding 3 langkah
Pengguna baru dapat mulai berjualan setelah tepat 3 langkah onboarding.

**AC:**
1. Langkah 1: pilih jenis usaha (Ritel atau F&B). Langkah 2: isi nama usaha/outlet (boleh memakai nama demo). Langkah 3: pilih "Mulai dengan data demo" atau "Mulai kosong". Setelah langkah 3, layar keamanan satu kali "Simpan Kode Pemulihan" (R41) dan peringatan kunci database (R40-AC6) tampil, lalu pengguna masuk ke layar login PIN. Layar keamanan ini bukan langkah input usaha sehingga tidak dihitung sebagai langkah onboarding.
2. Indikator progres "Langkah X dari 3" tampil di setiap langkah; tombol Kembali tersedia di langkah 2 dan 3.
3. Onboarding hanya tampil sekali; status selesai disimpan di DataStore. Onboarding tidak tampil lagi setelah aplikasi ditutup dan dibuka ulang.
4. Onboarding tidak meminta izin kamera atau izin apa pun.
5. Langkah 1 menyediakan tautan "Sudah punya file backup? Pulihkan" yang membuka alur restore `.posbak` (R38) tanpa melewati langkah 2–3.

#### R3 — Bahasa Indonesia dan format lokal
**AC:**
1. Semua teks UI berasal dari `strings.xml` dalam Bahasa Indonesia; tidak ada string UI hardcode di kode Compose.
2. Nominal uang tampil sebagai `Rp12.500` (pemisah ribuan titik, tanpa desimal).
3. Tanggal tampil format Indonesia, contoh `4 Des 2024, 14.05`.
4. Pesan error memakai bahasa sehari-hari, contoh "Stok Mie Goreng tinggal 0", bukan kode teknis.

#### R4 — Mode usaha switchable (Ritel / F&B)
**AC:**
1. Mode tersimpan per outlet dan dapat diganti oleh Owner/Manager di Pengaturan.
2. Mode Ritel: layar utama kasir = grid produk + tombol scan; menu Meja disembunyikan.
3. Mode F&B: layar utama = denah/daftar meja, dengan opsi "Pesanan Bawa Pulang" (tanpa meja) yang memakai layar kasir yang sama.
4. Pergantian mode tidak menghapus data. Bill F&B yang masih terbuka tetap tersimpan dan muncul lagi saat kembali ke mode F&B; aplikasi menampilkan peringatan jika ada bill terbuka saat mode diganti.

### B. POS Core

#### R5 — Grid produk, pencarian, dan filter kategori
**AC:**
1. Produk aktif tampil dalam grid (minimal 3 kolom di ponsel potret, menyesuaikan lebar layar) berisi nama, harga, dan indikator stok.
2. Chip kategori di atas grid; memilih chip memfilter produk; chip "Semua" menampilkan semua.
3. Kotak cari memfilter berdasarkan nama, SKU, atau barcode (tidak peka huruf besar/kecil), hasil muncul ≤ 300 ms setelah berhenti mengetik pada 1.000 produk.
4. Produk dengan stok 0 (dan `lacakStok = true`) tampil redup dengan label "Habis".
5. Mengetuk produk menambah 1 unit ke keranjang.

#### R6 — Scan barcode dengan kamera HP
**AC:**
1. Tombol scan membuka layar kamera (CameraX + ZXing) dan meminta izin `CAMERA` saat itu juga jika belum diberikan (lihat R32).
2. Mendukung minimal EAN-13, EAN-8, UPC-A, UPC-E, Code 128, dan QR Code.
3. Barcode yang cocok menambah produk ke keranjang, dengan bunyi/getar singkat dan kamera tetap terbuka untuk scan berikutnya (mode scan beruntun). Barcode yang sama tidak dihitung dua kali dalam jeda 1,5 detik.
4. Barcode tidak dikenal menampilkan pilihan "Tambah sebagai produk baru" (hanya Owner/Manager) atau "Tutup".
5. Jika izin ditolak, aplikasi tetap berfungsi dan menampilkan input barcode manual serta penjelasan cara mengaktifkan izin.
6. Kamera dilepas (unbind) saat layar scan ditutup atau aplikasi masuk background.
7. Layar scan yang sama dipakai ulang di form produk (R18) untuk mengisi kolom barcode.

#### R7 — Keranjang (cart)
**AC:**
1. Keranjang menampilkan item, qty, harga satuan, subtotal per baris, total diskon, dan total akhir.
2. Qty dapat ditambah/dikurangi/diketik langsung; qty 0 menghapus baris setelah konfirmasi.
3. Catatan per item (contoh "tanpa es") dapat diisi.
4. Jika stok tidak cukup dan pengaturan "Izinkan stok minus" mati (default), penambahan qty ditolak dengan pesan berisi sisa stok.
5. Total dihitung ulang otomatis setiap perubahan, memakai urutan perhitungan harga di R31-AC5.
6. Keranjang aktif bertahan jika aplikasi ditutup paksa (disimpan sebagai Order status `OPEN` di Room).

#### R8 — Hold dan resume transaksi
**AC:**
1. Tombol "Tahan" menyimpan keranjang sebagai Order status `HELD` dengan label opsional (contoh nama pembeli) dan mengosongkan keranjang.
2. Daftar transaksi ditahan menampilkan label, waktu, jumlah item, dan total.
3. "Lanjutkan" memuat kembali transaksi ke keranjang. Jika keranjang aktif tidak kosong, aplikasi menawarkan untuk menahan keranjang aktif terlebih dahulu.
4. Transaksi ditahan dapat dihapus (status `VOID`) dengan konfirmasi; hapus tercatat di log audit dengan nama pengguna.
5. Stok tidak berkurang selama transaksi berstatus `HELD`; stok baru berkurang saat checkout.

#### R9 — Checkout dan struk
**AC:**
1. Checkout menampilkan ringkasan, pilihan metode pembayaran (R15), dan tombol bayar.
2. Saat pembayaran sukses, dalam satu transaksi database: Order menjadi `PAID`, Payment tersimpan, stok berkurang (R19), poin pelanggan bertambah (R28), kuota voucher berkurang (R31), dan entri `SyncQueue` dibuat.
3. Nomor struk unik per outlet, format `OUTLETKODE-YYYYMMDD-NNNN`, berurutan per hari. Jika sinkronisasi antar perangkat aktif (R43), kode perangkat 2 karakter disisipkan (`OUTLETKODE-KP-YYYYMMDD-NNNN`) agar nomor tetap unik lintas perangkat.
4. Struk tampil di layar dan dapat dibagikan sebagai teks/gambar lewat share sheet Android (WhatsApp, dll.) tanpa izin penyimpanan. Jika printer Bluetooth dikonfigurasi, struk juga dapat dicetak (R42).
5. Checkout ditolak bila tidak ada shift terbuka untuk kasir tersebut (R26), dengan tombol pintas "Buka Shift", kecuali buka shift otomatis aktif (R26-AC7).
6. Transaksi `PAID` dapat di-void hanya oleh Owner/Manager (atau kasir dengan persetujuan PIN Manager); void mengembalikan stok dan mencatat alasan.
7. Retur item dari transaksi `PAID` menambah stok (R19) dan tercatat sebagai arus kas keluar.

#### R10 — Kasir offline dan antrean sinkronisasi
*Diubah pada Revisi 1: AC5 tidak lagi menetapkan `NoOpSyncApi` sebagai satu-satunya implementasi rilis.*

**AC:**
1. Semua fitur kasir (katalog, scan, keranjang, checkout tunai/kartu/e-wallet manual, meja, shift, laporan) berfungsi penuh tanpa internet.
2. Setiap record transaksional baru atau yang diubah memiliki `syncStatus = PENDING` dan entri di tabel `SyncQueue`.
3. `SyncWorker` (WorkManager) dijadwalkan unik dengan constraint `NetworkType.CONNECTED`, berjalan periodik (minimal tiap 15 menit) dan dipicu sekali setelah checkout; memakai backoff eksponensial saat gagal.
4. Setelah server mengonfirmasi, record diubah ke `SYNCED` dan entri antrean dihapus. Kegagalan menambah `percobaan` dan menyimpan pesan error tanpa data sensitif.
5. `SyncApi` adalah antarmuka dengan dua implementasi rilis: `RestSyncApi` (klien REST ke backend sinkronisasi milik owner, R43) dipakai bila URL dan token backend sudah diisi di Pengaturan Owner (R44); `NoOpSyncApi` dipakai hanya selama backend belum dikonfigurasi, mengembalikan "belum dikonfigurasi" sehingga record tetap `PENDING` dan aplikasi menampilkan status "Sinkronisasi antar perangkat belum aktif" (R44-AC4). Implementasi palsu (`FakeSyncApi`) untuk pengujian membuktikan transisi `PENDING → SYNCED`.
6. Layar Pengaturan menampilkan jumlah record pending dan waktu sync terakhir; indikator kecil di app bar menunjukkan status online/offline.
7. Data tidak pernah hilang karena gagal sync; tidak ada record yang dihapus dari tabel utama oleh proses sync.

### C. F&B

#### R11 — Manajemen meja
**AC:**
1. Owner/Manager dapat menambah, mengubah nomor/nama, dan menghapus meja (hapus ditolak jika meja sedang terisi).
2. Layar meja menampilkan grid kartu meja dengan nomor dan status: **Kosong** (warna netral) atau **Terisi** (warna aksen, plus total bill berjalan dan durasi sejak dibuka).
3. Status meja berubah otomatis: menjadi Terisi saat bill dibuka, kembali Kosong saat bill lunas, di-void, atau dipindah/digabung.
4. Nomor meja unik per outlet.

#### R12 — Bill per meja dan ronde pesanan
**AC:**
1. Mengetuk meja kosong membuka bill baru (Order `OPEN` terkait meja); mengetuk meja terisi membuka bill yang sedang berjalan.
2. "Tambah Pesanan" menambah item sebagai ronde baru (ronde 1, 2, 3, ...). Item dikelompokkan per ronde di tampilan bill.
3. Item ronde yang sudah dikirim ("Kirim ke Dapur/Simpan Ronde") tidak dapat dikurangi oleh Kasir tanpa PIN Manager; pengurangan tercatat di log audit.
4. Bill terbuka dapat dipindah ke meja kosong lain.
5. Bill terbuka bertahan setelah aplikasi ditutup dan perangkat di-restart.
6. Stok item menu dengan `lacakStok = true` berkurang saat checkout bill, bukan saat ronde disimpan.

#### R13 — Merge bill
**AC:**
1. Dari bill terbuka, pengguna memilih satu atau lebih bill terbuka lain untuk digabung.
2. Semua item pindah ke bill tujuan dengan nomor ronde dan catatan dipertahankan; bill asal berstatus `MERGED` dengan referensi ke bill tujuan; meja asal menjadi Kosong.
3. Total bill tujuan = jumlah total semua bill yang digabung (sebelum diskon tingkat bill dihitung ulang).
4. Operasi berlangsung atomik; jika gagal, tidak ada bill yang berubah.

#### R14 — Split bill
**AC:**
1. Mode **per item**: pengguna memindahkan item (atau sebagian qty item) ke sub-bill baru; setiap sub-bill dibayar terpisah dengan metode berbeda.
2. Mode **bagi rata**: total dibagi N orang (2–20). Pembagian memakai Rupiah bulat; sisa pembulatan dibebankan ke bagian pertama sehingga jumlah semua bagian sama persis dengan total.
3. Meja kembali Kosong hanya setelah semua bagian lunas.
4. Laporan menghitung split bill sebagai satu transaksi penjualan dengan beberapa pembayaran (tidak menggandakan omzet).

### D. Pembayaran

#### R15 — Metode pembayaran
**AC:**
1. Metode tersedia: **Tunai**, **Kartu Debit/Kredit**, **E-Wallet** (GoPay, OVO, DANA, ShopeePay, LinkAja sebagai pilihan label), dan **QRIS**.
2. Tunai: input uang diterima dengan tombol nominal cepat (uang pas, Rp10.000, Rp20.000, Rp50.000, Rp100.000, ditambah saran pembulatan sisa tagihan ke atas ke kelipatan Rp5.000, Rp10.000, Rp50.000, dan Rp100.000 berikutnya; nominal tetap tetap tampil walau di bawah sisa untuk bayar sebagian, nominal yang sama dengan sisa tidak ditampilkan karena sudah ada tombol uang pas, dan tidak ada nominal ganda) dan kembalian otomatis; pembayaran ditolak jika uang diterima < total.
3. Kartu dan E-Wallet: jika gateway terkonfigurasi dan perangkat online, pembayaran E-Wallet diarahkan ke QRIS gateway yang diverifikasi otomatis (R39). Konfirmasi manual ("Konfirmasi Diterima") untuk E-Wallet hanya tersedia sebagai jalur cadangan, dan untuk Kartu via EDC bank (yang tidak dapat diverifikasi aplikasi) selalu memakai aturan konfirmasi manual R39-AC6–AC10: nomor referensi dan 4 digit terakhir wajib, PIN Manager di atas batas nominal, tercatat di AuditLog, dan bertanda "belum terverifikasi gateway".
4. Pembayaran campuran (split tender, contoh sebagian tunai sebagian QRIS) didukung; transaksi `PAID` hanya jika jumlah pembayaran berstatus `SUCCESS` ≥ total, dengan status `SUCCESS` hanya berasal dari tunai terkonfirmasi, status gateway `SUCCESS`, atau konfirmasi manual yang memenuhi R39.
5. Owner dapat mengaktifkan/menonaktifkan tiap metode di Pengaturan.

#### R16 — QRIS dinamis sesuai nominal
**AC:**
1. QR yang tampil selalu memuat nominal transaksi yang sedang dibayar (bukan QR statis tanpa nominal).
2. Sumber QR menurut prioritas:
   a. **Gateway** (Midtrans/Xendit, R17) jika API key terisi dan perangkat online: aplikasi meminta QRIS dinamis ke gateway lewat antarmuka `PaymentGateway`, lalu status diverifikasi otomatis dengan polling (R39). Ini jalur utama.
   b. **QRIS statis merchant + nominal**: jika owner menempelkan payload QRIS statis miliknya di Pengaturan, aplikasi menyusun payload dinamis sesuai standar EMVCo/QRIS (mengubah tag 01 menjadi `12`, menambahkan tag 54 nominal, menghitung ulang CRC16-CCITT tag 63). Jalur ini tidak dapat diverifikasi otomatis, sehingga konfirmasinya mengikuti aturan konfirmasi manual R39-AC6–AC10.
   c. **Mode Demo**: jika belum ada konfigurasi, QR berisi payload contoh dengan label jelas "DEMO — bukan pembayaran sungguhan". Konfirmasinya diperlakukan sebagai konfirmasi manual (R39) dengan `verifikasi = DEMO` dan label "DEMO" di struk.
3. QR dirender lokal dengan ZXing (tanpa jaringan) dan tampil bersama nominal, nama merchant, serta hitung mundur kedaluwarsa (default 15 menit).
4. Kedaluwarsa membuat Payment `EXPIRED`, pembatalan atau penolakan membuat Payment `FAILED`; kasir dapat membuat QR baru.
5. Validator payload QRIS (CRC, panjang tag) memiliki unit test dengan vektor uji.

#### R17 — Integrasi Midtrans / Xendit (QRIS dan cek status)
*Diubah pada Revisi 1: dari stub tanpa jaringan menjadi klien nyata untuk buat QRIS, cek status, dan batal; stub tetap ada untuk test dan Mode Demo.*

**AC:**
1. Antarmuka `PaymentGateway` mendefinisikan operasi: `buatQris`, `cekStatus`, `batalkan`. Implementasi nyata `MidtransGateway` dan `XenditGateway` memanggil API publik penyedia lewat HTTPS (`HttpClient`, timeout 10 detik per permintaan). Implementasi `MidtransGatewayStub` dan `XenditGatewayStub` tetap tersedia untuk unit test dan Mode Demo, tanpa panggilan jaringan.
2. Pengaturan → Pembayaran menyediakan pilihan penyedia (Tidak ada / Midtrans / Xendit), mode (Sandbox/Production), kolom Server Key / Secret Key (input tersamar), dan tombol "Tes Koneksi" yang melakukan satu panggilan baca ke API penyedia dan menampilkan "Terhubung" atau alasan gagal dalam bahasa sehari-hari (contoh "Key ditolak penyedia", "Tidak ada internet").
3. API key disimpan hanya di EncryptedSharedPreferences (R33), tidak pernah ditampilkan utuh setelah disimpan (hanya 4 karakter terakhir), dan dapat dihapus.
4. **Tidak ada API key, secret, client key, atau URL webhook rahasia yang di-hardcode** di kode, `gradle.properties`, `BuildConfig`, resource, maupun workflow CI. Hanya URL dasar publik API penyedia (sandbox dan production) yang boleh menjadi konstanta. Pemeriksaan grep otomatis di CI menggagalkan build jika pola key terdeteksi (R34).
5. Hanya Owner yang dapat melihat dan mengubah pengaturan gateway.
6. Status penyedia dipetakan ke status internal `PENDING`/`SUCCESS`/`FAILED`/`EXPIRED` oleh fungsi pemetaan murni yang diuji unit test (contoh Midtrans `settlement`/`capture` → `SUCCESS`, `pending` → `PENDING`, `deny`/`cancel`/`failure` → `FAILED`, `expire` → `EXPIRED`; status tak dikenal → tetap `PENDING`, tidak pernah `SUCCESS`).
7. Aplikasi menampilkan peringatan sekali saat Owner menyimpan key: "Key ini memberi akses ke akun pembayaran Anda. Gunakan key dengan izin terbatas bila penyedia menyediakannya." (lihat temuan F7).

### E. Inventory

#### R18 — Produk, kategori, dan barcode (CRUD)
**AC:**
1. Owner/Manager dapat membuat, membaca, mengubah, dan menonaktifkan produk; hapus permanen hanya untuk produk tanpa riwayat transaksi (selain itu diarsipkan/nonaktif).
2. Field wajib: nama, kategori, harga jual. Field opsional: SKU, barcode, HPP, stok awal, stok minimum, lacak stok, tipe (Ritel/Menu).
3. Validasi: harga jual ≥ 0, HPP ≥ 0, barcode unik per outlet (pesan error jika duplikat), nama 1–60 karakter.
4. Barcode dapat diketik manual atau diisi lewat scan (R6-AC7).
5. Kategori CRUD dengan urutan tampil yang dapat diatur; kategori yang masih berisi produk tidak dapat dihapus.
6. Perubahan harga tidak mengubah transaksi lama (harga & HPP disimpan sebagai snapshot di `OrderItem`).

#### R19 — Stok real-time dan mutasi
**AC:**
1. Stok berkurang saat checkout (jenis `SALE`), bertambah saat retur (`RETURN`), bertambah saat PO diterima (`PURCHASE`), dan berubah lewat penyesuaian manual/stok opname (`ADJUSTMENT`, wajib alasan).
2. Setiap perubahan stok tercatat di `StockMovement` dan terjadi dalam transaksi database yang sama dengan dokumen sumbernya.
3. Tampilan stok di grid kasir dan daftar produk diperbarui otomatis (Flow Room) tanpa refresh manual.
4. Riwayat mutasi per produk dapat dilihat dengan filter jenis dan tanggal.
5. Invarian: stok produk = stok awal + Σ qty `StockMovement`; diuji dengan unit test.
6. Produk dengan `lacakStok = false` (contoh menu racikan) tidak mengubah stok.

#### R20 — Peringatan stok minimum (low-stock alert)
**AC:**
1. Setiap produk memiliki `stokMinimum` (default 0 = nonaktif).
2. Saat stok ≤ stokMinimum, produk tampil dengan badge "Stok Menipis" di daftar produk dan muncul di kartu "Stok Menipis" di dashboard.
3. Notifikasi lokal dikirim sekali saat stok pertama kali melewati batas (tidak berulang sampai stok naik di atas batas lalu turun lagi). Di Android 13+ izin `POST_NOTIFICATIONS` diminta hanya saat owner mengaktifkan notifikasi stok di Pengaturan; jika ditolak, peringatan dalam aplikasi tetap berjalan.
4. Dari daftar stok menipis, tombol "Buat PO" membuat draft PO berisi produk tersebut (R21).

#### R21 — Supplier dan Purchase Order sederhana
**AC:**
1. CRUD supplier (nama wajib; telepon, alamat, catatan opsional).
2. PO berisi supplier, tanggal, daftar item (produk, qty, harga beli), dan total. Status: `DRAFT` → `ORDERED` → `RECEIVED`, atau `CANCELLED`.
3. "Terima Barang" menambah stok sesuai qty diterima (boleh berbeda dari qty pesanan), mencatat `StockMovement` jenis `PURCHASE`, dan opsional memperbarui HPP produk dengan harga beli terakhir.
4. PO `RECEIVED` tidak dapat diubah; PO dapat dibagikan sebagai teks (contoh ke WhatsApp supplier).
5. Pembayaran PO tercatat sebagai arus kas keluar di laporan (R23).

### F. Laporan

#### R22 — Omzet, laba kotor, laba bersih
**AC:**
1. **Omzet** = Σ total transaksi `PAID` (setelah semua diskon) dikurangi retur pada periode.
2. **Laba kotor** = omzet − Σ (hppSnapshot × qty) item terjual pada periode.
3. **Laba bersih** = laba kotor − Σ pengeluaran operasional (`Expense`) pada periode. Pengguna dapat mencatat pengeluaran (contoh listrik, gaji, sewa) dengan kategori.
4. Transaksi `VOID`, `HELD`, `OPEN`, dan `MERGED` tidak dihitung.
5. Hasil perhitungan cocok dengan perhitungan manual pada data uji (diuji unit test terhadap dataset tetap).
6. Keputusan Owner 1: untuk menu ber-resep, `Product.hpp` (dan karena itu hppSnapshot penjualan baru) = HPP per porsi lengkap = bahan + tenaga kerja + overhead, sama persis dengan "HPP per porsi" di layar Hitung HPP (satu fungsi bersama `hitungHppPorsiProduk`/`hitungRincianHppPorsi` di util/HitungHpp.kt). Produk tanpa resep tetap memakai HPP manual yang diketik (biaya lain tidak ditambahkan). Penjualan lama tetap memakai hppSnapshot lamanya (tidak pernah ditulis ulang). Setelah pembaruan aplikasi, HPP semua menu ber-resep dihitung ulang sekali saat start; setelah restore backup berhasil, hitung ulang langsung dijalankan (cadangan: start berikutnya bila gagal). Rumus laba bersih tidak berubah (laba kotor − pengeluaran); laporan memberi catatan agar tenaga kerja/overhead yang sudah masuk HPP menu ber-resep tidak dicatat lagi sebagai `Expense` (mencegah terhitung dua kali). Kartu "Rasio HPP (Food Cost)" di laporan memakai HPP tercatat ini; untuk menu ber-resep angkanya sudah termasuk tenaga kerja dan overhead.

#### R23 — Arus kas dan periode laporan
**AC:**
1. Filter periode: Hari ini, Minggu ini (Senin–Minggu), Bulan ini, dan rentang tanggal kustom.
2. Arus kas menampilkan kas masuk (per metode pembayaran) dan kas keluar (pengeluaran, pembayaran PO, retur, kas keluar shift), serta saldo bersih.
3. Laporan dapat difilter per outlet (Owner dapat memilih "Semua Outlet").
4. Laporan dapat dibagikan sebagai teks ringkas dan diekspor CSV lewat share sheet (tanpa izin penyimpanan).
5. Laporan bulan berjalan dengan 10.000 transaksi tampil ≤ 2 detik di perangkat kelas menengah (agregasi dengan query SQL, bukan di memori).

#### R24 — Produk terlaris dan grafik sederhana
**AC:**
1. Daftar 10 produk terlaris per periode, dapat diurutkan berdasarkan qty atau omzet.
2. Grafik batang omzet per hari (periode mingguan/bulanan) dan grafik batang per jam (harian), dibuat dengan Compose Canvas.
3. Grafik memiliki label sumbu dalam format Rupiah ringkas (contoh "1,2 jt") dan deskripsi aksesibilitas (contentDescription) berisi ringkasan angka.
4. Periode tanpa data menampilkan pesan kosong yang ramah, bukan grafik kosong.

### G. Karyawan dan Multi-Outlet

#### R25 — Login PIN dan hak akses per peran
**AC:**
1. Layar login menampilkan daftar pengguna aktif outlet dan papan angka PIN 4–6 digit.
2. Hak akses minimum:

   | Fitur | Owner | Manager | Kasir |
   |---|:-:|:-:|:-:|
   | Transaksi, hold, meja, shift sendiri | ✔ | ✔ | ✔ |
   | Void/retur, kurangi item ronde terkirim | ✔ | ✔ | Butuh PIN Manager |
   | Produk, kategori, stok, supplier, PO | ✔ | ✔ | Lihat saja |
   | Promo, voucher, pelanggan | ✔ | ✔ | Pilih pelanggan saja |
   | Laporan | ✔ semua outlet | ✔ outlet sendiri | Ringkasan shift sendiri |
   | Kelola karyawan | ✔ | Kasir saja | ✘ |
   | Pengaturan pembayaran/gateway, outlet, mode | ✔ | Mode saja | ✘ |
   | Backup/restore `.posbak`, pengaturan sinkronisasi, kode pemulihan | ✔ | ✘ | ✘ |
   | Konfirmasi manual pembayaran di atas batas nominal (R39) | ✔ | ✔ | Butuh PIN Manager |
   | Tandai "Sudah dicek di mutasi" (R39) | ✔ | ✔ | ✘ |
   | Pilih/atur printer struk (R42) | ✔ | ✔ | Cetak & cetak ulang saja |

3. Pembatasan diterapkan di lapisan ViewModel/Repository dan navigasi (bukan hanya menyembunyikan tombol).
4. Setelah 5 kali PIN salah berturut-turut, login pengguna tersebut dikunci 30 detik, lalu bertambah dua kali lipat untuk kegagalan berikutnya.
5. Sesi terkunci otomatis setelah tidak aktif (default 5 menit, dapat diatur) dan kembali ke layar PIN tanpa kehilangan keranjang.
6. Owner dapat menambah, menonaktifkan, dan mereset PIN karyawan. Minimal satu Owner aktif harus selalu ada. Jika Owner sendiri lupa PIN, pemulihan memakai kode pemulihan (R41).

#### R26 — Shift kasir
**AC:**
1. Buka shift: kasir mengisi modal awal (kas di laci).
2. Selama shift: kas masuk/keluar non-penjualan dapat dicatat dengan alasan.
3. Tutup shift: kasir mengisi kas akhir hasil hitung fisik. Sistem menghitung **kas seharusnya** = modal awal + penjualan tunai + kas masuk − kas keluar − kembalian/retur tunai, lalu **selisih** = kas akhir − kas seharusnya (positif = lebih, negatif = kurang).
4. Ringkasan tutup shift menampilkan penjualan per metode pembayaran, jumlah transaksi, dan selisih; dapat dibagikan.
5. Satu kasir hanya boleh punya satu shift terbuka per outlet; shift tidak dapat ditutup jika masih ada transaksi `OPEN` miliknya di luar bill meja (aplikasi menawarkan Tahan atau Void).
6. Riwayat shift dapat dilihat Owner/Manager.
7. Buka shift otomatis (default aktif, diatur Owner/Manager di layar Shift): bila kasir belum membuka shift, shift dibuka di transaksi pembayaran yang sama saat transaksi pertama lunas, dengan modal awal = kas akhir tercatat shift terakhir outlet (0 bila belum ada). AuditLog `BUKA_SHIFT` mencatat "otomatis". Modal awal shift terbuka dapat diubah dengan AuditLog `UBAH_MODAL_SHIFT` (nilai lama → baru). Hanya untuk pengguna aktif; bila dimatikan, berlaku AC5 di R9 (checkout ditolak).
8. Pengingat tutup shift (opsional, diatur Owner/Manager): pada jam yang dipilih, pengguna yang shift-nya masih terbuka melihat pop-up "Tutup shift sekarang?" dengan pilihan Tutup shift (membuka dialog tutup shift, kas akhir tetap diisi) atau Nanti (tunda 30 menit). Saat aplikasi tertutup, WorkManager menampilkan notifikasi tanpa data sensitif. Shift tidak pernah ditutup otomatis.

#### R27 — Multi-outlet, dashboard, dan outlet switcher
*Diubah pada Revisi 1: AC4 dan AC6 (multi-outlet lintas perangkat bila backend sync aktif).*

**AC:**
1. Owner dapat menambah outlet (nama, alamat, kode struk, mode).
2. Outlet switcher di app bar (khusus Owner, dan Manager yang ditugaskan ke >1 outlet) mengganti outlet aktif; semua data kasir, produk, meja, dan laporan mengikuti outlet aktif.
3. Dashboard Owner menampilkan per outlet: omzet hari ini, jumlah transaksi, laba kotor, dan stok menipis, serta total gabungan.
4. *Diubah pada Revisi 1.* Multi-outlet lintas perangkat berlaku bila backend sinkronisasi aktif (R43, R44): data outlet dari perangkat lain yang sudah tersinkron ikut tampil di dashboard dan laporan, dengan label "Data per [waktu sync terakhir]" per outlet. Bila backend belum dikonfigurasi, multi-outlet hanya mencakup outlet yang datanya ada di perangkat ini, dan dashboard menampilkan "Sinkronisasi antar perangkat belum aktif — data outlet lain tidak terlihat" beserta tombol menuju backup file (R38).
5. Data satu outlet tidak bocor ke outlet lain: setiap query transaksional difilter `outletId` (diuji).
6. Total gabungan dashboard dan laporan "Semua Outlet" dihitung dari data lokal yang sudah tersinkron; data yang belum masuk dari perangkat lain tidak diperkirakan atau diisi angka tebakan.

### H. CRM dan Promo

#### R28 — Pelanggan dan poin loyalty
**AC:**
1. CRUD pelanggan (nama wajib, nomor HP unik opsional, status member).
2. Pelanggan dapat dipilih/ditambah cepat di keranjang dengan cari nama atau nomor HP.
3. Poin bertambah saat transaksi `PAID`: default 1 poin per Rp10.000 total (dibulatkan ke bawah), rasio dapat diatur owner.
4. Penukaran poin sebagai potongan: default 1 poin = Rp100, maksimal 50% total transaksi; rasio dapat diatur.
5. Void transaksi membatalkan poin yang diperoleh dan mengembalikan poin yang dipakai.
6. Riwayat transaksi dan poin per pelanggan dapat dilihat.
7. Saldo poin dihitung dari `PointLedger` (Σ jumlah), bukan ditimpa langsung, agar perolehan poin dari beberapa perangkat tidak saling menimpa saat sinkronisasi (R43).

#### R29 — Diskon member
**AC:**
1. Owner/Manager menetapkan persentase diskon member (0–100%, default 0%) per outlet.
2. Diskon otomatis berlaku saat pelanggan berstatus member dipilih di keranjang, dan tampil sebagai baris terpisah.
3. Diskon member tidak berlaku pada item yang sudah gratis karena promo Buy 1 Get 1.

#### R30 — Promo Buy 1 Get 1
**AC:**
1. Promo dibuat per produk dengan periode berlaku (tanggal mulai–selesai) dan status aktif.
2. Untuk setiap 2 unit produk yang sama di keranjang, 1 unit gratis (contoh qty 5 → bayar 3, gratis 2).
3. Item gratis tampil dengan label "Promo B1G1" dan potongan terlihat di keranjang dan struk.
4. Promo kedaluwarsa atau nonaktif tidak diterapkan.
5. Produk berpromo menampilkan badge "B1G1" di grid kasir.

#### R31 — Voucher
**AC:**
1. Voucher punya kode unik (tidak peka huruf besar/kecil), jenis nominal atau persen, nilai, minimal belanja, maksimal potongan (untuk persen), kuota, dan tanggal kedaluwarsa.
2. Kode yang salah, kedaluwarsa, kuota habis, atau di bawah minimal belanja ditolak dengan alasan yang jelas.
3. Satu voucher per transaksi.
4. Kuota terpakai bertambah hanya saat transaksi `PAID` dan berkurang kembali jika transaksi di-void.
5. **Urutan perhitungan harga** (berlaku global): (1) subtotal harga item → (2) potongan Buy 1 Get 1 → (3) diskon member → (4) voucher → (5) penukaran poin. Total tidak pernah negatif. Urutan ini diuji unit test dengan kombinasi semua promo.

### I. Keamanan

#### R32 — Izin minimal
*Diubah pada Revisi 1: tambah izin Bluetooth untuk printer (R42).*

**AC:**
1. Manifest hanya mendeklarasikan `CAMERA`, `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS` (Android 13+), serta izin Bluetooth untuk printer: `BLUETOOTH_CONNECT` dan `BLUETOOTH_SCAN` (Android 12+, `BLUETOOTH_SCAN` dengan `android:usesPermissionFlags="neverForLocation"`) dan `BLUETOOTH` dengan `android:maxSdkVersion="30"` (izin normal tanpa dialog, untuk Android 8–11). Tidak ada izin lokasi, kontak, penyimpanan, SMS, atau telepon; `BLUETOOTH_ADMIN` dan `ACCESS_FINE_LOCATION` tidak dideklarasikan.
2. `CAMERA` diminta secara runtime hanya saat pengguna membuka layar scan; kamera dideklarasikan `android:required="false"` agar aplikasi tetap bisa dipasang di perangkat tanpa kamera.
3. Rasional izin ditampilkan dalam Bahasa Indonesia sebelum dialog sistem jika pengguna pernah menolak.
4. Berbagi struk/laporan, ekspor backup, dan impor backup memakai share sheet / FileProvider / Storage Access Framework tanpa izin penyimpanan.
5. `BLUETOOTH_CONNECT` dan `BLUETOOTH_SCAN` diminta secara runtime hanya saat pengguna membuka Pengaturan → Printer atau menekan Cetak untuk pertama kali, tidak saat onboarding atau saat membuka aplikasi. Bluetooth dideklarasikan `<uses-feature android:name="android.hardware.bluetooth" android:required="false"/>`. Menolak izin tidak memengaruhi fitur lain; struk tetap dapat dibagikan.
6. Di Android 8–11, aplikasi tidak melakukan pencarian perangkat Bluetooth (yang memerlukan izin lokasi); hanya printer yang sudah dipasangkan (paired) di Pengaturan sistem yang ditampilkan.

#### R33 — Penyimpanan PIN dan token terenkripsi
**AC:**
1. PIN tidak pernah disimpan dalam bentuk asli. Yang disimpan adalah hash PBKDF2WithHmacSHA256 (salt acak 16 byte per pengguna, minimal 100.000 iterasi) di EncryptedSharedPreferences (MasterKey AES256_GCM, Android Keystore).
2. API key gateway (R17), token sync (R44), kunci database SQLCipher (R40), dan hash kode pemulihan (R41) disimpan hanya di EncryptedSharedPreferences melalui `SecureStore`.
3. Pengaturan non-sensitif (mode, outlet aktif, status onboarding) disimpan di DataStore Preferences biasa.
4. `android:allowBackup="false"` atau aturan `dataExtractionRules`/`fullBackupContent` mengecualikan file preferensi terenkripsi dan database dari backup cloud Android. Backup data dilakukan hanya lewat file `.posbak` manual (R38).
5. Perbandingan hash PIN memakai perbandingan waktu-konstan (`MessageDigest.isEqual`).
6. Akun demo (PIN 1234/0000) memunculkan banner "Ganti PIN demo" di dashboard Owner sampai PIN diganti.

#### R34 — Tanpa log data sensitif dan tanpa secret hardcode
**AC:**
1. Logging melalui satu wrapper `SafeLog` yang nonaktif di build rilis; PIN, hash, API key, token, nomor HP pelanggan, dan payload pembayaran tidak pernah dicatat di log mana pun.
2. Aturan R8 menghapus panggilan `android.util.Log` di build rilis.
3. Tidak ada secret di repositori: CI menjalankan pemindaian pola (contoh `SB-Mid-server-`, `Mid-server-`, `xnd_development_`, `xnd_production_`, `-----BEGIN`) dan gagal jika ditemukan.
4. Keystore rilis tidak di-commit (`*.jks`, `*.keystore` sudah ada di `.gitignore`); signing di CI memakai GitHub Secrets, dan bila secret tidak tersedia CI tetap membangun APK debug/unsigned.
5. Pesan error untuk pengguna tidak menampilkan stack trace atau detail teknis internal.

#### R35 — R8, minify, dan ukuran APK
*Diubah pada Revisi 1: batas ukuran naik dari < 15 MB menjadi < 20 MB.*

**AC:**
1. Build rilis: `isMinifyEnabled = true`, `isShrinkResources = true` (sudah dikonfigurasi), dengan file `app/proguard-rules.pro` berisi aturan keep yang diperlukan Room, SQLCipher, ZXing, dan model serialisasi.
2. Ukuran APK rilis universal < 20 MB; CI melaporkan ukuran dan gagal jika melebihi batas. **Alasan kenaikan dari < 15 MB:** SQLCipher (R40) membawa library native `libsqlcipher.so` per ABI (perkiraan ±2,5–3,5 MB terkompresi per ABI) ditambah `androidx.sqlite`. Fitur lain dari Revisi 1 (backup, verifikasi gateway, printer, sync) memakai API bawaan platform sehingga hampir tidak menambah ukuran. Angka perkiraan diukur ulang di T1.12.
3. Hanya resource bahasa yang dipakai (`id`, dan default) dipertahankan via konfigurasi resource.
4. Build rilis dengan R8 lulus smoke test: login, transaksi, scan, laporan, backup/restore, dan cetak struk berjalan tanpa crash.
5. APK rilis memuat native library hanya untuk ABI `armeabi-v7a` dan `arm64-v8a` (`ndk.abiFilters`); ABI `x86`/`x86_64` hanya disertakan di build debug untuk emulator.

### J. Data Demo

#### R36 — Seed data demo
Saat pengguna memilih "Mulai dengan data demo" (R2), aplikasi mengisi database dalam satu transaksi.

**AC:**
1. **1 outlet**: "Toko Pintar Demo", kode struk `TPD`, mode sesuai pilihan onboarding.
2. **Akun demo**: Owner "Pemilik Demo" PIN **1234**; Kasir "Kasir Demo" PIN **0000** (disimpan sebagai hash, R33).
3. **12 produk ritel** (kategori Minuman, Makanan Ringan, Sembako, Kebutuhan Rumah) dengan barcode EAN-13 valid pada rentang kode internal toko (prefix `200`):

   | # | Produk | Kategori | Harga | HPP | Stok | Min | Barcode |
   |---|---|---|---:|---:|---:|---:|---|
   | 1 | Air Mineral 600 ml | Minuman | 4.000 | 2.500 | 48 | 12 | 2000000000015 |
   | 2 | Teh Botol 350 ml | Minuman | 5.000 | 3.500 | 36 | 12 | 2000000000022 |
   | 3 | Kopi Sachet | Minuman | 2.000 | 1.300 | 60 | 20 | 2000000000039 |
   | 4 | Susu UHT 250 ml | Minuman | 6.500 | 4.800 | 24 | 6 | 2000000000046 |
   | 5 | Mie Instan Goreng | Makanan Ringan | 3.500 | 2.800 | 80 | 20 | 2000000000053 |
   | 6 | Mie Instan Kuah | Makanan Ringan | 3.000 | 2.500 | 80 | 20 | 2000000000060 |
   | 7 | Roti Tawar | Makanan Ringan | 16.000 | 12.000 | 10 | 3 | 2000000000077 |
   | 8 | Keripik Singkong | Makanan Ringan | 10.000 | 7.000 | 5 | 6 | 2000000000084 |
   | 9 | Gula Pasir 1 kg | Sembako | 18.000 | 15.500 | 20 | 5 | 2000000000091 |
   | 10 | Minyak Goreng 1 L | Sembako | 19.000 | 16.500 | 18 | 5 | 2000000000107 |
   | 11 | Sabun Mandi | Kebutuhan Rumah | 4.500 | 3.200 | 30 | 10 | 2000000000114 |
   | 12 | Tisu Wajah | Kebutuhan Rumah | 12.000 | 8.500 | 15 | 5 | 2000000000121 |

   Produk #8 sengaja di bawah stok minimum agar peringatan stok menipis (R20) langsung terlihat.
4. **8 menu F&B** (kategori Makanan, Minuman, Camilan; tipe Menu, `lacakStok = false`):

   | # | Menu | Kategori | Harga | HPP |
   |---|---|---|---:|---:|
   | 1 | Nasi Goreng Spesial | Makanan | 25.000 | 12.000 |
   | 2 | Mie Goreng Jawa | Makanan | 22.000 | 10.000 |
   | 3 | Ayam Geprek | Makanan | 20.000 | 9.500 |
   | 4 | Soto Ayam | Makanan | 18.000 | 8.000 |
   | 5 | Es Teh Manis | Minuman | 5.000 | 1.500 |
   | 6 | Es Jeruk | Minuman | 8.000 | 3.000 |
   | 7 | Kopi Susu Gula Aren | Minuman | 15.000 | 6.000 |
   | 8 | Pisang Goreng | Camilan | 10.000 | 4.000 |

5. **4 meja**: Meja 1, Meja 2, Meja 3, Meja 4, semua berstatus Kosong.
6. Tidak ada transaksi, pelanggan, promo, atau voucher demo yang dibuat otomatis kecuali satu contoh promo B1G1 nonaktif pada "Es Teh Manis" sebagai contoh (dapat diaktifkan pengguna).
7. Seed idempoten: dijalankan dua kali tidak menggandakan data (dicek dengan penanda versi seed).
8. Pengaturan menyediakan "Reset Data Demo" (khusus Owner, dengan konfirmasi ketik "RESET").

### K. Non-Fungsional

#### R37 — Performa, keandalan, dan aksesibilitas
**AC:**
1. Cold start ke layar PIN ≤ 2 detik di perangkat kelas menengah (contoh RAM 3 GB, Android 10).
2. Menambah item ke keranjang terasa instan (≤ 100 ms dari ketukan ke pembaruan total).
3. Operasi database tidak berjalan di main thread (Room tanpa `allowMainThreadQueries`).
4. Migrasi skema Room didefinisikan eksplisit (tanpa `fallbackToDestructiveMigration` di rilis) dan skema diekspor ke folder `schemas/`.
5. Target sentuh minimal 48 dp, kontras teks sesuai Material 3, mendukung font besar sistem tanpa teks terpotong di layar kasir.
6. Mendukung tema terang; tema gelap mengikuti sistem.
7. Crash tidak menghilangkan transaksi yang sudah `PAID` atau bill yang terbuka.

### L. Backup dan Pemulihan Data (Revisi 1)

#### R38 — Backup terenkripsi lokal `.posbak` dan restore
Owner dapat mengekspor seluruh database ke satu file backup terenkripsi ber-password, menyimpannya di folder pilihan sendiri (termasuk Google Drive yang diunggah sendiri oleh pengguna lewat pemilih file), dan memulihkannya di HP yang sama atau HP baru. Di v1.0 backup adalah **file** (manual, atau otomatis saat tutup shift ke folder lokal pilihan Owner, AC15); aplikasi tidak mengunggah apa pun ke cloud secara otomatis. Sinkronisasi antar perangkat adalah fitur terpisah yang membutuhkan server milik owner (R43).

**AC:**
1. Menu Pengaturan → Backup & Pulihkan hanya untuk Owner (R25). "Buat Backup" meminta password dua kali: minimal 8 karakter, maksimal 128 karakter, kedua isian harus sama. Layar menampilkan peringatan "Password tidak disimpan dan tidak bisa dipulihkan. Tanpa password ini file backup tidak bisa dibuka." Pengecualian: password backup otomatis (AC15) disimpan terenkripsi di perangkat atas pilihan Owner.
2. Enkripsi memakai **AES-256-GCM** (tag 128 bit). Kunci diturunkan dari password dengan PBKDF2WithHmacSHA256, salt acak 16 byte per file, minimal 600.000 iterasi (jumlah iterasi dicatat di header). Isi dibagi segmen 1 MiB; setiap segmen memakai nonce 12 byte unik (prefiks acak 8 byte + penghitung segmen 4 byte) dan AAD berisi header + nomor segmen + penanda segmen terakhir, sehingga penukaran urutan atau pemotongan file terdeteksi.
3. Format `.posbak` versi 1: header tanpa enkripsi hanya berisi magic `POSBAK`, versi format, parameter KDF, salt, dan prefiks nonce. Nama outlet, jumlah transaksi, dan data lain tidak ada di header. Bagian terenkripsi berisi manifest (versi aplikasi, versi skema DB, waktu dibuat, daftar outlet, jumlah record dan SHA-256 per tabel, SHA-256 seluruh payload), data semua tabel Room, hash PIN pengguna, dan hash kode pemulihan. Data dialirkan langsung dari database ke cipher; tidak ada salinan tanpa enkripsi yang ditulis ke disk.
4. Backup **tidak** memuat API key gateway, token sync, maupun kunci database SQLCipher. Setelah restore, layar ringkasan menyebutkan bahwa key gateway dan token sync harus diisi ulang.
5. File disimpan lewat Storage Access Framework (`ACTION_CREATE_DOCUMENT`) dengan nama default `pospintar-<KODE>-<YYYYMMDD-HHmm>.posbak`; pengguna memilih folder lokal, kartu SD, atau penyedia seperti Google Drive bila aplikasinya terpasang. Tersedia juga "Bagikan" lewat share sheet. Tidak ada izin penyimpanan dan tidak ada Google Drive API.
6. Restore dapat dimulai dari Pengaturan (Owner) atau dari onboarding (R2-AC5). File dipilih lewat `ACTION_OPEN_DOCUMENT`, lalu password diminta. Urutan validasi: magic dan versi format → dekripsi dan verifikasi tag setiap segmen → SHA-256 payload dan per tabel cocok dengan manifest → versi skema ≤ versi aplikasi (skema lebih lama dimigrasi dengan migrasi Room R37-AC4; skema lebih baru ditolak dengan pesan "Perbarui aplikasi dulu"). Kegagalan di tahap mana pun menampilkan "Password salah atau file rusak" dan tidak mengubah data di HP sedikit pun.
7. **Restore tidak pernah menimpa data tanpa konfirmasi eksplisit.** Sebelum menimpa, aplikasi menampilkan ringkasan backup (tanggal, outlet, jumlah transaksi, produk, pelanggan) dan ringkasan data saat ini yang akan diganti, lalu pengguna harus mengetik `PULIHKAN`. Jika HP berisi transaksi yang lebih baru dari waktu backup, aplikasi menawarkan "Buat backup data sekarang dulu" sebelum melanjutkan.
8. Restore atomik: data didekripsi ke database SQLCipher sementara dengan kunci perangkat ini, divalidasi (jumlah record dan hash per tabel, `PRAGMA integrity_check`), baru kemudian menggantikan database aktif. Jika gagal di tahap mana pun, database lama tetap utuh dan file sementara dihapus.
9. Setelah restore, semua sesi keluar, login memakai PIN dari backup, dan AuditLog mencatat "restore backup" (waktu, nama file, pengguna). Jika sync aktif (R43), record hasil restore tunduk pada aturan LWW (R43-AC5) sehingga data lebih baru di server tidak tertimpa data lama.
10. Pengingat backup: `BackupReminderWorker` (WorkManager, periodik harian) memeriksa (a) belum ada backup selama N hari (default 1; pilihan 1/3/7) atau (b) sudah ≥ M transaksi `PAID` sejak backup terakhir (default 50, dapat diatur Owner). Pemeriksaan (b) juga dijalankan setelah checkout. Jika salah satu terpenuhi, notifikasi lokal tampil, contoh "Sudah 50 transaksi sejak backup terakhir. Buat backup sekarang.", tanpa data sensitif. Jika izin `POST_NOTIFICATIONS` ditolak, pengingat tampil sebagai banner di dashboard Owner. Pengingat dapat ditunda 1 hari; mematikannya memerlukan konfirmasi atas peringatan risiko kehilangan data.
11. Layar Backup menampilkan waktu backup terakhir, jumlah transaksi sejak itu, dan teks "Backup tersimpan sebagai file di tempat yang Anda pilih. Aplikasi tidak mengunggah backup ke cloud secara otomatis."
12. Ekspor CSV laporan (R23-AC4) tetap ada dan terpisah dari backup. CSV tidak terenkripsi (peringatan "File CSV tidak terenkripsi" tampil saat dibagikan) dan tidak dapat dipakai untuk restore.
13. Uji volume: dataset 10.000 transaksi `PAID` (±30.000 OrderItem, ±10.000 Payment, 500 produk, 1.000 pelanggan, 2 outlet) di-backup lalu di-restore ke instalasi bersih. Hasilnya: jumlah record per tabel sama, SHA-256 per tabel sama, omzet/laba kotor/laba bersih bulan uji sama persis, dan 100 transaksi acak cocok field demi field. Backup dan restore dataset ini masing-masing selesai ≤ 60 detik di perangkat kelas menengah, dengan indikator progres.
14. Uji negatif: password salah, satu byte diubah di tengah file, file dipotong, dua segmen ditukar, dan file bukan `.posbak` semuanya ditolak tanpa perubahan data.
15. Backup otomatis saat tutup shift (opsional, default mati). Owner mengaktifkannya di layar Backup: password dua kali (aturan AC1) lalu folder via `ACTION_OPEN_DOCUMENT_TREE` dengan izin URI persisten. Password disimpan di SecureStore (Android Keystore) dengan kunci di luar daftar kredensial backup, jadi tidak pernah ikut file `.posbak` (AC4); layar memperingatkan bahwa password disimpan di HP dan menyarankan kartu SD/flashdisk. Setiap shift berhasil ditutup oleh peran apa pun, `BackupOtomatisWorker` (WorkManager, antrean berurutan) mengekspor `.posbak` (format AC2/AC3) bernama `pospintar-<KODE>-<YYYYMMDD-HHmm>-otomatis.posbak` setelah transaksi tutup shift tersimpan, mencatat waktu backup terakhir, lalu menyimpan 7 file otomatis terbaru dan menghapus file otomatis yang lebih lama; backup manual tidak pernah dihapus. Gagal (folder tidak bisa diakses, password hilang, gagal menulis) → file setengah jadi dihapus, status gagal tampil di layar Backup, dan notifikasi tanpa data sensitif. Mematikan memerlukan konfirmasi, menghapus password tersimpan, dan melepas izin folder.

### M. Verifikasi Pembayaran (Revisi 1)

#### R39 — Verifikasi otomatis gateway dan konfirmasi manual sebagai cadangan
Verifikasi status dari gateway adalah jalur utama untuk pembayaran non-tunai. Konfirmasi manual oleh kasir hanya jalur cadangan dengan syarat ketat, karena rawan bukti transfer/screenshot palsu.

**AC:**
1. **Jalur utama.** Jika gateway terkonfigurasi (R17) dan perangkat online, pembayaran QRIS (dan E-Wallet, R15-AC3) dibuat lewat `PaymentGateway.buatQris` dengan `gatewayOrderId` unik (nomor struk + sufiks percobaan) dan Payment berstatus `PENDING` dengan `verifikasi = GATEWAY`.
2. **Polling.** Aplikasi memanggil `PaymentGateway.cekStatus` tiap 3 detik selama 2 menit pertama, lalu tiap 5 detik, sampai status final `SUCCESS`, `FAILED`, atau `EXPIRED`, atau sampai waktu kedaluwarsa QR (default 15 menit). Setelah waktu kedaluwarsa lewat, satu pengecekan terakhir dilakukan sebelum Payment menjadi `EXPIRED`, agar pembayaran di detik terakhir tidak hilang. Error jaringan tidak mengubah status menjadi gagal; polling lanjut dengan backoff hingga 30 detik.
3. Payment menjadi `SUCCESS` hanya jika status gateway `SUCCESS`, `gatewayOrderId` cocok, **dan** nominal dari gateway sama persis dengan nominal yang diminta. Jika nominal atau ID tidak cocok, Payment tidak dianggap sukses, transaksi ditandai "Perlu dicek", dan AuditLog mencatat ketidakcocokan.
4. Order menjadi `PAID` hanya jika Σ Payment `SUCCESS` ≥ total, dan setiap `SUCCESS` berasal dari tunai terkonfirmasi kasir, status gateway `SUCCESS` (AC3), atau konfirmasi manual yang memenuhi AC6–AC9. Selama jalur utama tersedia, tombol "Konfirmasi Diterima" tidak ditampilkan untuk QRIS gateway dan `PaymentUseCase` menolak konfirmasi manual untuk pembayaran tersebut.
5. Polling bertahan saat aplikasi ke background atau ditutup: Payment `PENDING` tersimpan di Room, polling dilanjutkan saat aplikasi dibuka kembali, dan worker WorkManager (constraint `CONNECTED`) memeriksa Payment `PENDING` gateway hingga 24 jam. Jika kasir menekan "Batalkan", aplikasi memanggil `batalkan` lalu `cekStatus` sekali lagi; bila ternyata sudah `SUCCESS`, pembayaran diakui.
6. **Konfirmasi manual (cadangan)** hanya tersedia bila: perangkat offline, gateway belum dikonfigurasi, gateway gagal merespons 3 kali berturut-turut, metode Kartu via EDC, QRIS statis (R16-AC2b), atau Mode Demo (R16-AC2c).
7. Konfirmasi manual mewajibkan: nomor referensi (minimal 4 karakter, dari EDC atau bukti di aplikasi pembayar), **4 digit terakhir** (kartu: nomor kartu; e-wallet/QRIS: nomor HP/ID pembayar yang tampil di bukti), dan alasan dari daftar (Offline, Gateway belum diatur, Gateway tidak merespons, Bayar via EDC, QRIS statis, Lainnya + teks wajib). Tombol konfirmasi nonaktif sampai semua isian lengkap. Nomor kartu lengkap tidak pernah diminta atau disimpan.
8. **Batas nominal.** Jika total pembayaran manual dalam satu Order melebihi batas (default **> Rp500.000**, dapat diatur Owner Rp0–Rp100.000.000; Rp0 berarti semua konfirmasi manual butuh persetujuan), konfirmasi memerlukan PIN Manager/Owner lewat dialog persetujuan (R25). PIN kasir tidak diterima. Jika yang login Manager/Owner, ia memasukkan ulang PIN-nya. Pembayaran manual yang dipecah dalam satu Order dijumlahkan sehingga batas tidak bisa diakali dengan memecah nominal.
9. Setiap konfirmasi manual tercatat di AuditLog: kasir, penyetuju (bila ada), metode, jumlah, nomor referensi, 4 digit terakhir, alasan, dan waktu. Payment disimpan dengan `verifikasi = MANUAL` (atau `DEMO`) dan Order diberi `perluCekMutasi = true`.
10. Struk (layar, teks yang dibagikan, dan cetakan R42) serta layar detail transaksi menampilkan **"BELUM TERVERIFIKASI GATEWAY — CEK MUTASI"** untuk setiap pembayaran manual; pembayaran Mode Demo berlabel "DEMO".
11. Laporan "Perlu Cek Mutasi" menampilkan transaksi dengan `perluCekMutasi = true` (filter tanggal dan metode). Owner/Manager menandai "Sudah dicek di mutasi" atau "Tidak ditemukan"; keduanya tercatat di AuditLog, dan "Tidak ditemukan" menawarkan void/retur sesuai R9-AC6. Dashboard Owner menampilkan jumlah transaksi yang belum dicek.
12. Saat perangkat kembali online, pembayaran manual yang punya `gatewayOrderId` (QRIS gateway yang sempat terputus) dicek otomatis lewat `cekStatus`. Jika `SUCCESS` dengan nominal cocok, `verifikasi` berubah menjadi `GATEWAY` dan tanda `perluCekMutasi` dicabut otomatis (AuditLog mencatat perubahan).
13. Unit test memakai `FakePaymentGateway` dan jam palsu, dengan vektor berikut (semua wajib lulus):

    | # | Skenario | Masukan | Hasil yang diharapkan |
    |---|---|---|---|
    | V1 | Sukses | `PENDING` ×3 → `SUCCESS`, nominal Rp25.000 cocok | Payment `SUCCESS`/`GATEWAY`, Order `PAID`, `perluCekMutasi = false` |
    | V2 | Gagal | `PENDING` → `FAILED` | Payment `FAILED`, Order tetap `OPEN`, QR baru dapat dibuat |
    | V3 | Expired | `PENDING` sampai 15 menit, cek terakhir `PENDING` | Payment `EXPIRED`, Order `OPEN` |
    | V4 | Lunas di detik terakhir | `PENDING` sampai 15 menit, cek terakhir `SUCCESS` | Payment `SUCCESS`, Order `PAID` |
    | V5 | Nominal tidak cocok | `SUCCESS` dengan nominal Rp20.000 untuk tagihan Rp25.000 | Bukan `SUCCESS`, AuditLog "nominal tidak cocok" |
    | V6 | Status tak dikenal | status penyedia `"unknown"` | Tetap `PENDING`, tidak pernah `SUCCESS` |
    | V7 | Error jaringan sementara | timeout ×2 → `SUCCESS` | `SUCCESS`, tidak pernah `FAILED` di tengah |
    | V8 | Batal tetapi sudah dibayar | `batalkan` → `cekStatus` `SUCCESS` | Payment `SUCCESS` |
    | V9 | Manual fallback offline di bawah batas | offline, Rp150.000, referensi + 4 digit + alasan | `SUCCESS`/`MANUAL`, Order `PAID`, `perluCekMutasi = true`, AuditLog ada, label struk tampil, tanpa PIN Manager |
    | V10 | Manual tanpa isian wajib | referensi atau 4 digit kosong | Ditolak |
    | V11 | Manual saat gateway tersedia | gateway terkonfigurasi + online, metode QRIS | Konfirmasi manual ditolak di use case |
    | V12 | Batas nominal tepat | manual Rp500.000, batas default | Tidak butuh PIN Manager (aturan "di atas batas") |
    | V13 | Di atas batas | manual Rp500.001 | Tanpa PIN atau dengan PIN kasir ditolak; dengan PIN Manager `SUCCESS` |
    | V14 | Pecah nominal | dua manual Rp300.000 + Rp300.000 dalam satu Order | PIN Manager diminta pada pembayaran kedua |
    | V15 | Batas diatur Rp0 | manual Rp10.000 | Butuh PIN Manager |
    | V16 | Rekonsiliasi otomatis | manual dengan `gatewayOrderId`, online lagi → `SUCCESS` | `verifikasi = GATEWAY`, `perluCekMutasi = false` |

### N. Enkripsi Database dan Pemulihan PIN (Revisi 1)

#### R40 — Enkripsi database penuh dengan SQLCipher
**AC:**
1. Database Room selalu dibuka lewat `SupportOpenHelperFactory` SQLCipher, di build debug maupun rilis. Hanya test in-memory yang boleh memakai SQLite biasa.
2. Kunci database: 32 byte acak dari `SecureRandom`, dibuat sekali saat pertama dibutuhkan, disimpan di `SecureStore` (EncryptedSharedPreferences dengan MasterKey AES256_GCM di Android Keystore). Kunci tidak di-hardcode, tidak diturunkan dari PIN, tidak dicatat di log, tidak ikut backup `.posbak`, dan tidak pernah ditampilkan ke pengguna.
3. File di folder `databases/` tidak diawali header `SQLite format 3\0` dan tidak dapat dibuka tanpa kunci. Instrumented test membaca isi file mentah dan memastikan string data demo (contoh "Air Mineral 600 ml") tidak ditemukan.
4. **Migrasi database lama tanpa enkripsi.** Saat start, jika ditemukan file database tanpa enkripsi (header SQLite biasa, misalnya dari build pengembangan sebelum Revisi 1), aplikasi menyalinnya ke database terenkripsi baru dengan `sqlcipher_export`, membandingkan jumlah record per tabel, lalu menghapus file lama beserta `-wal`/`-shm`. Jika gagal, file lama tidak dihapus, pesan ramah tampil, dan migrasi dicoba lagi di start berikutnya; tidak ada data hilang. Diuji dengan database tanpa enkripsi berisi data demo + 1.000 transaksi.
5. **Kunci hilang = data tidak bisa dipulihkan.** Jika kunci tidak dapat dibaca (Keystore direset, data aplikasi dihapus sebagian, HP dipulihkan dari pabrik), aplikasi tidak menghapus database diam-diam. Layar "Database tidak dapat dibuka di HP ini" menawarkan "Pulihkan dari file backup" (R38) atau "Mulai dari kosong" (konfirmasi ketik `HAPUS`; file lama dipindahkan, tidak dihapus sebelum konfirmasi).
6. Peringatan jelas di layar keamanan onboarding (R2-AC1): "Data Anda dienkripsi dengan kunci yang hanya tersimpan di HP ini. Jika HP rusak, hilang, direset, atau data aplikasi dihapus, data tidak bisa dipulihkan tanpa file backup (.posbak). Kode pemulihan hanya untuk mereset PIN, bukan memulihkan data." Pengguna mencentang "Saya mengerti" untuk melanjutkan.
7. Performa R37 tetap terpenuhi dengan SQLCipher: cold start ≤ 2 detik dan laporan 10.000 transaksi ≤ 2 detik (diukur ulang). Kunci dibaca sekali per proses dan hanya disimpan di memori proses.
8. Ukuran APK memenuhi R35-AC2 (< 20 MB) dengan ABI sesuai R35-AC5.

#### R41 — Kode pemulihan untuk reset PIN Owner
**AC:**
1. Saat onboarding (layar keamanan setelah langkah 3) dan setiap kali akun Owner baru dibuat, aplikasi membuat kode pemulihan 12 karakter dari alfabet Crockford Base32 (tanpa I, L, O, U) dengan `SecureRandom` (60 bit), ditampilkan berkelompok `XXXX-XXXX-XXXX`. Berlaku juga saat memilih data demo.
2. Kode tampil **sekali** di layar "Simpan Kode Pemulihan" dengan tombol "Cetak" (printer R42 bila ada) dan "Bagikan" (share sheet, teks), serta anjuran "Tulis di kertas dan simpan di luar HP ini". Untuk lanjut, pengguna mengetik ulang 4 karakter terakhir kode. Layar memakai `FLAG_SECURE` agar kode tidak terekam di daftar aplikasi terbaru.
3. Kode **tidak disimpan polos** di HP. Yang disimpan hanya hash PBKDF2WithHmacSHA256 (salt 16 byte, ≥ 100.000 iterasi) di `SecureStore`. Kode tidak ada di database, prefs, log, atau backup dalam bentuk asli. Test membaca file prefs dan database untuk memastikannya.
4. Layar login menyediakan "Lupa PIN Owner?": pilih akun Owner → masukkan kode (tidak peka huruf besar/kecil; spasi dan tanda hubung diabaikan; O dibaca 0, I/L dibaca 1) → jika cocok, isi PIN baru dua kali (4–6 digit, tidak boleh 1234 atau 0000) → konfirmasi "Reset PIN Owner [nama]?" → PIN diganti.
5. Kode salah 5 kali berturut-turut mengunci fitur ini 5 menit, lalu berlipat ganda (maksimal 24 jam). Penghitung bertahan setelah aplikasi dimulai ulang.
6. Kode sekali pakai: setelah berhasil dipakai, kode lama tidak berlaku dan kode baru langsung dibuat serta ditampilkan seperti AC2.
7. Owner yang sudah login dapat membuat ulang kode di Pengaturan → Keamanan setelah memasukkan PIN; kode lama langsung tidak berlaku.
8. AuditLog mencatat reset PIN lewat kode pemulihan dan pembuatan ulang kode (tanpa isi kode).
9. Kode pemulihan hanya untuk PIN Owner. PIN Manager/Kasir direset oleh Owner (R25-AC6). Kode pemulihan tidak membuka database bila kunci hilang (R40-AC5).

### O. Printer Struk (Revisi 1)

#### R42 — Printer thermal Bluetooth (ESC/POS), opsional
**AC:**
1. Fitur opsional dan nonaktif secara default. Pengaturan → Printer (Owner/Manager) menyediakan "Cari Printer". Izin diminta sesuai R32-AC5. Daftar menampilkan printer yang sudah dipasangkan; di Android 12+ juga perangkat terdekat hasil pencarian `BLUETOOTH_SCAN`, dengan petunjuk "Pasangkan dulu lewat Pengaturan Bluetooth HP" dan tombol yang membuka `Settings.ACTION_BLUETOOTH_SETTINGS`. Pairing tidak dilakukan di dalam aplikasi.
2. Printer terpilih (nama, alamat), lebar kertas (58 mm = 32 kolom, 80 mm = 48 kolom), opsi potong kertas, dan opsi "Cetak otomatis setelah bayar" tersimpan di DataStore per perangkat. "Tes Cetak" mencetak halaman uji.
3. Koneksi memakai Bluetooth Classic RFCOMM SPP (UUID `00001101-0000-1000-8000-00805F9B34FB`) di luar main thread, timeout koneksi 8 detik, dan socket ditutup setelah setiap pencetakan. Tidak ada koneksi permanen di background.
4. Struk ESC/POS berisi: inisialisasi `ESC @`; nama dan alamat outlet (rata tengah, tebal); nomor struk, tanggal (format R3), kasir, meja (F&B); item (nama dibungkus sesuai lebar, qty × harga, subtotal rata kanan); baris potongan (B1G1, member, voucher, poin); total (ukuran ganda); pembayaran per metode dan kembalian; label "BELUM TERVERIFIKASI GATEWAY — CEK MUTASI" atau "DEMO" bila ada (R39-AC10); footer; feed dan potong kertas `GS V` bila diaktifkan.
5. Teks dikirim sebagai ASCII/CP437. Karakter di luar rentang diganti padanan ASCII (contoh "é" → "e") atau "?", tanpa crash.
6. QR opsional: (a) QRIS tagihan (R16) dicetak untuk dipindai pelanggan, (b) QR nomor struk. Memakai perintah native `GS ( k` (model 2), dengan opsi cetak raster `GS v 0` di Pengaturan untuk printer yang tidak mendukung perintah QR.
7. Pencetakan tidak pernah memblokir atau membatalkan checkout: transaksi `PAID` tersimpan dulu, cetak menyusul. Jika printer belum dipilih, Bluetooth mati, izin ditolak, atau koneksi/penulisan gagal, aplikasi menampilkan "Printer tidak terhubung. Pastikan printer menyala dan Bluetooth aktif." dengan tombol "Coba Lagi" dan **"Bagikan Struk"** (share sheet, R9-AC4).
8. Struk dapat dicetak ulang dari riwayat transaksi; cetak ulang memuat label "SALINAN".
9. Unit test `EscPosBuilder` dengan byte acuan (golden) untuk struk 58 mm dan 80 mm, pembungkusan nama panjang, perataan kolom Rupiah, transliterasi karakter, dan perintah QR. Uji manual dengan minimal satu printer thermal Bluetooth 58 mm generik di Android 8–11 dan Android 12+.

### P. Sinkronisasi Antar Perangkat (Revisi 1)

#### R43 — Sinkronisasi REST v1 dengan backend milik owner
Sinkronisasi nyata menggantikan stub. Aplikasi menjadi klien REST ke backend sinkronisasi milik owner atau layanan yang dipilih owner, sesuai kontrak di bawah. Tanpa Firebase dan tanpa SDK pihak ketiga.

**AC:**
1. `RestSyncApi` mengimplementasikan `SyncApi` lewat HTTPS + JSON dengan header `Authorization: Bearer <token>` dan `X-Device-Id`. Kontrak minimal:
   - `GET /v1/health` → `200 { "ok": true, "serverTime": <epoch ms> }`
   - `POST /v1/sync/push`, body `{ "deviceId", "changes": [ { "entityType", "entityId", "outletId", "operasi": "UPSERT"|"DELETE", "updatedAt", "payload" } ] }` (maksimal 200 perubahan per permintaan) → `{ "accepted": [entityId], "rejected": [ { "entityId", "alasan" } ], "serverTime" }`
   - `GET /v1/sync/pull?outletId=<id>&cursor=<c>&limit=500` → `{ "changes": [...], "nextCursor", "hasMore", "serverTime" }`

   Kontrak lengkap beserta contoh JSON didokumentasikan di README agar owner dapat menyiapkan servernya.
2. `SyncWorker` (R10) melakukan push lebih dulu (semua `SyncQueue`, per batch 200), lalu pull untuk setiap outlet yang boleh diakses perangkat sampai `hasMore = false`. `accepted` → `SYNCED` dan antrean dihapus; `rejected` → `percobaan` bertambah dan alasan tampil di Pengaturan; HTTP 401/403 → sync berhenti dengan status "Token ditolak server" tanpa retry otomatis sampai token diperbarui; 5xx/timeout → backoff eksponensial (R10-AC3).
3. Push idempoten: perubahan yang sama (entityId + `updatedAt` sama) boleh terkirim ulang tanpa menimbulkan duplikat. Klien tidak mengandalkan pengiriman tepat-sekali.
4. Hasil pull diterapkan dalam satu `withTransaction` per batch dan tidak membuat entri `SyncQueue` baru (tidak dikirim balik). Cursor disimpan di `SyncCursor` hanya setelah batch berhasil disimpan.
5. **Resolusi konflik per record** (entityType + entityId, dalam `outletId` yang sama): last-write-wins berdasarkan `updatedAt`. Jika `updatedAt` sama, pemenang ditentukan urutan leksikografis `outletId` lalu `deviceId`, sehingga hasilnya sama di semua perangkat. Record outlet A tidak pernah menimpa record outlet B. Penghapusan dikirim sebagai tombstone (`deletedAt`), bukan hapus fisik (R10-AC7).
6. Data append-only (`StockMovement`, `Payment`, `PointLedger`, `CashMovement`, `AuditLog`, item transaksi final) hanya disisipkan dan tidak pernah ditimpa. Nilai turunan (stok produk, saldo poin, kuota voucher terpakai) dihitung ulang di perangkat dari data tersebut setelah pull, bukan disinkronkan dengan LWW. Test: dua perangkat offline menjual produk yang sama 3 dan 4 unit; setelah keduanya sync, stok di kedua perangkat = stok awal − 7.
7. Cakupan data v1: master data (outlet, kategori, produk, pelanggan, promo, voucher, akun karyawan), transaksi final (`PAID`, `VOID`, `MERGED` beserta item dan pembayaran), shift tertutup, pengeluaran, PO, dan mutasi stok. Bill `OPEN`/`HELD` serta status meja tetap lokal per perangkat. Hash PIN dan hash kode pemulihan **tidak pernah** dikirim ke server; akun karyawan tersinkron tanpa PIN, dan PIN di perangkat baru diatur Owner di perangkat tersebut.
8. Mode offline tetap berjalan penuh: tidak ada fitur kasir yang menunggu sync, dan kegagalan sync tidak memblokir transaksi (R10-AC1).
9. Jika selisih jam perangkat dengan `serverTime` lebih dari 5 menit, Pengaturan dan dashboard menampilkan "Jam HP tidak tepat dan dapat mengacaukan sinkronisasi"; sync tetap berjalan.
10. Setiap perangkat punya `deviceId` (UUID) dan kode perangkat 2 karakter unik per outlet (diatur Owner saat mengaktifkan sync) untuk nomor struk (R9-AC3).
11. Tidak ada URL server atau token di kode, resource, maupun CI (R17-AC4 dan R34 berlaku).
12. Test dengan `FakeSyncServer` in-memory dan dua klien: push/pull, tiga kasus konflik LWW (lebih baru menang; `updatedAt` sama → tie-break; lebih lama kalah), tombstone, idempotensi kirim ulang, HTTP 401, HTTP 500 + backoff, dan isolasi outlet.

#### R44 — Pengaturan backend sinkronisasi dan status yang jujur
**AC:**
1. Pengaturan → Sinkronisasi (khusus Owner) berisi: URL dasar server (wajib `https://`; `http://` ditolak di rilis), token akses (input tersamar, disimpan di `SecureStore`, tampil 4 karakter terakhir, dapat dihapus), kode perangkat, dan tombol "Tes Koneksi" (`GET /v1/health`) yang menampilkan hasil serta selisih jam.
2. Sync hanya dapat diaktifkan setelah "Tes Koneksi" berhasil. Pada aktivasi pertama, semua data yang termasuk cakupan R43-AC7 didaftarkan ke `SyncQueue` (push awal) dengan indikator progres.
3. Menghapus URL atau token mengembalikan aplikasi ke `NoOpSyncApi`. Data lokal tidak dihapus dan record tetap `PENDING`.
4. **Status jujur.** Selama backend belum dikonfigurasi, Pengaturan dan dashboard Owner menampilkan "Sinkronisasi antar perangkat belum aktif. Data hanya ada di HP ini. Buat backup file secara berkala." beserta tombol "Buat Backup" (R38). Tidak ada teks atau ikon yang menyiratkan data tersimpan di cloud.
5. Saat aktif, layar menampilkan status terakhir (Berhasil / Gagal + alasan / Menunggu internet), waktu sync terakhir per outlet, jumlah record pending, jumlah record ditolak, dan tombol "Sinkronkan Sekarang".
6. Token dan URL tidak pernah dicatat di log; pesan error tidak menampilkan token, header, atau isi respons mentah server.
7. Network security config menetapkan `cleartextTrafficPermitted="false"` di build rilis (berlaku untuk sync dan gateway).
8. UI test: tanpa konfigurasi, teks "Sinkronisasi antar perangkat belum aktif" tampil; dengan `FakeSyncServer`, status "Berhasil" dan waktu sync terakhir tampil.

---

### Q. Pajak dan Service Charge (Revisi 2)

#### R45 — Service charge dan pajak (PB1/PPN) per outlet
Owner mengatur service charge dan pajak per outlet. Keduanya dihitung otomatis di keranjang, bill meja, dan checkout, tampil di struk, dan dipisahkan di laporan.

**AC:**
1. Pengaturan → Outlet → Edit (Owner, `PENGATURAN_OUTLET`): service charge 0–50%, pajak 0–50%, jenis pajak PB1 atau PPN. Default 0% (tanpa biaya). Perubahan dicatat di AuditLog (nilai lama → baru) dan ikut sync outlet (R43).
2. Urutan hitung melanjutkan R31-AC5: setelah potongan (B1G1 → member → voucher → poin), service = sisa × service% lalu pajak = (sisa + service) × pajak%; keduanya dibulatkan ke bawah ke Rupiah. Total = sisa + service + pajak.
3. Order menyimpan nilai dan persen service/pajak serta jenis pajak (snapshot), dibekukan saat lunas; perubahan pengaturan outlet tidak mengubah struk lama. Berlaku sama untuk keranjang, bill meja, gabung/split bill, dan semua metode bayar.
4. Keranjang, checkout, dan struk menampilkan baris "Service x%" dan "PB1/PPN x%" setelah potongan, hanya bila nilainya > 0.
5. Poin loyalty diperoleh dari tagihan sebelum service dan pajak.
6. Retur memakai proporsi total (termasuk service/pajak) seperti sebelumnya. Laporan: omzet = Σ total PAID − retur − pajak bersih; service termasuk omzet; "Pajak terkumpul" dan "Service charge" ditampilkan terpisah (bersih setelah bagian retur) dan ikut ekspor CSV bila ada.
7. Migrasi Room v6 → v7 menambah kolom dengan default 0/PB1 sehingga data dan backup lama tetap valid.

### R. Kasir Tahap 1 (Revisi 2)

#### R46 — Impor produk, item cepat, favorit, pesanan ditahan, struk WhatsApp, panduan printer
Semua fitur berjalan offline; WhatsApp hanya dibuka lewat intent dan mengirim saat sinyal ada.

**AC:**
1. Impor produk (Produk & Stok → ⋮ → Impor Produk, `KELOLA_INVENTORI`): "Download Template CSV" (`;` + BOM) dengan kolom `nama, kategori, harga_jual, harga_modal, stok, barcode, satuan, produk_favorit`; pilih file CSV (pemisah `;`/`,`/tab) atau XLSX (sheet pertama, tanpa pustaka tambahan, DTD ditolak). Batas 5 MB dan 5.000 baris. Pratinjau menampilkan jumlah baris valid dan bermasalah beserta nomor baris dan alasannya sebelum disimpan. Nama/barcode yang sudah ada atau ganda di file dilewati. Kategori dibuat bila belum ada (kosong = "Umum"). Stok kosong = stok tidak dilacak. Semua baris valid disimpan dalam satu transaksi + antrean sync + AuditLog `IMPOR_PRODUK`.
2. Item cepat (non-SKU): chip "+ Item Cepat" di kasir dan keranjang; isi nama, harga (> 0), qty. Baris disimpan sebagai OrderItem dengan productId berawalan `cepat-` tanpa baris `products`; stok tidak dihitung, HPP 0, tidak masuk daftar produk terlaris.
3. Produk favorit: kolom `isFavorit` (v8), diatur dari menu ⋮ produk atau impor; baris "Favorit" horizontal di atas grid kasir saat tidak mencari dan kategori "Semua".
4. Pesanan ditahan memakai status `HELD` yang sudah ada (R8) dengan label nama pembeli/meja. Ikon Ditahan di kasir menampilkan jumlah pesanan. "Lanjutkan" dan "Batalkan" masing-masing 1 ketukan; "Batalkan" dapat diurungkan selama snackbar tampil, setelah itu VOID + AuditLog `HAPUS_HOLD`.
5. Struk → "Kirim via WhatsApp": nomor HP opsional, `08…`/`8…`/`+62…` dinormalisasi ke `628…`; membuka chat WhatsApp/WhatsApp Business berisi teks struk monospace atau gambar struk. Nomor tidak disimpan ke database maupun kontak.
6. Printer: "Tes Cetak" (penggaris kolom, garis `- = * #`, teks tebal/besar), "Tes Cetak Struk" (struk contoh dengan pengaturan aktif), profil kertas 58 mm (32 karakter) dan 80 mm (48 karakter) dengan keterangan, dan "Panduan Koneksi Bluetooth" (izin Perangkat di sekitar Android 12+, pairing, masalah umum).
7. Migrasi Room v7 → v8 menambah `products.isFavorit` (default 0) dan `products.satuan` (NULL); tanpa migrasi destruktif.

### S. Kontrol Toko Tahap 2 (Revisi 2)

#### R47 — Kasbon/piutang, grosir & satuan besar, stock opname & konsinyasi, tutup kasir
Semua alur lokal di Room (offline). Tabel baru (`piutang`, `cicilan_piutang`, `product_price_tiers`) belum ikut sync REST (R43) tetapi ikut backup `.posbak`.

**AC:**
1. Kasbon/Piutang: opsi "Kasbon/Piutang" di checkout (bukan nilai `MetodeBayar`, agar data/sync lama aman) wajib pelanggan (pilih atau tambah lewat bottom sheet) dan jatuh tempo 7/14/30 hari/tanpa. Sisa tagihan (setelah pembayaran sebagian) dicatat sebagai `Piutang` lalu Order PAID (pengecualian R39-AC4: tidak ada Payment untuk sisa itu) + AuditLog `KASBON`. Kelola → Piutang menampilkan total "Uang di Luar", daftar urut jatuh tempo (lewat tempo ditandai), cicilan lewat bottom sheet (1..sisa; tunai = CashMovement IN shift terbuka, ikut rekonsiliasi) + AuditLog `CICILAN_PIUTANG`, riwayat cicilan, dan "Tagih via WA" (`wa.me`, nomor pelanggan dinormalisasi) berisi rincian semua kasbon aktif pelanggan. Void transaksi kasbon membatalkan piutang; ditolak bila sudah dicicil. Retur memotong sisa piutang dulu, kelebihannya baru uang kembali tunai. Batas kasbon (Keputusan Owner 3): total kasbon aktif satu pelanggan (Σ sisa piutang yang belum lunas dan tidak dibatalkan, ditambah kasbon baru) paling banyak batas (default Rp100.000, sama dengan batas masih boleh) tanpa persetujuan; di atasnya wajib PIN Manager/Owner aktif di outlet Order (PIN kasir ditolak), sedangkan Owner/Manager yang mencatat sendiri tidak perlu PIN. Dicek di `PaymentUseCase.kasbon` dalam satu transaksi; penolakan membatalkan seluruh perubahan (Order tetap OPEN, stok tidak terpotong). Batas diatur di Pengaturan → Pembayaran (Owner saja). AuditLog `KASBON` untuk kasbon di atas batas mencatat `disetujuiOleh` (atau `olehPeran`), `totalKasbon`, dan `batas`. Karena piutang hanya tersimpan di perangkat (belum ikut sync), total hanya menghitung kasbon yang dicatat di perangkat ini.
2. Grosir & satuan (mode Ritel saja): produk punya satuan dasar, satuan besar opsional (1 satuan besar = N satuan dasar, pola `BahanBaku.faktorKonversi`) dengan harga khusus atau N × harga jual, dan sampai 5 tier `ProductPriceTier(minQty, hargaGrosir)` per satuan dasar. Keranjang memilih harga tier tertinggi yang terpenuhi setiap qty berubah (tidak pernah di atas harga jual). OrderItem menyimpan `faktorSatuan`; stok (cek, SALE, void, retur) dihitung dalam satuan dasar = qty × faktor. Kasir menambah satuan besar lewat "+1 dus" di kartu produk.
3. Stock opname: Produk & Stok → ⋮ → Stock Opname. Ketik stok fisik; selisih otomatis; alasan wajib (Hilang/Rusak/Salah catat); simpan = mutasi ADJUSTMENT per produk + AuditLog `PENYESUAIAN_STOK` dan ringkasan `STOCK_OPNAME`. Selisih besar (≥ 10 unit atau ≥ Rp100.000 × HPP) oleh selain Pemilik wajib PIN Pemilik (Manager ditolak). Konsinyasi: produk dapat ditandai titipan dengan nama penitip; harga setor disimpan sebagai HPP; Laporan menampilkan setoran per penitip = Σ (terjual − retur) × harga setor (snapshot).
4. Tutup Kasir: bottom sheet menampilkan Modal awal + Penjualan tunai + Kas masuk (termasuk cicilan kasbon tunai) − Kas keluar − Retur tunai = Saldo seharusnya, input uang di laci langsung atau lewat hitung pecahan (Rp100.000 … Rp100), selisih (+/−) tampil sebelum konfirmasi. Setelah ditutup, ringkasan dapat dicetak ke printer thermal atau dibagikan (teks sama dengan cetakan).
5. Migrasi Room v8 → v9: kolom `products.satuanBesar/isiSatuanBesar/hargaSatuanBesar/isKonsinyasi/namaPenitip`, `order_items.faktorSatuan (default 1)/satuanSnapshot`, tabel baru; tanpa migrasi destruktif.

### T. Operasional Cepat Tahap 3 (Revisi 2)

#### R48 — Modifier, foto, tiket dapur, QRIS offline, split bayar, pembulatan, retur/tukar, barcode gun
**AC:**
1. Modifier/topping (mode F&B saja): tabel `modifier_groups` (nama, wajib, maks pilih) dan `modifier_options` (nama, tambahan harga), diatur dari Produk ⋮. Produk bermodifier yang diketuk di kasir membuka bottom sheet; harga baris = harga + Σ tambahan; baris dengan modifier berbeda tidak digabung; teks modifier tampil di keranjang, struk, dan tiket dapur. Foto produk lokal (galeri → maks 480 px JPEG 80 di `filesDir/foto_produk/`, tidak ikut sync maupun `.posbak`; ikut paket `.posbackup` R49-AC3) tampil di kartu kasir. "Cetak Tiket Dapur" (mode F&B) di keranjang dan struk mencetak item, qty, modifier, catatan, meja/label tanpa harga.
2. QRIS statis → dinamis offline: Pengaturan → Pembayaran menerima tempel payload atau unggah gambar QRIS statis (dibaca lokal dengan ZXing); disimpan hanya bila diawali `000201` dan CRC16 valid. Di layar QRIS, bila gateway tidak ada atau HP offline, tag 01 menjadi `12`, tag 54 = sisa bayar disisipkan setelah tag 53, CRC16-CCITT dihitung ulang, lalu dirender jadi QR. Banner wajib: "Mode QRIS Offline: pastikan cek notifikasi mutasi bank sebelum klik Lunas"; Lunas tetap lewat konfirmasi manual (R39).
3. Split bayar: bottom sheet di checkout membagi sisa menjadi bagian non-tunai (QRIS/Kartu/E-Wallet) + bagian tunai; uang tunai diterima ≥ bagian tunai, kembalian = diterima − bagian tunai; bagian tunai dicatat lalu langsung lanjut ke QRIS/konfirmasi manual untuk sisa. Pembulatan total per outlet: nonaktif / Rp100 / Rp500 terdekat (setengah ke atas), dihitung setelah service & pajak (R45), tercatat di Order dan tercetak di struk.
4. Retur/tukar dari struk (dibuka dari Riwayat): bottom sheet pilih qty per item (sebagian/semua), alasan cepat atau bebas, mode "Uang kembali" (stok kembali, kas keluar/potong kasbon, perkiraan nominal ditampilkan) atau "Tukar barang sejenis" (tanpa uang, barang pengganti ADJUSTMENT −qty, AuditLog `TUKAR_BARANG`). Selain Pemilik wajib PIN Pemilik (dicek ulang di repository; Manager tidak cukup). Barcode gun HID: ketikan sangat cepat (≤ 80 ms antar karakter, ≥ 4 karakter) diakhiri Enter di layar kasir langsung menambah produk ke keranjang tanpa kamera.
5. Migrasi Room v9 → v10 menambah kolom (`products.fotoPath`, `outlets/orders.pembulatan`, `order_items.modifierTeks/modifierKunci`) dan 2 tabel baru; tanpa migrasi destruktif.

### U. Kepatuhan, Migrasi & Dukungan Tahap 4 (Revisi 2)

#### R49 — PPh Final UMKM 0,5%, data pelanggan (UU PDP), paket `.posbackup`, Bantuan
Tidak ada data sensitif yang keluar ke server eksternal tanpa tindakan eksplisit pengguna: ekspor, paket backup, dan chat WhatsApp hanya terjadi setelah pengguna menekan tombol dan memilih tujuan sendiri.

**AC:**
1. Kelola → Laporan Pajak (Owner, `LAPORAN_SEMUA_OUTLET`): omzet kumulatif Januari s.d. bulan berjalan dari transaksi lunas semua outlet (`LaporanRepository.ringkasanSemua`, tanpa PB1/PPN, dikurangi retur) + isian opsional "Omzet dari Usaha Lain (di luar aplikasi)" per tahun. Pilihan jenis wajib pajak Orang Pribadi / Badan (tersimpan di pengaturan). Orang Pribadi: progress bar menuju batas bebas Rp500 juta; pajak per bulan = 0,5% × bagian omzet bulan itu yang berada di atas batas kumulatif (omzet usaha lain memakai batas lebih dulu); Badan: 0,5% × seluruh omzet. Dibulatkan ke bawah. Disclaimer wajib tepat di bawah angka: "Angka ini hanya simulasi/perkiraan pencatatan internal, bukan nasihat pajak resmi."
2. Data pelanggan: nomor HP opsional. Menyimpan pelanggan baru (menu Pelanggan dan sheet pelanggan kasir) wajib centang persetujuan dengan info tujuan (struk WA, piutang, poin); waktu persetujuan disimpan di `customers.persetujuanPada`. Detail pelanggan (bottom sheet) menampilkan tanggal persetujuan, "Ekspor JSON"/"Ekspor CSV" (profil + transaksi + poin + piutang, dibagikan lewat share sheet), dan "Hapus / Anonimkan Pelanggan": konfirmasi → nama menjadi "Pelanggan Terhapus", HP dihapus, member/persetujuan dicabut, `dianonimkanPada` diisi, AuditLog `ANONIMKAN_PELANGGAN`; `customerId` di Order tetap sehingga omzet/laporan tidak berubah. Ditolak bila masih ada kasbon aktif. Pelanggan teranonim tidak muncul di pencarian; sync membawa status anonim (penerima menghapus HP).
3. Kelola → Backup & Pulihkan (Owner, `BACKUP_RESTORE`): "Buat Paket Backup" menulis satu file `.posbackup` (ZIP) berisi `data.posbak` (backup database R38), `foto.posbak` (ZIP foto produk terenkripsi), `printer.posbak` (pengaturan printer terenkripsi), dan `manifest.json` (format, versi, versi aplikasi, waktu, SHA-256 tiap entri). Password memakai aturan R38; enkripsi AES-256-GCM/PBKDF2 yang sama. "Pulihkan di HP Baru" memakai alur pulihkan R38: file dikenali dari tanda ZIP, entri ganda/manifest hilang/checksum tidak cocok ditolak, lalu `data.posbak` divalidasi restorer (tag GCM, versi skema) sebelum database aktif ditimpa; foto (nama file aman, tanpa path traversal) dan pengaturan printer dipasang setelah restore database berhasil. `.posbak` lama tetap diterima.
4. Pengaturan → Bantuan (juga di lembar Akun agar Kasir bisa membuka): daftar video tutorial YouTube (link `https://` dari `res/values/dukungan.xml`; kosong = disembunyikan), tombol WhatsApp Support dengan jam layanan yang jelas (pesan awal hanya berisi versi aplikasi), dan layar "Apa yang Baru" (changelog per versi dari resource).
5. Migrasi Room v10 → v11 menambah kolom `customers.persetujuanPada` dan `customers.dianonimkanPada` (INTEGER, nullable); tanpa migrasi destruktif.

### V. Adaptive Layout HP & Tablet (Revisi 2)

#### R50 — Tata letak adaptif (WindowSizeClass)
Hanya tata letak yang berbeda; ViewModel, state, dan logika bisnis sama untuk semua ukuran.

**AC:**
1. `MainActivity` menghitung `calculateWindowSizeClass` dan menyediakan `LocalUkuranLayar` (lebar Compact < 600 dp / Medium 600–839 / Expanded ≥ 840; tinggi Compact < 480 dp) untuk seluruh UI. Rotasi/split-screen tidak membuat ulang Activity (`configChanges` termasuk `screenSize|smallestScreenSize|screenLayout`); Manifest tidak memaksa orientasi.
2. Compact: bottom `NavigationBar`. Medium/Expanded: `NavigationRail` kiri dengan item dan aksi yang sama (Kasir, Produk, HPP; Kelola + Akun di bawah).
3. Kasir split-pane bila lebar Expanded dan tinggi bukan Compact: katalog (weight 0,62, `GridCells.Adaptive(140.dp)`) + panel keranjang permanen (weight 0,38) memakai `CartViewModel` yang sama; bilah keranjang bawah disembunyikan; "Lanjutkan" pesanan ditahan kembali ke Kasir.
4. Expanded: daftar-detail di Riwayat transaksi (struk di panel kanan), Produk (form produk di panel kanan), Piutang (cicilan + tagih WA di panel kanan), dan Laporan (dua kolom). `AdaptiveSheetOrDialog`: bottom sheet di Compact, Dialog lebar maks 480 dp di Medium/Expanded, untuk Modifier, Item Cepat, Split Bayar, PIN (semua dialog PIN), menu Kelola dan Akun, serta cicilan. Layar form/pengaturan dibatasi lebar 720 dp di tengah.
5. Verifikasi visual: workflow manual `tangkapan-adaptif.yml` (emulator) menangkap layar asli dengan data demo di 360×640 dp (layar HP sungguhan) dan 1024×768 dp.

## 4. Ketertelusuran (Requirement → Area Paket → Tugas)

| Requirement | Paket utama | Tugas (`tasks.md`) |
|---|---|---|
| R1–R4, R37 | `ui/theme`, `ui/navigation`, `ui/screens/onboarding`, `util` | T1, T2, T22 |
| R5–R9 | `ui/screens/pos`, `ui/viewmodel`, `data/repository` | T6, T7, T8, T9 |
| R10 | `sync`, `data/dao` | T3, T10, T10A |
| R11–R14 | `ui/screens/table`, `data/repository` | T11, T12 |
| R15–R17 | `payment`, `net`, `ui/screens/payment`, `ui/screens/settings` | T9, T13, T13A |
| R18–R21 | `ui/screens/inventory`, `data/repository` | T14, T15 |
| R22–R24 | `ui/screens/report`, `data/dao` (query agregasi) | T16 |
| R25–R27 | `ui/screens/auth`, `ui/screens/shift`, `ui/screens/dashboard`, `util` (hash PIN) | T5, T17, T18 |
| R28–R31 | `ui/screens/crm`, `util` (kalkulator harga) | T19, T20 |
| R32–R35 | `AndroidManifest.xml`, `res/xml` (termasuk network security config), `proguard-rules.pro`, `.github/workflows` | T1, T21, T23 |
| R36 | `data` (seed) | T4 |
| R38 | `backup`, `ui/screens/settings/backup`, `ui/screens/onboarding` | T4A |
| R39 | `payment` (`PaymentVerifier`, gateway nyata), `ui/screens/payment`, `ui/screens/report` (Perlu Cek Mutasi) | T13A |
| R40 | `data/crypto`, `data` (`AppDatabase`) | T1, T3 |
| R41 | `util` (kode pemulihan), `ui/screens/auth`, `ui/screens/onboarding` | T5A |
| R42 | `printer`, `ui/screens/settings/printer` | T9A |
| R43 | `sync` (`RestSyncApi`, `ConflictResolver`), `net`, `data/dao` | T3, T10A, T18 |
| R44 | `ui/screens/settings/sync`, `ui/screens/dashboard`, `res/xml` | T10A, T18 |
| R49 | `util` (`SimulasiPph`, `EksporPelanggan`), `backup` (`PaketBackup`), `ui/screens/laporan`, `ui/screens/crm`, `ui/screens/backup`, `ui/screens/bantuan`, `res/values/dukungan.xml` | T29 |
| R50 | `ui/adaptif`, `ui/navigation`, `ui/screens/kasir`, `ui/screens/inventori`, `ui/screens/toko`, `ui/screens/laporan`, `MainActivity`, `AndroidManifest.xml` | T30 |

---

## 5. Di Luar Cakupan

### 5.1 Di luar cakupan Tahap 1 (tahap dokumen ini)
- Menulis kode implementasi apa pun (Kotlin, XML, resource).
- Mengubah file Gradle yang sudah ada (`settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `gradle.properties`, wrapper). Penambahan dependensi SQLCipher dan `abiFilters` baru direncanakan di T1.
- Compile, build, atau menjalankan APK, test, maupun workflow CI.
- Membuat workflow GitHub Actions (baru direncanakan di `tasks.md`).

### 5.2 Di luar cakupan versi 1.0 aplikasi

**Dipindahkan ke cakupan v1.0 pada Revisi 1** (tidak lagi di luar cakupan): printer struk thermal Bluetooth (R42), backup terenkripsi `.posbak` (R38), enkripsi database penuh SQLCipher (R40), panggilan jaringan nyata ke Midtrans/Xendit untuk buat QRIS dan cek status (R17, R39), serta klien sinkronisasi REST lintas perangkat dan agregasi multi-outlet dari data tersinkron (R43, R44, R27).

**Tetap di luar cakupan v1.0:**
- **QRIS live** tanpa API key gateway yang valid.
- **Webhook/callback otomatis dari gateway.** Webhook butuh server publik penerima notifikasi, yang tidak disediakan aplikasi. Sebagai gantinya aplikasi melakukan polling `PaymentGateway.cekStatus` selama QR aktif dan memeriksa ulang pembayaran tertunda lewat WorkManager (R39-AC2, AC5).
- **Printer struk USB thermal**, printer jaringan/Wi-Fi, dan cetak tiket dapur ke printer terpisah.
- **Pembuatan, hosting, atau pengoperasian server backend sinkronisasi.** Aplikasi hanya klien sesuai kontrak R43; server disediakan owner sendiri atau layanan pilihannya. Layanan sync terkelola dari pengembang aplikasi dan Firebase tidak termasuk.
- **Backup cloud otomatis**: unggah otomatis ke Google Drive/cloud tanpa tindakan pengguna dan Google Drive API. v1.0 menyediakan file manual, pengingat, dan backup otomatis saat tutup shift ke folder lokal/kartu SD (R38-AC15); backup terjadwal berbasis waktu tetap di luar cakupan.
- Sinkronisasi real-time bill meja terbuka dan status meja antar perangkat (bill `OPEN`/`HELD` tetap lokal, R43-AC7).
- Validasi kuota voucher terpusat; kuota dapat terlampaui bila beberapa perangkat memakai voucher yang sama saat offline.
- Verifikasi otomatis pembayaran kartu lewat EDC bank (tetap konfirmasi manual dengan syarat R39).
- Pemulihan data bila kunci database hilang dan tidak ada file backup (R40-AC5).
- Pajak (PPN) dan service charge yang kompleks, e-Faktur, integrasi akuntansi.
- Kitchen Display System, pemesanan mandiri pelanggan (self-order QR meja), integrasi ojek online.
- Varian/modifier produk bertingkat, resep/bahan baku (BOM), multi-gudang, transfer stok antar outlet.
- Login akun cloud (email/Google), pemulihan akun jarak jauh (pemulihan PIN Owner v1.0 hanya lokal lewat kode pemulihan, R41).
- Bahasa selain Indonesia, versi tablet/landscape khusus, iOS.

---

## 6. Temuan

### 6.1 Temuan pada konfigurasi yang ada (perlu ditangani di tahap implementasi)

Ditemukan saat meninjau file proyek. File-file ini **tidak diubah** pada Tahap 1; perbaikannya dijadwalkan di `tasks.md` (T1).

| # | Temuan | Dampak | Usulan |
|---|---|---|---|
| F1 | `composeOptions.kotlinCompilerExtensionVersion = "1.7.1"` dipasangkan dengan Kotlin `1.9.24`. Kotlin 1.9.24 membutuhkan Compose Compiler `1.5.14`; versi 1.7.x tidak ada sebagai compiler extension. | Build hampir pasti gagal | Ganti ke `1.5.14`, atau naik ke Kotlin 2.0.x + plugin `org.jetbrains.kotlin.plugin.compose` (dan KSP yang sesuai) |
| F2 | `proguardFiles(..., "proguard-rules.pro")` direferensikan, tetapi `app/proguard-rules.pro` belum ada. | Build rilis gagal/peringatan, aturan keep tidak ada | Buat file dengan aturan Room/SQLCipher/ZXing/penghapusan Log |
| F3 | Belum ada `AndroidManifest.xml`, `gradlew`/`gradlew.bat`, dan `gradle/wrapper/gradle-wrapper.jar`. | Proyek tidak bisa dibangun di CI | Generate wrapper Gradle 8.7, buat manifest |
| F4 | `com.journeyapps:zxing-android-embedded` dipakai bersamaan dengan CameraX + ZXing core. Library ini membawa implementasi kamera sendiri (Camera1) yang tumpang-tindih dengan CameraX. | Menambah ukuran APK, dua jalur kamera | Pakai CameraX + `zxing:core` saja; hapus `zxing-android-embedded` (QR rendering cukup dengan `zxing:core`) |
| F5 | `androidx.security:security-crypto:1.1.0-alpha06` berstatus alpha dan API-nya telah ditandai deprecated oleh Google. | Risiko pemeliharaan jangka panjang. Sejak Revisi 1 library ini juga menjaga kunci database (R40), sehingga kerusakan/penggantian di masa depan berisiko membuat DB tidak terbuka | Tetap dipakai untuk v1.0; bungkus di antarmuka `SecureStore` agar mudah diganti (Tink + DataStore). Penggantian nanti wajib menyertakan migrasi kunci yang diuji, dan backup `.posbak` (R38) menjadi jaring pengaman |
| F6 | Folder `.github/workflows/` kosong. | Belum ada build APK otomatis | Dibuat di T23 |
| F7 | `app/build.gradle.kts` belum memuat dependensi SQLCipher maupun `ndk.abiFilters`. | Tanpa filter ABI, APK universal membawa `libsqlcipher.so` untuk 4 ABI dan berisiko melewati batas 20 MB | Tambah `net.zetetic:sqlcipher-android` + `androidx.sqlite:sqlite-ktx` dan `abiFilters` `armeabi-v7a`, `arm64-v8a` untuk rilis (T1.8, T1.9; perlu konfirmasi pemilik proyek seperti perubahan Gradle lain) |

### 6.2 Temuan desain dari Revisi 1

| # | Temuan | Dampak | Penanganan di spec |
|---|---|---|---|
| F8 | Memanggil API Midtrans/Xendit langsung dari aplikasi (R17, R39) berarti Server/Secret Key berada di perangkat. Dokumentasi penyedia menganjurkan key server hanya dipakai di sisi server. | Key dapat diambil dari perangkat yang di-root atau dicuri | Key hanya di `SecureStore`, hanya Owner yang mengatur, tidak pernah tampil utuh/di log; peringatan saat menyimpan (R17-AC7); anjuran memakai key berizin terbatas bila penyedia mendukung. Rute pembayaran lewat backend owner (proxy) dicatat sebagai pengembangan berikutnya |
| F9 | Pencarian Bluetooth di Android 8–11 mensyaratkan izin lokasi. | Bertentangan dengan larangan izin lokasi (R32) | Di Android 8–11 hanya printer yang sudah dipasangkan yang ditampilkan; `BLUETOOTH_SCAN` dengan `neverForLocation` hanya di Android 12+ (R32-AC1, AC6) |
| F10 | Sync multi-perangkat butuh ID dan nomor struk yang unik lintas perangkat, serta stok/poin yang tidak boleh ditimpa LWW. | ID auto-increment dan stok yang ditimpa akan menyebabkan tabrakan dan selisih stok | Primary key UUID sejak skema v1 (§2.2), kode perangkat di nomor struk (R9-AC3), stok/poin/kuota dihitung dari data append-only (R43-AC6, R28-AC7) |
| F11 | Last-write-wins bergantung pada jam perangkat. | Perangkat dengan jam salah dapat memenangkan konflik secara keliru | Peringatan selisih jam > 5 menit (R43-AC9); data finansial bersifat append-only sehingga tidak terdampak LWW |
| F12 | Kunci SQLCipher hanya ada di Keystore perangkat. | HP rusak/reset = data hilang tanpa backup | Peringatan onboarding (R40-AC6), pengingat backup (R38-AC10), layar pemulihan saat kunci tidak terbaca (R40-AC5) |

---

## 7. Asumsi

1. Satu perangkat = satu outlet aktif pada satu waktu; banyak kasir bergantian di perangkat yang sama memakai PIN. Beberapa perangkat per outlet hanya didukung bila sync aktif (R43).
2. Harga jual sudah termasuk pajak (tidak ada perhitungan PPN terpisah di v1.0).
3. Nilai default (rasio poin, timeout sesi, kedaluwarsa QR, batas konfirmasi manual, interval pengingat backup) dapat diubah owner di Pengaturan.
4. "Grafik sederhana" cukup berupa grafik batang; tidak perlu interaksi zoom/pan.
5. Akun manager tidak dibuat di data demo; owner dapat membuatnya.
6. Owner yang ingin sync menyediakan server yang mematuhi kontrak R43-AC1; aplikasi tidak menyertakan atau mengoperasikan server.
7. Printer yang didukung adalah printer thermal Bluetooth Classic (SPP) yang menerima perintah ESC/POS standar; printer khusus BLE-only tidak dijamin.
8. Kode pemulihan memakai bentuk 12 karakter (bukan 8 kata) agar tidak perlu daftar kata Bahasa Indonesia di APK.
9. Perkiraan ukuran SQLCipher (±2,5–3,5 MB per ABI) berasal dari ukuran AAR yang umum; angka pasti diukur di T1.12 sebelum fitur lain dibangun.

---

## 8. Riwayat Revisi

| Revisi | Ringkasan |
|---|---|
| Tahap 1 awal | R1–R37 |
| Revisi 1 | Tambah R38 (backup `.posbak`), R39 (verifikasi gateway + konfirmasi manual terbatas), R40 (SQLCipher), R41 (kode pemulihan PIN Owner), R42 (printer Bluetooth ESC/POS), R43–R44 (sync REST v1 + status). Ubah R2, R9, R10, R15, R16, R17, R25, R27, R28, R32, R33, R35. Batas APK < 15 MB → < 20 MB. Perbarui §1.1, §2, §4, §5.2, §6, §7. Nomor R1–R37 tidak berubah |

---

## 9. Status Implementasi (Tahap 2, Batch 6 — 2026-12-04)

**Arti status:**

- ✅ **Terimplementasi (kode)** — kode + layar + unit test JVM terkait ada di repo, tetapi
  **belum pernah dikompilasi**: VM tidak punya JDK/Gradle. Bukti nyata menunggu build
  GitHub Actions (T23) setelah push.
- ⚠️ **Terimplementasi, belum terbukti di perangkat/CI** — kode ada, tetapi verifikasi
  akhirnya butuh perangkat Android dan/atau server live.
- ⏳ **Sisa** — belum dikerjakan, menunggu perangkat/CI artifact.

| Requirement | Status | Catatan |
|---|---|---|
| R1 Platform Android | ✅ | minSdk 26, targetSdk 34 |
| R2 Onboarding + data demo | ✅ | Onboarding + DemoSeeder (12 ritel, 8 menu, 4 meja, PIN 1234/0000) |
| R3 Bahasa Indonesia, UI | ✅ | strings.xml, cek hardcode lolos di CI |
| R4 Mode F&B + Ritel | ✅ | ModeUsaha per outlet, ganti mode (Owner/Manager) |
| R5 Kasir offline | ✅ | Room offline-first, antrean sync |
| R6 Barcode scan | ✅ | CameraX + ZXing, tambah produk dari scan (T14.2) |
| R7 Keranjang & diskon item | ✅ | KeranjangUseCase + PriceCalculator |
| R8 Hold/resume transaksi | ✅ | |
| R9 Checkout & struk | ✅ | Nomor struk, kembalian, struk share/PNG |
| R10 Multi-outlet (satu perangkat) | ✅ | Outlet CRUD + switcher (T18) |
| R11 Meja F&B | ✅ | Meja + bill meja |
| R12 Ronde & kirim ke dapur | ✅ | |
| R13 Gabung/pisah bill | ✅ | MergeSplitUseCase, bagi rata |
| R14 Bawa pulang | ✅ | |
| R15 Pembayaran tunai/kartu/e-wallet | ✅ | |
| R16 QRIS dinamis | ✅ | Midtrans/Xendit gateway + stub Demo; **QRIS live butuh API key** |
| R17 Gateway Midtrans/Xendit | ⚠️ | Kode gateway + polling ada; belum diuji ke API live |
| R18 Produk & kategori | ✅ | CRUD, arsip/hapus, urutan kategori (T14) |
| R19 Stok real-time | ✅ | Mutasi append-only, sesuaikan stok + riwayat, notifikasi stok menipis (T14.6) |
| R20 Supplier | ✅ | CRUD supplier (T15) |
| R21 Purchase Order | ✅ | DRAFT→ORDERED→RECEIVED, terima barang atomik + kas keluar (T15) |
| R22 Laporan omzet/laba | ✅ | Omzet − retur, laba kotor/bersih, pengeluaran (T16) |
| R23 Arus kas | ✅ | Per metode, masuk/keluar/bersih (T16) |
| R24 Analitik terlaris & grafik | ✅ | Top 10, grafik batang Canvas, CSV (T16) |
| R25 Karyawan & hak akses | ✅ | Tambah/nonaktifkan/reset PIN/ubah peran, Owner terakhir dilindungi (T17) |
| R26 Shift & kas laci | ✅ | Buka/tutup shift, kas seharusnya + selisih (T17); GuardShift AKTIF |
| R27 Dashboard Owner multi-outlet | ✅ | Ringkasan gabungan + label sinkron terakhir (T18) |
| R28 CRM & poin | ✅ | Pelanggan, ledger poin, earn/redeem/reversal (T19) |
| R29 Diskon member | ✅ | Langkah member di PriceCalculator |
| R30 Promo B1G1 | ✅ | CRUD promo, satu promo aktif per produk (T20) |
| R31 Voucher | ✅ | CRUD + validasi + kuota, urutan R31-AC5 diuji (T20) |
| R32 Keamanan umum | ✅ | Izin minimal, network-security-config (tanpa cleartext), SafeLog |
| R33 PIN & kunci | ✅ | PBKDF2, penguncian, PIN demo dilarang |
| R34 Build & CI | ⚠️ | Workflow lengkap (lint, test, build, size gate); **menunggu run hijau di GitHub** |
| R35 Ukuran APK < 20 MB | ⏳ | Baseline belum diukur (T1.12); gate CI akan menolak bila ≥ 20 MB |
| R36–R37 (non-fungsional lain) | ✅ | |
| R38 Backup `.posbak` | ✅ | AES-256-GCM, restore + cek integritas, pengingat |
| R39 Verifikasi pembayaran | ⚠️ | Polling + konfirmasi manual + "Perlu Cek Mutasi"; belum diuji ke gateway live |
| R40 SQLCipher | ✅ | Enkripsi penuh; migrasi plaintext→SQLCipher (T22.10 ⏳ di perangkat) |
| R41 Kode pemulihan PIN | ✅ | Kode 12 karakter, sekali pakai |
| R42 Printer Bluetooth | ⚠️ | ESC/POS + pairing + fallback; **golden test T9A.8 belum dibuat, belum uji printer fisik** |
| R43 Sync REST v1 | ⚠️ | Klien REST + initial push + LWW; **belum uji dua perangkat (T22.9)** |
| R44 Status sinkronisasi | ✅ | Layar status jujur + indikator progres push awal (T10A.10) |

### Sisa pekerjaan untuk tahap berikutnya

1. **Push ke GitHub → pantau CI hijau** (T23.1–T23.8): lint, unit test, build debug+rilis,
   gate ukuran < 20 MB. Perbaiki kegagalan build bila ada.
2. **Smoke test APK di perangkat bersih** (T24.1–T24.3): onboarding data demo, verifikasi
   12 produk/8 menu/4 meja/PIN demo, catat ukuran APK final.
3. **Uji printer fisik** 58 mm/80 mm Bluetooth (T9A.8 golden test + cetak nyata).
4. **Uji sync dua perangkat** dengan FakeSyncServer/server nyata (T22.9) dan migrasi
   database plaintext→SQLCipher + skenario kunci hilang (T22.10).
5. **Uji gateway live** (Midtrans/Xendit sandbox) untuk QRIS dinamis + polling (R17/R39).
6. **Uji performa di perangkat**: cold start, pencarian 1.000 produk, laporan 10.000
   transaksi, backup/restore 10.000 transaksi (T22.7–T22.8).
7. **Uji UI Compose** untuk alur kritis (kasir→checkout→lunas, buka/tutup shift) di
   perangkat API 26 dan API 34 (T22.5–T22.6).
