# POS Pintar — ProGuard / R8 rules (T1.4, T1.11 Rev.1)
# R8 aktif di build rilis (R35). Jangan tambahkan secret/key di file ini.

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
