plugins {
    id("tools.android.feature")
}

android { namespace = "com.tools.features.filetools" }

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(project(":domain:repository"))
    implementation(project(":domain:save-editor"))
    implementation(project(":data:save-editor"))
}
