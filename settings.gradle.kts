pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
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

rootProject.name = "HydraDownloader"

include(
    "app",
    "core:common",
    "core:model",
    "core:domain",
    "core:database",
    "core:data",
    "core:designsystem",
    "core:ui",
    "core:testing",
    "engine:python",
    "engine:ytdlp",
    "engine:ffmpeg",
    "engine:aria2",
    "engine:updater",
    "feature:home",
    "feature:preview",
    "feature:queue",
    "feature:history",
    "feature:settings",
    "feature:updates",
    "feature:diagnostics",
    "service:download",
)
