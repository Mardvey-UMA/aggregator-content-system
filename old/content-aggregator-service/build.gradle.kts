plugins {
    id("org.springframework.boot")
    id("io.spring.dependency-management")
    java
}

dependencies {
    // Spring Boot
    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.actuator)

    // Our common modules
    implementation(project(":common:common-domain"))
    implementation(project(":common:common-kafka"))
    implementation(project(":common:common-api"))

    // Kafka
    implementation(libs.bundles.kafka)

    // Database
    implementation(libs.postgresql)
    implementation(libs.flyway.core)
    implementation(libs.flyway.database.postgresql)
    // NOTE: hibernate-types-60 has compatibility issues with Hibernate 6.4+
    // Using Hibernate's native @JdbcTypeCode instead for JSONB support
    // implementation("com.vladmihalcea:hibernate-types-60:2.21.1")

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
    testImplementation(libs.testcontainers.junit.jupiter)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.testcontainers.kafka)
    testImplementation("org.awaitility:awaitility:4.2.0")
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    enabled = true
}

tasks.named<Jar>("jar") {
    enabled = false
}
