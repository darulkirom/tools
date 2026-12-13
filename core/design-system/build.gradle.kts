plugins {
    id("tools.android.library")
    id("tools.android.compose")
}

android {
    namespace = "com.tools.core.designsystem"
}

dependencies {
    api(project(":domain:model"))
}
