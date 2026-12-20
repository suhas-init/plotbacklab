plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "org.plotback.lab"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    bundle { language { enableSplit = false } }

    defaultConfig {
        applicationId = "org.plotback.lab"
        minSdk = 26
        targetSdk = 36
        versionCode = 9
        versionName = "0.9.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

kotlin { jvmToolchain(21) }
kotlin.compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.camera:camera-camera2:1.5.1")
    implementation("androidx.camera:camera-lifecycle:1.5.1")
    implementation("androidx.camera:camera-view:1.5.1")
    implementation("com.google.mlkit:genai-prompt:1.0.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
}

// Robolectric resolves Android framework jars in the test JVM, outside Gradle's downloader.
tasks.withType<Test>().configureEach {
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    listOf("https.proxyHost", "https.proxyPort", "javax.net.ssl.trustStore").forEach { key ->
        System.getProperty(key)?.let { systemProperty(key, it) }
    }
    systemProperty("user.home", gradle.gradleUserHomeDir.resolve("android-test-home").absolutePath)
}

// Demo frames are opt-in test output. The renderer is never packaged with the app.
providers.gradleProperty("demoFrames").orNull?.let { folder ->
    android.sourceSets.getByName("test").java.srcDir("../tools/demo")
    tasks.withType<Test>().configureEach {
        systemProperty("demoFrames", folder)
        outputs.upToDateWhen { false }
    }
}

// Keep the base APK small. tools/offline-english.sh supplies checked assets for the optional build.
val englishAssets = providers.gradleProperty("englishAssets").orNull
android.sourceSets.getByName("main").apply {
    if (englishAssets == null) java.srcDir("src/platform/java")
    else {
        java.srcDir("src/vosk/java")
        assets.srcDir(englishAssets)
        assets.srcDir("src/vosk/assets")
    }
}
if (englishAssets != null) {
    dependencies {
        implementation("net.java.dev.jna:jna:5.18.1@aar")
        implementation("com.alphacephei:vosk-android:0.3.75@aar")
    }
}
