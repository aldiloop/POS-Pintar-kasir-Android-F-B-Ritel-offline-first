# POS Pintar — Kasir Android F&B + Ritel, Offline-First

POS Pintar adalah aplikasi kasir Android untuk usaha F&B dan ritel dalam satu aplikasi
(mode bisa diganti per outlet). Offline-first: semua transaksi tersimpan di HP dan
disinkronkan bila ada backend. Bahasa antarmuka: Indonesia.

- **Platform:** Android (minSdk 26 / Android 8, targetSdk 34)
- **Stack:** Kotlin, Jetpack Compose (Material 3), Room + SQLCipher (database terenkripsi),
  DataStore, WorkManager, CameraX + ZXing (scan barcode), ESC/POS (printer Bluetooth)
- **Ukuran APK rilis:** target < 20 MB (R35-AC2; SQLCipher menambah ±2,5–3,5 MB per ABI,
  rilis dibatasi ke `armeabi-v7a` + `arm64-v8a`)

## Cara build (APK)

Build dilakukan di **GitHub Actions** — tidak perlu Android Studio di laptop/HP.

1. Push ke branch `main` (atau buka *Actions → Android → Run workflow*).
2. Workflow menjalankan: pemindaian secret (`scripts/pindai-secret.sh`), cek teks UI
   hardcode (`scripts/cek-string-hardcode.sh`), `lint`, `testDebugUnitTest`,
   `assembleDebug`, `assembleRelease`.
3. APK debug dan rilis diunduh dari **Artifacts** hasil run (`pos-pintar-debug`,
   `pos-pintar-release`). Build gagal bila APK rilis ≥ 20 MB.
4. Instal APK di HP Android (sideload): izinkan "instal aplikasi tidak dikenal" untuk
   browser/file manager, lalu buka file APK.

### Signing rilis (opsional)

Tanpa secret, APK rilis dibangun **unsigned** (tetap bisa dipasang, tapi tidak bisa
di-update tanpa uninstall bila nanti diganti keystore). Untuk rilis bertanda tangan,
isi GitHub Secrets di repo ini:

| Secret | Isi |
|---|---|
| `KEYSTORE_B64` | Keystore JKS/PKCS12 dalam base64 |
| `KEY_ALIAS` | Alias key |
| `KEYSTORE_PASSWORD` | Password keystore |
| `KEY_PASSWORD` | Password key |

**Jangan pernah** commit keystore, password, atau API key ke repo. `.gitignore`
sudah menolak `*.keystore`, `*.jks`, dan file sejenis; workflow memindai pola secret
sebelum build.

## Cara isi API key gateway (QRIS live)

QRIS dinamis **tidak aktif** tanpa API key gateway. Kunci tidak pernah ditulis di kode.

1. Buka aplikasi → **Pengaturan → Pembayaran**.
2. Pilih penyedia: **Midtrans** atau **Xendit**.
3. Isi **Server Key** (Midtrans, diawali `SB-Mid-server-`/`Mid-server-`) atau
   **Secret Key** (Xendit, diawali `xnd_`).
4. Kunci disimpan terenkripsi di perangkat (EncryptedSharedPreferences), hanya Owner
   yang bisa melihat/mengubahnya. Aplikasi menampilkan peringatan saat menyimpan
   karena penyedia menyarankan kunci server disimpan di server, bukan di HP —
   risiko bila HP di-root/dicuri (lihat F8 di `spec.md`).

Tanpa gateway aktif, pembayaran QRIS memakai jalur cadangan: QRIS statis merchant +
nominal, lalu **konfirmasi manual** oleh kasir. Pembayaran di atas Rp500.000 butuh
PIN Manager. **Jangan pernah percaya screenshot bukti bayar** — selalu cek mutasi
bank; transaksi manual ditandai "BELUM TERVERIFIKASI GATEWAY — CEK MUTASI" dan masuk
daftar "Perlu Cek Mutasi" di Laporan.

## Backup & restore (`.posbak`)

Backup adalah **satu file terenkripsi** (AES-256-GCM) berisi seluruh database:

1. **Pengaturan → Backup → Buat Backup.** Isi password backup (min. 8 karakter).
2. Simpan file `.posbak` di tempat aman (folder pilihan Anda / Google Drive manual).
   Aplikasi mengingatkan backup harian atau setiap 50 transaksi.
3. **Pulihkan:** Pengaturan → Backup → Pulihkan, pilih file `.posbak`, isi password,
   ketik `PULIHKAN` untuk konfirmasi. Restore menggantikan seluruh data di HP
   (atomik, dengan cek integritas SHA-256).

**Tanpa file `.posbak`, data yang hilang tidak bisa dipulihkan** — terutama bila
kunci database hilang (R40-AC5).

## Kode pemulihan PIN Owner (penting!)

Saat onboarding, Owner menerima **kode pemulihan 12 karakter** yang ditampilkan
**sekali saja**:

- Simpan kode itu di tempat aman (di luar HP, mis. di kertas).
- Kode dipakai untuk reset PIN Owner bila PIN lupa — lewat layar **Lupa PIN**.
- Kode hanya dipakai sekali; setelah dipakai, aplikasi membuat kode baru yang harus
  disimpan lagi.
- Hanya hash kode yang disimpan di HP; kode asli tidak bisa dilihat lagi setelah
  onboarding. **Kehilangan kode + lupa PIN = tidak bisa masuk sebagai Owner**
  (satu-satunya jalan: "Mulai dari kosong" yang menghapus semua data).

## Kontrak API sync (R43-AC1)

Sinkronisasi antar perangkat memakai backend REST milik Owner (bukan Firebase).
Aplikasi hanya klien; server disediakan Owner sendiri. Konfigurasi di
**Pengaturan → Sinkronisasi**: URL `https://…`, token Bearer, kode perangkat 2 huruf.

Header semua request: `Authorization: Bearer <token>`, `Content-Type: application/json`.

### `GET /v1/health`

```json
// Response 200
{ "ok": true, "serverTime": 1733300000000 }
```

Dipakai tombol "Tes Koneksi". Selisih jam perangkat vs server > 5 menit memunculkan
peringatan (tanda tangan gateway bisa ditolak).

### `POST /v1/sync/push`

```json
// Request (maks 200 perubahan per panggilan)
{
  "deviceId": "AB",
  "changes": [
    {
      "entityType": "products",
      "entityId": "01J...",
      "outletId": "01J...",
      "updatedAt": 1733300000000,
      "payload": { "id": "01J...", "nama": "Kopi Tubruk", "hargaJual": 8000 }
    }
  ]
}
```

```json
// Response 200 — id perubahan yang diterima (idempoten: kirim ulang tidak duplikat)
{ "accepted": ["01J..."], "rejected": [] }
```

Perubahan yang ditolak (mis. payload tidak valid) dicatat beserta alasannya lalu
**diparkir**: tidak dikirim ulang otomatis dan tidak menahan perubahan lain di antrean.
Layar Sinkronisasi menampilkan jumlah yang ditolak dan alasan terakhir; Owner dapat
menekan **Kirim ulang yang ditolak** untuk memasukkannya lagi ke antrean kirim.
Hanya penolakan per perubahan (daftar `rejected` di jawaban 2xx) yang diparkir.
Server wajib mencantumkan setiap id yang diterima di `accepted`; perubahan yang tidak
disebut di `accepted` maupun `rejected` (mis. jawaban `{}`) tetap di antrean dan dicoba lagi.
Jawaban 401/403 (token ditolak) menghentikan sync sampai token diperbaiki. Kode lain yang
menolak seluruh permintaan (5xx, 408, 429, 404, 413, dan sebagainya), jawaban 2xx yang tidak
dapat dibaca, timeout, atau tanpa internet tidak diparkir, tetapi dicoba lagi nanti.

### `GET /v1/sync/pull?outletId=<id>&cursor=<c>&limit=500`

```json
// Response 200
{
  "changes": [ { "entityType": "products", "entityId": "01J...", "outletId": "01J...", "operasi": "UPSERT", "updatedAt": 1733300000000, "payload": { "...": "..." } } ],
  "nextCursor": "1733300000000:01J...",
  "hasMore": false,
  "serverTime": 1733300000000
}
```

`cursor` null = tarik dari awal. `operasi` bernilai `UPSERT` (bawaan bila kosong) atau
`DELETE` (tombstone). Aplikasi menarik halaman berikutnya selama `hasMore` true. Bila
server menjawab `hasMore` true tetapi `nextCursor` kosong atau tidak berubah, atau sudah
1000 halaman dalam satu siklus, pull outlet itu dihentikan dan layar Sinkronisasi
menandainya (tidak berputar tanpa akhir).

Konflik diselesaikan **last-write-wins** berdasarkan `updatedAt`: perubahan dari server
dipakai hanya bila `updatedAt`-nya lebih baru dari data lokal. Bila `updatedAt` sama,
versi lokal dipertahankan (tie-break `outletId`/`deviceId` dari spec R43-AC5 tidak dapat
dihitung karena pull tidak membawa `deviceId`; lihat `ConflictResolver`). Stok dan poin
tidak ditimpa LWW, tetapi dihitung dari data append-only (mutasi stok, ledger poin). Bill
`OPEN`/`HELD`, status meja, hash PIN, dan kode pemulihan **tidak pernah** disinkronkan.

Aturan penerapan pull (Tahap D):

- Tombstone (`DELETE`) juga mengikuti LWW: tombstone yang lebih lama dari data lokal
  diabaikan. Transaksi, item, dan pembayaran **tidak pernah** dihapus oleh pull.
- Perubahan untuk outlet lain (bukan outlet yang sedang di-pull) ditolak. Log audit
  dengan `outletId` kosong diterima sebagai log umum.
- Pengguna: pull tidak membuat akun Owner baru, tidak menaikkan peran, tidak
  mengaktifkan kembali pengguna nonaktif, dan tidak mengubah Owner lokal. Outlet
  pengguna tetap mengikuti data lokal.
- Produk dengan angka di luar rentang aman ditolak utuh (tidak dipotong): nominal uang
  harus 0 sampai Rp 10 miliar, stok/jumlah 0 sampai 1 miliar.
- Payload yang tidak bisa dibaca dilewati per perubahan, tanpa membatalkan perubahan
  lain dalam halaman yang sama.

Batas keamanan jawaban server (berlaku juga untuk gateway pembayaran): body lebih dari
8 MiB ditolak sebagai galat jaringan tanpa dibaca habis, dan JSON yang bersarang lebih
dari 64 tingkat dianggap tidak valid. Keduanya membuat sync gagal sementara (dicoba lagi
nanti), bukan aplikasi tertutup paksa.

## Printer yang diuji

Printer thermal Bluetooth ESC/POS 58 mm dan 80 mm (perintah ESC/POS standar).
Daftar printer yang sudah diuji di perangkat: **belum ada — pengujian perangkat
menyusul setelah APK pertama dari CI** (T24.1–T24.3). Bila printer mati di tengah
cetak, aplikasi menampilkan fallback share sheet tanpa mengubah status transaksi.

## Batasan v1.0

Lihat `spec.md` §5.2. Ringkasnya:

- QRIS live butuh API key gateway; tanpa itu hanya QRIS statis + konfirmasi manual.
- Tanpa webhook gateway (polling status sebagai gantinya); tanpa printer USB/Wi-Fi
  dan tanpa Kitchen Display System.
- Tanpa server sync bawaan (Owner menyediakan backend sendiri); tanpa backup cloud
  otomatis (file `.posbak` manual + pengingat).
- Bill meja terbuka dan status meja tidak tersinkron antar perangkat.
- Tanpa pajak/PPN, e-Faktur, varian/BOM, multi-gudang, login cloud, dan iOS.

## Data demo (onboarding)

Onboarding "Coba data demo" mengisi: 12 produk ritel, 8 menu F&B, 4 meja, 1 outlet,
akun Owner PIN `1234` dan Kasir PIN `0000`. **Segera ganti kedua PIN itu** —
aplikasi menampilkan banner sampai PIN demo diganti.

## Spesifikasi & tugas

- Spesifikasi: `.kiro/specs/pos-pintar/spec.md` (44 requirement R1–R44)
- Tugas implementasi: `.kiro/specs/pos-pintar/tasks.md` (29 tugas, 212 sub-tugas)
- Laporan batch implementasi: `.kiro/logs/impl-batch{1..6}-report.md`
