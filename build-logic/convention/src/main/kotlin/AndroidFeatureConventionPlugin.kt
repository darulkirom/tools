import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("tools.android.library")
            pluginManager.apply("tools.android.compose")
            pluginManager.apply("tools.android.hilt")

            dependencies {
                add("implementation", project(":core:common"))
                add("implementation", project(":core:design-system"))
                add("implementation", project(":core:navigation"))
                add("implementation", project(":domain:model"))
                add("implementation", project(":domain:usecase"))
                add("implementation", libs.lib("androidx.hilt.navigation.compose"))
            }
        }
    }
}
