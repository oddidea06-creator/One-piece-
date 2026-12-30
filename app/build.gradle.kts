
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.onepiece.ai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.onepiece.ai"
        minSdk = 23
        targetSdk = 35

        versionCode = 10
        versionName = "1.9"
    }

    signingConfigs {
        create("stable") {
            storeFile = file("onepiece-release.jks")
            storePassword =
                System.getenv("KEYSTORE_PASSWORD") ?: ""
            keyAlias =
                System.getenv("KEY_ALIAS") ?: ""
            keyPassword =
                System.getenv("KEY_PASSWORD")
                    ?: System.getenv("KEYSTORE_PASSWORD")
                    ?: ""
        }
    }

    buildTypes {
        debug {
            // Use Android's default debug signing.
        }

        release {
            signingConfig = signingConfigs.getByName("stable")
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")

    implementation("androidx.activity:activity-compose:1.10.1")

    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    implementation(
        platform("androidx.compose:compose-bom:2024.12.01")
    )

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
}
