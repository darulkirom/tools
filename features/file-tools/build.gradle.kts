plugins {
    id("tools.android.feature")
}

android {
    namespace = "com.tools.features.filetools"
}

dependencies {
    implementation(libs.androidx.activity.compose)
}
