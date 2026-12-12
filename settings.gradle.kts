pluginManagement {
    repositories {
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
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
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "Nemo"
include(":app")
include(":glasmio-core")
include(":glasmio-icons")
include(":glasmio-glass")
include(":glasmio-ui")
include(":core:common")
include(":core:domain")
include(":core:data")
include(":core:designsystem")
include(":core:ui")
include(":feature:ai")
include(":feature:collection")
include(":feature:learning")
include(":feature:library")
include(":feature:statistics")
include(":feature:test")
include(":feature:user")
include(":feature:settings")
