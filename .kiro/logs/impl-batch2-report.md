# Laporan Implementasi Batch 2 — T4A, T5, T5A

Tanggal: 4 Des 2026 · Cakupan: T4A.1–T4A.12, T5.1–T5.8, T5A.1–T5A.7.
Catatan proses: run Kiro CLI Opus 5.5 dihentikan manual setelah ±52 menit — semua kode sudah tertulis di disk, tetapi Kiro belum menulis laporan ini dan belum mencentang tasks.md (terjebak di fase review baca-saja). Laporan ini ditulis oleh agen pelaksana berdasarkan verifikasi langsung terhadap file (grep + baca kode), dan checkbox dicentang oleh agen yang sama. Kriteria selesai tingkat tugas (build/test di CI, instrumented test volume) BELUM terbukti karena build dan test tidak dijalankan di VM ini — sama seperti batch 1, checkbox menandai kode sudah lengkap, bukan kriteria sudah lulus.

## 1. File dibuat/diubah (batch 2)

**Baru, kode utama (`app/src/main/java/com/pospintar/app/`):**

| File | Isi |
|---|---|
| `backup/PosbakFormat.kt` | Format `.posbak`: header magic POSBAK, versi, parameter KDF, salt, segmen AES-256-GCM 1 MiB (T4A.1, T4A.2) |
| `backup/PayloadPosbak.kt` | Penulis/pembaca payload + manifest SHA-256 per tabel (T4A.3) |
| `backup/SkemaDb.kt` | Versi skema + helper validasi versi untuk restore (T4A.5, T4A.12) |
| `backup/BackupExporter.kt` | Ekspor semua tabel Room + hash PIN + hash kode pemulihan; KECUALI kunci DB, token sync, API key gateway (T4A.3) |
| `backup/BackupRestorer.kt` | Restore atomik ke DB sementara + `PRAGMA integrity_check` + cocokkan jumlah/hash, tukar DB aktif; wajib ketik `PULIHKAN` (T4A.5, T4A.6, T4A.7) |
| `backup/BackupReminderWorker.kt` | Worker periodik harian + `PengingatBackup` ambang 1 hari / 50 transaksi (T4A.9) |
| `backup/PengingatBackup.kt` | Evaluasi ambang pengingat backup (T4A.9) |
| `data/HakAkses.kt` | `Permission` enum + `RoleGuard` — `izinkanTanpaSesi = false` (T5.6; dibalik dari `true` batch 1) |
| `data/repository/AuthRepository.kt` | Login PIN, kunci, reset PIN via kode pemulihan, buat ulang kode, AuditLog (T5.2, T5A.2, T5A.4–T5A.7) |
| `ui/navigation/SessionManager.kt` | Sesi aktif + kunci otomatis 5 menit tanpa kehilangan keranjang (T5.5) |
| `ui/screens/auth/LoginScreen.kt` | Layar login: daftar pengguna + papan angka PIN 4–6 digit, "Buat PIN Owner", "Lupa PIN Owner?" (T5.3, T5.9, T5A.4) |
| `ui/screens/auth/KomponenAuth.kt` | Papan PIN, `FLAG_SECURE` untuk layar kode pemulihan (T5A.3) |
| `ui/screens/auth/AkunScreens.kt` | Dialog "Persetujuan PIN Manager" (T5.7), alur "Lupa PIN Owner?" (T5A.4) |
| `ui/screens/backup/BackupScreens.kt` | Layar Backup & Pulihkan (SAF CreateDocument/OpenDocument), konfirmasi restore, teks "tidak mengunggah backup ke cloud" (T4A.4, T4A.6, T4A.8) |
| `ui/viewmodel/AuthViewModels.kt` | ViewModel auth: login, kunci, persetujuan Manager, kode pemulihan (T5, T5A) |
| `ui/viewmodel/BackupViewModels.kt` | ViewModel backup/restore (T4A) |
| `util/KredensialStore.kt` | API simpan/baca hash PIN per pengguna di SecureStore, format `pin_hash_<userId>` (T5.2) |
| `util/LayananPin.kt` | Layanan PIN (verifikasi + kunci) (T5.4) |
| `util/Penguncian.kt` | Kebijakan kunci: PIN 5× salah → 30 detik berlipat ganda; kode pemulihan 5× salah → 5 menit berlipat ganda maks 24 jam (T5.4, T5A.5) |
| `util/RecoveryCodeGenerator.kt` | Kode 12 karakter Crockford Base32, format `XXXX-XXXX-XXXX`, normalisasi input (T5A.1) |

**Diubah:** `data/crypto/DatabaseKeyProvider.kt`, `data/crypto/DatabaseManager.kt` (primitif untuk restorer), `data/DemoSeeder.kt`, `data/SettingsStore.kt`, `data/dao/MasterDao.kt`, `data/dao/TransaksiDao.kt`, `data/repository/Repositori.kt`, `AppContainer.kt`, `MainActivity.kt`, `ui/navigation/PosNavHost.kt`, `ui/navigation/Rute.kt`, `ui/screens/beranda/BerandaScreen.kt` (banner "Ganti PIN demo" T5.8), `ui/screens/settings/PengaturanScreen.kt`, `ui/screens/onboarding/KeamananScreen.kt`, `ui/screens/onboarding/OnboardingScreen.kt` (tautan Pulihkan T4A.10), `ui/screens/database/DatabaseTerkunciScreen.kt` (tombol Pulihkan T4A.10), `ui/viewmodel/OnboardingViewModel.kt`, `ui/viewmodel/StartupViewModel.kt`, `ui/viewmodel/BerandaViewModels.kt`, `res/drawable/ic_notif_backup.xml`, `res/xml/file_paths.xml`.

**Baru, test:** `app/src/test/.../backup/PosbakFormatTest.kt` (17 `@Test`), `backup/EvaluasiPengingatTest.kt`, `data/RoleGuardTest.kt` (8 `@Test`, termasuk `assertFalse(RoleGuard.izinkanTanpaSesi)`), `ui/navigation/SessionManagerTest.kt`, `util/RecoveryCodeGeneratorTest.kt` (6 `@Test`), `util/PenguncianDanKodeTest.kt`, `app/src/androidTest/.../backup/BackupVolumeTest.kt` (volume 10.000 transaksi — dijalankan penuh di T22.8).

Total kode Kotlin proyek setelah batch 2: **11.071 baris** (batch 1: 4.687).

## 2. Status sub-tugas

| Sub-tugas | Status | Catatan verifikasi |
|---|---|---|
| T4A.1–T4A.12 | ✅ | PosbakFormat (magic POSBAK, PBKDF2 600.000 iterasi, AES/GCM), SAF CreateDocument/OpenDocument, `PULIHKAN`, restore atomik + integrity_check, worker harian + ambang 50 transaksi, guard Owner, test negatif |
| T5.1 | ✅ | PinHasher batch 1 terverifikasi dipakai ulang (120.000 iterasi) |
| T5.2–T5.8 | ✅ | KredensialStore `pin_hash_<userId>`, LoginScreen papan PIN, kunci 5×/30 detik, SessionManager 5 menit, RoleGuard `false`, DialogPersetujuanManager, banner PIN demo |
| T5A.1–T5A.7 | ✅ | Generator Crockford 12 karakter, hash PBKDF2 di SecureStore, FLAG_SECURE, alur Lupa PIN, kunci 5×/5 menit–24 jam, sekali pakai + buat ulang, AuditLog `RESET_PIN_KODE_PEMULIHAN` tanpa isi kode |
| T5.9 (tanpa nomor di tasks.md) | ✅ kode, tanpa checkbox | Alur "Buat PIN Owner" ada di LoginScreen (kasus "Mulai kosong" batch 1). Tidak ada baris T5.9 di tasks.md, jadi tidak ada yang dicentang. |

## 3. Keputusan dan batasan

- `useLegacyPackaging` TIDAK diterapkan (keputusan pemilik masih tertunda, sesuai instruksi batch).
- Pemindaian secret manual (grep pola `SB-Mid-server-`, `xnd_`, `-----BEGIN`, dll.) bersih — tidak ada secret di source.
- Kriteria selesai T4A (test volume 10.000 transaksi lulus, tidak ada file tanpa enkripsi di cache/filesDir) dan T22 belum terbukti — menunggu CI build + instrumented test.
- Satu "Run Command Failed" tercatat di log Kiro run 2 saat fase verifikasi, tetapi kode terkait tetap tertulis lengkap dan terverifikasi di atas.
