plugins {
    `java-library`
}

dependencies {
    // Kafka
    api(rootProject.libs.kafka.clients)

    // Protobuf
    api(rootProject.libs.protobuf.java)

    // Logging
    implementation(rootProject.libs.slf4j.api)

    // Common API (for Protobuf messages)
    implementation(project(":common:common-api"))

    // Testing
    testImplementation(rootProject.libs.junit.jupiter)
    testImplementation(rootProject.libs.assertj.core)
    testImplementation(rootProject.libs.mockito.core)
    testImplementation(rootProject.libs.mockito.junit.jupiter)
}

tasks.test {
    useJUnitPlatform()
}
