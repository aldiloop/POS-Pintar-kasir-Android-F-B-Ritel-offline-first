// POS Pintar v1 — modul app
// Ringan: tanpa Firebase, tanpa chart lib berat, tanpa library iklan.
import java.math.BigInteger
import java.security.KeyFactory
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

// Kunci publik aktivasi (Keputusan Owner 2). Dibaca dari file yang di-commit, lewat
// providers.fileContents supaya aman untuk configuration cache. Ambil baris pertama yang
// tidak kosong dan tidak diawali '#'. "BELUM_DIISI" = pemilik belum mengisi kunci.
val kunciAktivasiPublik: String = run {
    val teks = providers.fileContents(layout.projectDirectory.file("kunci-aktivasi-publik.txt"))
        .asText.orNull ?: ""
    val nilai = teks.lineSequence()
        .map { it.trim() }
        .firstOrNull { it.isNotEmpty() && !it.startsWith("#") } ?: ""
    if (nilai.isEmpty() || nilai == "BELUM_DIISI") return@run ""
    // Nilai sudah diisi: periksa sekarang supaya salah tempel langsung ketahuan di build mana pun.
    val salah = "Isi app/kunci-aktivasi-publik.txt tidak valid.\n" +
        "Isinya harus SATU baris kunci PUBLIK yang dicetak oleh:\n" +
        "  java tools/aktivasi/BuatKodeAktivasi.java buat-kunci\n" +
        "(isi file kunci-publik-aktivasi.txt, bukan kunci privat). Atau kembalikan ke BELUM_DIISI."
    val kunci = try {
        val byte = Base64.getDecoder().decode(nilai)
        KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(byte))
    } catch (e: Exception) {
        throw GradleException(salah)
    }
    val ec = kunci as? ECPublicKey ?: throw GradleException(salah)
    // Harus kurva P-256 (sama dengan pemeriksaan di util/Aktivasi.kt).
    val orderP256 = BigInteger(
        "FFFFFFFF00000000FFFFFFFFFFFFFFFFBCE6FAADA7179E84F3B9CAC2FC632551", 16,
    )
    if (ec.params.curve.field.fieldSize != 256 || ec.params.order != orderP256) {
        throw GradleException(salah)
    }
    nilai
}

// Build khusus emulator cloud x86_64: jalankan dengan -PemulatorX86=true.
// Tanpa property itu, build rilis HP tetap armeabi-v7a + arm64-v8a (tidak berubah).
val emulatorX86: Boolean = (project.findProperty("emulatorX86") as String?)?.toBoolean() ?: false

android {
    namespace = "com.pospintar.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pospintar.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 8
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
        // T1.7: hanya resource bahasa Indonesia + default yang dipertahankan
        resourceConfigurations += "id"
        // Label default; tiap flavor menimpa lewat manifestPlaceholders di bawah.
        manifestPlaceholders["appLabel"] = "POS Pintar"
        // Kode aktivasi (hanya flavor prod; demo mengabaikannya). APK hanya berisi KUNCI
        // PUBLIK dari app/kunci-aktivasi-publik.txt (bisa memeriksa kode, tidak bisa
        // membuatnya). Selama masih BELUM_DIISI nilainya "" dan aktivasi selalu ditolak.
        buildConfigField("String", "AKTIVASI_KUNCI_PUBLIK", "\"$kunciAktivasiPublik\"")
    }

    // Dua varian APK: demo (data contoh) dan prod (kosong, siap jualan).
    // applicationId berbeda tiap varian (+ sufiks .debug di build debug), sehingga
    // kedua APK bisa terpasang bersamaan di satu HP.
    flavorDimensions += "versi"
    productFlavors {
        create("demo") {
            dimension = "versi"
            applicationIdSuffix = ".demo"
            manifestPlaceholders["appLabel"] = "POS Pintar Demo"
            buildConfigField("boolean", "IS_DEMO", "true")
        }
        create("prod") {
            dimension = "versi"
            manifestPlaceholders["appLabel"] = "POS Pintar"
            buildConfigField("boolean", "IS_DEMO", "false")
        }
    }

    // T23.5 — signing rilis dari local.properties atau env (GitHub Secrets / lokal).
    // Tanpa konfigurasi ini, rilis dibangun unsigned (bukan gagal): keystore milik pemilik, tidak pernah di repo.
    val localProps = Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) {
            file.inputStream().use { load(it) }
        }
    }

    fun findSigningProperty(vararg keys: String): String? {
        for (k in keys) {
            val prop = localProps.getProperty(k)
            if (!prop.isNullOrBlank()) return prop
            val env = System.getenv(k)
            if (!env.isNullOrBlank()) return env
        }
        return null
    }

    fun resolveSigningPassword(vararg keys: String): String? {
        for (k in keys) {
            val raw = findSigningProperty(k)
            if (!raw.isNullOrBlank()) {
                val f = file(raw)
                if (f.exists() && f.isFile) {
                    return f.readText().trim()
                }
                return raw
            }
        }
        return null
    }

    val signingKeystoreFile = findSigningProperty("KEYSTORE_FILE", "keystore.file", "RELEASE_STORE_FILE")
    val signingStorePassword = resolveSigningPassword("KEYSTORE_PASSWORD", "keystore.password", "KEYSTORE_PASSWORD_FILE", "keystore.password.file", "RELEASE_STORE_PASSWORD")
    val signingKeyAlias = findSigningProperty("KEY_ALIAS", "key.alias", "RELEASE_KEY_ALIAS")
    val signingKeyPassword = resolveSigningPassword("KEY_PASSWORD", "key.password", "KEY_PASSWORD_FILE", "key.password.file", "RELEASE_KEY_PASSWORD") ?: signingStorePassword
    val signingStoreType = findSigningProperty("KEYSTORE_TYPE", "keystore.type") ?: "PKCS12"

    if (!signingKeystoreFile.isNullOrBlank()) {
        if (signingKeyAlias != "pospintar") {
            throw GradleException("Signing rilis wajib memakai alias keystore resmi pospintar.")
        }
        if (!file(signingKeystoreFile).isFile) {
            throw GradleException("File keystore rilis tidak ditemukan.")
        }
        if (signingStorePassword.isNullOrBlank() || signingKeyPassword.isNullOrBlank()) {
            throw GradleException("Password signing rilis belum dikonfigurasi.")
        }
    }

    signingConfigs {
        create("release") {
            if (!signingKeystoreFile.isNullOrBlank()) {
                storeFile = file(signingKeystoreFile)
                storeType = signingStoreType
                storePassword = signingStorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true          // R8 aktif — APK lebih kecil
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // T1.9: batasi ABI rilis (hemat ukuran, R35). x86_64 hanya bila -PemulatorX86=true
            // (APK emulator, bukan APK HP).
            ndk {
                abiFilters += if (emulatorX86) {
                    listOf("armeabi-v7a", "arm64-v8a", "x86_64")
                } else {
                    listOf("armeabi-v7a", "arm64-v8a")
                }
            }
            if (!signingKeystoreFile.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            // T1.9: debug tambah x86_64 untuk emulator
            ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86_64") }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" } // T1.1: Kotlin 1.9.24 butuh Compose Compiler 1.5.14, bukan 1.7.1

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }

    // T2.5: aturan lint (HardcodedText = error). Teks hardcode di Compose dicek scripts/cek-string-hardcode.sh
    lint { lintConfig = file("lint.xml") }

    // Screenshot test Roborazzi (Robolectric): butuh resource Android asli (string, tema).
    testOptions { unitTests { isIncludeAndroidResources = true } }
}

// vc7: task javac TIDAK boleh dimatikan. Semua sumber Java di modul ini hasil
// generate KSP (Room AppDatabase_Impl + 20 DAO *_Impl); kalau javac diskip,
// class _Impl tidak pernah masuk dex dan Room mental di rilis:
// "Cannot find implementation for com.pospintar.app.data.AppDatabase".

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Compose Material 3 + Navigation + Lifecycle
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    // Adaptive layout HP/tablet (R50): WindowSizeClass Compact/Medium/Expanded.
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    // 2.8.3+: 2.8.2 punya consumer rule R8 yang salah tipe (ProvidableCompositionLocal[]),
    // sehingga getter LocalLifecycleOwner Compose UI terbuang di rilis dan aplikasi mental
    // "CompositionLocal LocalLifecycleOwner not present" (issuetracker 346808608).
    // 2.8.3 tetap di Compose 1.6 (cocok dengan BOM 2024.06.00).
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")

    // Room offline-first + DataStore terenkripsi + WorkManager (sync antrean)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Kamera (CameraX) + barcode/QR (ZXing core — ringan, tanpa ML Kit berat)
    // T1.5: zxing-android-embedded dihapus (membawa kamera Camera1 sendiri, tumpang tindih dengan CameraX)
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.zxing:core:3.5.3")

    // T1.8 (Rev.1): enkripsi database penuh — SQLCipher (R40)
    implementation("net.zetetic:sqlcipher-android:4.6.1")
    implementation("androidx.sqlite:sqlite-ktx:2.4.0")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Unit test JVM (formatter, nomor struk, EAN-13, PinHasher, data demo)
    testImplementation("junit:junit:4.13.2")

    // Screenshot test layar utama (Roborazzi + Robolectric, tanpa emulator).
    // Rekam PNG: ./gradlew testDemoDebugUnitTest -PrekamScreenshot=true --tests '*ScreenshotTest'
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.16.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.16.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}

// T1.6: ekspor skema Room ke app/schemas/
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Keputusan Owner 2: APK prod RILIS tidak boleh dibuat tanpa kunci publik aktivasi.
// Nilai Boolean diambil saat konfigurasi supaya task ini aman untuk configuration cache.
val cekKunciAktivasiRilis = tasks.register("cekKunciAktivasiRilis") {
    group = "verification"
    description = "Gagalkan build prod rilis bila app/kunci-aktivasi-publik.txt belum diisi."
    val adaKunci = kunciAktivasiPublik.isNotEmpty()
    doLast {
        if (!adaKunci) {
            throw GradleException(
                "Kunci publik aktivasi belum diisi di app/kunci-aktivasi-publik.txt (masih BELUM_DIISI).\n" +
                    "APK prod rilis sengaja tidak dibuat supaya kode aktivasi tidak bisa dipalsukan.\n" +
                    "Langkah:\n" +
                    "  1. Jalankan: java tools/aktivasi/BuatKodeAktivasi.java buat-kunci\n" +
                    "  2. Simpan kunci-privat-aktivasi.pem di tempat aman (JANGAN di-commit).\n" +
                    "  3. Tempel kunci publik yang dicetak ke app/kunci-aktivasi-publik.txt, ganti BELUM_DIISI.\n" +
                    "  4. Commit file itu.\n" +
                    "Lihat README bagian 'Kode aktivasi'.",
            )
        }
    }
}
tasks.configureEach {
    if (name == "preProdReleaseBuild") dependsOn(cekKunciAktivasiRilis)
}

// Test generator pemilik (AktivasiAlatTest) menjalankan tools/aktivasi: ikut jadi input
// test supaya test dijalankan ulang bila alat itu berubah.
tasks.withType<Test>().configureEach {
    inputs.dir(rootProject.file("tools/aktivasi"))
        .withPropertyName("alatAktivasi")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

// Screenshot test: PNG hanya ditulis ke docs/screenshot/app bila -PrekamScreenshot=true.
val rekamScreenshot = providers.gradleProperty("rekamScreenshot").orElse("false")
val folderScreenshot = rootProject.layout.projectDirectory.dir("docs/screenshot/app").asFile.absolutePath
tasks.withType<Test>().configureEach {
    systemProperty("roborazzi.test.record", rekamScreenshot.get())
    systemProperty("posPintar.folderScreenshot", folderScreenshot)
    inputs.property("rekamScreenshot", rekamScreenshot)
    if (rekamScreenshot.get() == "true") outputs.upToDateWhen { false }
}
