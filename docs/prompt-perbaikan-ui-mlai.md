# Prompt perbaikan UI POS Pintar — desain fresh (bukan salinan desain lama)

Dokumen ini dibuat dari pengecekan APK yang sekarang (build `56c58b1`, branch
`junie/stitch-terbaru-layar`). Isinya: masalah tiap layar beserta penyebabnya di kode,
arah perbaikan, token desain yang dipakai, lalu prompt siap tempel untuk membuat
desain baru di Stitch atau di generator UI lain.

Cara pakai: bagian 4 berisi satu prompt induk + lima prompt layar. Tempel prompt induk
dulu, lalu tiap prompt layar sebagai layar terpisah. Bagian 3 dan 5 adalah acuan yang
tidak boleh dilanggar desain baru.

Penilaian Aldi untuk build sekarang: **4/10**. Semua layar masih terasa seperti
tambalan update kemarin, dan baris Favorit di Kasir tidak rata.

---

## 1. Hasil cek (bukti)

Render Roborazzi yang bisa direkam hari ini di mesin ini:

- `docs/screenshot/app/075-kelola.png` (390x884) — layar Kelola
- `docs/screenshot/app/046-akun.png` (390x884) — layar Akun

Kasir, Produk, dan HPP belum bisa dirender headless di mesin ini: ketiga layar itu
membuat ViewModel yang butuh `AppContainer` -> database SQLCipher (library native).
Robolectric tidak memuat library native, dan mesin ini tidak punya emulator/KVM.
Catatan lengkap dan jalan keluarnya ada di bagian 6. Untuk tiga layar itu, pengecekan
di bawah berbasis kode (nomor baris = `app/src/main/java/com/pospintar/app/ui/...`).

---

## 2. Masalah per layar + arah perbaikan

### 2.1 Kasir — prioritas P0

**Masalah 1 (yang paling dikeluhkan): Favorit tidak rata.**
`KatalogKasir.kt:548` `KartuFavorit` memakai `Modifier.width(120.dp).heightIn(min = 56.dp)`,
nama `maxLines = 2` tanpa `minLines`, harga sebagai teks kedua di bawah nama.

Akibat, persis seperti laporan Aldi:

- Nama 2 baris ("Air Mineral 600 ml") membuat kartu lebih tinggi, harga turun.
- Nama 1 baris ("Ayam Geprek") membuat kartu pendek, harga naik.
- `LazyRow` menaruh item rata atas dan tinggi baris mengikuti item tertinggi, jadi harga
  tiap kartu berada di ketinggian berbeda.
- Lebar tetap 120 dp bikin kartu ketiga terpotong: `LazyRow` (`KatalogKasir.kt:264`)
  punya `contentPadding` 16 dp dan jarak 8 dp, jadi 3 kartu butuh
  120x3 + 8x2 = **376 dp**, sedangkan ruang yang ada 358 dp di layar 390 dp dan
  328 dp di layar 360 dp. Kartu ketiga ("Es Teh Manis") terpotong 18-48 dp di kanan.

Arah perbaikan:

- Tinggi kartu favorit **tetap** (mis. 88 dp), nama `minLines = 2, maxLines = 2`,
  harga selalu menempel di bawah (spacer `weight(1f)`), jadi baseline harga sejajar
  walau nama 1 atau 2 baris.
- Lebar kartu dihitung dari lebar layar, bukan angka mati: tiga kartu selalu pas
  (`(lebar - 32 - 16) / 3`, minimal 96 dp), tidak ada kartu terpotong di 360 dp.
- Kalau item lebih dari tiga, biarkan menggulir horizontal, tapi tepi kartu pertama dan
  terakhir tetap menghormati padding 16 dp (tidak "nyangkut" di tepi layar).

**Masalah 2: tiga tombol aksi header terlalu berat.**
`KatalogKasir.kt:173` menaruh 3 `TombolAksiKasir` (Scan, Ditahan, Riwayat) berdampingan
dengan label 11 sp di bawah ikon. Dipakai tiap hari, tapi secara visual sama beratnya
dengan aksi utama (Keranjang), dan tidak ada urutan prioritas.

Arah: satu aksi utama jelas (Keranjang + total), Scan sebagai tombol ikon 48 dp
menonjol, Ditahan/Riwayat jadi ikon sekunder yang lebih tenang (tanpa label teks,
tetap 44 dp area sentuh dan punya `contentDescription`).

**Masalah 3: bahasa pencarian beda antar layar.**
Kasir memakai kolom pil 52 dp (`KatalogKasir.kt:223`), Produk memakai
`OutlinedTextField` berlabel (`ProdukScreens.kt:236`). Pengguna melihat dua gaya input
berbeda untuk fungsi yang sama.

**Masalah 4: chip dalam satu baris beda jenis.** "Item cepat" memakai `AssistChip`
(`ItemCepat.kt:43`) sedangkan "Semua" dan kategori memakai `FilterChip`
(`KomponenDasar.kt:133`), jadi tinggi, padding, dan bayangannya beda dalam satu baris.
Arah: satu tinggi chip (32 dp), satu gaya terpilih (isi hijau tua), sisanya outline.

**Masalah 5: keadaan kosong cuma teks.** `KatalogKasir.kt:278` hanya `Text` 24 dp
("produk kosong" / "hasil pencarian kosong") tanpa ikon dan tanpa langkah berikutnya.

**Masalah 6: bar total bawah.** `KatalogKasir.kt:504` (`heightIn(min = 64.dp)`) sudah
benar secara fungsi, tapi total dan tombol Keranjang belum punya hierarki angka besar
(tabular) vs tombol aksi; belum ada indikasi jumlah item.

**Jangan diubah:** kartu produk di grid sudah rata (`KartuProduk` memakai
`minLines = 2` di `KatalogKasir.kt:395` dan `heightIn(min = 96.dp)`) — ini hasil kerja
Junie, pertahankan perilakunya.

### 2.2 Produk

- Tiga lapis kontrol sebelum daftar: `TopAppBar` + `TabRow` 3 tab (`ProdukScreens.kt:188`
  dan `:222`) + kolom cari berlabel (`:231`) + baris chip. Di 360x640, daftar produk
  hampir tidak kebagian ruang.
- Sudut thumbnail 14 dp ditulis mati (`ProdukScreens.kt:291`), beda dengan kartu lain
  yang memakai shape tema (12 dp). Aturan radius jadi tidak konsisten.
- Penanda favorit ditulis sebagai awalan "★ " di dalam nama produk
  (`ProdukScreens.kt:304`), bukan sebagai komponen/ikon terpisah — menyulitkan
  pencarian dan pembacaan layar.
- Stok menipis hanya dibedakan warna merah tanpa label/ikon status.
- Tidak ada desain untuk keadaan kosong, memuat, dan galat.

Arah: satu strip kontrol (kolom cari pil + tombol filter), tab jadi segmented control
ringkas, baris produk 72 dp dengan thumbnail 48 dp radius 12, nama `maxLines = 2`,
harga dan stok rata kanan dengan angka tabular, bintang favorit sebagai ikon 16 dp
di samping nama.

### 2.3 HPP (Hitung HPP)

- `TabRow` 2 tab + `LazyColumn` berisi `KartuBagian` bertumpuk
  (`HitungHppScreen.kt:250+`), isinya banyak `OutlinedTextField` dan
  `OutlinedButton` selebar layar dengan chevron. Terasa seperti formulir pajak.
- Hasil hitung (HPP per porsi, harga jual, untung) hanya teks kecil abu-abu/merah di
  dalam form; angka terpenting layar ini justru paling tidak terlihat.
- Tidak ada ringkasan yang menetap saat pengguna menggulir.

Arah: kartu hasil di bawah (menetap di atas bar navigasi): HPP/porsi, harga jual,
untung per porsi + margin dalam persen, angka 28-32 sp tabular. Form dipecah tiga
kelompok bernomor (1 Produk, 2 Bahan, 3 Harga jual) dengan input 48 dp dan satu tombol
simpan penuh.

### 2.4 Kelola

- Grid 2 kolom `GridCells.Fixed(2)`, kartu `heightIn(min = 120.dp)`
  (`KelolaScreen.kt:188-221`): kartu tinggi dengan banyak ruang kosong, judul 1 baris
  dan keterangan 1 baris di atas ruang kosong ~40 dp.
- 13 menu ditampilkan sebagai satu grid datar. Model sudah punya `SeksiKelola`
  (mis. DATA vs lainnya) tapi tidak dipakai untuk judul kelompok, jadi pengguna harus
  memindai 13 kartu untuk menemukan satu.
- Ikon 20 dp di dalam lingkaran 40 dp, gaya ikon campur (outline vs filled).
- Di render acuan, baris terakhir tertutup bar navigasi. Perlu dipastikan padding
  bawah konten = tinggi bar navigasi + 16 dp di app (bukan hanya di harness render).
- Chip nama outlet hanya ada di top bar Kelola (`KelolaScreen.kt:167`), tidak di Kasir
  dan Akun, jadi identitas outlet tidak konsisten antar layar.

Arah: header seksi kecil (12 sp, tracking lebar) sebelum tiap kelompok, kartu grid
diringkas jadi tinggi 96-104 dp tanpa ruang kosong (ikon 36 dp, judul 2 baris
maksimum, keterangan 1 baris), ikon netral abu untuk menu data dan hijau hanya untuk
menu keuangan yang jadi fokus.

### 2.5 Akun

- Kartu profil menampilkan `Outlet: outlet-demo`, yaitu **ID outlet**, bukan nama
  outlet. Ini salah data tampil, bukan sekadar desain.
- Tiga seksi (Preferensi, Keamanan, Bantuan & Dukungan) memakai kartu baris identik
  dengan ikon lingkaran hijau pucat yang sama semua, jadi tidak ada hierarki:
  navigasi, toggle, dan aksi berbahaya tampil seragam.
- "Mode Gelap" toggle dan "Bahasa > Indonesia" chevron berada di satu kartu yang sama
  — dua pola interaksi berbeda dicampur dalam satu grup.
- "Keluar" outlined merah selebar layar (sudah benar arahnya) tapi jaraknya ke bar
  navigasi tidak konsisten dengan jarak antar seksi.
- Tidak ada desain keadaan untuk foto/avatar kosong, dan tidak ada pintasan ke
  pengaturan outlet dari kartu profil.

Arah: kartu profil dengan avatar 56 dp, nama `titleLarge`, pill peran, dan nama outlet
(bukan ID); tiap seksi diberi judul label + pemisah halus; ikon dalam lingkaran netral
(abu) kecuali aksi berbahaya; toggle tetap di kanan tanpa chevron; jarak antar seksi
konsisten 20 dp.

### 2.6 Masalah lintas layar

- Tiga pola header berbeda (Kasir: nama outlet + 3 aksi; Kelola: judul + chip outlet;
  Akun/Produk: judul polos / judul + tab). Perlu satu pola: judul + subjudul konteks
  (nama outlet), aksi kanan maksimal satu.
- Radius tidak seragam (12 dp, 14 dp, dan pill) tanpa aturan tertulis.
- Belum ada desain keadaan memuat, kosong, dan galat untuk Kelola, Produk, HPP.
- Tema gelap sudah ada (`Theme.kt` `SkemaGelap`) tapi belum pernah dicek visual.

---

## 3. Arah desain fresh

Brief lima baris:

1. **Untuk siapa:** pemilik dan kasir warung/kafe kecil di Indonesia, satu tangan,
   HP 360-412 dp, sering melayani sambil berdiri dan terburu-buru.
2. **Satu pekerjaan tiap layar:** Kasir = pilih produk dan lihat total; Produk =
   temukan dan ubah satu produk; HPP = tahu untung per porsi; Kelola = temukan satu
   menu; Akun = atur preferensi dan keamanan.
3. **Mood tiga kata:** tegas, hangat, cepat.
4. **Arah yang dipilih:** produk-led dan rapi ala aplikasi kasir profesional — angka
   besar dan tabular, kartu tenang dengan garis tipis (bukan bayangan tebal), hijau
   tua sebagai satu-satunya aksen kuat, aksen hangat hanya untuk uang dan peringatan.
   Dilarang: gradien ungu-putih, tiga kartu fitur seragam, semua isi di tengah.
5. **Yang bikin diingat:** baris Favorit yang selalu rata dan total besar yang bisa
   dibaca dari jarak satu lengan.

Token (pakai yang sudah ada di repo, jangan bikin palet baru tanpa alasan):

| Token | Nilai | Catatan |
|---|---|---|
| `--accent` | `#1B6C4A` (`HijauUtama`) | satu-satunya isi tombol utama |
| `--accent-soft` | `#A6F2C6` (`WadahHijau`) | latar ikon/chip terpilih |
| `--warm` | `#8A5100` (`OranyeSekunder`) | uang, diskon, badge jumlah |
| `--bg` | `#F6FBF5` (`LatarTerang`) | latar semua layar |
| `--surface` | `#FFFFFF` (`WarnaPos.kartu`) | kartu |
| `--border` | `#BFC9C0` (`GarisVarianTerang`) | garis 1 dp kartu |
| `--text` | `#181D1A` | judul dan angka |
| `--muted` | `#3F4942` | keterangan 14 sp |
| radius | 12 dp kartu, 999 dp pil | hapus 14 dp lepas |
| spacing | 4 / 8 / 12 / 16 / 24 / 32 | grid 16 dp, jarak kartu 8-10 dp |
| elevasi | 0 (garis 1 dp) dan 3 dp (bar total menetap) | maksimal dua tingkat |
| tipografi | font sistem (Roboto) + bobot, ukuran 11/12/14/16/20/24/28/32 sp, angka `tabular` | jangan tambah berkas font: ukuran APK dijaga (lihat `docs/ukuran-apk-baseline.md`) |

Aturan komposisi: satu titik fokus per layar (Kasir: grid produk; HPP: kartu hasil;
Akun: kartu profil), urutan baca atas-bawah, target sentuh minimal 44 dp, kontras teks
minimal 4,5:1, gerak 120-240 ms hanya `transform`/`opacity`, hormati
"reduce motion", dan semua keadaan (memuat/kosong/galat) harus punya desain.

---

## 4. Prompt siap tempel

### 4.1 Prompt induk (tempel sekali di awal)

```
You are designing a fresh UI for POS Pintar, an offline-first point-of-sale Android
app used by small Indonesian warung, coffee shops and retail stores. The user is one
handed on a 360-412 dp wide phone, often serving customers while standing.

Art direction: product-led, calm and confident. One strong accent (deep green
#1B6C4A), a warm amber (#8A5100) used only for money, discounts and quantity badges,
near-white background (#F6FBF5), white cards with a 1 dp border (#BFC9C0) instead of
heavy shadows. 12 dp card radius, 999 dp pills. Spacing on a 4/8/12/16/24/32 scale.
Type: system sans, weights only, scale 11/12/14/16/20/24/28/32 sp, all numbers
tabular. No gradients, no purple, no centered-everything, no rows of three identical
feature cards, no stock photos of smiling people.

Rules for every screen:
- 360 dp wide phone portrait, content inside 16 dp side padding, never scrolls
  sideways, no text clipped, no card cut at the edge.
- One clear focal point, one reading order, one strong primary action.
- Every card in a row has the same height and its text baselines align, even when a
  product name wraps to two lines.
- Touch targets at least 44 dp, text contrast at least 4.5:1, dark theme variant
  included (#101512 background, #1B6C4A accent lightened to #8AD5AB for text).
- Show the real states: normal, empty (with the next step), loading skeleton, error
  with retry.
- All copy in Bahasa Indonesia, short and concrete. Rupiah format "Rp20.000".

Respond with one vertical phone frame per screen, 390x884, labelled, plus a small
annotation panel listing the tokens used.
```

### 4.2 Layar Kasir

```
Design the Kasir (cashier) screen of POS Pintar.
Content: top bar with the outlet name "Kedai Kopi" and a shift chip "Shift pagi";
a row with a prominent Scan button and two quieter icon buttons (Ditahan, Riwayat);
a pill search field "Cari produk"; a horizontal row of category chips (Item cepat,
Semua, Makanan, Minuman) at one single height; a "Favorit" section with three product
cards (Air Mineral 600 ml Rp4.000, Ayam Geprek Rp20.000, Es Teh Manis Rp5.000); then
the product grid with 6 cards of a 3 column layout, some showing a quantity badge
"2" and one showing "Stok menipis"; a sticky bottom bar with "3 item" and the total
"Rp29.000" in large tabular type next to a full-width "Keranjang" button.

Critical detail: the three Favorit cards must be exactly the same size, three
columns fitting the width with 8 dp gaps and 16 dp outer padding, product name
reserved for two lines, price aligned on the same baseline in every card. A long name
must never push the price down, and the third card must not be cut off.

Also show the empty state of the grid (no product matches the search) with an icon,
a one line explanation and a "Hapus pencarian" action.
```

### 4.3 Layar Produk

```
Design the Produk (inventory) screen of POS Pintar.
Content: top bar "Produk" with one "+" action; one compact filter strip containing a
pill search "Cari produk atau SKU" and two pill filters (Semua kategori, Stok
menipis); a segmented control with three tabs (Aktif, Arsip, Stok); then a list of
product rows: 48 dp rounded thumbnail, name on two lines max with a small star icon
when the product is a favorite, SKU in muted 12 sp, price right aligned in tabular
type, stock on the second line right ("Stok 48") turning into an amber "Stok 3"
badge when low.

Rules: rows 72 dp high, 1 dp divider between rows instead of a card per row, the
right aligned numbers share the same x position on every row, one tap opens the
product, a long press or trailing 24 dp "more" icon opens edit/archive. Show the empty
state (no products yet) with a primary "Tambah produk" action.
```

### 4.4 Layar HPP

```
Design the Hitung HPP screen of POS Pintar (cost of goods per portion).
Content: top bar "Hitung HPP" with a help icon; a two segment control (Hitung, Bahan);
three numbered form groups: "1 Produk" (menu picker row showing "Ayam Geprek" with a
chevron, portion count stepper set to 1), "2 Bahan" (list of 3 ingredient rows with
quantity and unit: Ayam 200 g Rp9.500, Beras 150 g Rp2.000, Sambal 40 g Rp1.500,
plus an "Tambah bahan" outlined row), "3 Harga jual" (one row with the selling price
input Rp20.000 and a margin chip); and a sticky result card above the navigation bar
showing "HPP/porsi Rp13.000", "Harga jual Rp20.000", "Untung Rp7.000 (35%)" with the
profit figure in 28 sp tabular type and the margin in an amber chip. Include a quiet
note "Harga bahan berubah? Perbarui di tab Bahan".
```

### 4.5 Layar Kelola

```
Design the Kelola (more/settings) screen of POS Pintar.
Content: top bar "Kelola" with the outlet chip "Kedai Kopi" on the right; group
headers in 12 sp uppercase muted type ("Penjualan", "Keuangan", "Data & perangkat");
a two column grid of compact menu cards inside each group, each 96 dp high with a
36 dp neutral icon circle, a title of up to two lines and one muted caption line:
Cek Mutasi (QRIS & transfer), Piutang (Kasbon pelanggan), Bill Meja, Kelola Meja,
Laporan (Omzet & laba), Laporan Pajak (PPh final 0,5%), Shift & Karyawan, Supplier &
PO, Outlet (Profil & struk), Pelanggan (Member & poin), Kelola Toko, Sinkronisasi,
Paket Backup. Only the two finance entries use the green accent icon; the rest are
neutral grey.

Rules: no empty space inside a card, cards in a row are equal height, the grid must
end 16 dp above the bottom navigation bar so the last row is never hidden, and the
selected tab in the navigation is a pill behind the icon plus a label.
```

### 4.6 Layar Akun

```
Design the Akun (account) screen of POS Pintar.
Content: a profile card with a 56 dp avatar circle containing the initial "A", the
name "Aldi" in 20 sp, a small "Owner" pill, and the outlet name "Kedai Kopi" in muted
type (never the outlet id); then three sections with small muted headers and hairline
dividers: "Preferensi" (Mode Gelap with a switch on the right, Bahasa showing
"Indonesia" with a chevron), "Keamanan" (Pengaturan, Ganti PIN, Kunci layar), "Bantuan
& Dukungan" (Bantuan); and a full width outlined red "Keluar" action separated from
the last section by 24 dp.

Rules: one icon per row inside a neutral grey circle, the destructive action is the
only red element on the screen, switch rows have no chevron, rows are 56 dp, and the
screen shows a dark theme variant next to the light one.
```

---

## 5. Aturan wajib (tidak boleh dilanggar desain maupun implementasi)

1. Fitur yang sudah jalan adalah sumber kebenaran: jangan hapus tombol/menu/alur yang
   ada, jangan mengarang fitur baru. Daftar menu Kelola, tab Produk/HPP, dan aksi
   Kasir harus tetap lengkap.
2. Layar PIN wajib muat satu layar tanpa geser atau terpotong di 360x800, 360x640, dan
   huruf 1,3x, dengan layout fleksibel. Ini syarat desain, bukan izin mengubah
   perbaikan PIN dari Kiro.
3. Semua teks baru masuk ke `app/src/main/res/values/strings.xml` (satu bahasa,
   Indonesia). Tidak ada teks hardcode; `scripts/cek-string-hardcode.sh` harus lolos.
4. Target sentuh minimal 44 dp (tombol utama 48-56 dp), kontras teks minimal 4,5:1,
   `contentDescription` untuk semua ikon aksi, dan dukungan tema gelap.
5. Angka uang selalu tabular dan berformat `Rp20.000` lewat `RupiahFormatter`.
6. Jangan menambah berkas font atau library baru: ukuran APK dijaga.

---

## 6. Kriteria selesai + cara memverifikasi

Layar dianggap beres kalau semua ini benar:

- [ ] Tiga kartu Favorit sama tinggi, harga sejajar, tidak ada kartu terpotong di 360 dp
      dan 390 dp.
- [ ] Kasir: grid produk tetap rata (nama 2 baris tidak menggeser harga).
- [ ] Satu pola header dan satu gaya kolom cari di Kasir, Produk, HPP, Kelola, Akun.
- [ ] Keadaan memuat, kosong, dan galat ada di setiap layar yang memuat data.
- [ ] Kontras teks >= 4,5:1 di tema terang dan gelap.
- [ ] Tidak ada teks terpotong, tumpang tindih, atau baris grid tertutup bar navigasi.
- [ ] `Akun` menampilkan nama outlet, bukan ID.
- [ ] Layar PIN muat di 360x800, 360x640, dan huruf 1,3x.

Verifikasi render (harness yang sudah ada):

```
# render PNG ke docs/screenshot/app (butuh -PrekamScreenshot=true)
./gradlew :app:testDemoDebugUnitTest -PrekamScreenshot=true --tests '*ScreenshotTest'
```

Saat ini hanya Kelola dan Akun yang bisa direkam headless. Supaya Kasir, Produk, dan
HPP ikut bisa (perlu sebelum fase aplikasi desain):

1. Pisahkan isi layar jadi composable stateless, mis. `KatalogKasirIsi(uiState, aksi)`
   dan `ProdukIsi(uiState, aksi)`, lalu ViewModel hanya menyediakan `uiState`. Dengan
   begitu screenshot test cukup memberi data contoh tanpa database.
2. Atau sediakan `AppContainer` khusus test yang memakai Room in-memory tanpa
   SQLCipher (`Room.inMemoryDatabaseBuilder` + `FrameworkSQLiteOpenHelperFactory`),
   lalu isi data dari `DataDemo` (sudah berisi Air Mineral 600 ml, Ayam Geprek,
   Es Teh Manis).
3. Di mesin tanpa emulator, Robolectric tidak memuat `.so` SQLCipher, jadi jalan 1
   yang paling aman.
