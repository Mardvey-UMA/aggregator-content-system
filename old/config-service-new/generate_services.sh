#!/bin/bash

# Script to generate complete service structure

SERVICES=("config-service-new" "content-parser-service-new" "content-aggregator-service-new")

for SERVICE in "${SERVICES[@]}"; do
    echo "Creating structure for $SERVICE..."
    
    # Create directories
    mkdir -p "$SERVICE/src/main/java/com/contentagg"
    mkdir -p "$SERVICE/src/main/resources/changelog/migrations"
    mkdir -p "$SERVICE/src/main/proto"
    mkdir -p "$SERVICE/src/test/java"
    
    # Create settings.gradle.kts
    echo "rootProject.name = \"${SERVICE%-new}\"" > "$SERVICE/settings.gradle.kts"
    
    # Create .gitignore
    cat > "$SERVICE/.gitignore" << 'EOF'
.gradle/
build/
*.log
.env
.idea/
.vscode/
.DS_Store
EOF
    
    # Create basic Application.java
    case "$SERVICE" in
        "config-service-new")
            mkdir -p "$SERVICE/src/main/java/com/contentagg/config"
            cat > "$SERVICE/src/main/java/com/contentagg/config/ConfigServiceApplication.java" << 'JAVA'
package com.contentagg.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ConfigServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ConfigServiceApplication.class, args);
    }
}
JAVA
            ;;
        "content-parser-service-new")
            mkdir -p "$SERVICE/src/main/java/com/contentagg/parser"
            cat > "$SERVICE/src/main/java/com/contentagg/parser/ContentParserServiceApplication.java" << 'JAVA'
package com.contentagg.parser;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableCaching
@EnableScheduling
public class ContentParserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ContentParserServiceApplication.class, args);
    }
}
JAVA
            ;;
        "content-aggregator-service-new")
            mkdir -p "$SERVICE/src/main/java/com/contentagg/aggregator"
            cat > "$SERVICE/src/main/java/com/contentagg/aggregator/ContentAggregatorServiceApplication.java" << 'JAVA'
package com.contentagg.aggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableCaching
@EnableScheduling
public class ContentAggregatorServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ContentAggregatorServiceApplication.class, args);
    }
}
JAVA
            ;;
    esac
    
    echo "✓ $SERVICE structure created"
done

echo ""
echo "=========================================="
echo "Services structure generated successfully!"
echo "=========================================="
