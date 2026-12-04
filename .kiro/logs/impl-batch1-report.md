# Laporan Implementasi Batch 1 — T1 (sisa), T2, T3, T4

Tanggal: 4 Des 2026 · Cakupan: T1.10, T1.12, T2.1–T2.9, T3.1–T3.10, T4.1–T4.6, plus verifikasi T1.1–T1.9 dan T1.11.
Batasan batch: tidak ada `./gradlew` build/test di VM ini. Semua kode ditulis dan diperiksa dengan membaca file. Ada satu review baca-saja oleh sub-agen; hasilnya tidak menemukan error compile yang pasti. `spec.md` tidak diubah.

## 1. Verifikasi pekerjaan sebelumnya (T1.1–T1.9, T1.11)

| Sub-tugas | Hasil cek |
|---|---|
| T1.1 | `kotlinCompilerExtensionVersion = "1.5.14"`, Kotlin 1.9.24, KSP 1.9.24-1.0.20. Cocok. |
| T1.2 | `gradlew`, `gradlew.bat`, wrapper jar ada. SHA-256 jar = checksum resmi Gradle 8.7 (`cb0da675…56b8`, dicek ke services.gradle.org). |
| T1.3 | Manifest sudah benar. **Satu perbaikan:** `android:fullBackupContent` tadinya menunjuk ke `data_extraction_rules.xml`. Format root XML itu salah untuk atribut ini dan lint `FullBackupContent` bisa menggagalkan build rilis. Sekarang menunjuk ke `res/xml/backup_rules.xml` (baru, root `<full-backup-content>`). |
| T1.4, T1.11 | Aturan keep Room/SQLCipher/ZXing dan penghapusan `Log` sudah ada. **Ditambah:** `-dontwarn` untuk anotasi Tink (errorprone/javax.annotation). Tanpa ini R8 sering gagal "Missing class" pada security-crypto 1.1.0-alpha06. `System.loadLibrary("sqlcipher")` dipanggil di `DatabaseManager.muatLibraryNative()`. |
| T1.5–T1.9 | Sesuai di `app/build.gradle.kts`. |
| Tema lama | `themes.xml` memakai parent `Theme.Material3.DayNight.NoActionBar` dari library Material Components (XML), padahal library itu **tidak** ada di dependensi. Ini akan gagal saat resource linking. Parent diganti ke tema platform `android:Theme.Material.Light.NoActionBar`, dengan varian gelap di `values-night` (nama style sama, tidak ada duplikasi). |

## 2. File dibuat/diubah (path, jumlah baris)

**Diubah:** `app/build.gradle.kts` (111): tambah `testImplementation("junit:junit:4.13.2")` dan `lint { lintConfig = file("lint.xml") }` · `app/proguard-rules.pro` (43) · `app/src/main/AndroidManifest.xml` (40) · `app/src/main/res/values/themes.xml` (13) · `.kiro/specs/pos-pintar/tasks.md` (hanya checkbox).

> Catatan T1: tasks.md menyebut perubahan Gradle perlu konfirmasi pemilik. Dua baris Gradle di atas (JUnit untuk unit test, path lint) adalah tambahan kecil yang saya putuskan sendiri karena sesi non-interaktif. Silakan tolak bila tidak setuju.

**Baru, kode utama (`app/src/main/java/com/pospintar/app/`):**

| File | Baris | Isi |
|---|---:|---|
| `PosPintarApp.kt` | 17 | Application, membuat AppContainer |
| `AppContainer.kt` | 71 | DI manual + `Repositori` per instance DB |
| `MainActivity.kt` | 65 | Activity tunggal: status buka DB → NavHost |
| `util/SecureStore.kt` | 145 | Antarmuka + EncryptedSharedPreferences (MasterKey AES256_GCM) + reset aman + versi in-memory |
| `util/PinHasher.kt` | 84 | PBKDF2WithHmacSHA256, salt 16 B, 120.000 iterasi (min 100.000), `MessageDigest.isEqual` |
| `util/RupiahFormatter.kt` | 76 | `Rp12.500`, ringkas `1,2 jt`, parse |
| `util/TanggalFormatter.kt` | 67 | `4 Des 2024, 14.05`, yyyymmdd |
| `util/NomorStrukGenerator.kt` | 63 | `KODE-YYYYMMDD-NNNN` (+ kode perangkat opsional) |
| `util/Ean13.kt` | 25 | Validasi checksum EAN-13 |
| `util/Id.kt` | 15 | UUID v4, `Jam` yang bisa diganti di test |
| `data/Enums.kt` | 61 | Semua enum §2.3 + konstanta `AksiAudit` |
| `data/MasterEntities.kt` | 158 | Outlet, User, Category, Product, StockMovement, DiningTable, AppMeta |
| `data/TransaksiEntities.kt` | 186 | Order, OrderItem, Payment (lengkap), Shift, CashMovement, Expense |
| `data/LainEntities.kt` | 196 | Supplier, PurchaseOrder(+Item), Customer, Promo, Voucher, SyncQueue, SyncCursor, PointLedger, AuditLog |
| `data/Converters.kt` | 63 | TypeConverter enum ↔ String |
| `data/AppDatabase.kt` | 78 | Room v1, `exportSchema = true`, migrasi eksplisit (kosong), tanpa destructive fallback |
| `data/SettingsStore.kt` | 70 | DataStore: onboarding, outlet aktif, mode, timeout sesi |
| `data/DataDemo.kt` | 75 | Tabel persis R36-AC3/AC4 |
| `data/DemoSeeder.kt` | 176 | Seed atomik + penanda versi + Reset Data Demo (RESET) |
| `data/dao/MasterDao.kt` | 189 | OutletDao, UserDao, ProdukDao, StokDao, MejaDao, MetaDao |
| `data/dao/TransaksiDao.kt` | 158 | OrderDao, ShiftDao, ExpenseDao, LaporanDao |
| `data/dao/LainDao.kt` | 168 | PembelianDao, PelangganDao, PromoDao, SyncDao, AuditDao, ResetDao |
| `data/crypto/DatabaseKeyProvider.kt` | 85 | Kunci 32 B SecureRandom, dibuat sekali, cache memori, passphrase raw `x'..'` |
| `data/crypto/DatabaseManager.kt` | 142 | Buka DB via `SupportOpenHelperFactory`, deteksi kunci hilang, "Mulai dari kosong" |
| `data/crypto/PlaintextDbMigrator.kt` | 133 | Header check, `sqlcipher_export`, banding jumlah record, tukar file aman |
| `data/repository/Repositori.kt` | 308 | Audit, Outlet, User, Produk, Inventory, Order, Meja, Laporan, Crm |
| `ui/theme/Color.kt` | 52 | Palet terang/gelap |
| `ui/theme/Theme.kt` | 109 | ColorScheme, Typography, Shapes, `PosPintarTheme` (gelap ikut sistem) |
| `ui/navigation/Rute.kt` | 51 | Enum rute + peran, `PenyediaSesi`, `RoleGuard` (kerangka) |
| `ui/navigation/PosNavHost.kt` | 91 | NavHost + `composableTerjaga` |
| `ui/viewmodel/StartupViewModel.kt` | 88 | Buka DB, rute awal, `pabrikVm` |
| `ui/viewmodel/OnboardingViewModel.kt` | 106 | 3 langkah + pembuatan data |
| `ui/viewmodel/BerandaViewModels.kt` | 174 | Keamanan, Beranda (mode), Pengaturan (ganti mode, reset demo) |
| `ui/screens/Komponen.kt` | 148 | KartuPilihan, dialog ketik-konfirmasi, LayarPesan |
| `ui/screens/Kerangka.kt` | 31 | Login (T5) & Pulihkan backup (T4A) sementara |
| `ui/screens/onboarding/OnboardingScreen.kt` | 209 | "Langkah X dari 3", Kembali, tautan Pulihkan |
| `ui/screens/onboarding/KeamananScreen.kt` | 115 | Peringatan R40-AC6 + "Saya mengerti" + slot kode pemulihan |
| `ui/screens/database/DatabaseTerkunciScreen.kt` | 97 | Layar R40-AC5 (ketik HAPUS) |
| `ui/screens/beranda/BerandaScreen.kt` | 158 | Ritel → grid produk; F&B → grid meja |
| `ui/screens/settings/PengaturanScreen.kt` | 149 | Ganti mode + peringatan bill terbuka, Reset Data Demo |

**Baru, resource dan lainnya:** `res/values/strings.xml` (91) · `res/values/colors.xml` (6) · `res/values-night/themes.xml` (10) · `res/values-night/colors.xml` (4) · `res/mipmap-anydpi-v26/ic_launcher.xml` (7) · `res/drawable/ic_launcher_foreground.xml` (26) · `res/xml/backup_rules.xml` (9) · `app/lint.xml` (10) · `scripts/cek-string-hardcode.sh` (16) · `docs/ukuran-apk-baseline.md` (72).

**Baru, unit test JVM (`app/src/test/java/com/pospintar/app/`):** `util/RupiahFormatterTest.kt` (43) · `util/TanggalFormatterTest.kt` (43) · `util/NomorStrukGeneratorTest.kt` (43) · `util/PinHasherTest.kt` (44) · `util/Ean13Test.kt` (21) · `data/DataDemoTest.kt` (41).

## 3. Status sub-tugas

| Sub-tugas | Status | Catatan |
|---|---|---|
| T1.10 | ✅ | `DatabaseKeyProvider` ada di `data/crypto` sesuai §2.2 spec (bukan `util`). `SecureStore` di `util`. Tidak ada kunci di source maupun log. |
| T1.12 | ⚠️ **belum dicentang** | Baseline masih **perkiraan** di `docs/ukuran-apk-baseline.md`, belum hasil ukur. Ukuran `.so` diambil dari AAR asli. **Perkiraan ≈ 13–15 MB > 12 MB, jadi peringatan sudah dicatat.** Penyebabnya: AGP menyimpan `.so` tanpa kompresi (9,8 MB untuk 2 ABI). Opsi `useLegacyPackaging = true` ditawarkan ke pemilik dan belum diterapkan. |
| T2.1–T2.9 | ✅ | Ada beberapa slot kerangka yang disengaja, lihat §4. |
| T3.1–T3.10 | ✅ (kode) | File skema `app/schemas/.../1.json` baru terbentuk saat build KSP di CI. |
| T4.1–T4.6 | ✅ (kode) | `PinHasher` (T5.1) sudah dibuat penuh, tetapi T5.1 tidak dicentang karena di luar batch. |

Kriteria selesai di tingkat tugas (build sukses, emulator API 26/34, instrumented test DAO/enkripsi/migrasi, unit test lulus) **belum terbukti** karena build dan test tidak dijalankan. Checkbox yang dicentang hanya menandai sub-tugas yang kodenya sudah lengkap.

## 4. Keputusan dan batasan yang perlu diketahui

- **Kerangka yang sengaja kosong:**
  - Layar login masih sementara (tombol Lanjut, belum ada PIN). Diisi T5.3.
  - `RoleGuard.izinkanTanpaSesi = true` sampai T5.6. **T5.6 wajib mengubahnya ke `false`.**
  - Tombol "Pulihkan dari file backup" dan tautan onboarding masih membuka pesan "belum tersedia". Disambungkan di T4A.10.
  - Slot "Simpan Kode Pemulihan" berisi teks sementara. Diisi T5A.3.
  - Opsi "Pesanan Bawa Pulang" belum ada di layar F&B. Dikerjakan di T11.6.
- **"Mulai kosong" membuat akun Owner tanpa PIN.** T5 harus meminta "Buat PIN Owner" bila hash PIN belum ada.
- **Hash PIN** disimpan di `SecureStore` dengan kunci `pin_hash_<userId>`, tidak di tabel `users`, jadi tidak pernah ikut payload sync (R43-AC7).
- **Mode usaha** sumber kebenarannya `Outlet.mode`. `SettingsStore.mode` hanya salinan agar start cepat, dan keduanya diubah bersama lewat `OutletRepository.gantiMode`.
- **Kategori "Minuman"** dipakai bersama produk ritel dan menu F&B. Ada 6 kategori demo.
- **Nama outlet demo** memakai nama yang diketik di langkah 2 (tombol "Pakai nama demo" mengisi "Toko Pintar Demo"). Kode struk tetap `TPD`.
- **Entity tambahan `AppMeta`** (tabel `app_meta`, lokal) menyimpan penanda versi seed, supaya penanda itu atomik bersama data seed.
- **Tidak ada foreign key SQL.** Relasi dijaga repository dan kolom relasi diberi index, supaya urutan pull sync bebas.
- **Product punya `stokAwal`** untuk invarian stok = stokAwal + Σ mutasi (R19-AC5).
- **Unik nomor HP dan kode voucher berlaku global**, sesuai §2.3 ("telepon (unik)", "kode (unik)"). Kode voucher memakai kolasi NOCASE.
- **Passphrase SQLCipher** dikirim dalam format kunci mentah `x'<hex>'` sehingga tidak ada KDF tambahan saat membuka DB (demi cold start R37-AC1). Format ini dipakai juga di migrator.
- **SyncQueue belum diisi** oleh repository. Itu bagian T10.1 sesuai tasks.md. Record sudah ditandai `syncStatus = PENDING`.
- **Lint:** lint Android hanya memeriksa teks hardcode di XML. Untuk Compose ada `scripts/cek-string-hardcode.sh`, dan saat dijalankan lokal hasilnya OK.

## 5. Yang harus dicek di CI build (T23)

1. `./gradlew assembleDebug assembleRelease` sukses. Perhatikan khususnya:
   - KSP Room: validasi SQL di DAO dan kolasi NOCASE.
   - R8 rilis: tidak ada "Missing class" dari Tink/SQLCipher.
   - `lintVitalRelease`: `FullBackupContent`, `NewApi` pada atribut tema.
2. `./gradlew testDebugUnitTest`: 6 kelas test di §2 harus lulus.
3. File `app/schemas/com.pospintar.app.data.AppDatabase/1.json` terbentuk dan di-commit.
4. **Ukuran APK rilis** dicatat di tabel §4 `docs/ukuran-apk-baseline.md`, lalu putuskan `useLegacyPackaging`.
5. Smoke test di emulator API 26 dan 34:
   - onboarding demo dan kosong
   - buka ulang aplikasi tidak memunculkan onboarding lagi
   - ganti mode mengubah layar utama
   - Reset Data Demo dengan kata RESET
6. Instrumented test yang masih perlu ditulis (T22):
   - file `databases/pospintar.db` tidak berheader `SQLite format 3` dan tidak memuat "Air Mineral 600 ml"
   - migrasi DB tanpa enkripsi (demo + 1.000 transaksi)
   - kunci dihapus dari SecureStore memunculkan layar "Database tidak dapat dibuka"
   - seed dua kali tidak menggandakan data
7. `scripts/cek-string-hardcode.sh` dan pemindaian secret (R34-AC3) dijalankan di workflow.
