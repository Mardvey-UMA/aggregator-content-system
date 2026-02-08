import nu.studer.gradle.jooq.JooqEdition
import org.jooq.meta.jaxb.ForcedType

val javaVersion: String by project
val postgresqlVersion: String by project
val jooqVersion: String by project
val guavaVersion: String by project
val caffeineVersion: String by project
val springmockkVersion: String by project
val protobufVersion: String by project

plugins {
    java
    id("org.springframework.boot") version "4.0.1"
    id("io.spring.dependency-management") version "1.1.7"
    id("com.google.protobuf") version "0.9.4"
    id("nu.studer.jooq") version "9.0"
}

group = "com.contentagg"
version = "0.1.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

sourceSets {
    main {
        java {
            srcDirs("src/main/generated/jooq")
        }
    }
}

repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
    maven { url = uri("https://packages.confluent.io/maven/") }
}

dependencies {

    // jooq
    implementation("org.jooq:jooq"){
        version{
            strictly(jooqVersion)
        }
    }

    configurations.all {
        exclude(group = "org.springframework.boot", module = "spring-boot-starter-logging")
    }

    // Spring Boot Starters
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-jooq")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-log4j2")
    implementation("org.springframework.boot:spring-boot-starter-cache")
    implementation("org.springframework.boot:spring-boot-starter-quartz")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-kafka")
    implementation("org.springframework.boot:spring-boot-starter-liquibase")
    implementation("org.springframework.boot:spring-boot-starter-webclient")

    // Production-ready Starters (новые в Spring Boot 4.0)
    implementation("org.springframework.boot:spring-boot-starter-micrometer-metrics")
    implementation("org.springframework.boot:spring-boot-starter-opentelemetry")

    // Serialization - Jackson 3 управляется Spring Boot 4.0 автоматически

    // Protobuf
    implementation("com.google.protobuf:protobuf-java:${protobufVersion}")
    implementation("io.confluent:kafka-protobuf-serializer:7.5.1")

    // Utilities
    implementation("com.google.guava:guava:${guavaVersion}")
    implementation("com.github.ben-manes.caffeine:caffeine:${caffeineVersion}")

    // Documentation - Springdoc OpenAPI 3.x для Spring Boot 4.0
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:2.7.0")

    // other
    runtimeOnly("org.postgresql:postgresql:${postgresqlVersion}")
    jooqGenerator("org.postgresql:postgresql:${postgresqlVersion}")

    // Testing
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-starter-jooq-test")
    testImplementation("org.springframework.boot:spring-boot-starter-kafka-test")
    testImplementation("org.springframework.boot:spring-boot-starter-cache-test")
    testImplementation("org.springframework.boot:spring-boot-starter-quartz-test")
    testImplementation("org.springframework.boot:spring-boot-starter-liquibase-test")
    testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webclient-test")
    testImplementation("org.springframework.boot:spring-boot-starter-micrometer-metrics-test")
    testImplementation("org.springframework.boot:spring-boot-starter-opentelemetry-test")

    // mockk
    testImplementation("com.ninja-squad:springmockk:${springmockkVersion}")

    // Testcontainers
    testImplementation(platform("org.testcontainers:testcontainers-bom:2.0.3"))
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testImplementation("org.testcontainers:testcontainers-mockserver")
    testImplementation("org.testcontainers:testcontainers-kafka")
    testImplementation("org.testcontainers:testcontainers-localstack")
    testImplementation("org.mock-server:mockserver-netty-no-dependencies:5.15.0")

}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.named<Jar>("jar") {
    enabled = false
}

jooq {
    version.set(jooqVersion)
    edition.set(JooqEdition.OSS)

    configurations {
        create("main") {
            generateSchemaSourceOnCompilation.set(false)

            jooqConfiguration.apply {
                logging = org.jooq.meta.jaxb.Logging.WARN

                jdbc.apply {
                    driver = "org.postgresql.Driver"
                    url = "jdbc:postgresql://localhost:5432/content_agg_db"
                    user = "postgres"
                    password = "postgres"
                }

                generator.apply {
                    name = "org.jooq.codegen.JavaGenerator"

                    database.apply {
                        name = "org.jooq.meta.postgres.PostgresDatabase"
                        inputSchema = "aggregator"
                        recordTimestampFields = "date_last_change"
                        excludes = "databasechangelog|databasechangeloglock"

                        forcedTypes = listOf(
                            ForcedType().apply {
                                userType = "java.util.Map<java.lang.String, java.lang.String>"
                                converter = "com.contentagg.aggregator.utils.jooq.JsonbToMapConverter"
                                includeExpression = ".*"
                                includeTypes = "JSONB?"
                            }
                        )
                    }

                    generate.apply {
                        isDaos = true
                        isRecordsImplementingRecordN = true
                    }

                    target.apply {
                        packageName = "com.contentagg.aggregator.db"
                        directory = "src/generated/java"
                    }

                    strategy.apply {
                        name = "org.jooq.codegen.DefaultGeneratorStrategy"
                    }
                }
            }
        }
    }
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:${protobufVersion}"
    }

    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                named("java") {
                    option("lite")
                }
            }
        }
    }
}
