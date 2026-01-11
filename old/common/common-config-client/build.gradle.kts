plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

dependencies {
    // Common modules - shared domain models
    api(project(":common:common-domain"))

    // Spring Web for RestTemplate
    implementation("org.springframework:spring-web:6.1.2")
    implementation("org.springframework:spring-context:6.1.2")

    // HTTP Client
    implementation("org.apache.httpcomponents.client5:httpclient5:5.3")

    // Resilience4j for retry + circuit breaker
    implementation("io.github.resilience4j:resilience4j-retry:2.1.0")
    implementation("io.github.resilience4j:resilience4j-circuitbreaker:2.1.0")

    // Caffeine cache - high performance caching
    implementation("com.github.ben-manes.caffeine:caffeine:3.1.8")

    // JSON parsing with Java 8 time support
    implementation("com.fasterxml.jackson.core:jackson-databind:2.16.0")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.16.0")

    // Logging
    implementation("org.slf4j:slf4j-api:2.0.9")

    // Testing
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.1")
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.10.1")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.10.1")
    testImplementation("org.assertj:assertj-core:3.24.2")
    testImplementation("org.mockito:mockito-core:5.8.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.8.0")
    testImplementation("org.awaitility:awaitility:4.2.0")

    // WireMock for HTTP mocking
    testImplementation("com.github.tomakehurst:wiremock-jre8-standalone:2.35.0")

    // Logging implementation for tests
    testImplementation("ch.qos.logback:logback-classic:1.4.14")
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
