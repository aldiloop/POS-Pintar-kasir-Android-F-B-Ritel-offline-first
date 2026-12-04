Kamu adalah implementor POS Pintar Tahap 2. Kerjakan di ~/workspace/pos-pintar/ mengikuti .kiro/specs/pos-pintar/spec.md (44 requirements R1-R44) dan tasks.md (29 tugas, 212 sub-tugas). Bahasa kode/komentar dan UI: Bahasa Indonesia.

BATCH INI: kerjakan T1 (sisa), T2, T3, T4. Jangan kerjakan T4A, T5, dst. Jangan ubah spec.md.

SUDAH SELESAI SEBELUMNYA (jangan diulang, cukup verifikasi isinya benar):
- T1.1 Compose Compiler 1.5.14 untuk Kotlin 1.9.24 (app/build.gradle.kts).
- T1.2 Gradle wrapper 8.7: gradlew, gradlew.bat, gradle/wrapper/gradle-wrapper.jar sudah ada.
- T1.3 app/src/main/AndroidManifest.xml sudah dibuat (izin minimal R32 + Bluetooth R42, allowBackup=false, dataExtractionRules).
- T1.4 + T1.11 app/proguard-rules.pro sudah dibuat (keep Room/SQLCipher/ZXing, hapus Log di rilis).
- T1.5 zxing-android-embedded sudah dihapus, pakai CameraX + zxing:core.
- T1.6 room.schemaLocation ke app/schemas/ via argumen KSP.
- T1.7 resourceConfigurations += "id".
- T1.8 sqlcipher-android 4.6.1 + sqlite-ktx 2.4.0 sudah ditambah.
- T1.9 ndk.abiFilters rilis armeabi-v7a + arm64-v8a; debug tambah x86_64.
- res/xml/data_extraction_rules.xml dan res/values/themes.xml (Theme.PosPintar) sudah dibuat.
- PosPintarApp dan MainActivity BELUM ADA — kamu yang buat di T2 (manifest sudah merujuk keduanya).

ATURAN PENTING:
- JANGAN jalankan ./gradlew assemble / build / test lokal di VM ini (RAM VM pernah gagal, Gradle disconnect). Tulis kode saja, periksa konsistensi dengan membaca file. Build APK dilakukan nanti via GitHub Actions (T23), bukan di sini.
- Jangan hardcode API key, secret, token, keystore, URL server, password. Jangan klaim QRIS live.
- Jangan ubah nomor requirement di spec.md.

T1 (sisa):
- T1.10 Implementasi SecureStore (EncryptedSharedPreferences, MasterKey AES256_GCM) dan DatabaseKeyProvider: kunci 32 byte SecureRandom, dibuat sekali, tidak di-hardcode, tidak di-log. Letak: util/SecureStore.kt dan data/DatabaseKeyProvider.kt (atau paket util — konsisten).
- T1.12 Catat baseline ukuran APK di docs/ukuran-apk-baseline.md (perkiraan komponen, target <20 MB R35-AC2; perkiraan ukuran libsqlcipher per ABI). Jika perkiraan >12 MB untuk APK kosong+SQLCipher, catat peringatan itu di file tersebut.

T2 — Fondasi (R1-R4, R37, R40):
- T2.1 Tema Material 3 (warna, tipografi, bentuk) di ui/theme, terang + gelap mengikuti sistem. Ganti/isi themes.xml yang sudah ada bila perlu, jangan duplikat style.
- T2.2 AppContainer (DI manual) di kelas Application PosPintarApp: database, repository, DataStore, SecureStore.
- T2.3 MainActivity + NavHost dan definisi rute di ui/navigation, termasuk kerangka guard peran (diisi di T5).
- T2.4 Util: RupiahFormatter (Rp12.500, ringkas "1,2 jt"), formatter tanggal Indonesia, generator nomor struk KODE-YYYYMMDD-NNNN.
- T2.5 strings.xml Bahasa Indonesia (termasuk app_name "POS Pintar"); aturan lint agar tidak ada string UI hardcode. Buat juga ikon launcher sederhana (mipmap/ic_launcher) bila belum ada — boleh vector/placeholder yang valid.
- T2.6 SettingsStore (DataStore Preferences): status onboarding, outlet aktif, mode, timeout sesi.
- T2.7 Layar onboarding 3 langkah (jenis usaha → nama outlet → data demo/kosong) dengan indikator "Langkah X dari 3".
- T2.8 Logika pergantian mode Ritel/F&B: layar utama berganti, peringatan jika ada bill terbuka.
- T2.9 Kerangka layar keamanan setelah langkah 3: peringatan kunci database dengan centang "Saya mengerti" (R40-AC6) dan slot layar "Simpan Kode Pemulihan" (diisi di T5A); tautan "Sudah punya file backup? Pulihkan" di langkah 1 (diisi di T4A).

T3 — Skema database Room (R10, R18, R19, R37, R39, R40, R43):
- Semua entity spec §2.3: Outlet, User, Category, Product, StockMovement, DiningTable, Order, OrderItem, Payment (lengkap: status EXPIRED, verifikasi, gatewayOrderId, empatDigitTerakhir, alasanManual, disetujuiOleh, kolom cek mutasi), Shift, CashMovement, Expense, Supplier, PurchaseOrder, PurchaseOrderItem, Customer, Promo, Voucher, SyncQueue, SyncCursor, PointLedger, AuditLog.
- Kolom standar outletId, createdAt, updatedAt, syncStatus, deletedAt; PK UUID v4 String untuk entity yang disinkronkan; uang Long.
- Index/constraint unik: barcode per outlet, nomor meja per outlet, kode voucher, nomor HP pelanggan, nomor struk.
- TypeConverter enum, DAO per agregat (Flow untuk UI, suspend untuk tulis).
- AppDatabase versi 1, ekspor skema ke app/schemas/, tanpa fallbackToDestructiveMigration di rilis.
- Buka AppDatabase lewat SupportOpenHelperFactory SQLCipher dengan kunci dari DatabaseKeyProvider di debug dan rilis.
- PlaintextDbMigrator: deteksi header "SQLite format 3", sqlcipher_export, bandingkan jumlah record, baru hapus file lama; gagal -> file lama tetap.
- Layar "Database tidak dapat dibuka di HP ini" dengan pilihan Pulihkan dari backup / Mulai dari kosong (ketik HAPUS).

T4 — Repository dan seed data demo (R36, R19):
- Repository per domain (Produk, Order, Meja, Inventory, Laporan, User, CRM) membungkus DAO + withTransaction.
- DemoSeeder: 1 outlet "Toko Pintar Demo" kode TPD, 4 meja, kategori, 12 produk ritel persis tabel R36-AC3 (barcode EAN-13 valid prefix 200, produk #8 di bawah stok minimum), 8 menu F&B persis R36-AC4, 1 promo B1G1 nonaktif "Es Teh Manis".
- Seed akun Owner PIN 1234 dan Kasir PIN 0000 via PinHasher (buat PinHasher: PBKDF2WithHmacSHA256 salt 16 byte >=100.000 iterasi, perbandingan waktu-konstan — dipakai penuh di T5).
- Penanda versi seed idempoten; "Reset Data Demo" konfirmasi ketik RESET.

SELESAI BATCH: tulis laporan singkat di .kiro/logs/impl-batch1-report.md: file yang dibuat/diubah (path + jumlah baris), sub-tugas T1.10, T1.12, T2.1-T4.6 yang selesai, yang belum/tidak bisa dan alasannya, dan apa yang harus dicek di CI build. Lalu centang checkbox sub-tugas yang selesai di tasks.md (ubah "- [ ]" menjadi "- [x]" HANYA untuk sub-tugas batch ini yang benar-benar selesai, termasuk T1.1-T1.9, T1.11 yang sudah dikerjakan sebelumnya dan sudah kamu verifikasi).
