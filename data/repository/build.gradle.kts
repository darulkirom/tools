plugins {
    id("tools.android.library")
    id("tools.android.hilt")
}

android {
    namespace = "com.tools.data.repository"
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:database"))
    implementation(project(":domain:model"))
    implementation(project(":domain:repository"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
}
