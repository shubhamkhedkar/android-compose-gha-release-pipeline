import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kover)
}

// Release signing material is injected by CI from GitHub secrets (see release.yml).
// Nothing secret lives in this repository; without these variables the release
// build is produced unsigned, which is what the PR pipeline uses.
val keystorePath = providers.environmentVariable("RENTWISE_KEYSTORE_PATH")
val keystorePassword = providers.environmentVariable("RENTWISE_KEYSTORE_PASSWORD")
val signingKeyAlias = providers.environmentVariable("RENTWISE_KEY_ALIAS")
val signingKeyPassword = providers.environmentVariable("RENTWISE_KEY_PASSWORD")
val hasReleaseSigning = keystorePath.isPresent && keystorePassword.isPresent && signingKeyAlias.isPresent && signingKeyPassword.isPresent

android {
    namespace = "dev.shubhamkhedkar.rentwise"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 1
            }
    }

    defaultConfig {
        applicationId = "dev.shubhamkhedkar.rentwise"
        minSdk = 26
        targetSdk = 36
        versionCode =
            providers
                .environmentVariable("RENTWISE_VERSION_CODE")
                .map(String::toInt)
                .getOrElse(1)
        versionName = providers.environmentVariable("RENTWISE_VERSION_NAME").getOrElse("0.1.0-dev")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystorePath.get())
                storePassword = keystorePassword.get()
                keyAlias = signingKeyAlias.get()
                keyPassword = signingKeyPassword.get()
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = true
        checkDependencies = true
        // Version freshness is handled by Dependabot PRs (docs/dependabot.example.yml), not by failing builds.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
    }
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit4)
    testImplementation(libs.kotlin.test)
}
