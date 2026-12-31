plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "ir.bazr.tv"
    compileSdk = 34

    defaultConfig {
        applicationId = "ir.bazr.tv"
        minSdk = 24
        targetSdk = 34
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull()?.takeIf { it > 0 } ?: 1
        versionName = (project.findProperty("versionName") as String?)?.trim()?.takeIf { it.isNotEmpty() } ?: "0.1.0"

        buildConfigField("String", "CATALOG_URL", "\"https://bazrir.github.io/bazr/catalog.json\"")
        buildConfigField("String", "SELF_REPO", "\"BazRIR/bazr\"")
        buildConfigField(
            "String",
            "SUBMIT_APP_URL",
            "\"https://github.com/BazRIR/bazr/issues/new?template=submit-app.yml\""
        )
        val otpApiBaseUrl = (project.findProperty("otpApiBaseUrl") as String?)?.trim().orEmpty()
        buildConfigField(
            "String",
            "OTP_API_BASE_URL",
            "\"${otpApiBaseUrl.replace("\"", "\\\"")}\""
        )
    }

    val releaseKeystorePath = System.getenv("BAZR_KEYSTORE_FILE")?.trim().orEmpty()
    val releaseKeystorePassword = System.getenv("BAZR_KEYSTORE_PASSWORD").orEmpty()
    val releaseKeyAlias = System.getenv("BAZR_KEY_ALIAS")?.trim().orEmpty()
    val releaseKeyPassword = System.getenv("BAZR_KEY_PASSWORD").orEmpty()
    val hasReleaseSigning = releaseKeystorePath.isNotEmpty() &&
        file(releaseKeystorePath).isFile &&
        releaseKeystorePassword.isNotEmpty() &&
        releaseKeyAlias.isNotEmpty() &&
        releaseKeyPassword.isNotEmpty()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
        }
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)

    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.zxing.core)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
