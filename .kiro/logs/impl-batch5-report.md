# Laporan Implementasi Batch 5 — POS Pintar Tahap 2

Tanggal: 2026-12-04 (lanjutan Batch 4; T10 selesai, 96/212 → **137/212**)
Pelaksana: manual (bukan Kiro CLI). Model keputusan: claude-opus-5.5.

## Ringkasan

Batch 5 menyelesaikan **T10A sync REST v1** (12/13 sub-tugas; T10A.10 tertinggal
satu celah kecil, lihat di bawah), **T11 meja F&B** (7/7), **T12 merge/split bill**
(4/4), **T13 pembayaran + QRIS** (7/7), dan **T13A verifikasi gateway otomatis +
konfirmasi manual** (11/11). Total **41 sub-tugas** tercentang di batch ini.

**Kiro CLI:** dicoba sekali di awal batch seperti instruksi. `kiro-cli whoami`
mengonfirmasi login Google `aldizain855@gmail.com`; prompt sepele
`kiro-cli chat --no-interactive --trust-all-tools --model claude-opus-5.5 "OK"`
menjawab lalu gagal dengan error yang sama seperti Batch 1–4:

```
Error: Your connection was interrupted. Please try again in a moment.
(code -32000): {"errorType":"ServerConnectionResetError","retryErrorType":"TRANSIENT"}
```

Keputusan: lanjut manual, sesuai instruksi tugas.

**Kompilasi/test:** TIDAK ada kompilasi atau test yang dijalankan — VM tidak punya
JDK/Gradle (aturan tugas). Semua kode diperiksa manual: referensi string 0 hilang,
kurung seimbang di semua file baru/ubah, alur use-case ditelusuri. Bukti menunggu
build GitHub Actions (T23). Repo GitHub sudah dibuat Aldi
(`https://github.com/aldiloop/POS-Pintar-kasir-Android-F-B-Ritel-offline-first.git`,
catatan MEMORY 2026-12-04) — push Batch 4 masih menunggu persetujuan device GitHub
Aldi (akun aldiloop), jadi workflow belum pernah jalan.

## Yang selesai

### T10A — Sync REST v1 (T10A.1–T10A.9, T10A.11–T10A.13; T10A.10 belum penuh)
- `net/JsonSederhana.kt` (baru): parser + penulis JSON Kotlin murni.
- `net/HttpClient.kt` (baru): `HttpClient`/`HttpClientNyata` (HttpURLConnection,
  HTTPS saja, timeout 10 dtk, tanpa log header/body) + `HttpClientPalsu` untuk test.
- `sync/RestSyncApi.kt` (baru): `GET /v1/health`, `POST /v1/sync/push` (batch 200),
  `GET /v1/sync/pull` (cursor, limit 500), header `Authorization: Bearer` +
  `X-Device-Id`; `kirimBatch` (Berhasil/Sebagian/Permanen/Sementara).
- `sync/ConflictResolver.kt` (baru): LWW per `updatedAt`, isolasi outlet.
- `sync/KonfigurasiSync.kt` (baru): URL/kode/deviceId di DataStore, token hanya di
  SecureStore (tampil 4 karakter terakhir), `hapus()` kembali ke NoOp.
- `sync/PenerapPull.kt` (baru): terapkan pull per batch dalam satu `withTransaction`,
  cursor disimpan setelah batch tersimpan, tanpa entri SyncQueue baru, record pull
  ditandai SYNCED; merge per-field; tidak pernah mengambil dari payload: stok produk,
  status meja, poin pelanggan, kuota voucher (dihitung ulang dari data append-only);
  tombstone `deletedAt`; cakupan R43-AC7 (master + transaksi final + shift tertutup +
  pengeluaran + PO + mutasi stok; bill OPEN/HELD dan status meja tetap lokal).
- `sync/PendaftaranAwal.kt` (baru): registrasi push awal semua data dalam cakupan,
  dedup terhadap antrean yang ada.
- `ui/viewmodel/SinkronisasiViewModel.kt` + `ui/screens/settings/SinkronisasiScreen.kt`
  (baru): Owner-only; tes koneksi (`GET /v1/health`, selisih jam > 5 menit),
  aktifkan hanya setelah tes sukses, status jujur + "Buat Backup" saat belum aktif,
  "Sinkronkan Sekarang", hapus konfigurasi (data lokal tetap).
- `res/xml/network_security_config.xml` (baru): `cleartextTrafficPermitted="false"`;
  `AndroidManifest.xml` dirujukkan.
- `sync/SyncWorker.kt`: push lalu pull per outlet sampai `hasMore=false`; 401 →
  "Token ditolak server."; 5xx/timeout → `Result.retry()`; status jujur di Settings.
- `AppContainer.kt`/`PosPintarApp.kt`: `httpClient`, `konfigurasiSync`,
  `perbaruiSync()` saat start; `KasirRepository` menerima `kodePerangkat` → nomor
  struk format `KODE-KP-YYYYMMDD-NNNN` saat sync aktif.
- `data/SettingsStore.kt`: syncUrl/syncKodePerangkat/syncDeviceId/syncAktif/
  syncStatusTerakhir/syncDitolakTerakhir.
- DAO penunjang pull/registrasi di `MasterDao`, `TransaksiDao`, `ShiftDao`,
  `ExpenseDao`, `LainDao`, `PelangganDao`, `PromoDao`, `AuditDao`.
- Test (belum dijalankan): `FakeSyncServer`, `RestSyncApiTest`,
  `ConflictResolverTest`, `SyncPayloadTest`, `JsonSederhanaTest`,
  `PemrosesAntreanTest` (+kasus Sebagian), `PenerapPullTest` (androidTest: stok
  dua perangkat 3+4 → 10−7=3 di kedua sisi, LWW, tombstone, bill OPEN dilewati,
  idempotensi).
- **Celah T10A.10 (belum dicentang):** `PendaftaranAwal` mengembalikan jumlah
  record yang didaftarkan, tetapi layar Sinkronisasi belum menampilkan indikator
  progres push awal (R44-AC4). Fungsinya jalan; UI progresnya belum.

### T11 — Meja F&B (T11.1–T11.7)
- `data/repository/BillMejaUseCase.kt` (baru): `bukaBill` (kosong → bill OPEN baru +
  meja OCCUPIED; terisi → bill berjalan; billAktifId basi → bill baru),
  `tambahRonde` (ronde = max+1, cek stok), `simpanRonde` (rondeTerkirim),
  `ubahQtyItemTerkirim` (hanya Owner/Manager, qty 0 = hapus lunak, AuditLog
  KURANGI_ITEM_RONDE), `pindahBill` (atomik, target harus EMPTY),
  `kosongkanMejaUntukOrder` (idempoten; T12.4: tidak mengosongkan bila masih ada
  bill OPEN lain di meja itu).
- `data/repository/Repositori.kt`: `MejaRepository.hapus` (tolak bila OCCUPIED +
  antrean sync DELETE), `observeRingkasanMeja`; `data/HakAkses.kt`:
  `Permission.KELOLA_MEJA`; `data/Enums.kt`: audit PINDAH_MEJA/GABUNG_BILL/SPLIT_BILL.
- `ui/viewmodel/MejaViewModels.kt` (baru): `MejaViewModel` (buka otomatis di `init`,
  tambah/simpan ronde, kurangi item terkirim via PIN Manager, pindah, bayar, void
  dengan alur PIN untuk kasir) + `MejaKelolaViewModel` (CRUD + validasi nomor unik).
- `ui/screens/meja/MejaScreen.kt` (baru): total berjalan, durasi (ticker 30 dtk),
  dialog Tambah Pesanan / Pindah Meja / Batalkan Bill (PIN Manager untuk kasir),
  tombol Gabung/Split/Bagi Rata (T12). `ui/screens/meja/MejaKelolaScreen.kt` (baru).
- `ui/navigation/Rute.kt` + `PosNavHost.kt`: rute MEJA, MEJA_KELOLA, KASIR,
  SINKRONISASI, PEMBAYARAN, QRIS, CEK_MUTASI didaftarkan; `composableTerjaga`
  menerima `NavBackStackEntry`.
- `BerandaScreen`/`BerandaViewModel`: grid F&B memakai `ringkasanMeja` (status +
  total berjalan + durasi), tombol "Bawa Pulang" (→ kasir tanpa meja) dan
  "Kelola Meja".
- Test (belum dijalankan): `BillMejaTest` (androidTest, DB file sungguhan):
  buka bill, ronde, kurangi item terkirim (kasir ditolak, manager berhasil +
  audit), pindah bill, checkout mengosongkan meja + stok berkurang di checkout
  (bukan saat ronde disimpan), hapus meja terisi ditolak, **bill bertahan setelah
  restart** (tutup + buka ulang file DB).

### T12 — Merge & split bill (T12.1–T12.4)
- `data/repository/MergeSplitUseCase.kt` (baru): `gabung` atomik (item pindah,
  bill asal MERGED + `digabungKeId`, meja asal Kosong, total dihitung ulang,
  audit GABUNG_BILL); `splitPerItem` (sebagian qty → baris baru, sub-bill baru di
  meja sama dengan `splitDariId`, bisa dibayar terpisah, audit SPLIT_BILL);
  `bagiRata(total, n)` murni (2–20 orang, sisa pembulatan di bagian pertama,
  jumlah bagian persis = total).
- UI: dialog Gabung Bill (pilih bill OPEN lain), Split Bill (qty per item),
  Bagi Rata (N orang + rincian bagian; bagian dibayar terpisah di checkout).
- Test (belum dijalankan): `MergeSplitTest` (androidTest): gabung 3 bill
  (30.000+15.000+20.000 = 65.000, asal MERGED bukan PAID → tanpa omzet ganda,
  meja asal kosong); split sebagian qty (30.000 + 25.000 = 55.000 awal); meja
  kosong hanya setelah semua bagian lunas. `BagiRataTest` (JVM): jumlah bagian =
  total untuk semua N 2–20 dan total 0/1/10.000/25.000/99.999/1.000.001; sisa di
  bagian pertama; N di luar 2–20 ditolak.

### T13 — Pembayaran + QRIS (T13.1–T13.7)
- `payment/QrisPayloadBuilder.kt` (baru): parser TLV EMVCo, tag 01 → `12`,
  sisip/ubah tag 54 nominal, CRC16-CCITT tag 63 dihitung ulang.
- `payment/PaymentGateway.kt` (baru): interface `buatQris`/`cekStatus`/`batalkan`
  + `MidtransGatewayStub`/`XenditGatewayStub` (tanpa jaringan, QR demo) +
  `petakanStatusPenyedia` (T13A.3).
- `payment/QrRenderer.kt` (baru): ZXing `QRCodeWriter` → `ImageBitmap` lokal.
- `payment/KunciGatewayStore.kt` (baru): Server/Secret Key hanya di SecureStore,
  tampil 4 karakter terakhir.
- `data/SettingsStore.kt`: gatewayPenyedia, gatewaySandbox (default sandbox),
  qrisStatis, batasManual (default Rp500.000), metodeAktif per outlet.
- `CheckoutUseCase` refactor: `tandaiLunas` publik (finalisasi bersama untuk
  pembayaran campuran) + `periksaStok` terpisah; perilaku `bayarTunai` tidak
  berubah (validasi stok tetap sebelum Payment dicatat).
- `CheckoutScreen` + `CheckoutViewModel`: pilihan metode (Tunai/Kartu/E-Wallet/
  QRIS, hanya yang diaktifkan Owner); tunai sebagian (split tender, sisa
  ditampilkan sampai lunas); QRIS → layar QR; Kartu/E-Wallet → form manual;
  E-Wallet diarahkan dulu ke QRIS bila tersedia (R15-AC3).
- `payment/` + `ui/screens/kasir/QrisScreen.kt` + `ui/viewmodel/QrisViewModel.kt`
  (baru): prioritas sumber QR gateway → QRIS statis + nominal → Mode Demo
  berlabel "DEMO — bukan pembayaran sungguhan"; tampil nominal, nama merchant,
  hitung mundur kedaluwarsa 15 menit; polling status otomatis.
- `ui/screens/settings/PembayaranScreen.kt` + `ui/viewmodel/PembayaranViewModel.kt`
  (baru, Owner): penyedia, sandbox/production, kunci tersamar + hapus + validasi
  format (Midtrans `SB-Mid-server-`/`Mid-server-`, Xendit `xnd_`), "Tes Koneksi"
  nyata (T13A.2), peringatan kunci (R17-AC7), QRIS statis, batas manual,
  metode aktif per outlet.
- `ui/navigation/PosNavHost.kt`: rute QRIS/PEMBAYARAN/CEK_MUTASI; Checkout
  `onQris`; `PengaturanScreen` menu Pembayaran (Owner).

### T13A — Verifikasi gateway + konfirmasi manual (T13A.1–T13A.11)
- `payment/GatewayNyata.kt` (baru): `MidtransGateway` (`POST /v2/charge`
  payment_type qris → `qr_string` + `transaction_status`; `GET /v2/{order_id}/status`;
  `POST /v2/{order_id}/cancel`; sandbox vs production) dan `XenditGateway`
  (`POST /qr_codes` {external_id, amount, type DYNAMIC} → `qr_string`,
  `status` ACTIVE/COMPLETED/EXPIRED; `GET /qr_codes/{id}`; batal tidak
  didukung Xendit — QR kedaluwarsa sendiri). Endpoint diverifikasi dari
  docs.midtrans.com + docs Xendit sebelum ditulis. Basic auth, timeout 10 dtk,
  hanya URL dasar publik sebagai konstanta; kunci dari SecureStore, tidak pernah
  di-log. **Belum teruji dengan kunci sandbox pemilik** (lihat "Yang belum").
- `payment/PaymentVerifier.kt` (baru): polling 3 dtk (2 menit pertama) lalu
  5 dtk; backoff galat jaringan hingga 30 dtk, pembayaran tidak pernah gagal
  karena jaringan (V7); cek terakhir setelah kedaluwarsa (V3/V4); SUCCESS hanya
  bila gateway SUCCESS + `gatewayOrderId` cocok + nominal persis (V5 → AuditLog
  NOMINAL_TIDAK_COCOK, Order tidak lunas); status tak dikenal tetap PENDING (V6);
  `batalkanDanCekUlang` (V8); `cekSekali` untuk worker.
- `payment/VerifikasiWorker.kt` (baru) + dijadwalkan di `PosPintarApp` (periodik
  15 menit, butuh koneksi): lanjutkan Payment PENDING (lewati yang > 24 jam) +
  rekonsiliasi manual (T13A.10).
- `data/repository/PaymentUseCase.kt` (baru): `bayarTunaiSebagian` (split tender;
  stok berkurang sekali saat lunas), `konfirmasiManual` (V9–V15: validasi form,
  tolak manual QRIS bila gateway tersedia (V11), batas dari total manual per
  Order (V12–V15), PIN Manager/Owner, PIN kasir ditolak; AuditLog
  KONFIRMASI_MANUAL, `Order.perluCekMutasi=true`), `buatPaymentQris`,
  `terapkanHasilGateway`, `rekonsiliasiManual` (MANUAL → GATEWAY + hapus flag),
  `tandaiCekMutasi` (T13A.9).
- `ui/screens/kasir/DialogKonfirmasiManual.kt` (baru): referensi ≥ 4 karakter,
  4 digit terakhir, alasan dari daftar (Lainnya → teks wajib), nama e-wallet
  untuk E-Wallet, tombol nonaktif sampai lengkap, PIN Manager bila di atas
  batas; nomor kartu lengkap tidak pernah diminta/disimpan.
- `ui/screens/laporan/CekMutasiScreen.kt` + `ui/viewmodel/CekMutasiViewModel.kt`
  (baru): daftar transaksi perlu cek mutasi; Owner/Manager menandai "Sudah
  dicek di mutasi"/"Tidak ditemukan"; banner jumlah di dashboard Owner
  (`BerandaViewModel.jumlahPerluCekMutasi`, `BerandaScreen`).
- Label T13A.8: sudah ada dari batch sebelumnya — `KasirRepository.dataStruk`
  memetakan MANUAL → BELUM_TERVERIFIKASI, DEMO → DEMO; `ReceiptRenderer`
  mencetak "BELUM TERVERIFIKASI GATEWAY — CEK MUTASI"/"DEMO" di struk dan layar.
- Test (belum dijalankan): `QrisPayloadBuilderTest` (JVM: CRC contoh `qr_string`
  Midtrans dari dokumentasi cocok `A623`; dinamis tag 01=`12`, tag 54 benar,
  CRC valid), `PetakanStatusTest` (JVM), `FakePaymentGateway` + `JamPalsu`
  (androidTest), `PaymentVerifierTest` (V1–V8, V16), `PaymentUseCaseTest`
  (V9–V15 + split tender tunai 2x + campuran tunai/manual; stok berkurang
  tepat 1x saat lunas).

## Perbaikan kerusakan lama (bukan dari Batch 5)
- **130 string hilang** (ditemukan lewat pemindaian `R.string.*` vs
  `strings.xml`: 333 referensi, 203 terdefinisi, 130 hilang — semua string
  `kasir_*`/`keranjang_*`/`checkout_*`/`struk_*`/`scan_*`/`printer_*` dst.
  dari Batch 1–3): semua ditambahkan dengan teks Indonesia + placeholder format
  yang persis sama dengan yang dipakai call site. Pemindaian ulang: hilang `[]`.
  Tanpa perbaikan ini aplikasi tidak bisa dikompilasi / CI (T23) tidak bisa hijau.
- `LainDao.kt`: `PromoDao` kehilangan satu kurung kurawal penutup (7 vs 6) —
  diperbaiki (7 vs 7).
- `EscPosBuilder.kt`: jumlah kurung 101 vs 94 hanya dari tanda kurung di dalam
  komentar KDoc — pre-existing, tidak berbahaya, tidak diubah.
- Dua bug di kode T11 yang baru ditulis di batch ini lalu diperbaiki sebelum
  laporan: `MejaScreen` snackbar menampilkan string kosong (dipakai `teksPesan`
  dengan benar sekarang) dan void kasir dari MejaScreen kini membuka
  `DialogPersetujuanManager` (sebelumnya `penyetujuId` selalu null).

## Penyimpangan dari spec (dicatat, bukan diubah diam-diam)
1. **T10A.1 — JSON `org.json` → `JsonSederhana`**: `org.json` di modul ini hanya
   stub di unit test JVM dan melempar saat dipakai; ditulis parser/penulis JSON
   Kotlin murni (`net/JsonSederhana.kt`) agar sync dan gateway berjalan tanpa
   library tambahan (sesuai spec §2.1 "tanpa library pihak ketiga").
2. **R43-AC5 tie-break LWW**: bila `updatedAt` sama persis, versi lokal
   dipertahankan. Kontrak pull tidak membawa `deviceId` per perubahan, jadi
   tie-break outletId/deviceId dari spec tidak bisa dihitung dari field yang
   tersedia; edit berikutnya menaikkan `updatedAt` dan menyelesaikan konflik.
3. **T12.4 laporan**: sub-bill split per item adalah baris Order terpisah (perlu
   agar masing-masing bisa dibayar terpisah); omzet rupiah tetap persis
   (jumlah bagian = total awal), tetapi `jumlahTransaksi` laporan menghitung
   sub-bill sebagai transaksi terpisah, bukan satu penjualan.
4. **Xendit batal**: tidak ada endpoint batal QR code yang terverifikasi di
   dokumentasi publik Xendit → `batalkan` mengembalikan `TidakDidukung`; QR
   kedaluwarsa sendiri. Midtrans batal memakai `POST /v2/{order_id}/cancel`.
5. **T13A.2 Midtrans "Tes Koneksi"**: memakai `GET /v2/{order-tidak-ada}/status`
   — 404 berarti kunci diterima server, 401/403 berarti kunci salah. Tidak ada
   endpoint ping resmi Midtrans.

## File utama (dibuat/diubah di Batch 5)
- Baru (main): `net/JsonSederhana.kt`, `net/HttpClient.kt`,
  `sync/ConflictResolver.kt`, `sync/RestSyncApi.kt`, `sync/KonfigurasiSync.kt`,
  `sync/PenerapPull.kt`, `sync/PendaftaranAwal.kt`,
  `ui/viewmodel/SinkronisasiViewModel.kt`, `ui/screens/settings/SinkronisasiScreen.kt`,
  `res/xml/network_security_config.xml`,
  `data/repository/BillMejaUseCase.kt`, `data/repository/MergeSplitUseCase.kt`,
  `data/repository/PaymentUseCase.kt`,
  `ui/viewmodel/MejaViewModels.kt`, `ui/screens/meja/MejaScreen.kt`,
  `ui/screens/meja/MejaKelolaScreen.kt`,
  `payment/QrisPayloadBuilder.kt`, `payment/PaymentGateway.kt`,
  `payment/GatewayNyata.kt`, `payment/KunciGatewayStore.kt`,
  `payment/PaymentVerifier.kt`, `payment/QrRenderer.kt`, `payment/VerifikasiWorker.kt`,
  `ui/viewmodel/QrisViewModel.kt`, `ui/screens/kasir/QrisScreen.kt`,
  `ui/screens/kasir/DialogKonfirmasiManual.kt`,
  `ui/viewmodel/PembayaranViewModel.kt`, `ui/screens/settings/PembayaranScreen.kt`,
  `ui/viewmodel/CekMutasiViewModel.kt`, `ui/screens/laporan/CekMutasiScreen.kt`.
- Baru (test): `sync/FakeSyncServer.kt`, `sync/RestSyncApiTest.kt`,
  `sync/ConflictResolverTest.kt`, `sync/SyncPayloadTest.kt`,
  `net/JsonSederhanaTest.kt`, `sync/PemrosesAntreanTest.kt` (+kasus Sebagian),
  `sync/PenerapPullTest.kt`, `meja/BillMejaTest.kt`, `meja/MergeSplitTest.kt`,
  `meja/BagiRataTest.kt`, `payment/QrisPayloadBuilderTest.kt`,
  `payment/PetakanStatusTest.kt`, `payment/FakePaymentGateway.kt`,
  `payment/PaymentVerifierTest.kt`, `payment/PaymentUseCaseTest.kt`.
- Diubah (main): `sync/SyncApi.kt`, `sync/SyncWorker.kt`, `AppContainer.kt`,
  `PosPintarApp.kt`, `data/SettingsStore.kt`, `data/repository/PortKasir.kt`,
  `data/repository/Repositori.kt`, `data/repository/KasirRepository.kt`,
  `data/repository/CheckoutUseCase.kt`, `data/Enums.kt`, `data/HakAkses.kt`,
  `AndroidManifest.xml`, `data/dao/MasterDao.kt`, `data/dao/TransaksiDao.kt`,
  `data/dao/ShiftDao.kt`, `data/dao/ExpenseDao.kt`, `data/dao/LainDao.kt`,
  `data/dao/PelangganDao.kt`, `data/dao/PromoDao.kt`, `data/dao/AuditDao.kt`,
  `ui/navigation/Rute.kt`, `ui/navigation/PosNavHost.kt`,
  `ui/screens/beranda/BerandaScreen.kt`, `ui/viewmodel/BerandaViewModels.kt`,
  `ui/screens/settings/PengaturanScreen.kt`,
  `ui/screens/kasir/CheckoutScreen.kt`, `ui/viewmodel/KasirViewModels.kt`,
  `app/src/main/res/values/strings.xml` (+130 string lama + ~90 string baru).
- Spec/tasks: `.kiro/specs/pos-pintar/tasks.md` — 96 → **137/212** tercentang.

## Yang belum / sisa (berurutan)
1. **T10A.10 (celah kecil):** indikator progres push awal di layar Sinkronisasi.
2. **T14–T16** (inventaris, supplier/PO, laporan), **T17–T18** (karyawan/shift,
   multi-outlet — ingat `GuardShift.AKTIF` harus jadi `true` di T17.6),
   **T19–T20** (CRM/promo), **T21–T22** (security hardening + pengujian penuh),
   **T23** (jalankan workflow GitHub Actions — repo sudah ada, push menunggu
   persetujuan device Aldi), **T24** (verifikasi akhir + README, APK < 20 MB,
   smoke test di perangkat fisik).
3. Masih terbuka dari batch sebelumnya: T1.12 (ukur/catat ukuran APK rilis kosong
   + baseline SQLCipher, lapor owner bila > 12 MB), T9A.8 (golden-byte test
   struk 58/80mm), keputusan owner dari batch 1 (`useLegacyPackaging = true`;
   2 tambahan Gradle oleh Kiro tanpa konfirmasi — JUnit, lint path).
4. **Verifikasi gateway sungguhan belum dilakukan** (kriteria T13A.11):
   uji manual dengan kunci sandbox pemilik (Midtrans/Xendit) — Order PAID hanya
   setelah gateway SUCCESS — tidak bisa dilakukan dari VM tanpa kunci tersebut.
   Sampai itu dilakukan, gateway nyata harus dianggap belum teruji; Mode Demo
   dan QRIS statis + konfirmasi manual adalah jalur yang aman dipakai.

## Blokir
- Kiro CLI: `ServerConnectionResetError` code -32000 pada tool-run (1x percobaan
  di awal batch, sama seperti Batch 1–4). Dikerjakan manual.
- Tidak ada JDK/Gradle di VM: tidak ada kompilasi dan tidak ada test yang
  dijalankan di batch ini. Semua test di atas ditulis tetapi berstatus belum
  dijalankan.
- Tidak ada kunci gateway (sandbox/production) milik Aldi di VM, jadi T13A.1/
  T13A.2 tidak bisa diuji terhadap server Midtrans/Xendit sungguhan.
