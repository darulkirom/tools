plugins {
    id("tools.android.library")
    id("tools.android.compose")
}

android {
    namespace = "com.tools.core.designsystem"
}

dependencies {
    api(project(":domain:model"))
    // Bentuk Material 3 Expressive (MaterialShapes) bertipe RoundedPolygon dari library ini.
    implementation(libs.androidx.graphics.shapes)
}
