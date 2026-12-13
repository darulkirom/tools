plugins {
    id("tools.android.library")
    id("tools.android.hilt")
}

android {
    namespace = "com.tools.core.database"
}

dependencies {
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    add("ksp", libs.androidx.room.compiler)
}
