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

rootProject.name = "sofi-android"

include(
    ":app",
    ":core",
    ":permissions",
    ":secure-storage",
    ":device-bridge",
    ":tools",
    ":voice",
    ":samsung",
    ":assistant",
    ":overlay",
    ":wallpaper",
    ":ai-host",
)