plugins {
    java
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.dependency.management) apply false
    alias(libs.plugins.protobuf) apply false
}

allprojects {
    group = "com.contentagg"
    version = "0.1.0-SNAPSHOT"

    repositories {
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
        }
        maven {
            url = uri("https://mvn.mchv.eu/repository/mchv/")
        }
    }
}

subprojects {
    apply(plugin = "java")
    apply(plugin = "io.spring.dependency-management")

    configure<JavaPluginExtension> {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    dependencies {
        val implementation by configurations
        val compileOnly by configurations
        val annotationProcessor by configurations
        val testImplementation by configurations
        val testRuntimeOnly by configurations

        // Lombok for all modules
        compileOnly(rootProject.libs.lombok)
        annotationProcessor(rootProject.libs.lombok)

        // Logging for all modules
        implementation(rootProject.libs.slf4j.api)

        // Common test dependencies for all modules
        testImplementation(rootProject.libs.bundles.testing.unit)
        testRuntimeOnly(rootProject.libs.junit.jupiter.engine)
    }

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(
            listOf(
                "-parameters",
                "-Xlint:unchecked",
                "-Xlint:deprecation"
            )
        )
    }

    tasks.withType<Test> {
        useJUnitPlatform()

        testLogging {
            events("passed", "skipped", "failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            showStandardStreams = false
        }

        maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)

        systemProperty("junit.jupiter.execution.parallel.enabled", "true")
        systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
    }

    tasks.register("printClasspath") {
        doLast {
            configurations.runtimeClasspath.get().files.forEach { file ->
                println(file.absolutePath)
            }
        }
    }
}

tasks.wrapper {
    gradleVersion = "8.5"
    distributionType = Wrapper.DistributionType.ALL
}