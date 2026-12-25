plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
    alias(libs.plugins.secrets)
}

android {
    namespace = "com.example"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.betmo.mqrxpk"
        minSdk = 24
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
            storeFile = file(keystorePath)
            storePassword = System.getenv("STORE_PASSWORD")
            keyAlias = "upload"
            keyPassword = System.getenv("KEY_PASSWORD")
        }
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isCrunchPngs = false
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }
}

secrets {
    propertiesFileName = ".env"
    defaultPropertiesFileName = ".env.example"
    ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
    ignoreList.add("ADMIN_TOKEN_SECRET")
    ignoreList.add("ADMIN_STORE_PATH")
    ignoreList.add("BOOTSTRAP_ADMIN_INITIAL_PASSWORD")
    ignoreList.add("BOOTSTRAP_ADMIN_USERNAME")
    ignoreList.add("DATABASE_URL")
    ignoreList.add("MEDIA_SIGNING_SECRET")
    ignoreList.add("PORTAL_MEDIA_DIR")
    ignoreList.add("RECOVERY_WEBHOOK_URL")
    ignoreList.add("FCM_SERVER_KEY")
    ignoreList.add("LIVEKIT_API_KEY")
    ignoreList.add("LIVEKIT_API_SECRET")
    ignoreList.add("LIVEKIT_PUBLIC_WSS_URL")
    ignoreList.add("LIVEKIT_SFU_URL")
    ignoreList.add("LIVEKIT_URL")
    ignoreList.add("LIVEKIT_TURN_MANAGED_BY_SERVER")
    ignoreList.add("LIVEKIT_ALLOW_INSECURE_IP_WS")
    ignoreList.add("TURN_SHARED_SECRET")
    ignoreList.add("TURN_URL")
    ignoreList.add("TURN_URLS")
    ignoreList.add("TURN_REALM")
    ignoreList.add("TURN_TTL_SECONDS")
    ignoreList.add("WEBRTC_ICE_SERVERS_JSON")
    ignoreList.add("WEBRTC_STUN_URL")
    ignoreList.add("WEBRTC_TURN_CREDENTIAL")
    ignoreList.add("WEBRTC_TURN_URL")
    ignoreList.add("WEBRTC_TURN_USERNAME")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(platform(libs.firebase.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.coil.compose)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.okhttp)
    implementation(libs.stream.webrtc)
    implementation(libs.livekit.android)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.datasource.okhttp)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

val releaseKeystorePathProvider = providers.environmentVariable("KEYSTORE_PATH")
val releaseStorePasswordProvider = providers.environmentVariable("STORE_PASSWORD")
val releaseKeyPasswordProvider = providers.environmentVariable("KEY_PASSWORD")
val defaultReleaseKeystorePath = "${rootDir.absolutePath}/my-upload-key.jks"

val verifyReleaseSigningCredentials = tasks.register("verifyReleaseSigningCredentials") {
    group = "verification"
    description = "Validates that persistent release keystore and signing credentials are present before generating release APK/AAB."
    doLast {
        val customPath = releaseKeystorePathProvider.getOrNull()?.trim()
        val keystorePath = customPath ?: defaultReleaseKeystorePath
        val keystoreFile = File(keystorePath)
        val missing = mutableListOf<String>()
        if (!keystoreFile.exists() || !keystoreFile.isFile) {
            missing.add("Release keystore file not found at '$keystorePath' (set KEYSTORE_PATH or restore my-upload-key.jks)")
        }
        if (releaseStorePasswordProvider.getOrNull()?.trim().isNullOrEmpty()) {
            missing.add("STORE_PASSWORD environment variable is missing")
        }
        if (releaseKeyPasswordProvider.getOrNull()?.trim().isNullOrEmpty()) {
            missing.add("KEY_PASSWORD environment variable is missing")
        }
        if (missing.isNotEmpty()) {
            throw GradleException(
                "Release build aborted to protect permanent MOK signing identity:\n - " +
                missing.joinToString("\n - ")
            )
        }
    }
}

tasks.configureEach {
    if (name in listOf(
        "assembleRelease",
        "bundleRelease",
        "packageRelease",
        "signReleaseBundle",
        "packageReleaseUniversalApk",
        "validateSigningRelease"
    )) {
        dependsOn(verifyReleaseSigningCredentials)
    }
}
