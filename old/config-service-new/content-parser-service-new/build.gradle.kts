plugins {
    java
    id("org.springframework.boot") version "3.2.1"
    id("io.spring.dependency-management") version "1.1.4"
    id("com.google.protobuf") version "0.9.4"
}

group = "com.contentagg"
version = "0.1.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.toVersion("25")
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-quartz")
    
    implementation("org.postgresql:postgresql:42.7.1")
    implementation("org.liquibase:liquibase-core:4.25.1")
    implementation("org.jooq:jooq:3.19.1")
    
    implementation("org.springframework.kafka:spring-kafka:3.1.1")
    implementation("com.google.protobuf:protobuf-java:3.25.1")
    
    compileOnly("org.projectlombok:lombok:1.18.30")
    annotationProcessor("org.projectlombok:lombok:1.18.30")
}

protobuf {
    protoc { artifact = "com.google.protobuf:protoc:3.25.1" }
}
