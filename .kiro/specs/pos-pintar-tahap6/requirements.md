# Requirements — POS Pintar Tahap 6 (R51–R63)

## Pengantar

Spec ini melanjutkan `.kiro/specs/pos-pintar/spec.md` (R1–R50). Isinya dari review screenshot aplikasi yang dicocokkan dengan kode di branch **`tahap5-adaptif`** (commit `6006cb8`, Room v12). Screenshot cocok dengan branch ini, bukan `main`.

Fitur yang **sudah ada** dan **tidak** dibuat ulang:
- Void dan retur/tukar dengan PIN (R9, R48-AC4).
- Shift dengan modal awal, kas masuk/keluar, dan Tutup Kasir dengan selisih (R26, R47-AC4).
- Hak akses per peran dan dialog PIN Manager (R25).
- Kunci layar manual dan otomatis.
- Stock opname (R47-AC3).
- Konversi satuan bahan baku dan HPP otomatis dari resep (R1–R6 migrasi bahan).
- Laporan produk terlaris (R24).
- Opsi "izinkan stok minus".

Prioritas: **P0** = bug atau angka uang yang salah, **P1** = fitur operasional baru, **P2** = UI/UX.

## Glosarium

- **Produk tanpa stok**: produk dengan `lacakStok = false`. Ini cara yang sudah ada untuk jasa seperti potong rambut.
- **Jenis order**: kanal penjualan, misalnya Makan di tempat, Bungkus, Ojek online, Jasa.
- **Pelayan**: karyawan (`users`) yang mengerjakan satu baris item. Ia bisa berbeda dari kasir yang menerima uang.
- **Komisi**: bagian nilai penjualan untuk pelayan, dicatat sebagai ledger (buku catatan yang hanya ditambah, tidak pernah diubah).
- **Stok terbuang**: barang rusak, basi, atau kedaluwarsa yang dikeluarkan dari stok tanpa terjual.

---

## R51 (P0) — Bug tampilan dan stok

1. WHEN produk `lacakStok = false` tampil di daftar Produk THEN baris stok SHALL tidak tampil. Sebagai gantinya tampil label "Tanpa stok".
2. WHEN produk `lacakStok = true` berstok ≤ 0 dan "izinkan stok minus" mati THEN kartu produk di Kasir SHALL tampil "Habis", tidak bisa diketuk, dan diumumkan sebagai nonaktif ke pembaca layar. Pengecekan stok di `KeranjangUseCase`/`CheckoutUseCase` SHALL tetap berjalan seperti sekarang.
3. Judul lembar Kelola dan Akun (`AdaptiveSheetOrDialog`) SHALL selalu terlihat utuh di atas isi yang bisa digulir.
4. Menu "Shift & Karyawan" dan "Pelanggan" SHALL memakai ikon yang jelas berbeda.
5. Tombol "Simpan ke produk" di HPP SHALL nonaktif selama penyimpanan berjalan, supaya tidak tersimpan dua kali.
6. Laporan "8. Ringkasan" tampil dua kali SHALL dicek ulang di perangkat. Di kode hanya ada satu (`HitungHppScreen.kt`, `hpp_s8`), jadi kemungkinan screenshot-nya hasil sambungan. Kode diubah hanya bila masalahnya bisa diulang.

## R52 (P0) — Laba kotor dan produk terlaris setelah retur

1. `totalHpp` SHALL menghitung HPP dari qty bersih, yaitu `qty − qtyRetur`. Sekarang query ini memakai `qty` penuh, sehingga laba kotor terlalu kecil setelah ada retur.
2. Laporan terlaris (qty dan omzet) SHALL memakai qty bersih setelah retur.
3. Satuan qty SHALL konsisten dengan query yang sudah ada: qty dikali `faktorSatuan` untuk jumlah barang, dan `hargaSnapshot`/`hppSnapshot` per baris dihitung seperti sekarang.
4. Perubahan ini SHALL tidak mengubah angka omzet yang sudah benar.

## R53 (P0) — Jejak kas masuk/keluar dan penampil audit

1. WHEN kas masuk atau kas keluar dicatat di shift THEN sistem SHALL menulis AuditLog `KAS_MASUK`/`KAS_KELUAR` berisi nominal dan alasan, dalam transaksi database yang sama.
2. WHEN Kasir mencatat kas keluar di atas batas (default Rp100.000, bisa diatur Pemilik) THEN sistem SHALL meminta PIN Manager/Pemilik. Pengecekan izin SHALL ada di repository (`ShiftRepository.catatKas`), bukan hanya di UI.
3. Pemilik SHALL bisa membuka layar "Jejak Aktivitas" (hanya baca) yang menampilkan AuditLog dengan filter tanggal dan jenis aksi, menampilkan nama pelaku dan penyetuju.
4. Layar ini SHALL tidak menampilkan PIN, hash, token, atau nomor HP pelanggan.

## R54 (P1) — Jenis order dan harga per kanal

1. Pemilik/Manager SHALL bisa mengatur jenis order per outlet: nama, urutan, aktif/nonaktif, dan penyesuaian harga (`TIDAK_ADA`, `PERSEN`, `NOMINAL`) dengan pembulatan naik opsional ke kelipatan Rp100/Rp500/Rp1.000.
2. Pemilik/Manager SHALL bisa memberi harga khusus per produk per jenis order. Harga khusus menggantikan penyesuaian umum.
3. Kasir SHALL memilih jenis order di keranjang. Order baru memakai jenis order default outlet. Order meja memakai jenis order yang ditandai "untuk meja".
4. WHEN jenis order diganti pada order `OPEN` THEN `hargaSnapshot` semua item SHALL dihitung ulang dalam satu transaksi database. Order yang sudah `PAID` SHALL tidak berubah.
5. Harga grosir bertingkat (R47-AC2) SHALL hanya berlaku pada jenis order tanpa penyesuaian harga.
6. Order SHALL menyimpan `jenisOrderId` dan `jenisOrderNama` (snapshot). Struk SHALL mencetak nama jenis order.
7. Laporan SHALL menampilkan omzet dan jumlah transaksi per jenis order.
8. Outlet tanpa jenis order SHALL berjalan persis seperti sekarang.
9. Data jenis order SHALL ikut sync (R43) dan backup.

## R55 (P1) — "Dilayani oleh" dan komisi

1. Setiap item di keranjang (termasuk bill meja) SHALL bisa diberi pelayan dari karyawan aktif di outlet. Pelayan terakhir yang dipilih SHALL dipakai sebagai default item berikutnya selama sesi.
2. Pemilik SHALL bisa mengatur aturan komisi `PERSEN` (basis poin, 1% = 100) atau `NOMINAL` per unit, untuk produk, kategori, atau default outlet. Aturan yang paling spesifik dipakai: produk, lalu kategori, lalu default.
3. Dasar komisi SHALL nilai baris setelah diskon item dan setelah bagian potongan order (proporsi seperti retur), **sebelum** service charge dan pajak. Hasil dibulatkan ke bawah ke Rupiah.
4. WHEN order lunas THEN komisi SHALL dicatat sebagai baris ledger `EARN` dalam transaksi yang sama dengan `tandaiLunas`.
5. WHEN order di-void THEN semua komisinya SHALL dibalik (`REVERSAL`). WHEN item diretur THEN komisi SHALL dibalik sebanding qty yang diretur. Tukar barang SHALL tidak mengubah komisi.
6. Laporan komisi SHALL menampilkan total bersih per pelayan per periode, dan bisa diekspor CSV.
7. Item tanpa pelayan atau tanpa aturan komisi SHALL tidak menghasilkan baris komisi.

## R56 (P2) — Stok terbuang

1. Pengguna dengan `KELOLA_INVENTORI` SHALL bisa mencatat stok terbuang: produk, qty > 0, alasan (Rusak / Basi / Kedaluwarsa / Lainnya + catatan).
2. Penyimpanan SHALL membuat mutasi `ADJUSTMENT` −qty bertanda kategori `TERBUANG` dengan HPP saat itu, plus AuditLog `STOK_TERBUANG`, dalam satu transaksi database.
3. Laporan SHALL menampilkan nilai stok terbuang per periode, yaitu Σ qty × HPP snapshot.
4. Enum `JenisMutasiStok` SHALL tidak ditambah nilai baru, supaya perangkat versi lama yang menerima sync tidak crash.
5. Stok terbuang untuk bahan baku di luar cakupan, karena bahan baku belum punya ledger mutasi.

## R57 (P2) — UI layar Kasir

1. Ikon Scan, Ditahan, dan Riwayat SHALL punya label teks pendek di bawah ikon. Target sentuh tetap ≥ 48 dp.
2. Kartu produk SHALL menampilkan badge jumlah produk itu di keranjang.
3. Chip "+ Item Cepat" SHALL terlihat berbeda dari chip filter kategori (gaya tombol aksi, bukan filter).

## R58 (P2) — UI layar Produk

1. Layar Produk yang dibuka dari tab bawah atau rail SHALL tidak punya tombol kembali.
2. "Tambah Produk" SHALL berupa FAB "+" di kanan bawah.
3. Daftar produk SHALL punya pencarian nama/SKU/barcode dan filter kategori.
4. Baris produk SHALL menampilkan margin (%) bila HPP > 0, dihitung dari `hargaJual` dan `hpp`.

## R59 (P2) — HPP lebih mudah dan selalu terkini

1. Jumlah produksi SHALL diisi lewat satu kontrol: tombol − / + dengan angka yang bisa diketik. Chip cepat dihapus.
2. Pilihan margin dan markup SHALL disertai penjelasan satu kalimat dengan contoh angka dari input pengguna sendiri.
3. WHEN harga bahan baku diubah manual (`simpanBahan`) THEN HPP semua produk yang memakai bahan itu SHALL dihitung ulang, seperti yang sudah terjadi saat pembelian bahan.
4. Setelah HPP dihitung ulang, aplikasi SHALL menampilkan jumlah produk yang diperbarui. Harga jual SHALL tidak pernah berubah otomatis.

## R60 (P2) — Menu Kelola dikelompokkan

1. Menu Kelola SHALL punya judul kelompok: **Penjualan** (Laporan, Laporan Pajak, Cek mutasi, Piutang, Pelanggan, Promo & Voucher), **Meja** (mode F&B), **Stok** (Supplier & PO), **Toko & Karyawan** (Shift & Karyawan, Outlet, Jejak Aktivitas), dan **Aplikasi** (Sinkronisasi, Backup & Pulihkan, Pengaturan).
2. Aturan izin per menu yang sudah ada SHALL tetap berlaku. Kelompok yang semua menunya tersembunyi SHALL tidak ditampilkan.
3. Menu baru dari R62 (Hutang Supplier, kelompok Stok) dan R63 (Absensi, kelompok Toko & Karyawan) SHALL masuk ke kelompok yang sesuai.

## R61 (P1) — Diskon manual per item dan per transaksi

**User story:** Sebagai kasir, saya ingin bisa memberi potongan harga, tapi potongan besar harus disetujui Manager agar tidak disalahgunakan.

1. Kasir SHALL bisa memberi diskon pada satu baris item dan/atau pada seluruh transaksi, dalam bentuk persen atau Rupiah.
2. Diskon item SHALL disimpan di kolom `order_items.diskonItem` yang sudah ada. Diskon persen SHALL dihitung ulang otomatis bila qty atau harga baris berubah.
3. Diskon transaksi SHALL dihitung sebagai langkah potongan baru, **setelah voucher dan sebelum poin**. Urutan lengkapnya: B1G1 → member → voucher → diskon manual → poin → service → pajak → pembulatan.
4. Diskon SHALL tidak membuat nilai baris atau total menjadi negatif.
5. WHEN Kasir memberi diskon yang efektifnya di atas batas (default **10%** dari nilai yang didiskon, bisa diatur Pemilik) THEN sistem SHALL meminta PIN Manager/Pemilik. Owner dan Manager tidak dibatasi.
6. Batas SHALL dicek di UseCase (bukan hanya di UI), memakai nilai efektif dalam Rupiah. Kasir tidak bisa lolos dengan memecah diskon ke beberapa baris, karena batas juga berlaku untuk total diskon manual satu transaksi.
7. Setiap diskon manual SHALL dicatat di AuditLog `DISKON_MANUAL` (nilai, item/transaksi, pelaku, penyetuju, alasan opsional).
8. Struk SHALL menampilkan "Diskon" per baris dan "Diskon transaksi" bila nilainya > 0.
9. Laporan SHALL menampilkan total diskon manual per periode dan per kasir.
10. Retur SHALL tetap memakai rumus proporsi yang sudah ada, sehingga uang yang dikembalikan sudah memperhitungkan diskon.

## R62 (P1) — Hutang ke supplier

**User story:** Sebagai pemilik, saya ingin tahu berapa yang masih harus dibayar ke supplier dan kapan jatuh temponya.

1. Saat menerima barang PO tanpa langsung membayar, pengguna SHALL bisa mengisi jatuh tempo (7/14/30 hari, tanggal tertentu, atau tanpa).
2. Sisa hutang PO SHALL = `total` PO − Σ pembayaran PO. PO lama yang sudah punya `dibayarPada` SHALL dianggap lunas.
3. Pengguna dengan `KELOLA_INVENTORI` SHALL bisa mencatat pembayaran sebagian atau penuh (1..sisa) dengan catatan cara bayar (tunai/transfer). Setiap pembayaran SHALL membuat kas keluar "Bayar PO …" seperti yang sudah dilakukan sekarang, supaya Laporan arus kas tetap benar.
4. WHEN sisa hutang menjadi 0 THEN `purchase_orders.dibayarPada` SHALL terisi.
5. Menu "Hutang Supplier" SHALL menampilkan total hutang, daftar per supplier yang diurutkan berdasarkan jatuh tempo, tanda "lewat tempo", dan riwayat pembayaran.
6. Pembayaran SHALL dicatat di AuditLog `BAYAR_HUTANG_SUPPLIER`.
7. Pembayaran SHALL tidak tercatat di laci shift kasir. Ini sama dengan perilaku pembayaran PO sekarang (`shiftId = null`).

## R63 (P2) — Absensi sederhana

**User story:** Sebagai pemilik, saya ingin tahu jam masuk dan pulang karyawan, tanpa alat tambahan.

1. Karyawan SHALL bisa absen masuk dan pulang dengan PIN miliknya sendiri. Pengecekan PIN memakai `LayananPin` yang sudah ada, termasuk penguncian setelah salah berulang kali.
2. Setiap karyawan SHALL hanya punya satu absensi terbuka per outlet. Absen pulang SHALL menutup absensi itu.
3. Owner/Manager SHALL bisa mengoreksi jam masuk/pulang dengan alasan wajib. Koreksi SHALL dicatat di AuditLog `KOREKSI_ABSENSI` (nilai lama → baru), dan data asli tidak dihapus.
4. Laporan absensi SHALL menampilkan per karyawan per periode: jumlah hari hadir, total jam kerja, dan absensi yang belum ditutup.
5. Absensi SHALL tidak memakai lokasi GPS, kamera, atau izin baru (sesuai R32).
6. Batasan yang ditulis di layar: jam diambil dari jam HP. Kalau jam HP diubah, jam absensi ikut salah.
7. Absensi SHALL terpisah dari shift. Shift adalah laci uang, absensi adalah kehadiran. WHEN kasir membuka shift dan belum absen masuk THEN aplikasi SHALL menawarkan absen masuk sekaligus.
8. Data absensi SHALL ikut sync dan backup.

---

## Di luar cakupan

- Perubahan pembayaran (QRIS, gateway, metode baru). Ini butuh persetujuan Pemilik.
- Integrasi API GoFood/GrabFood. Jenis order hanya mencatat kanal dan harganya.
- Reservasi/antrian dan order online.
- Ledger mutasi bahan baku.
- Temuan terpisah: `SyncWorker.tandaiSynced` tidak punya cabang untuk suppliers, purchase_orders, shifts, expenses, promos, vouchers. Akibatnya data itu tetap berstatus PENDING di HP walau server sudah menerima. Perlu diperbaiki di tugas terpisah.

## Keputusan bisnis yang perlu dikonfirmasi Pemilik

Sampai dijawab, nilai usulan dipakai sebagai default yang bisa diubah di Pengaturan:

| # | Pertanyaan | Usulan default |
|---|---|---|
| Q1 | Batas kas keluar yang butuh PIN Manager | Rp100.000 |
| Q2 | Jenis order bawaan untuk outlet baru | Tidak ada (Pemilik membuat sendiri) |
| Q3 | Dasar komisi | Setelah diskon, sebelum service & pajak |
| Q4 | Komisi saat retur | Dibalik sebanding qty retur |
| Q5 | Harga grosir di jenis order berpenyesuaian (mis. ojol) | Tidak berlaku |
| Q6 | Siapa yang boleh mengatur komisi | Hanya Pemilik |
| Q7 | Batas diskon kasir tanpa PIN Manager | **10%** (disetujui Pemilik 2026-12-10, bisa diubah di Pengaturan) |
| Q8 | Apakah Manager juga dibatasi diskonnya | Tidak dibatasi |
| Q9 | Siapa yang boleh mengoreksi absensi | Owner dan Manager |
