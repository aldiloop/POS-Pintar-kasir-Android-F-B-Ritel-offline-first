# Baseline ukuran APK (T1.12) — CARA UKUR, BELUM DIUKUR

> Dokumen ini ditulis Batch 7 sebagai panduan pengukuran. **Belum ada APK yang
> dikompilasi di VM ini (tanpa JDK/Gradle), jadi angka baseline belum ada.**
> Isi angka setelah run GitHub Actions pertama yang hijau, lalu centang T1.12.

## Anggaran (R35)

- APK rilis **< 20 MB** (naik dari < 15 MB pada Rev. 1 karena SQLCipher).
- Bila baseline **> 12 MB**, laporkan ke pemilik proyek sebelum lanjut (T1.12).

## Cara ukur

1. Ambil artifact `apk-release` dari run GitHub Actions yang hijau
   (workflow `.github/workflows/android.yml`).
2. Ukuran file: `ls -l app-release.apk` (byte) dan `du -h`.
3. Per ABI, ukuran `libsqlcipher.so`:
   `unzip -l app-release.apk | grep libsqlcipher` — workflow sudah melaporkan
   ini otomatis; bila ≥ 3,5 MB per ABI, pertimbangkan split ABI.
4. Periksa isi APK: `apkanalyzer apk summary app-release.apk` atau
   `unzip -l` — komponen terbesar biasanya: `lib/` (SQLCipher ±2,5–3,5 MB/ABI),
   `classes*.dex`, `res/`, `assets/`.
5. Catat di sini: ukuran total, ukuran per ABI, dan 5 file terbesar.

## Hasil pengukuran

| Tanggal | Run CI | APK rilis | libsqlcipher arm64-v8a | libsqlcipher armeabi-v7a | Keterangan |
|---------|--------|-----------|------------------------|--------------------------|------------|
| — | — | — | — | — | belum diukur |

## Smoke test perangkat (T24.1–T24.3) — CHECKLIST, BELUM DITES

Jalankan di HP Aldi (OPPO Reno5) setelah APK rilis pertama keluar dari CI.
Jangan centang T24 sebelum checklist ini dijalankan di perangkat sungguhan.

### T24.1 — Pasang + onboarding

- [ ] APK rilis dipasang dari artifact CI di perangkat bersih (uninstall dulu bila ada).
- [ ] Onboarding selesai tanpa error; data demo terisi.
- [ ] Login Owner PIN 1234 berhasil; login Kasir PIN 0000 berhasil.
- [ ] PIN demo Owner diganti (banner "Ganti PIN demo" hilang setelah diganti).

### T24.2 — Data demo

- [ ] 12 produk ritel tampil di katalog; 8 menu F&B tampil.
- [ ] 4 meja tampil di grid F&B; mode Ritel/F&B bisa diganti.
- [ ] 1 outlet aktif; transaksi kasir → bayar tunai → struk tampil.
- [ ] Stok berkurang setelah penjualan; laporan hari ini menampilkan omzet.

### T24.3 — Ukuran + hasil

- [ ] Ukuran APK final dicatat di tabel di atas (T1.12 ikut terisi).
- [ ] Cold start < 3 detik di Reno5 (perkiraan; catat angka sebenarnya).
- [ ] Tidak ada crash saat: scan barcode kamera, mode pesawat lalu online lagi,
      kill proses lalu buka lagi (keranjang tersimpan), font besar di Pengaturan HP.
- [ ] Backup `.posbak` dibuat dan dipulihkan di HP yang sama (ketik `PULIHKAN`).
