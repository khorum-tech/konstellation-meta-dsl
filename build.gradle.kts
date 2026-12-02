import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import org.gradle.kotlin.dsl.invoke
import org.gradle.kotlin.dsl.named
import org.jetbrains.dokka.gradle.DokkaTask
import java.net.URI
import java.util.Properties
import kotlin.apply
import kotlin.collections.component1
import kotlin.collections.component2

plugins {
    kotlin("jvm") version "2.1.20"
    id("org.jetbrains.dokka") version "1.9.20"
    id("com.google.devtools.ksp") version "2.1.20-1.0.32"
    id("io.gitlab.arturbosch.detekt") version "1.23.6"
    id("org.jetbrains.kotlinx.kover") version "0.9.1"
    id("org.sonarqube") version "7.0.0.6105"
    id("com.vanniktech.maven.publish") version "0.34.0"
}

group = "org.khorum.oss.konstellation"
// -Psnapshot=true publishes VERSION-SNAPSHOT to the Central Portal snapshot repository.
val isSnapshot = providers.gradleProperty("snapshot").orNull == "true"
version = file("VERSION").readText().trim() + if (isSnapshot) "-SNAPSHOT" else ""

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

sharedRepositories()

val loggingVersion = "4.0.0-beta-2"
val jupiterApiVersion = "6.0.0-M1"

dependencies {
    implementation(kotlin("stdlib"))
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    implementation("io.github.microutils:kotlin-logging:$loggingVersion")

    testImplementation(kotlin("test")) // Kotlin’s own assert functions, optional but handy
    testImplementation("org.junit.jupiter:junit-jupiter-api:$jupiterApiVersion")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

detekt {
    source.setFrom("src/main/kotlin")
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

fun Project.sharedRepositories() {
    repositories {
        mavenLocal()
        mavenCentral()
        maven { url = uri("https://www.jetbrains.com/intellij-repository/releases") }
    }
}

val secretPropsFile = project.rootProject.file("secret.properties") // update to your secret file under `buildSrc`
val ext = project.extensions.extraProperties
if (secretPropsFile.exists()) {
    secretPropsFile.reader().use {
        Properties().apply { load(it) }
    }.onEach { (name, value) ->
        ext[name.toString()] = value
    }
    project.logger.log(LogLevel.LIFECYCLE, "Secrets loaded from file: $ext")
}


tasks.named<DokkaTask>("dokkaJavadoc") {
    dokkaSourceSets {
        named("main") {
            includeNonPublic.set(true)
            skipDeprecated.set(true)
            jdkVersion.set(17)
            sourceLink {
                val uri: URI = URI.create("https://github.com/khorum-tech/konstellation-meta-dsl")
                this.remoteUrl.set(uri.toURL())
                this.remoteLineSuffix.set("#L")
                this.localDirectory.set(project.projectDir)
            }
        }
    }
}

mavenPublishing {
    // Builds the -sources.jar and the Dokka -javadoc.jar that Maven Central requires.
    configure(
        KotlinJvm(
            javadocJar = JavadocJar.Dokka("dokkaJavadoc"),
            sourcesJar = true,
        )
    )

    coordinates("org.khorum.oss.konstellation", "konstellation-meta-dsl", version.toString())

    // Central Portal upload. Needs the mavenCentralUsername / mavenCentralPassword Gradle
    // properties (a Portal user token). `publishToMavenCentral` uploads and leaves the
    // deployment in the Portal for review; `publishAndReleaseToMavenCentral` also releases it.
    publishToMavenCentral()

    // Central requires signatures. Sign only when a key is supplied (CI passes it as
    // ORG_GRADLE_PROJECT_signingInMemoryKey), so publishToMavenLocal works without one.
    if (!providers.gradleProperty("signingInMemoryKey").orNull.isNullOrBlank()) {
        signAllPublications()
    }

    pom {
        name.set("Konstellation DSL Builder Metadata")
        description.set("Annotations and runtime helpers for use alongside the Konstellation DSL Builder.")
        url.set("https://github.com/khorum-tech/konstellation-meta-dsl")

        licenses {
            license {
                name.set("Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0")
            }
        }

        developers {
            developer {
                id.set("khorum-oss")
                name.set("Khorum OSS Team")
                email.set("khorum.oss@gmail.com")
                organization.set("Khorum OSS")
                organizationUrl.set("https://github.com/khorum-tech")
            }
        }

        scm {
            url.set("https://github.com/khorum-tech/konstellation-meta-dsl")
            connection.set("scm:git:https://github.com/khorum-tech/konstellation-meta-dsl.git")
            developerConnection.set("scm:git:ssh://git@github.com/khorum-tech/konstellation-meta-dsl.git")
        }
    }
}

sonar {
    properties {
        property("sonar.projectKey", "khorum-oss_konstellation-meta-dsl")
        property("sonar.organization", "khorum-oss")
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.coverage.jacoco.xmlReportPaths",
            "${layout.buildDirectory.get()}/reports/kover/report.xml")
    }
}