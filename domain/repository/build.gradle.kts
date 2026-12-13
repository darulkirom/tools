plugins {
    id("tools.jvm.library")
}

dependencies {
    api(project(":domain:model"))
    api(libs.kotlinx.coroutines.core)
}
