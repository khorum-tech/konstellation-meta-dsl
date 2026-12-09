// A standalone consumer of the published Konstellation artifacts. CI builds and runs it so the
// README quick start keeps working. Run it with: ./gradlew -p examples/quickstart run
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "konstellation-quickstart"
