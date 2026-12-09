plugins {
    kotlin("jvm") version "2.1.20"
    id("com.google.devtools.ksp") version "2.1.20-1.0.32"
    application
}

dependencies {
    implementation("org.khorum.oss.konstellation:konstellation-meta-dsl:1.0.16")
    ksp("org.khorum.oss.konstellation:konstellation-dsl:2.0.15")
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
