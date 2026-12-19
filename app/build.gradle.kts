import java.time.LocalDate
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // Test-only renderer for the large-font layout proofs; nothing ships in the APK.
    alias(libs.plugins.paparazzi)
}

android {
    namespace = "dev.cameleonnbss.originostoolkit"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.cameleonnbss.originostoolkit"
        minSdk = 29
        targetSdk = 35
        versionCode = 56
        versionName = "1.34.0"
        // Shown on About. The release date is the date this APK was built; it
        // is intentionally not part of the version contract.
        buildConfigField("String", "BUILD_DATE", "\"${LocalDate.now()}\"")
        resourceConfigurations += listOf("en", "fr", "zh")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        // OriginOS phones are ARM. The only native library in the APK is
        // androidx.graphics.path, and its x86/x86_64 copies are dead weight on
        // every device this app supports; 64-bit ARM and 32-bit ARM stay.
        // The headless emulator journey is x86_64, so it builds with
        // -PemulatorAbi=true to add that ABI to the debug APK only. Release
        // builds never pass the flag and keep the 2 MB budget.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            if (providers.gradleProperty("emulatorAbi").orNull == "true") {
                abiFilters += "x86_64"
            }
        }
    }

    // Release signing comes from the environment, never from a committed file.
    // CI writes the keystore from a secret and exports these four variables. A
    // local build without them stays unsigned, which is why the workflow checks
    // them before it builds and fails instead of publishing an unsigned APK.
    val releaseKeystorePath = System.getenv("RELEASE_KEYSTORE_PATH")
    val releaseKeystorePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
    val releaseKeyAlias = System.getenv("RELEASE_KEY_ALIAS")
    val releaseKeyPassword = System.getenv("RELEASE_KEY_PASSWORD")

    signingConfigs {
        if (
            !releaseKeystorePath.isNullOrBlank() &&
            !releaseKeystorePassword.isNullOrBlank() &&
            !releaseKeyAlias.isNullOrBlank() &&
            !releaseKeyPassword.isNullOrBlank()
        ) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
        }
        // Only the macrobenchmark module uses this variant. It keeps release
        // shrinking and signs with the debug key so a phone can install it
        // without the release secrets.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
        release {
            isMinifyEnabled = true
            // Safe resource shrinking is on for every release. Strict mode is
            // opted in from res/raw/keep.xml; no screen looks a resource up by
            // name at runtime.
            isShrinkResources = true
            isCrunchPngs = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // The tweak catalog lives at the repository root so the CLI and the app can
    // never drift apart: there is exactly one copy of every definition.
    sourceSets {
        getByName("main") {
            kotlin.srcDirs("src/main/kotlin")
            assets.srcDirs("src/main/assets", rootProject.file("catalog"))
        }
        getByName("test") {
            kotlin.srcDirs("src/test/kotlin")
        }
        getByName("androidTest") {
            kotlin.srcDirs("src/androidTest/kotlin")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        // No AIDL on purpose: the Shizuku user service speaks a hand-written
        // Binder protocol (core/shell/ShellProtocol.kt), which avoids the native
        // aidl binary and its non-ASCII-path failures on Windows.
    }

    androidResources {
        // catalog/ is mounted as assets so the app and CLI share one JSON. The
        // README beside it is for GitHub, not for the phone: keep it out of the
        // APK instead of paying for documentation twice.
        ignoreAssetsPattern = "README.md"
    }

    packaging {
        // AGP stores dex uncompressed from minSdk 29 for faster installs. The
        // release is downloaded far more often than it is installed, and the
        // native libraries are already tiny, so compression is the larger win:
        // it removes most of the 2.7 MB dex from the download without touching
        // a single class or resource.
        dex {
            useLegacyPackaging = true
        }
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "META-INF/DEPENDENCIES",
            "META-INF/LICENSE*",
            // Kotlin metadata resources are read by kotlin-reflect only. No
            // screen in this app reflects over Kotlin declarations. The two
            // root files are tooling/debug metadata with no runtime reader.
            "kotlin/**",
            "DebugProbesKt.bin",
            "kotlin-tooling-metadata.json",
        )
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
        disable += setOf("GradleDependency", "OldTargetApi", "DataExtractionRules")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric needs the merged resources, and the accessibility tests
        // need a real Android context for Compose's semantics tree.
        unitTests.isIncludeAndroidResources = true
        // The 150-row render benchmark draws a 400 x 42000 frame and runs out
        // of the default worker heap when the whole suite shares one JVM.
        unitTests.all { test -> test.maxHeapSize = "1536m" }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.addAll("-opt-in=kotlin.RequiresOptIn")
    }
}

/** 2,000,000 bytes is the release budget; 1.30.0 must stay under 2 MB. */
val releaseApkSizeLimitBytes = 2_000_000L

// A gate, not a screenshot: the APK itself must stay under the budget. CI runs
// this after the signed release build, so a dependency or an asset cannot make
// the download grow silently.
abstract class VerifyReleaseApkSize : DefaultTask() {
    @get:InputDirectory
    abstract val apkDir: DirectoryProperty

    @get:Input
    abstract val limit: Property<Long>

    @TaskAction
    fun verify() {
        val apk = apkDir.get().asFile
            .listFiles { file -> file.isFile && file.extension == "apk" }
            .orEmpty()
            .maxByOrNull { it.lastModified() }
            ?: throw GradleException("no release APK under ${apkDir.get().asFile}")
        val bytes = apk.length()
        logger.lifecycle("Release APK: ${apk.name}, $bytes bytes (limit ${limit.get()})")
        if (bytes > limit.get()) {
            throw GradleException("release APK is $bytes bytes; the budget is ${limit.get()} bytes")
        }
    }
}

tasks.register<VerifyReleaseApkSize>("verifyReleaseApkSize") {
    group = "verification"
    description = "Fails when the release APK is larger than $releaseApkSizeLimitBytes bytes."
    dependsOn("assembleRelease")
    apkDir.set(layout.buildDirectory.dir("outputs/apk/release"))
    limit.set(releaseApkSizeLimitBytes)
}

// JVM unit tests read the very same JSON the device build ships in its assets.
tasks.withType<Test>().configureEach {
    systemProperty("originos.catalog.dir", rootProject.file("catalog").absolutePath)
    testLogging {
        events("passed", "skipped", "failed")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)

    testImplementation(libs.junit)
    // The layout renders pass a no-op ViewModel into the real screens.
    testImplementation(libs.mockito.core)
    testImplementation(libs.json)

    // JVM Android runtime for the persistence and TalkBack order tests. The
    // layout proofs stay on Paparazzi; these two ask questions a screenshot
    // cannot answer (was the choice written, and in what order does TalkBack
    // read the page).
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)

    // Real device/emulator journey: runs on the CI emulator, not in Robolectric.
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.uiautomator)
}
