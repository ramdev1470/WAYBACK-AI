plugins {
    id("com.android.application")
}

val mapTilerApiKey = providers
    .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
    .asText
    .map { propertiesText ->
        propertiesText.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("MAPTILER_API_KEY=") }
            ?.substringAfter("=")
            ?.trim()
            .orEmpty()
    }
    .getOrElse("")

android {
    namespace = "ai.wayback.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "ai.wayback.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "MAPTILER_API_KEY", "\"$mapTilerApiKey\"")
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation("org.maplibre.gl:android-sdk:13.7.1")
}
