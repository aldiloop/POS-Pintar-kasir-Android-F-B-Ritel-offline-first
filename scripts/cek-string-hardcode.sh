#!/usr/bin/env bash
# POS Pintar — cek teks UI hardcode di kode Compose (T2.5, R3-AC1).
# Semua teks UI wajib dari strings.xml lewat stringResource(...). Skrip ini gagal (exit 1) bila
# menemukan literal string langsung pada parameter teks Compose di folder ui/.
# Pemakaian: scripts/cek-string-hardcode.sh   (dijalankan dari root repo; dipasang di CI pada T23)
set -euo pipefail

DIR="app/src/main/java/com/pospintar/app/ui"
POLA='(Text\(\s*"|\b(text|label|title|contentDescription|placeholder|judul|pesan|keterangan|teksTombol)\s*=\s*"[^"]*[A-Za-z])'

if hasil=$(grep -rnE "$POLA" "$DIR" --include=*.kt); then
  echo "Ditemukan teks UI hardcode (pakai stringResource dari strings.xml):"
  echo "$hasil"
  exit 1
fi
echo "OK: tidak ada teks UI hardcode di $DIR"
