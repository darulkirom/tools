plugins {
    id("tools.android.application")
    id("tools.android.compose")
    id("tools.android.hilt")
}

android {
    namespace = "com.tools.app"

    defaultConfig {
        applicationId = "com.tools.app"
        versionCode = (findProperty("versionCode") as String?)?.toIntOrNull() ?: 1
        versionName = (findProperty("versionName") as String?) ?: "0.1.0"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            // Minifikasi dinonaktifkan sampai Phase 7; FileService (Shizuku) dan AIDL harus diuji dulu dengan R8.
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:design-system"))
    implementation(project(":core:navigation"))
    implementation(project(":core:database"))
    implementation(project(":core:file-access"))
    implementation(project(":domain:model"))
    implementation(project(":domain:repository"))
    implementation(project(":domain:usecase"))
    implementation(project(":data:repository"))
    implementation(project(":features:home"))
    implementation(project(":features:explore"))
    implementation(project(":features:history"))
    implementation(project(":features:settings"))
    implementation(project(":features:file-tools"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.shizuku.provider)
}
