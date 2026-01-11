plugins {
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    java
}

dependencies {
    // Spring Boot - Web + Actuator
    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.actuator)

    // Spring Boot WebFlux - for WebClient (HTTP REST client)
    implementation(libs.spring.boot.starter.webflux)

    // Our common modules
    implementation(project(":common:common-domain"))
    implementation(project(":common:common-kafka"))
    implementation(project(":common:common-api"))
    implementation(project(":common:common-config-client"))

    // HTML parsing - JSoup for fallback HTML scraping
    implementation(libs.jsoup)

    // Kafka
    implementation(libs.bundles.kafka)

    // MinIO - S3-compatible object storage
    implementation(libs.minio)

    // Observability - Metrics (Prometheus) & Logging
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
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(libs.testcontainers.kafka)
    testImplementation(libs.testcontainers.minio)
    testImplementation("org.awaitility:awaitility:4.2.0")
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    enabled = true
}

tasks.named<Jar>("jar") {
    enabled = false
}
