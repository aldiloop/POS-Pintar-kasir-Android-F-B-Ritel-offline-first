#!/usr/bin/env bash
# POS Pintar — pemindaian secret di source (T21.5, R34-AC3).
# Dipakai lokal (`bash scripts/pindai-secret.sh`) dan di CI sebelum build (T23.3).
# Pola di bawah menuntut sufiks panjang (>= 8 karakter) setelah prefiks kunci, sehingga
# prefiks telanjang di kode validasi format (PembayaranViewModel) dan di teks UI
# (strings.xml: "SB-Mid-server- atau Mid-server-, Xendit diawali xnd_.") TIDAK memicu
# false-positive — yang terdeteksi hanya kunci asli yang punya nilai panjang.
# Kunci asli tetap terdeteksi: SB-Mid-server-xxxxxxxx, Mid-server-xxxxxxxx, xnd_xxxxxxxx.
set -euo pipefail

# Keputusan Owner 2: ikut pindai app/src (termasuk test) dan tools/ (generator kunci aktivasi),
# supaya kunci privat PEM (PKCS#8 / EC / RSA / terenkripsi) yang tidak sengaja masuk terdeteksi.
DIR="app/src tools"
POLA='SB-Mid-server-[A-Za-z0-9]{8,}|Mid-server-[A-Za-z0-9]{8,}|xnd_[A-Za-z0-9]{8,}|-----BEGIN (RSA |EC |ENCRYPTED )?PRIVATE KEY-----|AKIA[0-9A-Z]{16}|Authorization: Bearer [A-Za-z0-9._-]{20,}'

# shellcheck disable=SC2086 # DIR sengaja dipecah menjadi beberapa folder
if hasil=$(grep -rnE "$POLA" $DIR --include='*.kt' --include='*.xml' --include='*.kts' --include='*.java' --include='*.txt' --include='*.pem'); then
  echo "Ditemukan pola secret di source — build digagalkan:"
  echo "$hasil"
  exit 1
fi

# Tindak lanjut review Keputusan Owner 2: kunci privat PEM dicari di SELURUH folder repo
# (semua file teks, termasuk root tempat `buat-kunci` menaruh kunci-privat-aktivasi.pem),
# karena unggah lewat GitHub web tidak dilindungi .gitignore. Folder hasil build dilewati.
POLA_PEM='-----BEGIN (RSA |EC |DSA |OPENSSH |ENCRYPTED )?PRIVATE KEY-----'
status=0
hasil=$(grep -rlIE -e "$POLA_PEM" . --exclude-dir=.git --exclude-dir=build --exclude-dir=.gradle \
  --exclude-dir=.kotlin --exclude-dir=.idea) || status=$?
if [ "$status" -eq 0 ]; then
  echo "Ditemukan file kunci privat (PEM) di folder repo, build digagalkan:"
  echo "$hasil"
  echo "Pindahkan file itu ke luar folder repo (misalnya ke flashdisk). Jangan di-commit atau diunggah."
  exit 1
elif [ "$status" -ne 1 ]; then
  echo "Pemindaian kunci privat gagal dijalankan (kode $status), build digagalkan."
  exit 1
fi
echo "OK: tidak ada pola secret di $DIR dan tidak ada kunci privat PEM di folder repo"
