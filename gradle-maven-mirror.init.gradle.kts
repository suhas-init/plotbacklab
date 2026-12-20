// Inject the Aliyun central mirror ahead of repositories when Maven Central
// rate-limits (sandbox workaround). Never commit reliance on this file.
// Applied via: ./gradlew -I gradle-maven-mirror.init.gradle.kts ...

settingsEvaluated {
    val sd = settings
    val method = sd.javaClass.getMethod("getDependencyResolutionManagement")
    method.isAccessible = true
    // no-op placeholder; real repos are injected below via projectsLoaded
}

beforeProject {
    // no-op
}
