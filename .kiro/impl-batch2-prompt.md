Kamu adalah implementor POS Pintar Tahap 2. Kerjakan di ~/workspace/pos-pintar/ mengikuti .kiro/specs/pos-pintar/spec.md (44 requirements R1-R44) dan tasks.md (29 tugas, 212 sub-tugas). Bahasa kode/komentar dan UI: Bahasa Indonesia.

BACA DULU: .kiro/logs/impl-batch1-report.md — batch 1 (T1-T4) sudah selesai. Patuhi batasan yang dicatat di sana, terutama:
- RoleGuard.izinkanTanpaSesi saat ini true — T5.6 WAJIB mengubahnya ke false.
- "Mulai kosong" membuat akun Owner tanpa PIN — T5 harus meminta "Buat PIN Owner" bila hash PIN belum ada.
- Tautan "Pulihkan dari file backup" dan tombol backup masih pesan "belum tersedia" — sambungkan di T4A.10.
- Slot "Simpan Kode Pemulihan" masih teks sementara — isi di T5A.3.
- T1.12: JANGAN terapkan useLegacyPackaging — itu keputusan pemilik yang masih tertunda. Peringatan ukuran di docs/ukuran-apk-baseline.md biarkan apa adanya.
- Kiro batch 1 menambah JUnit + lint path di Gradle tanpa konfirmasi — jangan tambah dependensi/config baru tanpa mencatat alasannya di laporan.

BATCH INI: kerjakan HANYA T4A, T5, T5A. Jangan kerjakan T6 dst. Jangan ubah spec.md.

ATURAN PENTING:
- JANGAN jalankan ./gradlew assemble / build / test lokal di VM ini (RAM VM pernah gagal, Gradle disconnect). Tulis kode saja, periksa konsistensi dengan membaca file. Build APK dilakukan nanti via GitHub Actions (T23).
- Jangan hardcode API key, secret, token, keystore, URL server, password, PIN, atau kode pemulihan. Jangan klaim QRIS live.
- Jangan ubah nomor requirement di spec.md.

T4A — Backup terenkripsi .posbak, restore, pengingat backup (R38, R2, R25, R32, R33):
- T4A.1 PosbakFormat: header (magic POSBAK, versi, parameter KDF, salt, prefiks nonce) + segmen AES-256-GCM 1 MiB dengan nonce prefiks + penghitung dan AAD header + nomor segmen + penanda segmen terakhir.
- T4A.2 KDF PBKDF2WithHmacSHA256 >= 600.000 iterasi, salt 16 byte; validasi password 8-128 karakter, isian ganda harus sama.
- T4A.3 BackupExporter: alirkan semua tabel Room + hash PIN + hash kode pemulihan ke cipher tanpa file sementara tanpa enkripsi; manifest jumlah record + SHA-256 per tabel + SHA-256 payload; KECUALIKAN API key gateway, token sync, kunci DB.
- T4A.4 Simpan via SAF ACTION_CREATE_DOCUMENT, nama default pospintar-<KODE>-<YYYYMMDD-HHmm>.posbak + opsi Bagikan via share sheet; tanpa izin penyimpanan.
- T4A.5 BackupRestorer: buka via ACTION_OPEN_DOCUMENT, validasi berurutan (magic/versi -> tag tiap segmen -> SHA-256 -> versi skema), pesan tunggal "Password salah atau file rusak".
- T4A.6 Layar konfirmasi restore: ringkasan backup vs data saat ini, wajib ketik PULIHKAN, tawarkan "Buat backup data sekarang dulu" bila ada transaksi lebih baru.
- T4A.7 Restore atomik ke DB SQLCipher sementara, PRAGMA integrity_check, cocokkan jumlah/hash per tabel, lalu tukar dengan DB aktif; gagal -> DB lama utuh + file sementara dihapus. Setelah sukses: semua sesi keluar + AuditLog "restore backup".
- T4A.8 Layar Pengaturan -> Backup & Pulihkan: waktu backup terakhir, jumlah transaksi sejak itu, teks "Aplikasi tidak mengunggah backup ke cloud secara otomatis"; peringatan "File CSV tidak terenkripsi" pada ekspor CSV (pasang di T16.7 nanti — cukup siapkan teks/konstanta di sini bila perlu, jangan kerjakan T16).
- T4A.9 BackupReminderWorker periodik harian + pemeriksaan setelah checkout: ambang N hari (default 1) dan M transaksi (default 50); notifikasi tanpa data sensitif atau banner dashboard bila izin ditolak; tunda 1 hari; mematikan butuh konfirmasi.
- T4A.10 Sambungkan tautan "Pulihkan" di onboarding (T2.9) dan tombol di layar kunci hilang (T3.10).
- T4A.11 Batasi menu Backup & Pulihkan ke Owner dengan RoleGuard (aktif setelah T5.6).
- T4A.12 Test: unit test JVM untuk PosbakFormat (round-trip dataset kecil; negatif: password salah, 1 byte diubah, file dipotong, segmen ditukar, file bukan .posbak) tanpa perubahan data; skema lebih baru ditolak. Test volume 10.000 transaksi ditulis di sini bila memungkinkan, dijalankan penuh di T22.8.

T5 — Login PIN, sesi, hak akses per peran (R25, R33):
- T5.1 PinHasher sudah ada dari batch 1 — verifikasi dan pakai, jangan buat duplikat. T5.1 boleh dicentang bila memang sudah memenuhi AC.
- T5.2 Pakai ulang SecureStore dari T1.10 untuk hash PIN; tambah API simpan/baca hash per pengguna.
- T5.3 Layar login: daftar pengguna aktif + papan angka PIN 4-6 digit. Ganti layar login sementara di ui/screens/Kerangka.kt.
- T5.4 Penguncian setelah 5 kali salah (30 detik, lalu berlipat ganda).
- T5.5 SessionManager: pengguna aktif, kunci otomatis saat tidak aktif (default 5 menit) tanpa kehilangan keranjang.
- T5.6 Matriks izin (Permission enum + RoleGuard) di ViewModel/Repository dan guard navigasi sesuai tabel R25-AC2. UBAH RoleGuard.izinkanTanpaSesi menjadi false.
- T5.7 Dialog "Persetujuan PIN Manager" yang dapat dipakai ulang untuk aksi terbatas kasir.
- T5.8 Banner "Ganti PIN demo" di dashboard Owner selama PIN demo belum diganti.
- T5.9 (dari catatan batch 1) Alur "Buat PIN Owner" saat akun Owner belum punya hash PIN (kasus "Mulai kosong").

T5A — Kode pemulihan untuk reset PIN Owner (R41, R2, R25, R33):
- T5A.1 RecoveryCodeGenerator: 12 karakter Crockford Base32 dari SecureRandom, format XXXX-XXXX-XXXX; normalisasi input (huruf besar/kecil, spasi, tanda hubung, O->0, I/L->1).
- T5A.2 Simpan hanya hash PBKDF2WithHmacSHA256 (salt 16 byte, >=100.000 iterasi) per Owner di SecureStore; bersihkan buffer kode setelah layar ditutup.
- T5A.3 Layar "Simpan Kode Pemulihan" (sekali tampil, FLAG_SECURE, tombol Cetak/Bagikan, ketik ulang 4 karakter terakhir) di slot onboarding T2.9 dan saat Owner baru dibuat. Tombol Cetak memakai T9A bila sudah ada, sementara share sheet.
- T5A.4 Alur "Lupa PIN Owner?" di layar login: pilih Owner -> kode -> PIN baru dua kali (4-6 digit, tolak 1234/0000) -> konfirmasi.
- T5A.5 Penguncian 5 kali salah: 5 menit, berlipat ganda sampai 24 jam, penghitung persisten.
- T5A.6 Kode sekali pakai + buat ulang otomatis setelah dipakai; Pengaturan -> Keamanan "Buat ulang kode" dengan PIN Owner.
- T5A.7 AuditLog untuk reset PIN dan buat ulang kode tanpa isi kode; tolak penggunaan untuk akun Manager/Kasir.
- T5A.8 Unit test JVM: generator (alfabet, panjang, normalisasi), hash, penguncian, sekali pakai.

SELESAI BATCH: tulis laporan singkat di .kiro/logs/impl-batch2-report.md: file yang dibuat/diubah (path + jumlah baris), sub-tugas T4A.1-T5A.8 yang selesai, yang belum/tidak bisa dan alasannya, keputusan desain, dan apa yang harus dicek di CI build. Lalu centang checkbox sub-tugas yang selesai di tasks.md (ubah "- [ ]" menjadi "- [x]" HANYA untuk sub-tugas batch ini yang benar-benar selesai).
