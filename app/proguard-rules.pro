# POS Pintar — ProGuard / R8 rules (T1.4, T1.11 Rev.1)
# R8 aktif di build rilis (R35). Jangan tambahkan secret/key di file ini.
#
# Catatan 2026-12-06: -dontoptimize sempat dimatikan untuk diagnosis force close
# dan aplikasi jadi bisa dibuka — tapi optimasi R8 yang bikin aplikasi halus, jadi
# dihidupkan lagi. Bedanya sekarang: perekam crash (crash-pos-pintar.txt) sudah ada
# di aplikasi, jadi kalau masih mental, penyebab pastinya ketahuan dari file itu.
# AKAR MASALAH KETEMU 2026-12-06 ~12:44 WIB lewat ADB logcat dari HP Aldi:
# "java.lang.IllegalStateException: CompositionLocal LocalLifecycleOwner not
# present" di MainActivity setContent — collectAsStateWithLifecycle() membaca
# LocalLifecycleOwner yang belum ada saat komposisi pertama jalan; di build
# rilis (R8) komposisi pertama itu jalan lebih awal sehingga langsung mental.
# Bukan salah keep rule (Room/SQLCipher/Tink sudah dicek utuh). Perbaikan:
# MainActivity kini pakai collectAsState() biasa yang tidak butuh
# LifecycleOwner. -dontoptimize DICABUT lagi supaya optimasi R8 hidup dan
# aplikasi halus — kalau perbaikan ini benar, build ini bisa dibuka.

# KOREKSI 2026-12-06 (Kiro): diagnosis di atas keliru soal "LifecycleOwner belum
# ada". Penyebab sebenarnya: lifecycle-runtime-compose 2.8.x + Compose UI 1.6
# mencari LocalLifecycleOwner milik Compose UI lewat REFLECTION
# (AndroidCompositionLocals_androidKt.getLocalLifecycleOwner). Consumer rule di
# lifecycle 2.8.2 salah tipe, jadi R8 membuang/mengganti nama getter itu,
# reflection gagal, dan dipakai fallback yang langsung error. Ini kena SEMUA
# collectAsStateWithLifecycle()/LocalLifecycleOwner, bukan cuma MainActivity.
# Perbaikan: lifecycle naik ke 2.8.3 + aturan keep eksplisit di bawah.
# https://issuetracker.google.com/issues/346808608
-keep public class androidx.compose.ui.platform.AndroidCompositionLocals_androidKt {
    public static *** getLocalLifecycleOwner();
}

# --- Room (T1.4; vc7) ---
-keep class * extends androidx.room.RoomDatabase
# Room mencari implementasi database lewat refleksi
# Class.forName(<nama database> + "_Impl"), jadi nama class dan konstruktornya
# wajib utuh di rilis (tidak boleh dihapus atau di-rename R8).
-keep class com.pospintar.app.**_Impl {
    <init>(...);
    *;
}
-keepnames class com.pospintar.app.**_Impl
-keep @androidx.room.Entity class *
-keepclassmembers @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class *
-keepclassmembers @androidx.room.Dao class * { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# --- SQLCipher (T1.11 Rev.1, R40) ---
-keep class net.zetetic.** { *; }
-keep class net.sqlcipher.** { *; }
-keepclassmembers class net.zetetic.database.sqlcipher.** { *; }

# --- security-crypto / Tink (EncryptedSharedPreferences, R33) ---
# Tink merujuk anotasi compile-time yang tidak ada di runtime; tanpa ini R8 gagal "Missing class".
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn com.google.api.client.http.**
-dontwarn org.joda.time.**

# --- ZXing (T1.4) ---
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# --- SQLite / WorkManager (T21.4, R34): dipakai SyncWorker + backup reminder. ---
-keep class androidx.sqlite.** { *; }
-dontwarn androidx.sqlite.**
-keep class androidx.work.** { *; }
-dontwarn androidx.work.**
-keep class androidx.concurrent.futures.** { *; }

# --- Model serialisasi sync/payment (dipakai T10A/T13A) ---
-keepclassmembers class com.pospintar.app.** {
    <init>(...);
}

# --- DataStore Preferences / protobuf-lite (T1.10): dibaca langsung saat startup
# (temaGelap di MainActivity). Tanpa ini R8 bisa memotong kode protobuf
# sehingga aplikasi mental di layar hitam saat pertama dibuka (rilis saja).
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite {
    <init>(...);
    *;
}

# --- Tink / security-crypto (EncryptedSharedPreferences, MasterKey) ---
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**

# --- Application + container (dipakai langsung saat startup) ---
-keep class com.pospintar.app.PosPintarApp { *; }
-keep class com.pospintar.app.AppContainer { *; }

# --- Hapus log di rilis (R34, T21.3) ---
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
}
