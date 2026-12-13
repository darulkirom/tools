plugins {
    id("tools.android.library")
    id("tools.android.hilt")
}

android {
    namespace = "com.tools.core.common"
}

dependencies {
    api(libs.kotlinx.coroutines.core)
}
