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
        // Sandbox workaround for Maven Central 429 rate limits; not part of the
        // committed project configuration (removed before delivery).
        exclusiveContent {
            forRepository { maven("https://maven.aliyun.com/repository/central") }
            filter { includeGroupByRegex("org\\.robolectric.*") }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "PlotBackLab"
include(":app")
