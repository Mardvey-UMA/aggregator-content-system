rootProject.name = "content-aggregation-system"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

// Common modules - shared libraries
include(
    "common:common-domain",
    "common:common-kafka",
    "common:common-config-client",
    "common:common-api"
)

// Microservices
include(
    "config-service",
    "telegram-parser-service",
    "habr-parser-service",
    "vcru-parser-service",
    "rss-parser-service",
    "content-aggregator-service"
)
