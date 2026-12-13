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
   hardcode (`scripts/cek-string-hardcode.sh`), `lint`, unit test demo + prod,
   APK debug demo + prod, langkah **Cek kunci aktivasi** (`scripts/cek-kunci-aktivasi.sh`),
   lalu APK rilis demo dan APK rilis prod.
3. APK rilis prod **hanya dibuat bila kunci aktivasi sudah diisi** di
   `app/kunci-aktivasi-publik.txt` (lihat bagian [Kode aktivasi (APK prod)](#kode-aktivasi-apk-prod)).
   Selama masih `BELUM_DIISI`, langkah itu dilewati dengan peringatan kuning, run tetap
   hijau, dan APK demo tetap dibuat.
4. APK diunduh dari **Artifacts** hasil run (`pos-pintar-demo-debug`, `pos-pintar-prod-debug`,
   `pos-pintar-demo-release`, `pos-pintar-prod-release`). Build gagal bila APK rilis ≥ 20 MB.
5. Instal APK di HP Android (sideload): izinkan "instal aplikasi tidak dikenal" untuk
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

## Kode aktivasi (APK prod)

APK **prod** (versi jual) harus diaktivasi sekali di tiap HP pembeli. APK **demo** tidak
perlu aktivasi.

### Cara kerjanya

- Pemilik punya **kunci privat** (file `kunci-privat-aktivasi.pem`) yang hanya disimpan di
  laptop pemilik. Hanya kunci ini yang bisa **membuat** kode aktivasi.
- APK hanya berisi **kunci publik** (file `app/kunci-aktivasi-publik.txt`). Kunci publik
  hanya bisa **memeriksa** kode. Jadi orang yang membongkar APK tetap tidak bisa membuat
  kode sendiri.
- Kode terikat **ID perangkat** HP pembeli. Kode untuk HP A tidak berlaku di HP B.
- Kode juga membawa **masa berlaku** (7 hari, 30 hari, 1 tahun, atau selamanya). Tanggalnya
  ikut ditandatangani, jadi tidak bisa diubah. Kode yang dikirim ke HP lain tetap tidak
  berlaku, dan masa berlakunya tetap terbatas.
- Kode berisi 109 huruf dan angka (tanda tangan digital). Pembeli tidak perlu mengetiknya:
  cukup salin dari WhatsApp lalu tekan **Tempel kode**, atau pindai gambar QR-nya.

### Persiapan pemilik (sekali saja)

1. Pasang **Java JDK 17** di laptop (misalnya Temurin dari
   [adoptium.net](https://adoptium.net)). Cek dengan perintah `java -version`.
2. Unduh repo ini sebagai ZIP (*Code → Download ZIP*) lalu ekstrak, atau cukup unduh file
   `tools/aktivasi/BuatKodeAktivasi.java`.
3. Buat folder khusus kunci **di luar** folder repo, misalnya `kunci-pos` di folder Dokumen.
   Buka Terminal / Command Prompt di folder repo, lalu jalankan:
   `java tools/aktivasi/BuatKodeAktivasi.java buat-kunci --folder <lokasi folder kunci-pos>`
   (bila hanya mengunduh file itu saja: `java BuatKodeAktivasi.java buat-kunci --folder <lokasi folder kunci-pos>`
   di folder file tersebut).
4. Perintah itu membuat file `kunci-privat-aktivasi.pem` di folder `kunci-pos` dan mencetak
   satu baris **kunci publik**. Jangan simpan file `.pem` di folder repo: `.gitignore` hanya
   melindungi commit lewat git, tidak melindungi unggah file lewat GitHub web. Pemindaian
   secret di Actions akan menggagalkan build bila menemukan kunci privat di repo.
5. Simpan `kunci-privat-aktivasi.pem` di tempat aman dan buat **cadangan** (misalnya di
   flashdisk). **Jangan pernah** mengunggah file ini ke GitHub, WhatsApp, email, atau
   Google Drive yang dibagikan.
6. Buka `app/kunci-aktivasi-publik.txt` di GitHub web, tekan **Edit** (ikon pensil), ganti
   tulisan `BELUM_DIISI` dengan baris kunci publik tadi, lalu **Commit changes** ke `main`.
7. **Pasang signing rilis dulu** (lihat [Signing rilis](#signing-rilis-opsional)) sebelum
   membuat kode untuk pembeli. Di Android 8 ke atas, ID perangkat ikut berubah bila kunci
   tanda tangan APK berubah. Jadi bila signing baru dipasang atau diganti belakangan, ID
   perangkat semua pembeli berubah, dan pembeli yang memasang ulang aplikasi perlu kode baru.
8. Tunggu run di tab **Actions** selesai dan hijau, lalu unduh artifact
   `pos-pintar-prod-release`. Bila signing sudah dipasang, APK inilah yang dijual. Tanpa
   signing, APK itu belum bertanda tangan (*unsigned*) dan sebaiknya tidak dijual dulu.

### Setiap ada pembeli baru

1. Pembeli memasang APK prod. Layar aktivasi menampilkan **ID perangkat**. Pembeli menekan
   **Salin ID** lalu mengirim ID itu lewat WhatsApp.
2. Di laptop, dari folder repo, pemilik menjalankan salah satu perintah ini sesuai masa
   berlaku yang dijual (`--masa` **wajib** diisi, supaya tidak ada kode selamanya yang
   terbuat tanpa sengaja):
   - 7 hari: `java tools/aktivasi/BuatKodeAktivasi.java buat-kode <ID_PERANGKAT> --masa 7h --kunci <lokasi folder kunci-pos>/kunci-privat-aktivasi.pem`
   - 30 hari: `java tools/aktivasi/BuatKodeAktivasi.java buat-kode <ID_PERANGKAT> --masa 30h --kunci <lokasi folder kunci-pos>/kunci-privat-aktivasi.pem`
   - 1 tahun (365 hari): `java tools/aktivasi/BuatKodeAktivasi.java buat-kode <ID_PERANGKAT> --masa 1t --kunci <lokasi folder kunci-pos>/kunci-privat-aktivasi.pem`
   - Selamanya: `java tools/aktivasi/BuatKodeAktivasi.java buat-kode <ID_PERANGKAT> --masa selamanya --kunci <lokasi folder kunci-pos>/kunci-privat-aktivasi.pem`

   Masa dihitung dari tanggal hari ini di laptop pemilik. Hasilnya mencetak kode dan
   `Berlaku sampai: TAHUN-BULAN-TANGGAL` (hari terakhir, masih ikut berlaku) atau
   `Berlaku: selamanya`.
3. Kirim teks yang dicetak (bagian "Teks siap kirim") ke pembeli lewat WhatsApp.
4. Pembeli menyalin seluruh kode, membuka aplikasi, lalu menekan **Tempel kode**. Aplikasi
   langsung memeriksa kode dan masuk bila cocok.
5. Opsional, kode dalam bentuk QR: unduh `core-3.5.3.jar` (ZXing, dari Maven Central
   `com.google.zxing:core:3.5.3`), lalu jalankan
   `java -cp core-3.5.3.jar tools/aktivasi/BuatKodeAktivasi.java buat-kode <ID_PERANGKAT> --masa 30h --kunci <lokasi file .pem> --qr kode.png`
   (ganti `30h` sesuai masa yang dijual).
   Kirim `kode.png` ke pembeli. Pembeli bisa memilih **Pindai QR dengan kamera** (dari layar
   HP lain) atau **Pilih gambar QR (screenshot)** dari galeri.
6. Untuk mengecek kode sebelum dikirim:
   `java tools/aktivasi/BuatKodeAktivasi.java periksa <ID_PERANGKAT> <KODE>` (hasil `COCOK`
   beserta tanggal terbit dan masa berlaku). Bila kunci publik belum diisi di repo, tambahkan
   `--kunci-publik <lokasi folder kunci-pos>/kunci-publik-aktivasi.txt`.

### Masa berlaku dan perpanjangan

- **Peringatan H-7**: mulai 7 hari sebelum hari terakhir, layar utama menampilkan banner
  "Masa aktivasi berakhir dalam N hari" dengan tombol **Perpanjang**.
- **Tenggang 3 hari**: setelah hari terakhir lewat, aplikasi masih bisa dipakai penuh selama
  3 hari, dengan banner merah.
- **Setelah tenggang habis**, yang diblokir hanya **penjualan baru**: layar Kasir,
  Keranjang, Transaksi ditahan, Scan, Checkout, dan Meja menampilkan penjelasan dan tombol
  **Masukkan kode baru**. Pembayaran tunai juga ditolak di dalam aplikasi (bukan hanya di
  layar), tanpa mengubah data.
- **Yang tetap bisa dipakai** walau masa habis: login, Laporan, Riwayat dan Struk, Piutang,
  Shift (termasuk tutup shift dan hitung kas), menyelesaikan QRIS yang sedang berjalan,
  Backup, Paket Backup, Pengaturan, dan layar perpanjang. **Data tidak pernah dikunci.**
- **Cara perpanjang**: pembeli membuka **Akun → Kode aktivasi & masa berlaku** (atau
  **Pengaturan → Kode aktivasi & masa berlaku**). Layar itu menampilkan status sekarang dan
  ID perangkat. Pemilik membuat kode baru dengan perintah `buat-kode` di atas, lalu pembeli
  menempelkannya.
- **Aturan kode baru**:
  - Kode yang hari terakhirnya sudah lewat ditolak.
  - Kode dengan hari terakhir sama atau lebih lama dari yang sekarang diterima (yang lebih
    lama menang).
  - Kode yang lebih pendek dari yang sedang berjalan ditolak, dan aplikasi menyebut tanggal
    berakhir yang sekarang.
  - Kode selamanya selalu diterima. HP yang sudah selamanya tidak bisa turun ke kode
    bermasa berlaku.

### Batasan jam HP

- Masa berlaku memakai **jam dan tanggal HP**, karena aplikasi bekerja offline tanpa server.
- Aplikasi mencatat jam tertinggi yang pernah terlihat. Bila jam HP dimundurkan **lebih dari
  1 hari**, atau tanggal HP lebih awal dari tanggal kode dibuat, statusnya menjadi
  **"Jam HP mundur"** dan penjualan baru diblokir sampai jam diperbaiki.
- Bila jam HP pernah dimajukan jauh lalu dikembalikan, HP itu juga terbaca "jam mundur".
  Pemilik cukup membuat kode baru: hanya kode yang **dibuat lebih baru** (tanggal buat lebih
  akhir dari kode yang sedang aktif) yang menyetel ulang catatan jam tertinggi.
- Menempel ulang kode yang sama (atau kode lama) **tidak** menghapus status "Jam HP mundur"
  dan tidak menghidupkan lagi kode yang sudah lewat: tanggalnya dinilai memakai jam
  tertinggi yang pernah tercatat, bukan jam HP yang sudah dimundurkan.
- Batasan yang tidak bisa dicegah penuh tanpa server:
  - pengguna yang menghapus data aplikasi (semua transaksinya ikut hilang) lalu memundurkan
    jam, atau yang tidak pernah membuka aplikasi saat jam benar;
  - pengguna yang setiap hari memundurkan jam sedikit (kurang dari 1 hari) supaya tanggal HP
    hampir tidak bergerak. Toleransi 1 hari ini sengaja ada agar pindah zona waktu atau
    koreksi jam otomatis tidak memblokir penjualan. Cara ini merepotkan karena tanggal di
    struk dan laporan ikut salah.

  Kode tetap tidak bisa dipakai di HP lain dan tidak bisa melewati tanggal terakhirnya bila
  jam HP benar.

### Untuk pembeli lama

- HP yang **sudah aktif tetap aktif** setelah update APK. Tidak perlu kode baru. HP yang
  aktif sebelum ada masa berlaku dianggap **selamanya**.
- Kode lama 8 huruf **tidak berlaku lagi** untuk aktivasi baru. Bila pembeli lama menghapus
  data aplikasi, instal ulang, atau pindah HP, pemilik perlu membuat kode baru dengan cara
  di atas. Aplikasi memberi pesan khusus bila kode lama dimasukkan.

### Bila kunci privat hilang atau bocor

1. Buat folder baru di luar folder repo (misalnya `kunci-pos-baru` di folder Dokumen), lalu
   jalankan lagi `buat-kunci` ke folder itu (file lama tidak akan ditimpa):
   `java tools/aktivasi/BuatKodeAktivasi.java buat-kunci --folder <lokasi folder kunci-pos-baru>`.
   Setelah itu `buat-kode` memakai `--kunci <lokasi folder kunci-pos-baru>/kunci-privat-aktivasi.pem`.
2. Ganti isi `app/kunci-aktivasi-publik.txt` dengan kunci publik yang baru, commit ke `main`,
   lalu bagikan APK prod yang baru.
3. HP yang sudah aktif tetap aktif. Kode baru hanya bisa dibuat dengan kunci privat yang
   baru, dan kode dari kunci lama tidak diterima APK baru.

### Sebelum kunci diisi

- Di GitHub Actions, APK prod rilis **dilewati** dengan peringatan, run tetap hijau, dan
  APK demo tetap dibuat.
- APK prod debug tetap dibuat, tetapi **tidak bisa diaktivasi**. Layar aktivasi
  menampilkan pesan bahwa APK ini belum berisi kunci aktivasi.
- Build prod rilis di komputer sengaja gagal dengan pesan yang menjelaskan cara mengisi
  kunci.
- GitHub Secret lama `AKTIVASI_SECRET` (skema lama) tidak dipakai lagi dan boleh dihapus
  di *Settings → Secrets and variables → Actions*.

### Kenapa kode tidak dibuat lewat GitHub Actions

Pilihan membuat kode lewat tombol *Run workflow* di GitHub (kunci privat disimpan sebagai
GitHub Secret) **sengaja tidak dibuat**, karena:

- Repo ini publik, jadi log dan ringkasan run bisa dibaca semua orang. ID perangkat dan
  kode pembeli akan terlihat oleh siapa saja.
- Kode memang hanya berlaku di HP itu, tetapi HP yang di-root bisa memalsukan ID perangkat
  dan memakai kode yang terlihat di log.
- Kunci privat yang disimpan di GitHub ikut berisiko bila akun GitHub dibobol.

Karena itu, membuat kode di laptop pemilik lebih aman dan disarankan.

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
nominal tertanam, lalu kasir mengonfirmasi setelah melihat layar bukti bayar di HP pelanggan.
QRIS statis tidak punya pemberitahuan otomatis, jadi layar ini adalah jejak audit dan
pengecekan visual:

- **Nominal kecil** (sampai ambang, default Rp50.000): cukup satu tap **Sudah cek, uang masuk**.
- **Nominal di atas ambang**: centang 3 poin (nama merchant benar, nominal sesuai, status
  "Berhasil"), ada pintasan **Centang semua**. **Foto bukti** disarankan tetapi tetap opsional.
- **Verifikasi nanti**: transaksi langsung tersimpan (antrean tidak tertahan) dengan status
  menunggu verifikasi, lalu dicocokkan di **Kelola → Cek Mutasi** (per shift, bisa banyak
  sekaligus). Saat tutup shift, aplikasi mengingatkan bila masih ada yang belum dicocokkan.
- Waktu konfirmasi, kasir, dan shift tercatat otomatis. Total manual di atas batas
  (default Rp500.000) tetap butuh PIN Manager/Owner.
- Status pembayaran di transaksi: `VERIFIED_MANUAL`, `VERIFIED_AUTO`, `PENDING_VERIFICATION`.
- Foto bukti disimpan di penyimpanan privat aplikasi (bukan galeri, tidak ikut backup/sync) dan
  dihapus otomatis sesuai **Pengaturan → Konfirmasi QRIS & foto bukti** (setelah dicocokkan,
  7 hari, 30 hari, atau jangan hapus). Hanya berkas foto yang dihapus; catatan transaksi tetap.
- Fitur lanjutan (default mati, diaktifkan di pengaturan yang sama): OCR nominal di foto bukti
  (bantuan, bukan penentu).
- **Tidak ada** pembaca notifikasi, layanan aksesibilitas, atau izin SMS. Google Play Protect
  memblokir pemasangan APK di luar Play Store yang memakainya ("Aplikasi diblokir untuk melindungi
  perangkat Anda"). CI menggagalkan build bila salah satunya muncul di APK.

## Mode self-order tablet

Tablet bisa dikunci menjadi layar pemesanan pelanggan (Owner/Manager: **Kelola → Mode tablet
self-order**). Pelanggan memilih menu, melihat ringkasan, lalu memindai QRIS dengan nominal
tertanam (dari QRIS statis toko, tanpa gateway). Tidak ada nama atau nomor meja yang diminta.

- Pesanan mendapat nomor antrean harian (huruf per tablet, mis. `A-012`) dan status
  `AWAITING_PAYMENT`. Tombol **Saya sudah bayar** → `AWAITING_CASHIER_CONFIRM`.
- Satu tablet hanya punya satu QR aktif. QR berikutnya baru dibuat setelah pesanan sebelumnya
  `PAID`, `CANCELLED`, atau `EXPIRED`. Batas waktu bayar default 5 menit (1–30).
- Kasir melihat pesanan di **Kelola → Self-order** (dan banner di layar Kasir), terlama dulu,
  dengan peringatan bila ada nominal kembar. **Sudah masuk** → `PAID`, stok terpotong, tiket dapur
  dicetak bila printer terpasang. Hanya `PAID` yang masuk omzet; Laporan menampilkan sumber
  pesanan (kasir vs self-order).
- Pesanan yang kedaluwarsa sebelum dikonfirmasi tidak dibuang: masuk **Cek Mutasi → Pesanan
  self-order kedaluwarsa** (uang ternyata masuk / tidak ada pembayaran).
- Pesanan dari tablet sampai ke perangkat kasir lewat **sinkronisasi antar perangkat** (backend
  Owner). Tanpa sinkronisasi, Manager/Owner bisa mengonfirmasi langsung di tablet
  (**Konfirmasi oleh petugas**, dengan PIN).
- Keamanan: sesi login ditutup saat mode dimulai, layar tetap menyala, bilah sistem disembunyikan,
  dan layar disematkan (lock task). Kiosk penuh tanpa bisa keluar lewat tombol sistem butuh
  aplikasi diizinkan lock task oleh *device owner*. Keluar: tekan lama nama toko, lalu PIN
  Manager/Owner. Keranjang yang ditinggalkan 60 detik dibuang otomatis.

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
