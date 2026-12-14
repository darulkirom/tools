pluginManagement {
    includeBuild("build-logic")
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "tools"
include(":app")
include(":core:common")
include(":core:design-system")
include(":core:navigation")
include(":core:database")
include(":core:file-access")
include(":domain:model")
include(":domain:repository")
include(":domain:usecase")
include(":domain:save-editor")
include(":data:repository")
include(":data:save-editor")
include(":features:home")
include(":features:explore")
include(":features:history")
include(":features:settings")
include(":features:file-tools")
