// 🪨 BLOCK 1 — MODULE COMPILATION PLUGINS
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// 🪨 BLOCK 2 — ANDROID PLATFORM CONFIGURATION
// 🎮 Behavior: Compiles against API 36 with Java 17 and the locked application ID.
android {
    namespace = "com.sagewire.rangewater"
    compileSdk = 36

    // 🪨 BLOCK 2A — STABLE FIELD-DISTRIBUTION SIGNING
    // 🎮 Behavior: GitHub Actions supplies a permanent non-production key through
    //    environment variables. Ordinary local builds keep Android's normal debug key.
    val fieldKeystorePath = System.getenv("RANGEWATER_FIELD_KEYSTORE_PATH")
    val fieldStorePassword = System.getenv("RANGEWATER_FIELD_STORE_PASSWORD")
    val fieldKeyAlias = System.getenv("RANGEWATER_FIELD_KEY_ALIAS")
    val fieldKeyPassword = System.getenv("RANGEWATER_FIELD_KEY_PASSWORD")
    val fieldSigningValues = listOf(
        fieldKeystorePath,
        fieldStorePassword,
        fieldKeyAlias,
        fieldKeyPassword,
    )
    val fieldSigningConfigured = fieldSigningValues.all { !it.isNullOrBlank() }

    val fieldSigningConfig = if (fieldSigningConfigured) {
        signingConfigs.create("field") {
            storeFile = file(requireNotNull(fieldKeystorePath))
            storePassword = requireNotNull(fieldStorePassword)
            keyAlias = requireNotNull(fieldKeyAlias)
            keyPassword = requireNotNull(fieldKeyPassword)
        }
    } else {
        null
    }

    // 🪨 BLOCK 2B — GOOGLE PLAY UPLOAD SIGNING
    // 🎮 Behavior: The Play upload key is independent from the field-distribution key.
    //    CI or the release operator supplies it only through environment variables;
    //    no key material or password is stored in source control.
    val playUploadKeystorePath = System.getenv("RANGEWATER_PLAY_UPLOAD_KEYSTORE_PATH")
    val playUploadStorePassword = System.getenv("RANGEWATER_PLAY_UPLOAD_STORE_PASSWORD")
    val playUploadKeyAlias = System.getenv("RANGEWATER_PLAY_UPLOAD_KEY_ALIAS")
    val playUploadKeyPassword = System.getenv("RANGEWATER_PLAY_UPLOAD_KEY_PASSWORD")
    val playUploadSigningValues = listOf(
        playUploadKeystorePath,
        playUploadStorePassword,
        playUploadKeyAlias,
        playUploadKeyPassword,
    )
    val playUploadSigningConfigured = playUploadSigningValues.all { !it.isNullOrBlank() }

    val playUploadSigningConfig = if (playUploadSigningConfigured) {
        signingConfigs.create("playUpload") {
            storeFile = file(requireNotNull(playUploadKeystorePath))
            storePassword = requireNotNull(playUploadStorePassword)
            keyAlias = requireNotNull(playUploadKeyAlias)
            keyPassword = requireNotNull(playUploadKeyPassword)
        }
    } else {
        null
    }

    // Exercise the optimized release with an emulator-only debug key. Never use
    // this flag with the real field or Play keystores.
    val verifyOptimizedRelease = providers.gradleProperty("rangeWaterVerifyOptimizedRelease")
        .map(String::toBoolean).orElse(false).get()
    // Smoke the ordinary optimized APK without the instrumentation ABI rules.
    val smokeOptimizedRelease = providers.gradleProperty("rangeWaterSmokeOptimizedRelease")
        .map(String::toBoolean).orElse(false).get()
    check(!(verifyOptimizedRelease && smokeOptimizedRelease)) { "Choose one emulator mode" }
    if (verifyOptimizedRelease || smokeOptimizedRelease) {
        check(!fieldSigningConfigured && !playUploadSigningConfigured) {
            "Optimized emulator verification cannot use distribution keys"
        }
    }
    if (verifyOptimizedRelease) {
        testBuildType = "release"
    }

    defaultConfig {
        applicationId = "com.sagewire.rangewater"
        minSdk = 24
        targetSdk = 36
        versionCode = 23
        versionName = "1.2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        getByName("debug") {
            // 🖍️ CI field artifacts remain debuggable but share one durable certificate.
            fieldSigningConfig?.let { signingConfig = it }
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (verifyOptimizedRelease) {
                // A separately optimized instrumentation APK calls these shared runtime APIs.
                proguardFiles("proguard-androidtest-abi.pro")
            }
            if (verifyOptimizedRelease || smokeOptimizedRelease) {
                signingConfig = signingConfigs.getByName("debug")
            } else {
                playUploadSigningConfig?.let { signingConfig = it }
            }
        }
    }
}

// 🔧 BLOCK 3 — MODULAR DEPENDENCIES
// 🖍️ Safe Edit Zone: Add approved framework and spatial libraries here.
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")

    val composeBom = platform("androidx.compose:compose-bom:2024.10.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    implementation("org.maplibre.gl:android-sdk:11.5.1")
    implementation("org.maplibre.gl:android-sdk-turf:6.0.1")
    implementation("org.locationtech.jts:jts-core:1.20.0")
    implementation("com.google.code.gson:gson:2.11.0")

    val roomVersion = "2.8.5"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.room:room-testing:$roomVersion")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
