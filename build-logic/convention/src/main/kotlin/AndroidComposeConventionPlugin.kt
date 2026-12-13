import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            dependencies {
                add("implementation", platform(libs.lib("androidx.compose.bom")))
                add("implementation", libs.lib("androidx.compose.ui"))
                add("implementation", libs.lib("androidx.compose.ui.tooling.preview"))
                add("implementation", libs.lib("androidx.compose.material3"))
                add("implementation", libs.lib("androidx.compose.material.icons.core"))
                add("implementation", libs.lib("androidx.lifecycle.runtime.compose"))
                add("implementation", libs.lib("androidx.lifecycle.viewmodel.compose"))
                add("debugImplementation", libs.lib("androidx.compose.ui.tooling"))
            }
        }
    }
}
