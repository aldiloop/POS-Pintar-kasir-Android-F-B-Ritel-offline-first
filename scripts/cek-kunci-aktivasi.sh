#!/usr/bin/env bash
# POS Pintar - cek apakah kunci PUBLIK aktivasi sudah diisi (Keputusan Owner 2).
# Dipakai lokal (`bash scripts/cek-kunci-aktivasi.sh`) dan di CI sebelum build rilis.
# Membaca baris pertama yang tidak kosong dan tidak diawali '#' di app/kunci-aktivasi-publik.txt.
# - Di GitHub Actions menulis `ada=true|false` ke GITHUB_OUTPUT. Bila false, APK prod rilis
#   dilewati (tidak dibuat) dan muncul peringatan, tetapi CI tetap hijau.
# - Selalu keluar dengan kode 0. Keabsahan isi kunci diperiksa Gradle (app/build.gradle.kts).
set -euo pipefail

FILE="app/kunci-aktivasi-publik.txt"
NILAI=""
if [ -f "$FILE" ]; then
  while IFS= read -r baris || [ -n "$baris" ]; do
    # Buang spasi di awal/akhir (termasuk \r dari Windows).
    baris="$(printf '%s' "$baris" | tr -d '\r' | sed -e 's/^[[:space:]]*//' -e 's/[[:space:]]*$//')"
    if [ -n "$baris" ] && [ "${baris:0:1}" != "#" ]; then
      NILAI="$baris"
      break
    fi
  done < "$FILE"
fi

if [ -n "$NILAI" ] && [ "$NILAI" != "BELUM_DIISI" ]; then
  ADA=true
  echo "OK: kunci publik aktivasi sudah diisi di $FILE. APK prod rilis akan dibuat."
else
  ADA=false
  PESAN="Kunci publik aktivasi belum diisi di $FILE (masih BELUM_DIISI). APK prod rilis TIDAK dibuat. Jalankan: java tools/aktivasi/BuatKodeAktivasi.java buat-kunci, lalu tempel kunci publiknya ke $FILE dan commit."
  echo "PERHATIAN: $PESAN"
  # Baris ini tampil sebagai peringatan kuning di halaman GitHub Actions.
  echo "::warning title=Kunci aktivasi belum diisi::$PESAN"
  if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
    {
      echo "## Kunci aktivasi belum diisi"
      echo ""
      echo "$PESAN"
      echo ""
      echo "APK demo dan APK debug tetap dibuat. Lihat README bagian \"Kode aktivasi\"."
    } >> "$GITHUB_STEP_SUMMARY"
  fi
fi

if [ -n "${GITHUB_OUTPUT:-}" ]; then
  echo "ada=$ADA" >> "$GITHUB_OUTPUT"
fi
exit 0
