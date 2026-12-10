// POS Pintar v1 — modul app
// Ringan: tanpa Firebase, tanpa chart lib berat, tanpa library iklan.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.pospintar.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pospintar.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
        // T1.7: hanya resource bahasa Indonesia + default yang dipertahankan
        resourceConfigurations += "id"
        // Label default; tiap flavor menimpa lewat manifestPlaceholders di bawah.
        manifestPlaceholders["appLabel"] = "POS Pintar"
        // Kode aktivasi (hanya flavor prod; demo mengabaikannya). Secret diisi CI dari
        // environment variable AKTIVASI_SECRET (GitHub Secret); fallback "DEV" supaya
        // build lokal tetap jalan. JANGAN tulis secret asli di sini — repo ini publik.
        val aktivasiSecret = System.getenv("AKTIVASI_SECRET")?.takeIf { it.isNotBlank() } ?: "DEV"
        buildConfigField("String", "AKTIVASI_SECRET", "\"$aktivasiSecret\"")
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

    // T23.5 — signing rilis dari env (diisi workflow dari GitHub Secrets). Tanpa env,
    // rilis dibangun unsigned (bukan gagal): keystore milik pemilik, tidak pernah di repo.
    signingConfigs {
        create("release") {
            val fileKeystore = System.getenv("KEYSTORE_FILE")
            if (!fileKeystore.isNullOrBlank()) {
                storeFile = file(fileKeystore)
                storeType = "PKCS12" // keystore dibuat dengan openssl (PKCS#12)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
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
            // T1.9: batasi ABI rilis (hemat ukuran, R35)
            ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
            if (!System.getenv("KEYSTORE_FILE").isNullOrBlank()) {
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
}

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

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}

// T1.6: ekspor skema Room ke app/schemas/
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
