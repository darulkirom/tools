plugins { id("tools.jvm.library") }

dependencies {
    api(project(":domain:save-editor"))
    implementation(libs.kotlinx.serialization.json)
}
