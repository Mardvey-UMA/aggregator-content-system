val javaVersion: String by project
val postgresqlVersion: String by project
val hikariVersion: String by project
val liquibaseVersion: String by project
val jooqVersion: String by project
val springKafkaVersion: String by project
val kafkaClientsVersion: String by project
val protobufVersion: String by project
val grpcVersion: String by project
val lombokVersion: String by project
val redissonVersion: String by project
val springDataRedisVersion: String by project
val apacheHttpClient5Version: String by project
val guavaVersion: String by project
val commonsCodecVersion: String by project
val caffeineVersion: String by project
val slf4jVersion: String by project
val logbackVersion: String by project
val micrometerVersion: String by project
val springdocOpenapiVersion: String by project
val testcontainersVersion: String by project
val awaitilityVersion: String by project
val jacksonVersion: String by project
val hibernateValidatorVersion: String by project
val okhttpVersion: String by project
val jsoupVersion: String by project
val romeVersion: String by project
val wiremockVersion: String by project

plugins {
    java
    id("org.springframework.boot") version "3.5.6"
    id("io.spring.dependency-management") version "1.1.7"
    id("nu.studer.jooq") version "9.0"
    id("com.google.protobuf") version "0.9.4"
}

group = "com.contentagg"
version = "0.1.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

// JOOQ source sets for generated code
sourceSets {
    main {
        proto {
            srcDir("src/main/proto")
        }
        java {
            srcDirs("src/main/generated/jooq", "build/generated/source/proto/main/java")
        }
    }
}

repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
    maven { url = uri("https://packages.confluent.io/maven/") }
}

dependencies {
    // Spring Boot Starters
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-cache")

    // Database
    implementation("org.postgresql:postgresql:${postgresqlVersion}")
    implementation("com.zaxxer:HikariCP:${hikariVersion}")
    implementation("org.liquibase:liquibase-core:${liquibaseVersion}")
    implementation("org.springframework.boot:spring-boot-starter-quartz")
    implementation("org.jooq:jooq:${jooqVersion}")

    // Redis
    implementation("org.springframework.boot:spring-boot-starter-data-redis")
    implementation("org.redisson:redisson-spring-boot-starter:${redissonVersion}")

    // HTTP Clients
    implementation("org.apache.httpcomponents.client5:httpclient5:${apacheHttpClient5Version}")

    // Kafka
    implementation("org.springframework.kafka:spring-kafka:${springKafkaVersion}")
    implementation("org.apache.kafka:kafka-clients:${kafkaClientsVersion}")

    // Protobuf
    implementation("com.google.protobuf:protobuf-java:${protobufVersion}")
    implementation("io.confluent:kafka-protobuf-serializer:7.5.1")

    // JSON Serialization (replacing Protobuf)
    implementation("com.fasterxml.jackson.core:jackson-databind:${jacksonVersion}")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:${jacksonVersion}")

    // HTTP Clients
    implementation("com.squareup.okhttp3:okhttp:${okhttpVersion}")

    // HTML Parsing
    implementation("org.jsoup:jsoup:${jsoupVersion}")

    // RSS/Atom Parsing
    implementation("com.rometools:rome:${romeVersion}")

    // Utilities
    // Lombok removed - incompatible with Java 25
    implementation("com.google.guava:guava:${guavaVersion}")
    implementation("commons-codec:commons-codec:${commonsCodecVersion}")
    implementation("com.github.ben-manes.caffeine:caffeine:${caffeineVersion}")

    // Logging
    implementation("org.slf4j:slf4j-api:${slf4jVersion}")
    implementation("ch.qos.logback:logback-classic:${logbackVersion}")

    // Observability
    implementation("io.micrometer:micrometer-core:${micrometerVersion}")
    implementation("io.micrometer:micrometer-registry-prometheus:${micrometerVersion}")

    // Documentation
    implementation("org.springdoc:springdoc-openapi-starter-webmvc-ui:${springdocOpenapiVersion}")

    // Testing
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.kafka:spring-kafka-test")
    testImplementation("com.h2database:h2:2.2.224")
    testImplementation("org.jooq:jooq-codegen:${jooqVersion}")
    testImplementation("org.testcontainers:postgresql:${testcontainersVersion}")
    testImplementation("org.testcontainers:kafka:${testcontainersVersion}")
    testImplementation("org.wiremock:wiremock:${wiremockVersion}")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
}

tasks.withType<Copy> {
    duplicatesStrategy = org.gradle.api.file.DuplicatesStrategy.INCLUDE
}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar") {
    enabled = true
}

tasks.named<Jar>("jar") {
    enabled = false
}

// jOOQ Codegen Configuration
jooq {
    version.set("3.19.26")

    configurations {
        create("main") {
            generateSchemaSourceOnCompilation.set(false)

            jooqConfiguration.apply {
                logging = org.jooq.meta.jaxb.Logging.WARN

                jdbc.apply {
                    url = "jdbc:postgresql://localhost:5433/parser_service_db"
                    user = "postgres"
                    password = "postgres"
                }

                generator.apply {
                    database.apply {
                        name = "org.jooq.meta.postgres.PostgresDatabase"
                        inputSchema = "public"
                        includes = ".*"
                    }

                    generate.apply {
                        isJavaTimeTypes = true
                        isPojos = true
                        isDaos = false
                        isFluentSetters = true
                    }

                    target.apply {
                        packageName = "com.contentagg.parser.db"
                        directory = "src/main/generated/jooq"
                    }
                }
            }
        }
    }
}

dependencies {
    jooqGenerator("org.postgresql:postgresql:${postgresqlVersion}")
}

// Apply Liquibase migrations task
tasks.register<JavaExec>("update") {
    group = "database"
    description = "Apply Liquibase migrations"

    mainClass.set("liquibase.integration.commandline.Main")
    classpath = sourceSets["main"].runtimeClasspath
    args = listOf(
        "--url=jdbc:postgresql://localhost:5433/parser_service_db",
        "--username=postgres",
        "--password=postgres",
        "update"
    )
}

// Task for migrations + jOOQ generation
tasks.register("dbSetup") {
    group = "database"
    description = "Apply Liquibase migrations and generate jOOQ classes"

    dependsOn("update")           // 1. Apply migrations
    finalizedBy("generateJooq")   // 2. Generate jOOQ classes
}

// Protobuf configuration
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
