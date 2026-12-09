// A standalone consumer of the published Konstellation artifacts. CI builds and runs it so the
// README quick start keeps working. Versions are not written here: CI reads them from the real
// sources (gradle/libs.versions.toml, this repository's latest release tag and the latest
// konstellation-dsl release on Maven Central) and passes them as -Pquickstart.* properties.
// To run it by hand:
//   ./gradlew -p examples/quickstart run -Pquickstart.kotlin=... -Pquickstart.ksp=... \
//       -Pquickstart.metaDsl=... -Pquickstart.dsl=...
pluginManagement {
    fun version(name: String): String = providers.gradleProperty("quickstart.$name").orNull
        ?: error("Pass -Pquickstart.$name=VERSION (see the comment at the top of this file)")

    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
    plugins {
        kotlin("jvm") version version("kotlin")
        id("com.google.devtools.ksp") version version("ksp")
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "konstellation-quickstart"
