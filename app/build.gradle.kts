import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use(::load)
}

fun localString(key: String): String =
    (localProperties.getProperty(key) ?: "")
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

// -Pdemo builds the invented-data variant for screenshots. It installs beside the
// real app and must never be published.
val demoBuild = providers.gradleProperty("demo").isPresent

android {
    namespace = "de.asdfghasdfgh.sokuseki"
    compileSdk = 36

    defaultConfig {
        applicationId = "de.asdfghasdfgh.sokuseki"
        // The Kompakt runs Android 12 (API 31). Targeting the installed OS keeps the
        // foreground-service and exact-alarm rules predictable.
        minSdk = 31
        targetSdk = 31
        // MapLibre ships native code for every ABI; the Kompakt is arm64.
        ndk { abiFilters += "arm64-v8a" }
        // The release tag packs the version: major * 10_000_000 + minor * 10_000 + patch.
        // v0.1.1 -> 10_001.
        versionCode = 20_000
        versionName = "0.2.0"

        // Consumed by StatusStore, ConfigStore and MainActivity to draw invented
        // data instead of touching location, the network or a service.
        buildConfigField("boolean", "DEMO", demoBuild.toString())
        if (demoBuild) applicationIdSuffix = ".demo"

        // Defaults for the first start. They live in the gitignored local.properties,
        // so the private Home Assistant webhook never ends up in the repository.
        // A -Pdemo build gets invented values so the real webhook is not embedded.
        val defaultUrl =
            if (demoBuild) "https://example.invalid/owntracks" else localString("owntracks.url")
        val defaultUser = if (demoBuild) "demo" else localString("owntracks.user")
        val defaultDevice = if (demoBuild) "kompakt" else localString("owntracks.device")
        val defaultTid = if (demoBuild) "" else localString("owntracks.tid")
        buildConfigField("String", "DEFAULT_WEBHOOK_URL", "\"$defaultUrl\"")
        buildConfigField("String", "DEFAULT_USER", "\"$defaultUser\"")
        buildConfigField("String", "DEFAULT_DEVICE", "\"$defaultDevice\"")
        buildConfigField("String", "DEFAULT_TID", "\"$defaultTid\"")
    }

    // Prefer the shared key in the home directory (the one used by all other
    // asdfghasdfgh apps). CI has no home key: it restores signing/ from repository
    // secrets instead. Signing debug builds with the same key means every install
    // can be updated later.
    val homeSigningDir = File(System.getProperty("user.home"), "asdfghasdfgh-signing")
    val homeSigningPropertiesFile = File(homeSigningDir, "asdfghasdfgh-keystore.properties")
    val projectSigningPropertiesFile = rootProject.file("signing/signing.properties")

    val realSigningConfig = when {
        homeSigningPropertiesFile.isFile -> {
            val signingProperties = Properties().apply {
                homeSigningPropertiesFile.inputStream().use(::load)
            }
            val storeName = signingProperties.getProperty("storeFile")
                ?: "asdfghasdfgh-release.keystore"
            val storeFile = File(storeName).let {
                if (it.isAbsolute) it else File(homeSigningDir, it.path)
            }
            if (storeFile.isFile) {
                signingConfigs.create("real") {
                    this.storeFile = storeFile
                    storePassword = signingProperties.getProperty("storePassword")
                    keyAlias = signingProperties.getProperty("keyAlias")
                    keyPassword = signingProperties.getProperty("keyPassword")
                }
            } else {
                null
            }
        }

        projectSigningPropertiesFile.isFile -> {
            val signingProperties = Properties().apply {
                projectSigningPropertiesFile.inputStream().use(::load)
            }
            signingConfigs.create("real") {
                storeFile = rootProject.file("signing/signing.keystore")
                storePassword = signingProperties.getProperty("STORE_PASSWORD")
                keyAlias = signingProperties.getProperty("KEY_ALIAS")
                keyPassword = signingProperties.getProperty("KEY_PASSWORD")
            }
        }

        else -> null
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            realSigningConfig?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            realSigningConfig?.let { signingConfig = it }
            vcsInfo {
                include = false
            }
        }
    }

    lint {
        // Sideloaded onto the Kompakt, not distributed through Google Play.
        disable += "ExpiredTargetSdkVersion"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // The demo and real debug builds share the variant name, so keep a copy of the
    // demo APK under its own name instead of overwriting app-debug.apk.
    if (demoBuild) {
        val demoApk = tasks.register<Copy>("demoApk") {
            from(layout.buildDirectory.file("outputs/apk/debug/app-debug.apk"))
            into(layout.buildDirectory.dir("outputs/apk/demo"))
            rename { "sokuseki-demo.apk" }
        }
        tasks.matching { it.name == "assembleDebug" }.configureEach { finalizedBy(demoApk) }
    }

    packaging {
        resources.excludes += setOf("META-INF/versions/**", "META-INF/*.kotlin_module")
        // Compressed native libs are exempt from the 16 KB alignment check.
        jniLibs { useLegacyPackaging = true }
    }

    sourceSets {
        named("main") { kotlin.srcDir("src/main/kotlin") }
        named("test") { kotlin.srcDir("src/test/kotlin") }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)

    // Mudita Mindful Design, resolved from ~/.m2 (see settings.gradle.kts).
    implementation(libs.mmd)

    // Home map: the same monochrome OpenFreeMap style as norikae.
    implementation(libs.maplibre)

    testImplementation(libs.junit4)
    // The JVM test runtime needs a real org.json; android.jar only has stubs.
    testImplementation(libs.org.json)
}
