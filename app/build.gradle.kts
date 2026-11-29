plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.shipit.demo"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.shipit.android17localnetwork"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    flavorDimensions += "state"
    productFlavors {
        create("broken") {
            dimension = "state"
            applicationIdSuffix = ".broken"
            resValue("string", "app_name", "Printer Finder (broken)")
        }
        create("fixed") {
            dimension = "state"
            applicationIdSuffix = ".fixed"
            resValue("string", "app_name", "Printer Finder (fixed)")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.0")
}
