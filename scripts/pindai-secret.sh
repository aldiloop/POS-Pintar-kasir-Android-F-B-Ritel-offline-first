#!/usr/bin/env bash
# POS Pintar — pemindaian secret di source (T21.5, R34-AC3).
# Dipakai lokal (`bash scripts/pindai-secret.sh`) dan di CI sebelum build (T23.3).
# Pola di bawah menuntut sufiks panjang (>= 8 karakter) setelah prefiks kunci, sehingga
# prefiks telanjang di kode validasi format (PembayaranViewModel) dan di teks UI
# (strings.xml: "SB-Mid-server- atau Mid-server-, Xendit diawali xnd_.") TIDAK memicu
# false-positive — yang terdeteksi hanya kunci asli yang punya nilai panjang.
# Kunci asli tetap terdeteksi: SB-Mid-server-xxxxxxxx, Mid-server-xxxxxxxx, xnd_xxxxxxxx.
set -euo pipefail

DIR="app/src/main"
POLA='SB-Mid-server-[A-Za-z0-9]{8,}|Mid-server-[A-Za-z0-9]{8,}|xnd_[A-Za-z0-9]{8,}|-----BEGIN (RSA )?PRIVATE KEY-----|AKIA[0-9A-Z]{16}|Authorization: Bearer [A-Za-z0-9._-]{20,}'

if hasil=$(grep -rnE "$POLA" "$DIR" --include='*.kt' --include='*.xml' --include='*.kts'); then
  echo "Ditemukan pola secret di source — build digagalkan:"
  echo "$hasil"
  exit 1
fi
echo "OK: tidak ada pola secret di $DIR"
