import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.KotlinJvm
import com.vanniktech.maven.publish.SourcesJar
import org.gradle.kotlin.dsl.invoke
import org.gradle.kotlin.dsl.named
import org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import java.net.URI
import java.util.Properties
import kotlin.apply
import kotlin.collections.component1
import kotlin.collections.component2

buildscript {
    dependencies {
        constraints {
            // Kover's coverage reporter still pulls freemarker 2.3.32, which has a known
            // vulnerability; this lifts it to the fixed version from the version catalog.
            classpath(libs.freemarker)
        }
    }
}

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.dokka)
    alias(libs.plugins.dokka.javadoc)
    alias(libs.plugins.ksp)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
    alias(libs.plugins.sonarqube)
    alias(libs.plugins.maven.publish)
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

// Maven Local is for local development only (for example, trying an unreleased build of a
// dependency). Turn it on with -PuseMavenLocal=true or useMavenLocal=true in
// ~/.gradle/gradle.properties. It only serves org.khorum artifacts, so nothing else can be
// swapped in from ~/.m2.
val useMavenLocal = providers.gradleProperty("useMavenLocal").map { it.toBoolean() }.getOrElse(false)

sharedRepositories()

dependencies {
    implementation(kotlin("stdlib"))
    implementation(libs.kotlin.reflect)

    testImplementation(kotlin("test")) // Kotlin’s own assert functions, optional but handy
    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test> {
    useJUnitPlatform()
}

detekt {
    source.setFrom("src/main/kotlin")
}

kotlin {
    // Consumers on an older Kotlin can only read classes compiled for their version or the one
    // after it, so the published classes and the kotlin-stdlib they pull in stay on
    // kotlin-consumer from the version catalog, whatever Kotlin version builds this project.
    val consumerKotlin = libs.versions.kotlin.consumer.get()
    coreLibrariesVersion = consumerKotlin
    compilerOptions {
        apiVersion = KotlinVersion.fromVersion(consumerKotlin.substringBeforeLast('.'))
        languageVersion = KotlinVersion.fromVersion(consumerKotlin.substringBeforeLast('.'))
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

fun Project.sharedRepositories() {
    repositories {
        if (useMavenLocal) {
            mavenLocal {
                content { includeGroupByRegex("org\\.khorum(\\..*)?") }
            }
        }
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


dokka {
    dokkaSourceSets.named("main") {
        documentedVisibilities(
            VisibilityModifier.Public,
            VisibilityModifier.Protected,
            VisibilityModifier.Internal,
            VisibilityModifier.Private,
        )
        skipDeprecated.set(true)
        jdkVersion.set(17)
        sourceLink {
            remoteUrl("https://github.com/khorum-tech/konstellation-meta-dsl")
            remoteLineSuffix.set("#L")
            localDirectory.set(project.projectDir)
        }
    }
}

mavenPublishing {
    // Builds the -sources.jar and the Dokka -javadoc.jar that Maven Central requires.
    configure(
        KotlinJvm(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationJavadoc"),
            sourcesJar = SourcesJar.Sources(),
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