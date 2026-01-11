plugins {
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    java
}

dependencies {
    // Spring Boot
    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.actuator)

    // Our common modules
    implementation(project(":common:common-domain"))
    implementation(project(":common:common-kafka"))
    implementation(project(":common:common-api"))
    implementation(project(":common:common-config-client"))

    // TDLib (Telegram Database Library)
    implementation(libs.tdlight.java)
    // Native libraries for Linux with OpenSSL 3.x
    implementation(libs.tdlight.natives) {
        artifact {
            classifier = "linux_amd64_gnu_ssl3"
        }
    }

    // Kafka
    implementation(libs.bundles.kafka)

    // MinIO
    implementation(libs.minio)

    // Observability
    implementation(libs.bundles.observability.metrics)
    implementation(libs.bundles.logging)

    // Documentation
    implementation(libs.springdoc.openapi.ui)

    // Utilities
    implementation(libs.guava)
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)

    // Testing
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.kafka.test)
    testImplementation(libs.testcontainers.kafka)
    testImplementation(libs.testcontainers.minio)
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    enabled = true
}

tasks.named<Jar>("jar") {
    enabled = false
}
