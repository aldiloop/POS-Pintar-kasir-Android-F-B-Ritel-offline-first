# Laporan Implementasi Batch 6 — POS Pintar Tahap 2 (2026-12-04)

**Cakupan:** T10A.10, T14–T16, T17–T18, T19–T20, T21–T22, T23 (file), T24 (dokumen).
**Executor:** manual (Kiro CLI dicoba sekali di awal, gagal seperti sebelumnya).
**Hasil checkbox:** 137/212 → **171/212** (+34). Sisa 41 sub-tugas — semuanya butuh
perangkat Android / run CI hijau / server live, tidak bisa dikerjakan dari VM.

## Kiro CLI (dicoba sekali, gagal)

- `kiro-cli whoami` → "Logged in with Google, Email: aldizain855@gmail.com" (masih login Google).
- `kiro-cli chat --no-interactive --trust-all-tools --model claude-opus-5.5 "OK"` → jawab
  lalu `Error: Your connection was interrupted. Please try again in a moment.
  (code -32000): ServerConnectionResetError, retryErrorType TRANSIENT`.
- Kesimpulan: sama seperti Batch 4/5 — Kiro CLI gagal saat memakai tools; batch ini
  dikerjakan manual penuh. Model keputusan tetap claude-opus-5.5.

## Yang selesai di batch ini

### T10A.10 — Indikator progres push awal (Sinkronisasi)
- `SinkronisasiViewModel`: state baru `jumlahDidaftarkan: Int?` — diisi dari nilai kembali
  `PendaftaranAwal.daftarkanSemua()` saat aktivasi.
- `SinkronisasiScreen`: teks "Mendaftarkan semua data ke antrean kirim… Jangan tutup
  aplikasi." saat `sedangAktifkan`, lalu "Push awal selesai: N data didaftarkan ke
  antrean kirim." Catatan jujur di kode: push berjalan dalam satu transaksi Room,
  jadi progresnya tak-tentu (indeterminate) + jumlah akhir, bukan persen per entitas.
- Strings baru: `sync_push_awal_berjalan`, `sync_push_awal_selesai`.

### T14 — Inventory
- `ProdukRepository`: `simpanProdukLengkap` (validasi nama/harga), `nonaktifkanProduk`
  (arsip), `hapusProduk` (permanen hanya tanpa riwayat transaksi, bila ada riwayat →
  diarsipkan), `geserKategori` (urutan). `InventoryRepository.sesuaikanStok` sudah ada
  dari batch lama (ADJUSTMENT wajib alasan + mutasi + audit) — dipakai ulang.
- `ProdukViewModel` + `ProdukScreens.kt`: daftar produk (badge "Stok menipis"),
  dialog tambah/ubah produk (nama, harga jual, HPP, stok, stok minimum, barcode, SKU,
  kategori, tipe Ritel/Menu, lacak stok; tanpa kategori → pakai/buat kategori "Umum"
  karena `Product.categoryId` non-null), arsip/hapus dengan konfirmasi, sesuaikan stok
  (alasan wajib), riwayat stok per produk (dialog), tab kategori (tambah/hapus/geser
  urutan; hapus kategori berisi produk ditolak), tab stok menipis + tombol ke PO.
- `PembelianScreen` dipakai ulang untuk rute `PRODUK_BARU`: `ProdukScreen` menerima
  `barcodeAwal` dari hasil scan (placeholder `LayarPesan` dihapus).
- T14.6: `PengingatStokMenipisWorker` baru (cek harian via WorkManager, dijadwalkan di
  `StartupViewModel`): notifikasi hanya untuk produk yang **belum pernah diberitahu**;
  id produk yang sudah diberitahu disimpan di `SettingsStore.stokMenipisDiberitahu`
  dan dibersihkan saat stok pulih — memenuhi "sekali per kejadian sampai stok pulih".
  Strings `stok_kanal/judul/teks` ditambahkan.
- Dicentang: T14.1, T14.2, T14.3, T14.4, T14.6.

### T15 — Supplier & PO
- `PembelianRepository` baru: `simpanSupplier`/`hapusSupplier`, `buatPo` (DRAFT, total
  otomatis), `ubahStatusPo` (DRAFT→ORDERED, →CANCELLED kecuali RECEIVED),
  `terimaBarang` (atomik: mutasi PURCHASE + tambah stok per item, opsi perbarui HPP,
  PO→RECEIVED, opsi bayar → CashMovement OUT "Bayar PO …" sebagai arus kas keluar),
  `buatPoDariStokMenipis` (qty = 2×stokMinimum − stok).
- `PembelianViewModel` + `PembelianScreens.kt`: tab supplier + PO, dialog supplier,
  dialog buat PO (pilih supplier + 1 item), dialog terima barang (opsi HPP + bayar).
- Dicentang: T15.1, T15.2, T15.3, T15.5.

### T16 — Laporan
- DAO (`TransaksiDao`/`LaporanDao`): `totalRetur`, `kasMasukPerMetode`,
  `totalBayarPo`, `totalKasKeluarShift`, `topProdukQty`, `topProdukOmzet`,
  `omzetPerHari`; data class baru `KasPerMetode`, `ProdukTerlaris`, `OmzetHarian`.
- `LaporanRepository`: omzet kini **dikurangi retur** (R22-AC1); `arusKas` (masuk per
  metode, keluar = PO + kas shift + retur + **pengeluaran operasional**),
  `topProduk` (qty/omzet), `omzetPerHari`, `ringkasanSemua` (gabungan outlet),
  `catatPengeluaran`/`observePengeluaran` (via `ExpenseDao`).
- `EksporCsv` baru: UTF-8 + BOM, pemisah `;`, angka rupiah tanpa pemisah ribuan,
  sel dibungkus petik bila perlu.
- `GrafikBatangOmzet` baru: Compose Canvas murni, maks 14 hari terakhir, label tanggal.
- `LaporanViewModel` + `LaporanScreen.kt`: periode Hari/Minggu/Bulan ini (Senin awal
  minggu), toggle "Semua Outlet" (Owner saja; bila sync belum aktif tampil peringatan
  jujur), ringkasan, arus kas, grafik, top 10 + toggle urut, catat pengeluaran,
  ekspor CSV via SAF `CreateDocument` dengan peringatan "File CSV tidak terenkripsi".
- Dicentang: T16.1, T16.3, T16.5.

### T17 — Karyawan & shift
- `ShiftRepository` baru: `bukaShift` (modal awal, satu shift terbuka per kasir),
  `catatKas` (IN/OUT + alasan wajib), `hitungKasSeharusnya` + `tutupShift`
  (rumus R26-AC3: modal + tunai bersih − kas keluar − retur; ditolak bila masih ada
  Order OPEN tanpa meja milik kasir), `ringkasanShift` (per metode, jumlah transaksi,
  selisih). DAO: `tunaiBersihShift`, `kasMasukShift`, `kasKeluarShift`, `returShift`,
  `penjualanPerMetodeShift`, `jumlahTransaksiShift`, `jumlahOpenTanpaMeja`.
- `KaryawanRepository` baru: `tambah` (Manager hanya boleh tambah Kasir; PIN valid
  4–6 digit bukan 1234/0000), `nonaktifkan`/`ubahPeran` (Owner terakhir yang aktif
  dilindungi), `resetPin`. Audit action baru: BUKA_SHIFT, TUTUP_SHIFT,
  TAMBAH_KARYAWAN, NONAKTIFKAN_KARYAWAN, RESET_PIN_KARYAWAN, UBAH_PERAN.
- **`GuardShift.AKTIF` diubah `false` → `true` (T17.6)** — checkout kini menolak
  transaksi tanpa shift terbuka. Banner "Buka shift dulu" ditambahkan di Beranda
  (`BerandaViewModel.shiftTerbuka` + `BerandaScreen`).
- `ShiftViewModel` + `KaryawanViewModel` + `ShiftScreens.kt`: tab Shift (buka/tutup
  modal, catat kas, ringkasan + riwayat) dan tab Karyawan.
- Dicentang: T17.1, T17.2, T17.3, T17.4, T17.6.

### T18 — Multi-outlet
- `OutletRepository`: `tambahOutlet` (Owner), `nonaktifkanOutlet` (ditolak bila
  satu-satunya outlet aktif), `ambilSemua`. Audit action `TAMBAH_OUTLET`.
- `OutletViewModel` + `OutletScreens.kt`: daftar outlet, tambah outlet, ganti outlet
  aktif (`SettingsStore.setOutletAktif`), dashboard Owner gabungan (omzet/laba/
  transaksi hari ini, total gabungan) + label "Sinkron terakhir: …".
- `LaporanViewModel.ubahSemuaOutlet` + `ringkasanSemua`: dashboard/laporan "Semua
  Outlet" memakai data outlet yang sudah tersinkron (T18.5).
- Dicentang: T18.5.

### T19–T20 — CRM & promo (wiring checkout)
- `LangkahPromo.kt` baru (murni JVM): `langkahB1g1`, `langkahMember`, `validasiVoucher`
  + `AlasanVoucher`, `langkahVoucher`, `LangkahPoin` (poinDitukar, batas 50%),
  `poinDiperoleh`, `hitungKasSeharusnya`, `bagiRata`.
- `KalkulatorTransaksi.kt` baru: `bangun(order)` (promo berlaku + member + voucher +
  poin dari DB + SettingsStore), `terapkanEfekLunas` (poin diperoleh/ditukar dicatat
  sebagai `PointLedger` + antrean sync, kuota voucher +1, cache poin diperbarui),
  `batalkanEfekLunas` (ledger REVERSAL + kuota −1).
- `PortKasir` + `RoomPortKasir` diperluas: `ambilCustomer`, `ambilVoucherById`,
  `ambilPromoBerlaku`, `saldoPoin`, `tambahLedger`, `daftarLedgerOrder`,
  `simpanTerpakaiVoucher`. `PelangganDao.daftarLedgerPelanggan` baru.
- `CheckoutUseCase`: memakai `KonteksPromo` yang sama untuk hitung total dan efek
  lunas (agar `LangkahPoin.poinDitukar` konsisten); void memanggil
  `batalkanEfekLunas`. `KeranjangUseCase`: `aturPelanggan`/`aturVoucher`/
  `aturPoinDitukar` + hitung ulang lewat kalkulator promo. `KasirRepository` +
  `Repositori` (di `AppContainer.kt`) mewiring `KalkulatorTransaksi` dari
  `SettingsStore`.
- `SettingsStore`: kunci CRM/promo — `diskonMemberPersen` (0%), `poinPerRupiah`
  (10.000), `nilaiPoinRupiah` (Rp100), `maksTukarPoinPersen` (50%).
- `CrmRepository`: `simpanPelanggan` (telepon unik), `nonaktifkanPelanggan`,
  `riwayatPoin`, `simpanPromo` (satu promo aktif per produk), `hapusPromo`,
  `simpanVoucher`/`hapusVoucher`, `daftarVoucher`.
- `CrmViewModel` + `CrmScreens.kt`: tab Pelanggan (cari, tambah, member, riwayat
  poin), tab B1G1, tab Voucher (nominal/persen, min belanja, kuota).
- Dicentang: T19.2, T19.3, T19.4, T19.5, T20.3, T20.4, T20.5.

### T21 — Hardening
- T21.1 ✅ Audit manifest terverifikasi: hanya CAMERA, INTERNET, ACCESS_NETWORK_STATE,
  POST_NOTIFICATIONS, BLUETOOTH_CONNECT, BLUETOOTH_SCAN (`neverForLocation`),
  BLUETOOTH (maxSdkVersion 30); `camera`/`bluetooth` feature `required=false`.
- T21.2 ✅ `allowBackup="false"`, `dataExtractionRules`/`fullBackupContent` sudah ada.
- T21.3 ✅ `SafeLog.kt` (sudah ada dari awal batch; hanya jalur log; nonaktif di rilis
  via `BuildConfig.DEBUG` + R8 `-assumenosideeffects` di proguard); grep: tidak ada
  pemanggilan `Log.*` langsung di luar `SafeLog`.
- T21.5 ✅ `scripts/pindai-secret.sh` sudah ada; workflow kini memanggilnya.
- T21.6 ✅ Review: tidak ada `e.message`/stack trace yang ditampilkan ke pengguna
  (grep bersih); semua pesan lewat `Pesan` + strings.xml.
- T21.7 ✅ Review: entity tidak menyimpan secret apa pun (hash PIN/kode pemulihan
  hanya di SecureStore/KredensialStore; `pinDemo` hanya boolean).

### Bug CI — false-positive pemindai secret (diperbaiki)
- Workflow "Pindai secret" kini menjalankan `scripts/pindai-secret.sh` (bukan grep
  inline). Pola menuntut sufiks ≥ 8 karakter setelah prefiks kunci, sehingga
  `PembayaranViewModel.kt` (validasi format `SB-Mid-server-`/`Mid-server-`/`xnd_`)
  dan `strings.xml` (teks format kunci) **tidak lagi false-positive**, sementara
  kunci asli tetap terdeteksi. Verifikasi lokal: `bash scripts/pindai-secret.sh` →
  `OK: tidak ada pola secret di app/src/main`.
- Perbaikan terkait agar CI hijau: `scripts/cek-string-hardcode.sh` kini lolos —
  diperbaiki `GrafikBatangOmzet` (2 teks → strings.xml), `CrmScreens` (baris ledger
  → `pelanggan_poin_baris`), `MejaScreen` (tombol `Text("−")`/`Text("+")`/`Text("$pindah")`
  → `stringResource(tombol_kurang/tambah)` / `pindah.toString()`), `BagikanStruk`
  (`measureText("M")` → konstanta `HURUF_UKUR`). Sebelumnya script gagal pada 11
  baris (termasuk 9 baris lama dari batch sebelumnya). Sekarang kedua script lolos.

### T22 — Pengujian (sebagian)
- Baru: `LangkahPromoTest` (18 test: B1G1, member, voucher V1–V16 subset —
  kedaluwarsa/kuota/minimal/nonaktif/null, poin batas saldo & 50%, urutan R31-AC5
  lengkap, total tidak negatif, rumus shift, bagi rata) dan `EksporCsvTest`
  (5 test: BOM, ringkasan/arus kas, escaping `;`, omzet harian, petik ganda).
- Sudah ada dari batch lama dan tetap relevan: `PaymentVerifierTest` (androidTest,
  9 test), `PaymentUseCaseTest` (9), `BillMejaTest` (7), `MergeSplitTest` (3),
  `PenerapPullTest` (4), `BackupVolumeTest` (1).
- T22.1 **tidak** dicentang: belum ada unit test dataset laporan dan `EscPosBuilder`.

### T23 — Workflow (file lengkap, belum terbukti)
- Workflow `.github/workflows/android.yml` lengkap: JDK 17 Temurin, setup-gradle +
  cache, wrapper-validation, pindai secret (via script, komentar usang diperbaiki),
  cek hardcode, lint, `testDebugUnitTest`, `assembleDebug` + `assembleRelease`,
  signing dari Secrets (unsigned bila tidak ada), gate ukuran < 20 MB + laporan
  `libsqlcipher.so` per ABI, upload 2 artifact, `permissions: contents: read`.
- **T23.1–T23.8 tetap tidak dicentang**: kriterianya adalah run hijau di GitHub —
  tidak bisa dibuktikan dari VM. Push adalah tugas agen utama.

### T24 — Dokumentasi
- T24.4 ✅ `README.md` baru: cara build via Actions, signing Secrets, isi API key
  gateway di Pengaturan (bukan di kode), backup/restore `.posbak`, pentingnya kode
  pemulihan 12 karakter, kontrak API sync lengkap + contoh JSON
  (`GET /v1/health`, `POST /v1/sync/push`, `GET /v1/sync/pull`), daftar printer
  (jujur: **belum ada yang diuji di perangkat**), batasan v1.0 (§5.2), data demo.
- T24.5 ✅ `spec.md`: status dokumen diperbarui + bagian baru **§9 Status
  Implementasi** — tabel R1–R44 (✅/⚠️/⏳) + 7 sisa pekerjaan tahap berikutnya.

## Navigasi & menu baru
- Rute baru di `Rute.kt` + `PosNavHost.kt`: PRODUK (`produk`, KELOLA_INVENTORI),
  PEMBELIAN (`pembelian`, KELOLA_INVENTORI), LAPORAN (`laporan`,
  LAPORAN_OUTLET_SENDIRI), SHIFT (`shift`, TRANSAKSI), OUTLET
  (`pengaturan/outlet`, PENGATURAN_OUTLET), CRM (`pelanggan`,
  KELOLA_PROMO_PELANGGAN).
- Menu Beranda (dropdown akun, digate RoleGuard): Produk, Supplier & PO, Laporan,
  Shift & Karyawan, Outlet, Pelanggan, Promo & Voucher.
- `strings.xml`: 489 → ~640 string (semua teks UI baru via `stringResource`).

## File yang diubah/dibuat (ringkas)
- Baru: `util/LangkahPromo.kt`, `util/EksporCsv.kt`, `data/repository/KalkulatorTransaksi.kt`,
  `backup/PengingatStokMenipisWorker.kt`, `ui/viewmodel/{InventoriViewModels,LaporanViewModel,ShiftViewModels,OutletViewModels}.kt`,
  `ui/screens/inventori/{ProdukScreens,PembelianScreens}.kt`,
  `ui/screens/laporan/{LaporanScreen,GrafikBatangOmzet}.kt`,
  `ui/screens/shift/ShiftScreens.kt`, `ui/screens/outlet/OutletScreens.kt`,
  `ui/screens/crm/CrmScreens.kt`, `README.md`,
  `util/{LangkahPromoTest,EksporCsvTest}.kt` (test).
- Diubah: `AppContainer.kt` (wiring pembelian/shift/karyawan + `Repositori`),
  `data/{Enums,SettingsStore}.kt`, `data/dao/{LainDao,MasterDao,TransaksiDao}.kt`,
  `data/repository/{PortKasir,Repositori,KeranjangUseCase,CheckoutUseCase,KasirRepository}.kt`,
  `ui/navigation/{Rute,PosNavHost}.kt`, `ui/screens/beranda/BerandaScreen.kt`,
  `ui/screens/kasir/BagikanStruk.kt`, `ui/screens/meja/MejaScreen.kt`,
  `ui/screens/settings/SinkronisasiScreen.kt`,
  `ui/viewmodel/{BerandaViewModels,SinkronisasiViewModel,StartupViewModel}.kt`,
  `.github/workflows/android.yml`, `.kiro/specs/pos-pintar/{spec,tasks}.md`,
  `app/src/main/res/values/strings.xml`.
- Total Kotlin: main **25.172 baris** (127 file), test JVM **1.849 baris** (dihitung
  `find … -name '*.kt' -exec cat {} + | wc -l`). Catatan: angka Batch 4/5 (~14.960)
  dihitung dengan glob shell yang melewatkan subdirektori — angka batch ini yang benar.

## Sisa (41 sub-tugas, semua butuh perangkat/CI/server)
- **T1.12** — baseline ukuran APK rilis kosong + SQLCipher (butuh build).
- **T9A.8** — golden byte test struk 58/80 mm + uji printer fisik.
- **T14.5** — kartu "Stok Menipis" di dashboard Beranda (badge di daftar produk ada;
  kartu dashboard belum).
- **T15.4** — "Buat PO" dari daftar stok menipis + bagikan PO sebagai teks (repo
  `buatPoDariStokMenipis` sudah ada; alur UI pilih supplier → buat belum ada).
- **T16.2** — CRUD pengeluaran lengkap (baru: catat + lihat; belum: ubah/hapus).
- **T16.4** — filter periode kustom (hari/minggu/bulan ada).
- **T16.6** — grafik per jam + label Rupiah ringkas + `contentDescription` Canvas.
- **T16.7** — bagikan laporan sebagai teks (ekspor CSV sudah ada).
- **T17.5** — bagikan ringkasan shift (ringkasan + riwayat ada; tombol bagikan belum).
- **T18.1** — CRUD outlet lengkap (baru: tambah + nonaktifkan; belum: ubah nama/
  alamat/kode struk/mode).
- **T18.2** — outlet switcher di app bar Beranda (switcher baru ada di layar Outlet).
- **T18.3** — stok menipis per outlet di dashboard (omzet/transaksi/laba/gabungan ada).
- **T18.4** — audit semua query transaksional terfilter `outletId` (by construction di
  DAO; belum ada checklist audit tertulis).
- **T18.6** — tombol ke backup saat sync belum aktif (peringatan teks ada).
- **T19.1** — pilih/tambah pelanggan cepat dari keranjang (CRUD pelanggan ada;
  picker di KeranjangScreen belum).
- **T20.1** — periode promo + badge "B1G1" di grid kasir (CRUD promo ada).
- **T20.2** — baris "Promo B1G1" di keranjang dan struk (langkah harga ada; tampilan
  baris belum diverifikasi).
- **T21.4** — uji build rilis (proguard lengkap; butuh CI).
- **T21.8, T21.9** — verifikasi perangkat: DB terenkripsi, tidak ada salinan tanpa
  enkripsi, SecureStore bersih, network-security-config tolak HTTP, pesan error
  tidak bocorkan token (konfigurasi terverifikasi di file; bukti perangkat belum).
- **T22.1** — sebagian (kurang: unit test dataset laporan, `EscPosBuilder`).
- **T22.2–T22.6, T22.8–T22.10** — instrumented Room/WorkManager/UI test, performa
  SQLCipher, uji perangkat API 26 & 34, volume backup/restore 10.000 transaksi,
  sync dua perangkat, migrasi SQLCipher — semua butuh perangkat/CI.
- **T23.1–T23.8** — butuh run hijau GitHub Actions setelah push.
- **T24.1–T24.3** — smoke test APK di perangkat bersih + ukuran APK final.

## Blokir & risiko
- **Tidak ada JDK/Gradle di VM** — kode tidak bisa dikompilasi/dites lokal. Semua
  file diperiksa manual (tanda kurung seimbang, nama field/kolom diverifikasi dari
  entity + DAO). Bukti nyata menunggu CI setelah push.
- **Kiro CLI tetap gagal** (`ServerConnectionResetError` code -32000) — batch ini
  manual penuh.
- **Tidak ada push ke GitHub** dari batch ini (sesuai instruksi; push oleh agen utama).
  Working tree belum di-commit — menunggu review/push agen utama.
- **Risiko kompilasi yang diketahui (perlu dicek CI):**
  1. `ProdukViewModel.simpanProduk` membuat kategori "Umum" bila belum ada —
     alur baru, belum teruji.
  2. `LaporanViewModel` menggabungkan arus kas/top produk per outlet dengan
     `groupBy` — logika baru, belum teruji.
  3. Banyak file Compose baru — risiko kecil salah import/tipe yang hanya ketahuan
     saat `lint`/build.
- **F8 tetap berlaku:** Server/Secret Key gateway disimpan di HP (mitigasi di spec);
  proxy via backend owner adalah pengembangan berikutnya.
