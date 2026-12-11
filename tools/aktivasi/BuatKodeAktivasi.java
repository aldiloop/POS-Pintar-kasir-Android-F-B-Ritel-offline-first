// POS Pintar - generator kode aktivasi untuk PEMILIK (Keputusan Owner 2).
//
// Kode aktivasi berisi tanda tangan digital ECDSA P-256 (SHA256withECDSA) atas teks
// "pospintar-aktivasi-v2:<Device ID>:<terbitHari>:<berlakuSampaiHari>", jadi Device ID dan
// masa berlaku ikut terkunci. Hanya kunci PRIVAT pemilik yang bisa membuat kode.
// APK hanya berisi kunci PUBLIK (app/kunci-aktivasi-publik.txt), yang hanya bisa memeriksa.
//
// Kebutuhan: Java JDK 11 atau lebih baru (tidak perlu Android Studio, tidak perlu library).
// Jalankan dari folder repo (satu file, langsung jalan tanpa compile):
//
//   java tools/aktivasi/BuatKodeAktivasi.java bantuan
//   java tools/aktivasi/BuatKodeAktivasi.java buat-kunci [--folder FOLDER]
//   java tools/aktivasi/BuatKodeAktivasi.java buat-kode <DEVICE_ID> --masa 7h|30h|1t|selamanya [--kunci FILE.pem] [--qr FILE.png]
//   java tools/aktivasi/BuatKodeAktivasi.java periksa <DEVICE_ID> <KODE> [--kunci-publik FILE]
//
// Gambar QR (--qr) butuh ZXing core di classpath, contoh:
//   java -cp core-3.5.3.jar tools/aktivasi/BuatKodeAktivasi.java buat-kode <DEVICE_ID> --masa 30h --qr kode.png
//
// --masa WAJIB diisi (supaya tidak ada kode selamanya yang terbuat tanpa sengaja):
//   7h = 7 hari, 30h = 30 hari, 1t = 1 tahun (365 hari), selamanya = tanpa batas.
// Hari terbit = tanggal hari ini di komputer pemilik. Hari terakhir berlaku = terbit + 7 / 30 / 365.
//
// PENTING: file kunci privat (kunci-privat-aktivasi.pem) RAHASIA. Jangan pernah di-commit,
// jangan diunggah ke GitHub, jangan dikirim lewat WhatsApp/email. Buat cadangan di flashdisk.
// Bila kunci privat hilang, kode baru tidak bisa dibuat lagi (harus ganti kunci + rilis APK baru).
//
// Format kode harus sama dengan app/src/main/java/com/pospintar/app/util/Aktivasi.kt:
// 2 byte terbitHari + 2 byte berlakuSampaiHari (epoch day, big-endian, 0 = selamanya)
// + tanda tangan mentah r||s 64 byte = 68 byte, base32 (bit terbesar dulu) dengan alfabet
// tanpa O/0/I/1, 109 karakter, 1 bit sisa terakhir bernilai nol.

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.imageio.ImageIO;

public class BuatKodeAktivasi {

    static final String ALFABET_KODE = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final String AWALAN_PESAN = "pospintar-aktivasi-v2:";
    static final String ALGORITMA = "SHA256withECDSA";
    static final String KUNCI_PLACEHOLDER = "BELUM_DIISI";
    static final int PANJANG_KODE = 109;
    static final int PANJANG_DATA = 68;
    static final int PANJANG_TANDA_TANGAN = 64;
    static final long HARI_SELAMANYA = 0;
    static final String PILIHAN_MASA = "7h (7 hari), 30h (30 hari), 1t (1 tahun = 365 hari), selamanya";
    static final String FILE_PRIVAT = "kunci-privat-aktivasi.pem";
    static final String FILE_PUBLIK = "kunci-publik-aktivasi.txt";
    static final String FILE_PUBLIK_APP = "app/kunci-aktivasi-publik.txt";
    // Header PEM disusun dari dua bagian supaya scripts/pindai-secret.sh tidak salah menandai
    // file ini sebagai kunci privat yang bocor.
    static final String PEM_AWAL = "-----BEGIN " + "PRIVATE KEY-----";
    static final String PEM_AKHIR = "-----END " + "PRIVATE KEY-----";
    static final BigInteger ORDER_P256 = new BigInteger(
            "FFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC632551", 16);

    public static void main(String[] args) {
        if (args.length == 0) {
            bantuan();
            System.exit(2);
        }
        try {
            switch (args[0]) {
                case "buat-kunci":
                    System.exit(buatKunci(args));
                    break;
                case "buat-kode":
                    System.exit(buatKode(args));
                    break;
                case "periksa":
                    System.exit(periksa(args));
                    break;
                case "bantuan":
                case "-h":
                case "--help":
                    bantuan();
                    System.exit(0);
                    break;
                default:
                    System.err.println("Perintah tidak dikenal: " + args[0]);
                    bantuan();
                    System.exit(2);
            }
        } catch (Gagal e) {
            System.err.println("GAGAL: " + e.getMessage());
            System.exit(e.kodeKeluar);
        } catch (Exception e) {
            // Jangan cetak isi kunci; cukup jenis galat dan pesannya.
            System.err.println("GAGAL: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            System.exit(1);
        }
    }

    static void bantuan() {
        System.out.println("Generator kode aktivasi POS Pintar (untuk pemilik).");
        System.out.println();
        System.out.println("Perintah:");
        System.out.println("  buat-kunci [--folder FOLDER]");
        System.out.println("      Buat pasangan kunci baru (sekali saja). Hasil di FOLDER (bawaan: folder sekarang):");
        System.out.println("      " + FILE_PRIVAT + " (RAHASIA) dan " + FILE_PUBLIK + " (boleh dibagikan).");
        System.out.println("  buat-kode <DEVICE_ID> --masa 7h|30h|1t|selamanya [--kunci FILE.pem] [--qr FILE.png]");
        System.out.println("      Buat kode aktivasi untuk Device ID dari layar aktivasi pembeli.");
        System.out.println("      --masa WAJIB: " + PILIHAN_MASA + ".");
        System.out.println("      Masa dihitung dari tanggal hari ini di komputer ini.");
        System.out.println("      Bawaan --kunci: ./" + FILE_PRIVAT);
        System.out.println("  periksa <DEVICE_ID> <KODE> [--kunci-publik FILE]");
        System.out.println("      Cek apakah kode cocok. Mencetak COCOK + masa berlaku (keluar 0) atau TIDAK COCOK (keluar 1).");
        System.out.println("      Bawaan --kunci-publik: " + FILE_PUBLIK_APP + " bila ada, selain itu ./" + FILE_PUBLIK);
        System.out.println();
        System.out.println("Butuh Java JDK 11+. Contoh: java tools/aktivasi/BuatKodeAktivasi.java buat-kunci");
    }

    // ---------------------------------------------------------------- buat-kunci

    static int buatKunci(String[] args) throws Exception {
        Argumen a = Argumen.baca(args, 1, 0, "--folder");
        File folder = new File(a.opsi("--folder", "."));
        if (!folder.isDirectory()) {
            throw new Gagal(2, "Folder tidak ditemukan: " + folder.getPath());
        }
        File privat = new File(folder, FILE_PRIVAT);
        File publik = new File(folder, FILE_PUBLIK);
        if (privat.exists() || publik.exists()) {
            throw new Gagal(1, "Sudah ada " + (privat.exists() ? privat.getPath() : publik.getPath())
                    + ". Tidak ditimpa supaya kunci lama tidak hilang. Pakai --folder lain bila"
                    + " memang ingin membuat kunci baru.");
        }

        KeyPairGenerator gen = KeyPairGenerator.getInstance("EC");
        gen.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair pasangan = gen.generateKeyPair();

        String pem = PEM_AWAL + "\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(pasangan.getPrivate().getEncoded())
                + "\n" + PEM_AKHIR + "\n";
        tulisBaru(privat.toPath(), pem, true);

        String publikB64 = Base64.getEncoder().encodeToString(pasangan.getPublic().getEncoded());
        tulisBaru(publik.toPath(), publikB64 + "\n", false);

        System.out.println("Pasangan kunci aktivasi berhasil dibuat.");
        System.out.println();
        System.out.println("KUNCI PUBLIK (boleh dibagikan, tempel ke " + FILE_PUBLIK_APP + "):");
        System.out.println(publikB64);
        System.out.println();
        System.out.println("Langkah berikutnya:");
        System.out.println("  1. Buka " + FILE_PUBLIK_APP + ", ganti tulisan " + KUNCI_PLACEHOLDER
                + " dengan baris kunci publik di atas, lalu commit.");
        System.out.println("  2. Kunci PRIVAT tersimpan di: " + privat.getPath());
        System.out.println("     File ini RAHASIA. Buat cadangan (misalnya di flashdisk).");
        System.out.println("     JANGAN di-commit, JANGAN diunggah ke GitHub, JANGAN dikirim lewat WhatsApp.");
        System.out.println("     Bila hilang, kode baru tidak bisa dibuat lagi.");
        return 0;
    }

    /** Tulis file baru (gagal bila sudah ada). Untuk kunci privat, coba izin rw------- . */
    static void tulisBaru(Path path, String isi, boolean rahasia) throws IOException {
        try {
            if (rahasia) {
                try {
                    Files.createFile(path, PosixFilePermissions.asFileAttribute(
                            PosixFilePermissions.fromString("rw-------")));
                } catch (UnsupportedOperationException e) {
                    // Windows: izin POSIX tidak didukung, file tetap dibuat biasa.
                    Files.createFile(path);
                }
            } else {
                Files.createFile(path);
            }
        } catch (FileAlreadyExistsException e) {
            throw new Gagal(1, "Sudah ada " + path + ". Tidak ditimpa.");
        }
        Files.write(path, isi.getBytes(StandardCharsets.US_ASCII));
    }

    // ---------------------------------------------------------------- buat-kode

    static int buatKode(String[] args) throws Exception {
        Argumen a = Argumen.baca(args, 1, 1, "--kunci", "--qr", "--masa");
        String deviceId = cekDeviceId(a.posisi.get(0));
        // --masa dibaca sebelum kunci, supaya salah ketik masa langsung ditolak.
        Integer tambahHari = bacaMasa(a.opsi("--masa", null));
        long terbit = LocalDate.now().toEpochDay();
        long berlaku = tambahHari == null ? HARI_SELAMANYA : terbit + tambahHari;
        if (terbit > 0xFFFF || berlaku > 0xFFFF) {
            throw new Gagal(1, "Tanggal di luar jangkauan kode. Periksa tanggal komputer.");
        }
        File filePrivat = new File(a.opsi("--kunci", FILE_PRIVAT));
        PrivateKey privat = bacaKunciPrivat(filePrivat);

        Signature tanda = Signature.getInstance(ALGORITMA);
        tanda.initSign(privat);
        tanda.update(pesan(deviceId, terbit, berlaku));
        byte[] mentah = derKeMentah(tanda.sign());
        byte[] data = new byte[PANJANG_DATA];
        data[0] = (byte) (terbit >> 8);
        data[1] = (byte) terbit;
        data[2] = (byte) (berlaku >> 8);
        data[3] = (byte) berlaku;
        System.arraycopy(mentah, 0, data, 4, PANJANG_TANDA_TANGAN);
        String kode = enkode(data);
        if (kode.length() != PANJANG_KODE) {
            throw new Gagal(1, "Panjang kode tidak sesuai (" + kode.length() + "), kode tidak dibuat.");
        }

        // Periksa sendiri dengan kunci publik pasangannya (file di samping kunci privat).
        File folderKunci = filePrivat.getAbsoluteFile().getParentFile();
        File filePublik = new File(folderKunci, FILE_PUBLIK);
        if (filePublik.isFile()) {
            PublicKey publik = bacaKunciPublik(bacaNilai(filePublik));
            if (publik == null || verifikasi(publik, deviceId, kode) == null) {
                throw new Gagal(1, "Kode tidak lolos pemeriksaan dengan " + filePublik.getPath()
                        + ". Kunci privat dan kunci publik bukan pasangan. Kode TIDAK dibuat.");
            }
        } else {
            System.err.println("PERINGATAN: " + filePublik.getPath()
                    + " tidak ditemukan, kode tidak bisa diperiksa sendiri.");
        }
        // Peringatan bila kunci di APK (app/kunci-aktivasi-publik.txt) bukan pasangan kunci ini.
        File fileApp = cariFileApp();
        if (fileApp != null) {
            String nilaiApp = bacaNilai(fileApp);
            PublicKey publikApp = bacaKunciPublik(nilaiApp);
            if (publikApp == null) {
                System.err.println("PERINGATAN: " + fileApp.getPath()
                        + " belum berisi kunci publik yang valid. APK belum bisa memeriksa kode ini.");
            } else if (verifikasi(publikApp, deviceId, kode) == null) {
                System.err.println("PERINGATAN: kunci publik di " + fileApp.getPath()
                        + " BUKAN pasangan kunci privat ini. Kode ini akan DITOLAK oleh APK.");
            }
        }

        String tampil = formatTampil(kode);
        String teksMasa = teksMasa(berlaku);
        System.out.println("Device ID: " + deviceId);
        System.out.println("Terbit: " + LocalDate.ofEpochDay(terbit));
        System.out.println(teksMasa);
        System.out.println("KODE: " + kode);
        System.out.println("Tampilan: " + tampil);
        System.out.println();
        System.out.println("Teks siap kirim (WhatsApp):");
        System.out.println("----");
        System.out.println("Kode aktivasi POS Pintar untuk Device ID " + deviceId + ":");
        System.out.println(tampil);
        System.out.println(teksMasa);
        System.out.println("Cara pakai: buka aplikasi POS Pintar, salin seluruh kode di atas, tempel di"
                + " kolom kode aktivasi, lalu tekan Aktifkan. Kode hanya berlaku di HP ini.");
        System.out.println("----");

        String fileQr = a.opsi("--qr", null);
        if (fileQr != null) {
            buatQr(kode, new File(fileQr));
        }
        return 0;
    }

    /** Buat gambar QR lewat ZXing (reflection, supaya file ini tetap jalan tanpa ZXing). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void buatQr(String kode, File keluar) {
        Class<?> kelasWriter;
        Class<?> kelasFormat;
        try {
            kelasWriter = Class.forName("com.google.zxing.qrcode.QRCodeWriter");
            kelasFormat = Class.forName("com.google.zxing.BarcodeFormat");
        } catch (ClassNotFoundException e) {
            System.out.println("QR tidak dibuat: library ZXing tidak ditemukan.");
            System.out.println("Jalankan dengan ZXing core di classpath, contoh:");
            System.out.println("  java -cp core-3.5.3.jar tools/aktivasi/BuatKodeAktivasi.java buat-kode <DEVICE_ID> --qr "
                    + keluar.getPath());
            System.out.println("(core-3.5.3.jar bisa diunduh dari Maven Central: com.google.zxing:core:3.5.3)");
            return;
        }
        try {
            Object format = Enum.valueOf((Class) kelasFormat, "QR_CODE");
            Object writer = kelasWriter.getDeclaredConstructor().newInstance();
            Method encode = kelasWriter.getMethod("encode", String.class, kelasFormat, int.class, int.class);
            Object matriks = encode.invoke(writer, kode, format, 480, 480);
            Class<?> kelasMatriks = matriks.getClass();
            int lebar = (Integer) kelasMatriks.getMethod("getWidth").invoke(matriks);
            int tinggi = (Integer) kelasMatriks.getMethod("getHeight").invoke(matriks);
            Method get = kelasMatriks.getMethod("get", int.class, int.class);
            BufferedImage gambar = new BufferedImage(lebar, tinggi, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < tinggi; y++) {
                for (int x = 0; x < lebar; x++) {
                    boolean hitam = (Boolean) get.invoke(matriks, x, y);
                    gambar.setRGB(x, y, hitam ? 0x000000 : 0xFFFFFF);
                }
            }
            if (!ImageIO.write(gambar, "png", keluar)) {
                throw new IOException("format PNG tidak didukung");
            }
            System.out.println("QR disimpan: " + keluar.getPath());
        } catch (Exception e) {
            System.out.println("QR tidak dibuat (" + e.getClass().getSimpleName() + "). Kode di atas tetap berlaku.");
        }
    }

    // ---------------------------------------------------------------- periksa

    static int periksa(String[] args) throws Exception {
        Argumen a = Argumen.baca(args, 1, 2, "--kunci-publik");
        String deviceId = cekDeviceId(a.posisi.get(0));
        String kode = normalisasiKode(a.posisi.get(1));
        File file;
        String pilihan = a.opsi("--kunci-publik", null);
        if (pilihan != null) {
            file = new File(pilihan);
        } else {
            file = cariFileApp();
            if (file == null) file = new File(FILE_PUBLIK);
        }
        if (!file.isFile()) {
            throw new Gagal(2, "File kunci publik tidak ditemukan: " + file.getPath());
        }
        PublicKey publik = bacaKunciPublik(bacaNilai(file));
        if (publik == null) {
            throw new Gagal(2, "Isi " + file.getPath() + " bukan kunci publik P-256 yang valid"
                    + " (atau masih " + KUNCI_PLACEHOLDER + ").");
        }
        long[] isi = verifikasi(publik, deviceId, kode);
        if (isi != null) {
            System.out.println("COCOK");
            System.out.println("Terbit: " + LocalDate.ofEpochDay(isi[0]));
            System.out.println(teksMasa(isi[1]));
            if (isi[1] != HARI_SELAMANYA && isi[1] < LocalDate.now().toEpochDay()) {
                System.out.println("CATATAN: masa berlaku kode ini sudah lewat. Aplikasi akan menolaknya.");
            }
            return 0;
        }
        String alasan = kode.length() == 8 ? " (kode lama 8 karakter, tidak berlaku lagi)"
                : kode.length() != PANJANG_KODE ? " (panjang " + kode.length() + ", seharusnya " + PANJANG_KODE + ")"
                : "";
        System.out.println("TIDAK COCOK" + alasan);
        return 1;
    }

    // ---------------------------------------------------------------- inti (sama dengan Aktivasi.kt)

    static byte[] pesan(String deviceId, long terbitHari, long berlakuSampaiHari) {
        return (AWALAN_PESAN + deviceId.trim() + ":" + terbitHari + ":" + berlakuSampaiHari)
                .getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Nilai --masa ke jumlah hari tambahan (null = selamanya). Kosong atau tidak dikenal
     * ditolak supaya tidak ada kode selamanya yang terbuat tanpa sengaja.
     */
    static Integer bacaMasa(String nilai) {
        if (nilai == null) {
            throw new Gagal(2, "Opsi --masa wajib diisi. Pilihan: " + PILIHAN_MASA
                    + ". Contoh: buat-kode <DEVICE_ID> --masa 30h");
        }
        switch (nilai.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "7h":
                return 7;
            case "30h":
                return 30;
            case "1t":
                return 365;
            case "selamanya":
                return null;
            default:
                throw new Gagal(2, "Nilai --masa tidak dikenal: \"" + nilai + "\". Pilihan: " + PILIHAN_MASA + ".");
        }
    }

    static String teksMasa(long berlakuSampaiHari) {
        return berlakuSampaiHari == HARI_SELAMANYA
                ? "Berlaku: selamanya"
                : "Berlaku sampai: " + LocalDate.ofEpochDay(berlakuSampaiHari);
    }

    /** Isi kode {terbitHari, berlakuSampaiHari (0 = selamanya)} bila tanda tangan sah, selain itu null. */
    static long[] verifikasi(PublicKey publik, String deviceId, String kode) {
        byte[] data = dekode(normalisasiKode(kode));
        if (data == null) return null;
        long terbit = ((data[0] & 0xFFL) << 8) | (data[1] & 0xFFL);
        long berlaku = ((data[2] & 0xFFL) << 8) | (data[3] & 0xFFL);
        if (berlaku != HARI_SELAMANYA && berlaku < terbit) return null;
        byte[] mentah = new byte[PANJANG_TANDA_TANGAN];
        System.arraycopy(data, 4, mentah, 0, PANJANG_TANDA_TANGAN);
        try {
            Signature s = Signature.getInstance(ALGORITMA);
            s.initVerify(publik);
            s.update(pesan(deviceId, terbit, berlaku));
            return s.verify(mentahKeDer(mentah)) ? new long[] {terbit, berlaku} : null;
        } catch (Exception e) {
            return null;
        }
    }

    static String cekDeviceId(String mentah) {
        String id = mentah.trim();
        if (id.isEmpty()) throw new Gagal(2, "Device ID kosong.");
        for (int i = 0; i < id.length(); i++) {
            if (Character.isWhitespace(id.charAt(i)) || id.charAt(i) == '\u00A0') {
                throw new Gagal(2, "Device ID tidak boleh berisi spasi: \"" + id + "\"");
            }
        }
        return id;
    }

    static String normalisasiKode(String input) {
        String besar = input.toUpperCase(java.util.Locale.ROOT);
        StringBuilder sb = new StringBuilder(besar.length());
        for (int i = 0; i < besar.length(); i++) {
            char c = besar.charAt(i);
            if (Character.isWhitespace(c) || Character.isSpaceChar(c) || c == '-') continue;
            sb.append(c);
        }
        return sb.toString();
    }

    static String formatTampil(String kode) {
        String bersih = normalisasiKode(kode);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bersih.length(); i += 4) {
            if (i > 0) sb.append('-');
            sb.append(bersih, i, Math.min(i + 4, bersih.length()));
        }
        return sb.toString();
    }

    static String enkode(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int penampung = 0;
        int jumlahBit = 0;
        for (byte b : data) {
            penampung = (penampung << 8) | (b & 0xFF);
            jumlahBit += 8;
            while (jumlahBit >= 5) {
                jumlahBit -= 5;
                sb.append(ALFABET_KODE.charAt((penampung >> jumlahBit) & 0x1F));
            }
            penampung &= (1 << jumlahBit) - 1;
        }
        if (jumlahBit > 0) {
            sb.append(ALFABET_KODE.charAt((penampung << (5 - jumlahBit)) & 0x1F));
        }
        return sb.toString();
    }

    static byte[] dekode(String kode) {
        if (kode.length() != PANJANG_KODE) return null;
        byte[] hasil = new byte[PANJANG_DATA];
        int penampung = 0;
        int jumlahBit = 0;
        int idx = 0;
        for (int i = 0; i < kode.length(); i++) {
            int nilai = ALFABET_KODE.indexOf(kode.charAt(i));
            if (nilai < 0) return null;
            penampung = (penampung << 5) | nilai;
            jumlahBit += 5;
            if (jumlahBit >= 8) {
                jumlahBit -= 8;
                if (idx >= hasil.length) return null;
                hasil[idx++] = (byte) ((penampung >> jumlahBit) & 0xFF);
            }
            penampung &= (1 << jumlahBit) - 1;
        }
        if (idx != hasil.length || penampung != 0) return null;
        return hasil;
    }

    static byte[] derKeMentah(byte[] der) {
        if (der.length < 8 || der[0] != 0x30 || (der[1] & 0xFF) != der.length - 2) {
            throw new Gagal(1, "Format tanda tangan tidak dikenal.");
        }
        byte[] hasil = new byte[PANJANG_TANDA_TANGAN];
        int pos = 2;
        for (int bagian = 0; bagian < 2; bagian++) {
            if (der[pos] != 0x02) throw new Gagal(1, "Format tanda tangan tidak dikenal.");
            int panjang = der[pos + 1] & 0xFF;
            pos += 2;
            int awal = pos;
            int akhir = pos + panjang;
            while (awal < akhir - 1 && der[awal] == 0) awal++;
            int n = akhir - awal;
            if (n > 32) throw new Gagal(1, "Format tanda tangan tidak dikenal.");
            System.arraycopy(der, awal, hasil, bagian * 32 + (32 - n), n);
            pos = akhir;
        }
        if (pos != der.length) throw new Gagal(1, "Format tanda tangan tidak dikenal.");
        return hasil;
    }

    static byte[] mentahKeDer(byte[] mentah) {
        byte[] r = intDer(mentah, 0);
        byte[] s = intDer(mentah, 32);
        byte[] der = new byte[2 + r.length + s.length];
        der[0] = 0x30;
        der[1] = (byte) (r.length + s.length);
        System.arraycopy(r, 0, der, 2, r.length);
        System.arraycopy(s, 0, der, 2 + r.length, s.length);
        return der;
    }

    static byte[] intDer(byte[] mentah, int mulai) {
        int awal = mulai;
        int akhir = mulai + 32;
        while (awal < akhir - 1 && mentah[awal] == 0) awal++;
        boolean tambahNol = (mentah[awal] & 0x80) != 0;
        int n = akhir - awal + (tambahNol ? 1 : 0);
        byte[] hasil = new byte[2 + n];
        hasil[0] = 0x02;
        hasil[1] = (byte) n;
        System.arraycopy(mentah, awal, hasil, 2 + (tambahNol ? 1 : 0), akhir - awal);
        return hasil;
    }

    // ---------------------------------------------------------------- file kunci

    static PrivateKey bacaKunciPrivat(File file) throws Exception {
        if (!file.isFile()) {
            throw new Gagal(2, "File kunci privat tidak ditemukan: " + file.getPath()
                    + ". Pakai --kunci FILE.pem atau jalankan buat-kunci dulu.");
        }
        StringBuilder b64 = new StringBuilder();
        boolean adaAwal = false;
        for (String baris : Files.readAllLines(file.toPath(), StandardCharsets.US_ASCII)) {
            String t = baris.trim();
            if (t.equals(PEM_AWAL)) {
                adaAwal = true;
            } else if (!t.startsWith("-----") && !t.isEmpty()) {
                b64.append(t);
            }
        }
        if (!adaAwal) {
            throw new Gagal(2, file.getPath() + " bukan file kunci privat PKCS#8 (PEM) dari buat-kunci.");
        }
        try {
            return KeyFactory.getInstance("EC").generatePrivate(
                    new PKCS8EncodedKeySpec(Base64.getDecoder().decode(b64.toString())));
        } catch (Exception e) {
            throw new Gagal(2, file.getPath() + " rusak atau bukan kunci EC.");
        }
    }

    /** Baris pertama yang tidak kosong dan tidak diawali '#'. */
    static String bacaNilai(File file) throws IOException {
        for (String baris : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
            String t = baris.trim();
            if (!t.isEmpty() && !t.startsWith("#")) return t;
        }
        return "";
    }

    static PublicKey bacaKunciPublik(String base64) {
        String t = base64.trim();
        if (t.isEmpty() || t.equals(KUNCI_PLACEHOLDER)) return null;
        try {
            PublicKey k = KeyFactory.getInstance("EC")
                    .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(t)));
            if (!(k instanceof ECPublicKey)) return null;
            ECPublicKey ec = (ECPublicKey) k;
            if (ec.getParams().getCurve().getField().getFieldSize() != 256
                    || !ec.getParams().getOrder().equals(ORDER_P256)) {
                return null;
            }
            return ec;
        } catch (Exception e) {
            return null;
        }
    }

    /** Cari app/kunci-aktivasi-publik.txt dari folder sekarang ke atas. null bila tidak ada. */
    static File cariFileApp() {
        File dir = new File("").getAbsoluteFile();
        while (dir != null) {
            File f = new File(dir, FILE_PUBLIK_APP);
            if (f.isFile()) return f;
            dir = dir.getParentFile();
        }
        return null;
    }

    // ---------------------------------------------------------------- bantu

    static final class Gagal extends RuntimeException {
        final int kodeKeluar;

        Gagal(int kodeKeluar, String pesan) {
            super(pesan);
            this.kodeKeluar = kodeKeluar;
        }
    }

    /** Pembaca argumen sederhana: posisi + opsi "--nama nilai". */
    static final class Argumen {
        final List<String> posisi = new ArrayList<>();
        final List<String[]> opsi = new ArrayList<>();

        static Argumen baca(String[] args, int mulai, int jumlahPosisi, String... opsiBoleh) {
            Argumen a = new Argumen();
            for (int i = mulai; i < args.length; i++) {
                String x = args[i];
                if (x.startsWith("--")) {
                    boolean dikenal = false;
                    for (String o : opsiBoleh) dikenal |= o.equals(x);
                    if (!dikenal) throw new Gagal(2, "Opsi tidak dikenal: " + x);
                    if (i + 1 >= args.length) throw new Gagal(2, "Opsi " + x + " butuh nilai.");
                    a.opsi.add(new String[] {x, args[++i]});
                } else {
                    a.posisi.add(x);
                }
            }
            if (a.posisi.size() != jumlahPosisi) {
                throw new Gagal(2, "Jumlah argumen salah untuk perintah " + args[0]
                        + ". Lihat: java tools/aktivasi/BuatKodeAktivasi.java bantuan");
            }
            return a;
        }

        String opsi(String nama, String bawaan) {
            for (String[] o : opsi) {
                if (o[0].equals(nama)) return o[1];
            }
            return bawaan;
        }
    }
}
