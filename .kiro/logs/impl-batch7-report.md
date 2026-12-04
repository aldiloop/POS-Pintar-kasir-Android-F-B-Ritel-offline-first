# Laporan Implementasi POS Pintar — Batch 7 (terakhir)

Tanggal: 2026-12-04 (sore WIB). Model keputusan tetap claude-opus-5.5.
Pelaksana: MANUAL — Kiro CLI dicoba sekali di awal (`chat --model claude-opus-5.5 "OK"`,
sukses 11,2 detik, tanpa tools); semua pekerjaan manual karena run Kiro yang memakai
tools gagal `ServerConnectionResetError code -32000` seperti Batch 1–6.
TIDAK ada push ke GitHub dari batch ini (push dilakukan agen utama).
TIDAK ada kompilasi lokal (VM tanpa JDK/Gradle) — semua test ditulis tapi belum dijalankan;
pembuktian menunggu GitHub Actions.

## Hasil: 171/212 → 186/212 sub-tugas (+15). Sisa 26 sub-tugas.

Dicentang di batch ini (15): T14.5, T15.4, T16.2, T16.4, T16.6, T16.7, T17.5,
T18.1, T18.2, T18.3, T18.4, T18.6, T19.1, T20.1, T20.2.

## Yang dikerjakan

### Perbaikan bug kompilasi yang menghalangi CI (di luar daftar 41, tapi kritis)
- **CI run 47345548804 gagal KSP** di `TransaksiDao.kt:114`: `daftarOrderFinal`
  dideklarasi `List<Order>` dengan query `SELECT COUNT(*) ...`. Query diperbaiki
  menjadi `SELECT * FROM orders WHERE outletId = :outletId AND status IN
  ('PAID','VOID','MERGED') AND deletedAt IS NULL`. Pemindaian semua DAO
  memastikan ini satu-satunya ketidakcocokan COUNT→entity.
- **Import hilang `OmzetHarian`/`OmzetPerJam`/`ProdukTerlaris` di `Repositori.kt`**:
  `omzetPerHari`/`omzetPerJam`/`topProduk` memakai tipe DAO tanpa import — error
  kompilasi laten yang belum terlihat CI karena KSP gagal lebih dulu. Sudah ditambah.
  (Pelajaran: setelah KSP lolos, CI kemungkinan menampilkan error kompilasi Kotlin
  lain; perbaiki di batch berikutnya.)

### T14.5 — Kartu stok menipis di dashboard
- `BerandaViewModel.jumlahStokMenipis` (dari `repo.produk.observeStokMenipis`).
- `BerandaScreen`: Banner "Stok Menipis: N produk di bawah stok minimum." + tombol
  "Lihat Produk" → layar Produk; hanya bila ada yang menipis dan peran boleh
  KELOLA_INVENTORI.

### T15.4 — Buat PO dari stok menipis + bagikan PO sebagai teks
- `ProdukViewModel.supplier` (baru) + dialog pemilih supplier di tab Stok Menipis
  `ProdukScreens.kt`: pilih supplier → `buatPoDariStokMenipis(supplierId)` (repo
  sudah ada sejak Batch 6) → pindah ke layar Pembelian. Sebelumnya tombol "Buat PO"
  hanya navigasi tanpa membuat PO.
- `PembelianViewModel.teksPo(poId)` + tombol "Bagikan PO" per kartu PO di
  `PembelianScreens.kt`: teks supplier/tanggal/status/baris item/total via share sheet
  (kirim ke WhatsApp supplier).

### T16.2 — Edit/hapus pengeluaran
- `ExpenseDao.hapus(id)` (baru) + `LaporanRepository.ubahPengeluaran` (createdAt asli
  dipertahankan) / `hapusPengeluaran` + `LaporanViewModel.ubahPengeluaran` /
  `hapusPengeluaran` + dialog ubah/hapus di `LaporanScreen.kt` per baris pengeluaran.

### T16.4 — Periode kustom laporan
- `PeriodeLaporan.KUSTOM` + `LaporanViewModel.ubahKustom(dari, sampai)` (validasi
  format `yyyy-MM-dd` dan akhir ≥ awal; galat `laporan_kustom_salah`) +
  `rentangKustom()` di companion + dua field tanggal + tombol di `LaporanScreen.kt`.

### T16.6 — Grafik per jam + aksesibilitas
- `LaporanDao.omzetPerJam` (query `strftime('%H', ...)`, GROUP BY jam) +
  `LaporanRepository.omzetPerJam` + `LaporanState.omzetPerJam` (hanya periode
  HARI_INI; multi-outlet digabung per jam).
- `GrafikBatangPerJam` baru di `GrafikBatangOmzet.kt` + dipakai di `LaporanScreen.kt`
  saat periode HARI_INI.
- `GrafikBatangOmzet` + `GrafikBatangPerJam`: `contentDescription` (ringkasan angka
  untuk pembaca layar) dan label "Tertinggi: Rp…" (Rupiah ringkas) di atas grafik.

### T16.7 — Bagikan laporan sebagai teks
- `LaporanViewModel.teksLaporan()` (omzet, laba kotor/bersih, transaksi, arus kas,
  top produk) + tombol "Bagikan Laporan" (share sheet `text/plain`) di
  `LaporanScreen.kt`, di samping tombol ekspor CSV. Bukan file — tanpa peringatan CSV.

### T17.5 — Bagikan ringkasan shift
- Tombol "Bagikan Ringkasan" di dialog tutup shift `ShiftScreens.kt`: teks mulai,
  modal awal, kas seharusnya, jumlah transaksi, penjualan per metode, via share sheet.

### T18.1 — Ubah outlet
- `OutletRepository.ubahOutlet` (nama, alamat, kode struk, mode; izin
  PENGATURAN_OUTLET, antrean sync, audit) + `OutletViewModel.ubahOutlet` + dialog
  "Ubah outlet" di `OutletScreens.kt`. Catatan: audit memakai konstanta
  `AksiAudit.TAMBAH_OUTLET` dengan detail "ubah outlet" karena tidak ada konstanta
  UBAH_OUTLET — perbaiki bila konstanta ditambah.

### T18.2 — Pemilih outlet di app bar
- Ikon toko (Store) di app bar `BerandaScreen.kt` → layar Outlet (ganti outlet aktif);
  hanya peran PENGATURAN_OUTLET.

### T18.3 — Dashboard per outlet
- `OutletViewModel.ringkasanPerOutlet` (omzet/laba kotor/laba bersih/transaksi hari
  ini per outlet) + `stokMenipisPerOutlet` + kartu per outlet di `OutletScreens.kt`
  di bawah kartu total gabungan (kini total gabungan juga menampilkan laba kotor).

### T18.4 — Audit query outletId (SELESAI + 3 perbaikan nyata)
- Audit semua `@Query` DAO tanpa `outletId` (daftar lengkap di bawah).
- **Diperbaiki:** (1) `PelangganDao.cari` → `cari(outletId, pola)` — sebelumnya kasir
  outlet A bisa melihat pelanggan outlet B (dipakai pemilih pelanggan T19.1);
  (2) `ambilByTelepon` → pakai `outletId` — sebelumnya nomor HP sama di outlet lain
  ditolak sebagai duplikat; (3) `ambilVoucher(kode)` → `ambilVoucher(outletId, kode)`
  — kode voucher sama di outlet lain bisa tertukar (fungsi ini saat ini tidak ada
  pemanggilnya; jalur live memakai by-id).
- Pemanggil `cariPelanggan` diperbarui: `CrmViewModel` (combine outlet+katacari) dan
  `CartViewModel.cariPelanggan` (outlet aktif).
- **Sisa yang sengaja dibiarkan (terdokumentasi, bukan kebocoran data):** lookup by-id
  (UUID tak tertebak, pemanggil memegang id outletnya sendiri); `jumlahDibayarSejak`
  (agregat hitung untuk pengingat backup, lintas outlet tapi hanya angka);
  `daftarPaymentPendingGateway`/`daftarPaymentManualGateway` (VerifikasiWorker
  memproses semua pembayaran di perangkat — single-device v1.0); `ambilAktifPerPeran`
  (Owner bersifat global per perangkat); `ambilSemua` users di Repositori.kt:923
  difilter `outletId` setelah fetch; `jumlahPakaiVoucher` (per voucherId UUID);
  query `sync_queue` (antrean global sesuai desain, outletId ada di payload).

### T18.6 — Peringatan sinkron belum aktif di dashboard
- `BerandaViewModel.syncAktif` + Banner di `BerandaScreen.kt` (Owner):
  "Sinkronisasi antar perangkat belum aktif — data outlet lain tidak terlihat."
  + tombol "Buat Backup" → layar Backup (sesuai kriteria T18.6).

### T19.1 — Pemilih pelanggan di keranjang
- `KeranjangUseCase.aturPelanggan` (sudah ada) dihubungkan: `CartViewModel.aturPelanggan`
  + `cariPelanggan` + `pelangganAktif` (via `CrmRepository.ambilPelanggan`, baru).
- `KeranjangScreen.kt`: baris "Pelanggan: [nama]" + tombol Pilih/Lepas + dialog cari
  (nama/HP, debounce 300 ms). Catatan: state hasil cari memakai `remember` (bukan
  `rememberSaveable`) karena `Customer` bukan Parcelable.

### T20.1 — Periode + status aktif promo
- `CrmViewModel.simpanPromo(productId, aktif, mulai, selesai)` (parameter baru,
  default kosong = tanpa batas; parse `yyyy-MM-dd`) + field mulai/selesai + checkbox
  "Promo aktif" di dialog tambah promo `CrmScreens.kt`. Query `ambilPromoBerlaku`
  sudah menghormati mulai/selesai.

### T20.2 — B1G1 (terverifikasi sudah terhubung)
- `langkahB1g1` dipakai `KalkulatorTransaksi.kt:67` via `promoBerlaku`; badge "B1G1"
  di `KatalogKasir.kt:185`; label `potongan_b1g1` di `KasirViewModels.kt:523`.

### T21.4 — ProGuard (sebagian)
- `app/proguard-rules.pro` ditambah keep/dontwarn `androidx.sqlite`, `androidx.work`,
  `androidx.concurrent.futures`. **Belum dicentang**: kriteria meminta "uji build
  rilis" — menunggu run CI hijau (assembleRelease).

### T22.1 — Test JVM (ditulis, BELUM dijalankan → belum dicentang)
- Baru: `app/src/test/java/com/pospintar/app/util/PriceCalculatorTest.kt` (6 test:
  tanpa promo, B1G1, urutan langkah B1G1→member→voucher→poin, total tak negatif,
  qty 0/diskon item, rumus `hitungKasSeharusnya`).
- Baru: `app/src/test/java/com/pospintar/app/printer/ReceiptGoldenTest.kt` (T9A.8,
  5 test — lihat bawah).
- Yang sudah ada dari batch sebelumnya: QrisPayloadBuilder, PinHasher, BagiRata,
  LangkahPromo, RecoveryCodeGenerator, PosbakFormat, ConflictResolver,
  PaymentVerifier (V1–V16), EksporCsv, formatter.

### T22.2 — Test instrumented (ditulis sebagian → belum dicentang)
- Baru: `app/src/androidTest/java/com/pospintar/app/data/IsolasiOutletTest.kt`
  (4 test: cari pelanggan per outlet, duplikat telepon per outlet, voucher kode
  sama per outlet, produk aktif per outlet; pola DB file SQLCipher sama seperti
  BillMejaTest).
- Sudah ada: BillMejaTest (bill/merge/split), MergeSplitTest, PenerapPullTest.
- Kurang: invarian stok pada checkout atomik + terima PO atomik di instrumented —
  butuh perangkat/CI.

### T9A.8 — Golden test struk (ditulis → belum dicentang)
- `ReceiptGoldenTest`: teks 58 mm memuat baris wajib + label "BELUM TERVERIFIKASI
  GATEWAY" + lebar ≤ 32 kolom; byte ESC/POS deterministik (dua render identik),
  diawali ESC @, diakhiri GS V 66 0 (potong); tanpa potong = tanpa perintah potong;
  teks 80 mm ≤ 48 kolom; label SALINAN dan DIBATALKAN (VOID).
- **Printer fisik BELUM diuji** — kriteria T9A.8 menuntut uji manual printer thermal
  Bluetooth 58 mm di perangkat; itu tetap tugas perangkat.

### T1.12 — Baseline ukuran APK (dokumen cara ukur, BELUM dicentang)
- Baru: `.kiro/specs/pos-pintar/apk-size-baseline.md` — anggaran < 20 MB (peringatan
  bila > 12 MB), cara ukur dari artifact CI (`unzip -l`, `libsqlcipher.so` per ABI),
  tabel hasil masih kosong, plus **checklist smoke test T24.1–T24.3** untuk HP Aldi.
- Belum diukur karena belum ada APK (VM tanpa JDK/Gradle).

## Pemeriksaan duplikat string (wajib Batch 7)
- `strings.xml`: **713 `<string>`, 0 duplikat nama.** 23 string baru ditambah batch ini
  (beranda_stok_menipis_*, inventori_po_supplier_pilih, po_bagikan, laporan_bagikan,
  laporan_periode_kustom, laporan_kustom_*, laporan_grafik_per_jam, shift_bagikan,
  outlet_edit, outlet_alamat, outlet_kode_struk, outlet_sync_belum_aktif,
  keranjang_pelanggan*, pengeluaran_hapus/edit, promo_mulai/selesai).

## File diubah (19 file + 4 file baru + 1 dokumen)
- Diubah: `app/proguard-rules.pro`, `dao/LainDao.kt`, `dao/TransaksiDao.kt`,
  `data/repository/Repositori.kt`, `ui/screens/beranda/BerandaScreen.kt`,
  `ui/screens/crm/CrmScreens.kt`, `ui/screens/inventori/PembelianScreens.kt`,
  `ui/screens/inventori/ProdukScreens.kt`, `ui/screens/kasir/KeranjangScreen.kt`,
  `ui/screens/laporan/GrafikBatangOmzet.kt`, `ui/screens/laporan/LaporanScreen.kt`,
  `ui/screens/outlet/OutletScreens.kt`, `ui/screens/shift/ShiftScreens.kt`,
  `ui/viewmodel/BerandaViewModels.kt`, `ui/viewmodel/InventoriViewModels.kt`,
  `ui/viewmodel/KasirViewModels.kt`, `ui/viewmodel/LaporanViewModel.kt`,
  `ui/viewmodel/OutletViewModels.kt`, `app/src/main/res/values/strings.xml`,
  `.kiro/specs/pos-pintar/tasks.md` (15 centang).
- Baru: `app/src/test/java/com/pospintar/app/printer/ReceiptGoldenTest.kt`,
  `app/src/test/java/com/pospintar/app/util/PriceCalculatorTest.kt`,
  `app/src/androidTest/java/com/pospintar/app/data/IsolasiOutletTest.kt`,
  `.kiro/specs/pos-pintar/apk-size-baseline.md` (cara ukur T1.12 + checklist T24).

## Sisa 26 sub-tugas (butuh perangkat/CI/server — tidak bisa dikerjakan di VM)
- T1.12 baseline ukuran APK (ukur setelah APK pertama dari CI).
- T9A.8 uji printer fisik Bluetooth 58 mm (golden test sudah ditulis).
- T21.4 uji build rilis (tunggu CI hijau); T21.8 verifikasi enkripsi DB di perangkat;
  T21.9 verifikasi network security config menolak HTTP polos + pesan error tak
  membocorkan token.
- T22.1 test JVM ditulis tapi belum dijalankan (tunggu CI `testDebugUnitTest`);
  T22.2 sebagian (invarian stok checkout/terima PO); T22.3 test WorkManager
  (tidak ada dependensi `work-testing` di build.gradle.kts — perlu ditambah bila
  mau diuji); T22.4 UI test Compose; T22.5 uji performa SQLCipher;
  T22.6 uji manual perangkat API 26/34; T22.7 Lint tanpa error (dijalankan CI);
  T22.8 volume backup 10.000 transaksi (test sudah ada); T22.9 sync dua perangkat
  (test sudah ada); T22.10 migrasi DB + skenario kunci hilang di perangkat.
- **T23.1–T23.8 TIDAK dicentang** — menunggu run GitHub hijau (keputusan agen utama).
- T24.1–24.3 smoke test perangkat (checklist ditulis di `apk-size-baseline.md`).

## Blokir / risiko
- **Tidak ada kompilasi lokal.** Semua kode dicek manual (kurung seimbang, nama
  field/kolom diverifikasi dari entity+DAO, import diperiksa per file). Bukti nyata
  menunggu CI setelah push: KSP → kompilasi Kotlin → unit test → lint → assemble.
- **Kemungkinan error kompilasi lain setelah KSP lolos**: import hilang
  `OmzetHarian` di `Repositori.kt` membuktikan ada error laten yang belum terlihat.
  Bila CI menampilkan error baru, perbaiki di batch berikutnya — jangan anggap hijau.
- Kiro CLI: trivial prompt tanpa tools sukses; run bert tools tetap gagal
  `ServerConnectionResetError code -32000`. Model tetap claude-opus-5.5 (Google login
  aldizain855); jangan login via Builder/device-flow.
- Tidak ada secret/keystore yang di-hardcode. Tidak ada push dari batch ini.
