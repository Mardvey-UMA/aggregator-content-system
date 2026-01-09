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

plugins {
    java
    id("org.springframework.boot") version "3.5.6"
    id("io.spring.dependency-management") version "1.1.7"
    id("nu.studer.jooq") version "8.2.1"
}

group = "com.contentagg"
version = "0.1.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

// JOOQ source sets - uncomment when JOOQ code generation is enabled
// sourceSets {
//     main {
//         java {
//             srcDirs("src/main/generated/jooq")
//         }
//     }
// }

repositories {
    mavenCentral()
}

dependencies {
    // Spring Boot Starters
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-quartz")

    // Database
    implementation("org.postgresql:postgresql:${postgresqlVersion}")
    implementation("com.zaxxer:HikariCP:${hikariVersion}")
    implementation("org.liquibase:liquibase-core:${liquibaseVersion}")
    // JOOQ - uncomment when JOOQ code generation is enabled
    // implementation("org.jooq:jooq:${jooqVersion}")
    // jooqGenerator("org.jooq.meta.extensions.ddl.DDLDatabase")

    // Kafka
    implementation("org.springframework.kafka:spring-kafka:${springKafkaVersion}")
    implementation("org.apache.kafka:kafka-clients:${kafkaClientsVersion}")

    // Serialization
    implementation("com.fasterxml.jackson.core:jackson-databind:${jacksonVersion}")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:${jacksonVersion}")

    // Validation
    implementation("org.hibernate.validator:hibernate-validator:${hibernateValidatorVersion}")

    // Utilities
    // Lombok removed - not used and incompatible with Java 25
    // compileOnly("org.projectlombok:lombok:${lombokVersion}")
    // annotationProcessor("org.projectlombok:lombok:${lombokVersion}")
    implementation("com.google.guava:guava:${guavaVersion}")
    implementation("commons-codec:commons-codec:${commonsCodecVersion}")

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
    testImplementation("org.testcontainers:postgresql:${testcontainersVersion}")
    testImplementation("org.testcontainers:junit-jupiter:${testcontainersVersion}")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-parameters")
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

// JOOQ Configuration - commented out until JOOQ code generation is needed
// The project uses JPA for now. To generate JOOQ code:
// 1. Start PostgreSQL database
// 2. Run: ./gradlew generateJooq
//
// jooq {
//     configurations {
//         create("main") {
//             generateSchemaSourceOnCompilation.set(false)
//             jooqConfiguration {
//                 logging = org.jooq.meta.jaxb.Logging.WARN
//
//                 generator {
//                     database {
//                         name = "org.jooq.meta.PostgreSQLDatabase"
//                         url = "jdbc:postgresql://localhost:5432/config_db"
//                         username = "config_user"
//                         password = "config_password"
//                         schema = "public"
//                     }
//
//                     generate {
//                         isPojos = true
//                         isDaos = false
//                         isRecords = true
//                         isImmutablePojos = true
//                         isFluentSetters = true
//                         isJavaTimeTypes = true
//                     }
//
//                     target {
//                         packageName = "com.contentagg.config.db"
//                         directory = "src/main/generated/jooq"
//                     }
//                 }
//             }
//         }
//     }
// }
