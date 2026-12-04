# Baseline Ukuran APK — POS Pintar (T1.12)

Status: **perkiraan**, belum hasil ukur. APK belum dibangun di mesin ini (aturan batch: tidak menjalankan `./gradlew` di VM). Angka pasti diambil dari build rilis di GitHub Actions (T23). Tabel di bawah wajib diperbarui dengan hasil CI.

Target: APK rilis universal **< 20 MB** (R35-AC2). Ambang lapor ke pemilik proyek: **> 12 MB** untuk APK kosong + SQLCipher (T1.12).

## 1. Library native SQLCipher (angka terukur dari AAR)

Sumber: `net.zetetic:sqlcipher-android:4.6.1` (AAR dari Maven Central, diperiksa dengan `unzip -lv`, 4 Des 2026).

| ABI | `libsqlcipher.so` mentah | Terkompresi (deflate) | Masuk APK rilis? |
|---|---:|---:|---|
| arm64-v8a | 5,80 MB (5.797.528 B) | 2,45 MB | Ya |
| armeabi-v7a | 4,04 MB (4.035.640 B) | 2,04 MB | Ya |
| x86_64 | 6,37 MB (6.372.968 B) | 2,71 MB | Tidak (debug saja) |
| x86 | 5,40 MB (5.403.136 B) | 2,49 MB | Tidak (difilter) |

Total untuk 2 ABI rilis (`abiFilters` T1.9):
- **9,83 MB** bila disimpan tanpa kompresi.
- **4,48 MB** bila dikompresi.

**Catatan penting:** dengan `minSdk = 26` dan AGP 8.5, default `jniLibs.useLegacyPackaging = false`. Library native disimpan **tanpa kompresi** (page-aligned) di APK agar bisa dimuat langsung tanpa diekstrak. Ukuran file APK karena itu memakai angka 9,83 MB. Angka di spec (±2,5–3,5 MB per ABI, R35-AC2) adalah ukuran terkompresi dan hanya berlaku bila library dikompresi.

## 2. Perkiraan komponen APK rilis "kosong + SQLCipher"

"Kosong" berarti kerangka hasil T1–T4: Compose + Material 3 + Navigation, Room, DataStore, WorkManager, security-crypto, CameraX, ZXing core, setelah R8 + shrinkResources.

| Komponen | Perkiraan |
|---|---:|
| `libsqlcipher.so` 2 ABI (tanpa kompresi, default AGP) | 9,8 MB |
| DEX setelah R8: Compose UI/foundation/material3/runtime/navigation | 1,5–2,5 MB |
| DEX: material-icons-extended (setelah R8, hanya ikon terpakai) | 0,05–0,2 MB |
| DEX: Room + sqlite + SQLCipher Java + DataStore + WorkManager + Coroutines | 0,5–0,8 MB |
| DEX: security-crypto + Tink | 0,4–0,8 MB |
| DEX: CameraX + ZXing core | 0,4–0,7 MB |
| Resource, manifest, `resources.arsc` (hanya `id` + default) | 0,2–0,4 MB |
| **Total perkiraan** | **≈ 12,9–15,2 MB** |

Bila `useLegacyPackaging = true` (library native dikompresi), perkiraan total turun menjadi **≈ 7,5–9,9 MB**.

## 3. Peringatan untuk pemilik proyek

> **PERINGATAN (T1.12): perkiraan baseline APK kosong + SQLCipher ≈ 13–15 MB, di atas ambang 12 MB.**
> Penyebab utamanya library native SQLCipher yang disimpan tanpa kompresi (9,8 MB untuk 2 ABI). Batas 20 MB (R35-AC2) masih terpenuhi, tetapi sisa ruang untuk fitur T5–T22 hanya ≈ 5–7 MB.

Pilihan yang perlu diputuskan pemilik proyek. Perubahan Gradle perlu konfirmasi pemilik, jadi **belum diterapkan**:

1. **Kompres library native** di build rilis:
   ```kotlin
   android { packaging { jniLibs { useLegacyPackaging = true } } }
   ```
   - Hemat ≈ 5,3 MB pada ukuran file APK.
   - Kekurangan: saat instalasi Android mengekstrak `.so` ke penyimpanan (≈ 9,8 MB ruang tambahan di HP), dan instalasi sedikit lebih lambat.
   - Ukuran unduhan dari Play Store (AAB) tidak terlalu terpengaruh karena Play mengompres saat pengiriman.
2. **Biarkan default.** APK ≈ 13–15 MB, masih < 20 MB. Pantau ukuran di CI per tugas.
3. **APK per ABI** (`splits { abi { ... } }`), ≈ 8–10 MB per APK. Kekurangannya, distribusi di luar Play Store jadi lebih rumit, dan R35-AC2 mengukur APK universal.

Rekomendasi: pilihan 1 bila APK disebar langsung (WhatsApp/website) ke HP dengan kuota data terbatas, pilihan 2 bila distribusi lewat Play Store (AAB).

## 4. Yang harus dicatat CI (T23)

Isi tabel ini dari artefak `app-release-unsigned.apk`:

| Build | Tanggal | Commit | Ukuran APK | `lib/` di APK | `classes*.dex` | Catatan |
|---|---|---|---:|---:|---:|---|
| Rilis kosong + SQLCipher (T1–T4) | – | – | – | – | – | belum diukur |

Perintah yang disarankan di CI:
```bash
ls -l app/build/outputs/apk/release/*.apk
unzip -lv app/build/outputs/apk/release/*.apk | grep -E 'lib/|classes.*\.dex'
```
