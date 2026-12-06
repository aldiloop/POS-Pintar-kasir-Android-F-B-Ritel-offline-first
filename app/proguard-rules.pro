# POS Pintar — ProGuard / R8 rules (T1.4, T1.11 Rev.1)
# R8 aktif di build rilis (R35). Jangan tambahkan secret/key di file ini.
#
# Catatan 2026-12-06: -dontoptimize sempat dimatikan untuk diagnosis force close
# dan aplikasi jadi bisa dibuka — tapi optimasi R8 yang bikin aplikasi halus, jadi
# dihidupkan lagi. Bedanya sekarang: perekam crash (crash-pos-pintar.txt) sudah ada
# di aplikasi, jadi kalau masih mental, penyebab pastinya ketahuan dari file itu.
# HASIL DIAGNOSIS 2026-12-06 ~12:34 WIB: optimasi penuh (9e173ba) MASIH mental,
# matikan R8 Full Mode saja (2f78158/fc24977) JUGA MASIH mental, dan file
# crash-pos-pintar.txt tetap tidak muncul (crash terjadi sebelum perekam sempat
# jalan). Satu-satunya build yang terbukti bisa dibuka adalah -dontoptimize
# (6ed2637). Jadi penyebabnya adalah langkah OPTIMASI R8 itu sendiri, bukan
# shrinking dan bukan Full Mode. -dontoptimize dihidupkan lagi supaya ada versi
# rilis yang jalan dan bisa dijual; diagnosis akar masalah dilanjutkan lewat
# Kiro (Opus 5.5) agar optimasi bisa dihidupkan lagi nanti dengan tepat.
-dontoptimize

# --- Room (T1.4) ---
-keep class * extends androidx.room.RoomDatabase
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
