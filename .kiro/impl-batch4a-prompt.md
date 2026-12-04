Kamu adalah implementor POS Pintar Tahap 2. Kerjakan di ~/workspace/pos-pintar/ mengikuti .kiro/specs/pos-pintar/spec.md dan tasks.md. Bahasa kode/komentar dan UI: Bahasa Indonesia.

BATCH INI: kerjakan HANYA T10 (R10). Jangan kerjakan tugas lain. Jangan ubah spec.md.

ATURAN: JANGAN jalankan ./gradlew assemble / build / test lokal di VM ini. Tulis kode saja. Jangan hardcode secret/token/URL. Jangan ubah nomor requirement.

T10 — Kasir offline dan antrean sync WorkManager (R10):
- T10.1 Penulisan SyncQueue + syncStatus = PENDING di semua repository yang mengubah data transaksional (Order, Payment, StockMovement, dll. — pakai pola yang sudah ada di CheckoutUseCase).
- T10.2 Antarmuka SyncApi, implementasi NoOpSyncApi (rilis) dan FakeSyncApi (test).
- T10.3 SyncWorker unik: periodik 15 menit + one-time setelah checkout, constraint CONNECTED, backoff eksponensial.
- T10.4 Penanganan hasil: sukses -> SYNCED + hapus antrean; gagal -> percobaan++ + pesan error tanpa data sensitif.
- T10.5 Indikator online/offline di app bar (ConnectivityManager callback) dan info pending/sync terakhir di Pengaturan.
- Unit test JVM secukupnya untuk SyncWorker dengan FakeSyncApi (PENDING -> SYNCED; NoOp record tetap PENDING).

SELESAI: tulis laporan singkat di .kiro/logs/impl-batch4a-report.md (file dibuat/diubah + sub-tugas selesai + yang belum + catatan CI). Lalu centang checkbox T10.1-T10.5 di tasks.md (ubah "- [ ]" menjadi "- [x]" hanya untuk yang benar-benar selesai). Verifikasi baca-saja maksimal satu putaran singkat.
