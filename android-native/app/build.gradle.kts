val releaseKeystoreFile = providers.environmentVariable("ANDROID_RELEASE_KEYSTORE")
    .orElse(providers.gradleProperty("androidReleaseKeystore"))
val releaseStorePassword = providers.environmentVariable("ANDROID_RELEASE_STORE_PASSWORD")
    .orElse(providers.gradleProperty("androidReleaseStorePassword"))
val releaseKeyAlias = providers.environmentVariable("ANDROID_RELEASE_KEY_ALIAS")
    .orElse(providers.gradleProperty("androidReleaseKeyAlias"))
val releaseKeyPassword = providers.environmentVariable("ANDROID_RELEASE_KEY_PASSWORD")
    .orElse(providers.gradleProperty("androidReleaseKeyPassword"))
val hasReleaseSigning = listOf(
    releaseKeystoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { it.isPresent }
val releaseVersionCodeOverride = providers.environmentVariable("ANDROID_VERSION_CODE")
val releaseVersionNameOverride = providers.environmentVariable("ANDROID_VERSION_NAME")
val releaseVersionCode = releaseVersionCodeOverride
    .map { value ->
        val parsed = value.toLongOrNull()
            ?: throw GradleException("ANDROID_VERSION_CODE must be a positive integer.")
        if (parsed !in 1..2_100_000_000) {
            throw GradleException(
                "ANDROID_VERSION_CODE must be between 1 and Android's maximum 2100000000."
            )
        }
        parsed.toInt()
    }
    .orElse(19)
val releaseVersionName = releaseVersionNameOverride
    .orElse("1.0.19")
val releaseAbi = providers.environmentVariable("ANDROID_RELEASE_ABI")
    .orElse("")

plugins {
    id("com.android.application")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.saebm.smsntfy"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.saebm.smsntfy"
        minSdk = 24
        targetSdk = 37
        versionCode = releaseVersionCode.get()
        versionName = releaseVersionName.get()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
        if (releaseAbi.get().isNotBlank()) {
            ndk.abiFilters += releaseAbi.get()
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystoreFile.get())
                storePassword = releaseStorePassword.get()
                keyAlias = releaseKeyAlias.get()
                keyPassword = releaseKeyPassword.get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    sourceSets {
        getByName("main") {
            assets.srcDir("src/main/nativeNotices")
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes.add("META-INF/*.kotlin_module")
        }
    }
}

tasks.matching { it.name == "assembleRelease" || it.name == "bundleRelease" }.configureEach {
    doFirst {
        check(releaseVersionCodeOverride.isPresent && releaseVersionNameOverride.isPresent) {
            "Release version metadata is required. Set ANDROID_VERSION_CODE and ANDROID_VERSION_NAME."
        }
        check(releaseVersionName.get().isNotBlank()) {
            "ANDROID_VERSION_NAME must not be blank."
        }
        check(hasReleaseSigning) {
            "Release signing is required. Set ANDROID_RELEASE_KEYSTORE, " +
                "ANDROID_RELEASE_STORE_PASSWORD, ANDROID_RELEASE_KEY_ALIAS, and " +
                "ANDROID_RELEASE_KEY_PASSWORD."
        }
    }
}

dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-ktx:1.13.0")
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.2")
    
    // Lifecycle & ViewModel
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    
    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    
    // HTTP Client (OkHttp)
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    
    // Official Delta Chat JSON-RPC Java binding
    implementation("com.fasterxml.jackson.core:jackson-databind:2.23.0")

    // JSON (Moshi)
    implementation("com.squareup.moshi:moshi:1.15.2")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.2")
    implementation("com.squareup.moshi:moshi-adapters:1.15.2")
    
    // Room (for logging/events)
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    
    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:5.5.1")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}