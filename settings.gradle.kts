pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Inlay"

include(":app")
include(":core:expr")
include(":core:spec")
include(":core:render")
include(":core:remote")
include(":core:share")
include(":core:sources")
include(":core:update")
include(":feature:editor")
include(":plugin-sdk")
include(":sample-plugin")
