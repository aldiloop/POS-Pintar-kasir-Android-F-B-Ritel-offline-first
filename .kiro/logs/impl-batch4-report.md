# Laporan Implementasi Batch 4 — T10 (Kasir offline & antrean sync) + file workflow T23

Tanggal: 2026-12-04 (lanjut dari batch 1–3). **Dikerjakan manual oleh subagent, BUKAN via Kiro CLI.**
Alasan: Kiro CLI gagal 4x berturut-turut dengan `ServerConnectionResetError` (code -32000)
pada run yang memakai tools, padahal prompt sepele tanpa tools berhasil ("OK"). Diagnosis di
log internal Kiro: stream reset (ECONNRESET) ~30 dtk setelah hasil tool, kemungkinan proxy idle
timeout setelah runtime restart #2. Model implementasi tetap claude-opus-5.5 sesuai perintah;
**tidak ada pergantian model** — yang diganti hanya pelaksananya (manual) karena Kiro tidak bisa
jalan. Bila Kiro pulih, batch berikutnya (T10A dst.) sebaiknya dicoba lagi via Kiro dulu.

## Yang selesai: T10.1–T10.5 (5/5 sub-tugas) — checkbox 91 → 96 dari 212

### T10.1 — Penulisan SyncQueue di repository
- Builder payload baru di `PayloadSync` (`PortKasir.kt`): `produk`, `kategori`, `meja`,
  `outlet`, `pelanggan`, `ledger`, `pengguna`. Format final ditetapkan: entityType = nama tabel,
  payload JSON datar semua kolom data. Yang sengaja TIDAK ikut payload: cache `stok` produk
  (sumber kebenaran = stokAwal + Σ StockMovement, R43-AC6), status meja + billAktifId (lokal
  per perangkat, R43-AC7), hash PIN / kode pemulihan (hanya SecureStore, R43-AC7).
- Antrean ditulis dalam transaksi yang sama dengan perubahan data:
  - `ProdukRepository.simpan` / `simpanKategori` / `hapusKategori`
  - `InventoryRepository.sesuaikanStok` (mutasi ADJUSTMENT)
  - `MejaRepository.simpan` (hanya nomor/nama)
  - `OutletRepository.gantiMode`
  - `CrmRepository.catatPoin` (ledger poin)
  - `KeranjangUseCase.tahan` / `lanjutkan` / `hapusDitahan` (order + audit HAPUS_HOLD)
  - `AuthRepository` — perubahan record User saat PIN diganti/reset (`tandaiPinDiganti`),
    lewat helper `antrekanPenggunaSetelahPinDiganti` (atomik, withTransaction)
  - Sudah ada dari batch 3: `CheckoutUseCase` (order/item/payment/mutasi/kas/audit)
- Keputusan tercatat: keranjang OPEN adalah draf transien — perubahan item/qty TIDAK diantrekan
  (dicatat di KDoc `KeranjangUseCase`); yang diantrekan adalah perubahan status order dan
  checkout. Alasan: sync real-time tagihan terbuka di luar cakupan v1.0 (spec §5.2); antrean
  tidak dibanjiri status draf yang berubah tiap ketukan.
- Yang TIDAK diantrekan (dicatat, bukan lupa): entri `AuditLog` dari `AuditRepository.catat`
  (dipakai repository lain) — audit adalah catatan forensik lokal; record bisnisnya sendiri
  sudah diantrekan. Bila T10A butuh audit ikut sync, `catat` perlu mengembalikan log-nya.

### T10.2 — SyncApi, NoOpSyncApi, FakeSyncApi
- Baru: `sync/SyncApi.kt` — `SyncApi` + `HasilKirim` (Berhasil/Sementara/Permanen/Dilewati),
  `NoOpSyncApi` (aktif v1.0, tidak mengirim apa pun), `PenyediaSyncApi` (var yang akan diganti
  T10A.3 dengan RestSyncApi bila URL+token ada).
- Baru: `sync/SyncWorker.kt` — `AksesAntrean` (dipisah dari Room agar bisa diuji JVM),
  `RoomAksesAntrean`, `PemrosesAntrean` (logika kirim murni JVM: batch 200 FIFO, hapus hanya
  bila Berhasil, Sementara → percobaan+1 + pesan error ≤200 karakter, Permanen → dipertahankan
  tanpa retry membabi-buta, Dilewati → tidak ada yang dihapus).
- Baru (test): `app/src/test/.../sync/FakeSyncApi.kt` — mode sukses/gagal sementara/gagal
  permanen/dilewati + mencatat semua batch yang diterima.
- Baru (test): `app/src/test/.../sync/PemrosesAntreanTest.kt` — 7 @Test: sukses menghapus
  semua + menandai SYNCED, gagal sementara mempertahankan antrean + percobaan naik, gagal
  permanen tanpa retry, dilewati tidak menghapus, batch dibagi 200 (250 entri → 2 panggilan),
  gagal tidak menandai SYNCED, payload produk tidak membawa cache `stok`.

### T10.3 — SyncWorker unik
- `SyncWorker` (CoroutineWorker): periodik 15 menit + one-time setelah checkout, constraint
  `CONNECTED`, backoff eksponensial 30 dtk. Dijadwalkan di `PosPintarApp.onCreate`
  (periodik, KEEP) dan `AppContainer.jadwalkanSyncSekali()` — dipanggil
  `CheckoutViewModel.bayar()` saat `HasilCheckout.Berhasil`.
- Worker membuka DB sendiri via `DatabaseManager.buka()` (WorkManager bisa jalan tanpa aplikasi
  dibuka); bila DB tidak dapat dibuka → `Result.success()` (tidak retry tanpa henti).
  `waktuSyncTerakhir` dicatat hanya bila ada batch yang benar-benar terkirim.
  Gagal sementara → `Result.retry()`; exception tak terduga → `Result.retry()`.

### T10.4 — Penanganan hasil (SYNCED + percobaan)
- `SyncDao.tambahPercobaan(id, error)` baru (`LainDao.kt`).
- `tandaiSynced(id, updatedAt)` ditambahkan ke 8 DAO (OrderDao ×3, ShiftDao kas, ProdukDao ×2,
  StokDao, MejaDao, OutletDao, PelangganDao ×2, AuditDao, UserDao): guard
  `WHERE updatedAt = :updatedAt AND syncStatus = 'PENDING'` agar edit baru sesudah antrean
  dibuat tidak salah tertandai SYNCED.
- Urutan di `PemrosesAntrean`: tandai SYNCED dulu, baru hapus antrean — bila proses mati di
  tengah, kirim ulang berikutnya tidak berbahaya (UPSERT idempoten); urutan sebaliknya bisa
  meninggalkan record PENDING tanpa antrean.
- `SettingsStore.syncTerakhir` + `setSyncTerakhir` baru.

### T10.5 — Indikator online/offline + info sync
- Baru: `sync/StatusKoneksi.kt` — NetworkCallback → `StateFlow<Boolean> online`,
  diekspos `AppContainer.statusKoneksi`.
- `BerandaScreen` TopAppBar: teks "Offline" (merah, error color) bila tidak ada koneksi.
- `PengaturanScreen`: seksi "Sinkronisasi antar perangkat" — teks jujur "Belum aktif…",
  "Menunggu dikirim: N" (dari `syncDao.observeJumlahPending()`), "Terakhir terkirim: …" /
  "Belum pernah terkirim". String baru di `strings.xml`: `sync_offline`, `sync_judul`,
  `sync_belum_aktif`, `sync_menunggu`, `sync_terakhir`, `sync_belum_pernah`.

## File workflow CI (T23) — ditulis, BELUM dicentang
- Baru: `.github/workflows/android.yml` (T23.1–T23.8): trigger push/PR main + workflow_dispatch,
  JDK 17 Temurin, setup-gradle + cache, wrapper-validation, pindai secret (grep pola batch 2;
  diganti skrip khusus T21.5 nanti), cek-string-hardcode, lint, testDebugUnitTest,
  assembleDebug + assembleRelease, signing rilis dari Secrets (unsigned bila tidak ada),
  gagal bila APK rilis ≥ 20 MB + laporkan `libsqlcipher.so` per ABI, upload artifact debug+rilis,
  `permissions: contents: read`.
- Tambahan agar T23.5 benar-benar jalan: `signingConfigs.release` di `app/build.gradle.kts`
  membaca env `KEYSTORE_FILE`/`KEYSTORE_PASSWORD`/`KEY_ALIAS`/`KEY_PASSWORD`; tanpa env,
  rilis dibangun unsigned. Sebelumnya workflow keystore akan diabaikan karena tidak ada
  signingConfig sama sekali.
- **T23 TIDAK dicentang**: kriteria selesainya adalah workflow hijau di GitHub + APK terpasang
  di perangkat — belum ada repo GitHub untuk proyek ini, jadi belum pernah jalan.

## File yang dibuat/diubah (batch ini)
Dibuat: `sync/SyncApi.kt`, `sync/SyncWorker.kt`, `sync/StatusKoneksi.kt`,
`.github/workflows/android.yml`, `app/src/test/.../sync/FakeSyncApi.kt`,
`app/src/test/.../sync/PemrosesAntreanTest.kt`.
Diubah: `data/dao/{LainDao,MasterDao,TransaksiDao}.kt`, `data/SettingsStore.kt`,
`data/repository/{PortKasir,Repositori,KeranjangUseCase,AuthRepository}.kt`,
`AppContainer.kt`, `PosPintarApp.kt`, `ui/viewmodel/{KasirViewModels,BerandaViewModels}.kt`,
`ui/screens/beranda/BerandaScreen.kt`, `ui/screens/settings/PengaturanScreen.kt`,
`app/src/main/res/values/strings.xml`, `app/build.gradle.kts`,
`.kiro/specs/pos-pintar/tasks.md` (T10.1–T10.5 dicentang).
Total Kotlin: main 14.553 baris + test 1.141 baris (sebelum batch: 15.204 total; +~490 baris).

## Yang BELUM terbukti (jujur)
- **Tidak ada kompilasi / unit test yang dijalankan di batch ini** — VM tidak punya JDK/Gradle
  dan aturan tugas melarang compile lokal. Semua file dicek manual: keseimbangan kurung (OK
  semua file), nama field/kolom diverifikasi dari entity + DAO, dan API yang dipakai sudah ada
  (`DatabaseManager.buka(): Status.Siap`, `db.syncDao()`, `observeJumlahPending()`,
  `TanggalFormatter.tanggalJam()`). Bukti sebenarnya menunggu CI (T23) atau `testDebugUnitTest`.
- Kriteria T10.4/T10.5 tingkat tugas (build sukses, worker jalan di perangkat) belum terbukti.
- T9A.8 (golden byte test struk 58/80mm) masih belum dibuat — dari batch 3.

## Sisa (urutan berikutnya)
1. **T10A (sync REST v1)** — HttpClient `net`, RestSyncApi, selektor di `PenyediaSyncApi`,
   push+pull, ConflictResolver LWW, layar Pengaturan → Sinkronisasi, FakeSyncServer.
   Tergantung T10A.1 untuk T13A.
2. **T11, T12** — meja F&B + merge/split bill.
3. **T13, T13A** — pembayaran + verifikasi gateway (butuh T10A.1).
4. T14–T16 inventory/supplier/laporan, T17–T18 karyawan/shift/multi-outlet, T19–T20 CRM/promo,
   T21–T22 keamanan + pengujian penuh, T23 (jalankan workflow di repo GitHub — belum ada repo),
   T24 verifikasi akhir + README.
5. Keputusan owner yang masih menggantung (dari batch 1): `useLegacyPackaging = true` untuk
   ukuran APK; 2 tambahan Gradle Kiro tanpa konfirmasi (JUnit, lint path).
6. **Kiro CLI**: coba lagi di batch berikut — bila tool-run masih `ServerConnectionResetError`,
   lanjutkan manual seperti batch ini dan catat. Jangan diam-diam ganti model ke Sonnet.
