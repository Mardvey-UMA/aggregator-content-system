plugins {
    `java-library`
    alias(libs.plugins.protobuf)
}

dependencies {
    // Protobuf dependencies
    api(libs.bundles.protobuf)

    // gRPC dependencies (for potential future gRPC support)
    api(libs.grpc.netty)

    // Logging
    implementation(libs.slf4j.api)
}

// Protobuf configuration
protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:3.25.1"
    }
}

// Ensure generated sources are included in the source set
sourceSets {
    main {
        java {
            srcDirs(
                "src/main/java",
                "build/generated/source/proto/main/java"
            )
        }
    }
}

// Make generated sources available to IDEs
tasks.named("processResources") {
    dependsOn("generateProto")
}

tasks.named("compileJava") {
    dependsOn("generateProto")
}

// Clean generated sources
tasks.named("clean") {
    doLast {
        delete("build/generated")
    }
}
