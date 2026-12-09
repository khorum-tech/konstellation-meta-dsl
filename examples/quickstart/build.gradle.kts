plugins {
    kotlin("jvm")
    id("com.google.devtools.ksp")
    application
}

// Versions come from -Pquickstart.* properties; see settings.gradle.kts.
fun quickstartVersion(name: String): String = providers.gradleProperty("quickstart.$name").orNull
    ?: error("Pass -Pquickstart.$name=VERSION (see settings.gradle.kts)")

dependencies {
    implementation("org.khorum.oss.konstellation:konstellation-meta-dsl:${quickstartVersion("metaDsl")}")
    ksp("org.khorum.oss.konstellation:konstellation-dsl:${quickstartVersion("dsl")}")
}

kotlin {
    jvmToolchain(21)
}

ksp {
    arg("projectRootClasspath", "com.example.app")
    arg("dslBuilderClasspath", "com.example.app")
    arg("dslMarkerClass", "com.example.app.AppDsl")
}

application {
    mainClass = "com.example.app.MainKt"
}
