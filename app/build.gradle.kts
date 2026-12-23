plugins {
    alias(libs.plugins.deckwatch.android.application)
    alias(libs.plugins.deckwatch.android.compose)
    alias(libs.plugins.deckwatch.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.deckwatch.app"

    defaultConfig {
        applicationId = "com.deckwatch.app"
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = System.getenv("VERSION_NAME") ?: "0.2.0-dev"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        // Settings → About shows the installed version (§17.6); BuildConfig.VERSION_NAME is the
        // one place that value exists without asking the package manager at runtime.
        buildConfig = true
    }

    testOptions.unitTests.isIncludeAndroidResources = true
    // `-Pdeckwatch.screenshots=<dir>` turns ScreenshotCapture from a skipped test into the tool that
    // redraws docs/screenshots from the running app.
    testOptions.unitTests.all { test ->
        providers.gradleProperty("deckwatch.screenshots").orNull?.let { directory ->
            test.systemProperty("deckwatch.screenshots", rootProject.file(directory).absolutePath)
            test.outputs.upToDateWhen { false }
        }
    }

    signingConfigs {
        create("release") {
            val ksPath = System.getenv("KEYSTORE_PATH")
            if (!ksPath.isNullOrBlank() && file(ksPath).exists()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val releaseSigning = signingConfigs.getByName("release")
            // Falls back to the debug keystore when release secrets are absent,
            // so a fresh clone builds without any setup — §15.
            signingConfig = if (releaseSigning.storeFile != null) releaseSigning else signingConfigs.getByName("debug")
        }
    }

    // Per-ABI splits shave a few MB off a sideloaded download. The universal APK is still built,
    // so an officer who picks wrong is not left with an install that fails on SQLCipher's native
    // library, and Play derives its own per-device splits from the bundle regardless.
    //
    // ABI splits and resource shrinking cannot be bundled in one AGP run (the
    // pre-bundle step expects a single shrunk-resources file). The AAB is
    // built with `-Pdeckwatch.noSplits`; Play derives its own splits from it.
    val abiSplitsEnabled = !providers.gradleProperty("deckwatch.noSplits").isPresent

    splits {
        abi {
            isEnable = abiSplitsEnabled
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(project(":core:core-model"))
    implementation(project(":core:core-common"))
    implementation(project(":core:core-designsystem"))
    implementation(project(":core:core-database"))
    implementation(project(":core:core-datastore"))
    implementation(project(":data:data-repository"))
    implementation(project(":data:data-seed"))
    implementation(project(":feature:feature-notes"))
    implementation(project(":feature:feature-vessel"))
    implementation(project(":feature:feature-deckview"))
    implementation(project(":feature:feature-equipment"))
    implementation(project(":feature:feature-inspection"))
    implementation(project(":feature:feature-survivalcraft"))
    implementation(project(":feature:feature-report"))
    implementation(project(":feature:feature-settings"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit4)
    testImplementation(libs.truth)
    testImplementation(project(":core:core-testing"))
    testImplementation(libs.androidx.datastore.preferences)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
    // The journey tests drive the real MainActivity over the real graph, with only the encrypted
    // database swapped for an in-memory one — see src/testDebug/.../journey.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.androidx.test.runner)
    testImplementation(libs.androidx.espresso.core)
    testImplementation(libs.hilt.android.testing)
    testImplementation(libs.androidx.room.runtime)
    kspTest(libs.hilt.compiler)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
