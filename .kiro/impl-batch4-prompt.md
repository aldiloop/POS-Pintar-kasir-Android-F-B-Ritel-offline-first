Kamu adalah implementor POS Pintar Tahap 2. Kerjakan di ~/workspace/pos-pintar/ mengikuti .kiro/specs/pos-pintar/spec.md (44 requirements R1-R44) dan tasks.md (29 tugas, 212 sub-tugas). Bahasa kode/komentar dan UI: Bahasa Indonesia.

BACA DULU: .kiro/logs/impl-batch1-report.md, impl-batch2-report.md, impl-batch3-report.md — T1-T9A sudah selesai (91 checkbox tercentang), kecuali T9A.8 (test golden byte struk, belum dibuat). Patuhi batasan yang dicatat di sana, terutama:
- RoleGuard.izinkanTanpaSesi = false (jangan diubah lagi).
- SyncQueue saat ini ditulis sebagai PENDING oleh repository tetapi belum ada yang mengisinya secara sistematis (T10.1) — itu bagian batch ini.
- Guard shift checkout (T9.7) disiapkan dengan flag GuardShift.AKTIF; data shift baru ada di T17 — jangan buat modul shift di batch ini.
- HttpClient internal (T10A.1) dipakai ulang oleh T13A nanti — buat di paket `net`, murni dan tanpa log header/body.

BATCH INI: kerjakan HANYA T10, T10A, T11, T12. Jangan kerjakan T13 dst. Jangan ubah spec.md.

ATURAN PENTING:
- JANGAN jalankan ./gradlew assemble / build / test lokal di VM ini (RAM VM pernah gagal, Gradle disconnect). Tulis kode saja, periksa konsistensi dengan membaca file. Build APK dilakukan nanti via GitHub Actions (T23).
- Jangan hardcode API key, secret, token, keystore, URL server, password, PIN. Jangan klaim QRIS live. URL backend sync HANYA dari Pengaturan Owner (input pengguna), tidak pernah di-hardcode.
- Jangan ubah nomor requirement di spec.md.
- PENTING — alur kerja: setelah semua kode selesai, LANGSUNG tulis laporan dan centang checkbox tasks.md. Verifikasi baca-saja maksimal SATU putaran singkat, jangan berputar-putar review berulang dan jangan web search kecuali benar-benar perlu. Dua run sebelumnya mati karena restart runtime saat fase review berlarut-larut.

T10 — Kasir offline dan antrean sync WorkManager (R10):
- T10.1 Penulisan SyncQueue + syncStatus = PENDING di semua repository yang mengubah data transaksional.
- T10.2 Antarmuka SyncApi, implementasi NoOpSyncApi (rilis) dan FakeSyncApi (test).
- T10.3 SyncWorker unik: periodik 15 menit + one-time setelah checkout, constraint CONNECTED, backoff eksponensial.
- T10.4 Penanganan hasil: sukses -> SYNCED + hapus antrean; gagal -> percobaan++ + pesan error tanpa data sensitif.
- T10.5 Indikator online/offline di app bar (ConnectivityManager callback) dan info pending/sync terakhir di Pengaturan.

T10A — Sinkronisasi REST v1 dan pengaturan backend (R43, R44, R10, R9, R33, R34):
- T10A.1 HttpClient internal di paket `net` (HttpURLConnection, HTTPS saja, timeout, JSON org.json, tanpa log header/body); dipakai ulang oleh T13A.
- T10A.2 RestSyncApi: GET /v1/health, POST /v1/sync/push (batch 200), GET /v1/sync/pull (cursor, limit 500) dengan header Authorization: Bearer dan X-Device-Id.
- T10A.3 Pemilih implementasi SyncApi: RestSyncApi bila URL + token ada, selain itu NoOpSyncApi.
- T10A.4 Alur SyncWorker: push lalu pull per outlet; penanganan accepted/rejected, 401/403 berhenti dengan status "Token ditolak server", 5xx/timeout backoff.
- T10A.5 Penerapan pull dalam withTransaction per batch tanpa membuat entri SyncQueue; simpan SyncCursor setelah batch tersimpan.
- T10A.6 ConflictResolver LWW (updatedAt, tie-break outletId lalu deviceId), isolasi outlet, tombstone deletedAt.
- T10A.7 Data append-only disisipkan saja; hitung ulang stok, saldo poin (PointLedger), dan kuota voucher terpakai setelah pull.
- T10A.8 Filter cakupan data: master + transaksi final; bill OPEN/HELD dan status meja tidak dikirim; hash PIN dan hash kode pemulihan tidak pernah masuk payload; akun karyawan baru di perangkat lain butuh PIN diatur Owner.
- T10A.9 deviceId UUID + kode perangkat 2 karakter; sisipkan ke nomor struk saat sync aktif.
- T10A.10 Layar Pengaturan -> Sinkronisasi (Owner): URL https:// wajib, token tersamar di SecureStore (4 karakter terakhir), kode perangkat, "Tes Koneksi" + selisih jam, aktifkan hanya setelah tes sukses, push awal dengan progres, hapus konfigurasi -> kembali ke NoOp tanpa hapus data.
- T10A.11 Status jujur: teks "Sinkronisasi antar perangkat belum aktif…" + tombol "Buat Backup" (T4A) saat belum dikonfigurasi; status, waktu sync per outlet, pending, ditolak, "Sinkronkan Sekarang" saat aktif; peringatan jam HP > 5 menit.
- T10A.12 Network security config cleartextTrafficPermitted="false" di rilis; token/URL tidak pernah di log atau pesan error.
- T10A.13 FakeSyncServer in-memory untuk test (bukan untuk rilis).
- Juga unit test JVM secukupnya: ConflictResolver (3 kasus konflik LWW, tombstone, idempotensi), SyncWorker dengan FakeSyncApi/FakeSyncServer (PENDING -> SYNCED, 401, 500 + backoff, isolasi outlet).

T11 — Meja F&B, bill per meja, dan ronde (R11, R12, R4):
- T11.1 CRUD meja (Owner/Manager) dengan validasi nomor unik dan larangan hapus meja terisi.
- T11.2 Grid kartu meja: status Kosong/Terisi, total berjalan, durasi.
- T11.3 Buka bill di meja kosong / buka bill berjalan di meja terisi.
- T11.4 Tambah ronde, pengelompokan item per ronde, "Simpan Ronde".
- T11.5 Pengurangan item ronde terkirim memerlukan PIN Manager + log audit (pakai DialogPersetujuanManager yang sudah ada).
- T11.6 Pindah bill ke meja lain; mode "Bawa Pulang" tanpa meja.
- T11.7 Checkout bill meja memakai CheckoutUseCase dan mengosongkan meja.

T12 — Merge bill dan split bill (R13, R14):
- T12.1 MergeBillUseCase atomik: pindahkan item, bill asal MERGED + referensi, meja asal Kosong.
- T12.2 Split per item (termasuk sebagian qty) menjadi sub-bill yang dibayar terpisah.
- T12.3 Split bagi rata N orang (2-20) dengan sisa pembulatan di bagian pertama.
- T12.4 Meja kosong hanya setelah semua bagian lunas; laporan menghitung satu penjualan dengan banyak pembayaran.
- Juga unit test JVM: jumlah semua bagian split = total persis untuk berbagai N dan total ganjil; merge 3 bill menghasilkan total yang benar.

SELESAI BATCH: tulis laporan singkat di .kiro/logs/impl-batch4-report.md: file yang dibuat/diubah (path + jumlah baris), sub-tugas T10.1-T12.4 yang selesai, yang belum/tidak bisa dan alasannya, keputusan desain, dan apa yang harus dicek di CI build. Lalu centang checkbox sub-tugas yang selesai di tasks.md (ubah "- [ ]" menjadi "- [x]" HANYA untuk sub-tugas batch ini yang benar-benar selesai).
