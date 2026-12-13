plugins {
    id("tools.jvm.library")
}

dependencies {
    api(project(":domain:model"))
    api(project(":domain:repository"))
    implementation(libs.javax.inject)
}
