plugins {
    id("tools.android.library")
    id("tools.android.hilt")
}

android {
    namespace = "com.tools.core.fileaccess"

    buildFeatures {
        aidl = true
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":domain:model"))
    implementation(project(":domain:repository"))
    implementation(libs.shizuku.api)
    implementation(libs.kotlinx.coroutines.android)
}
