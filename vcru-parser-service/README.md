# VC.ru Parser Service

Parser service for collecting articles from VC.ru using their hidden REST API with block-based content parsing.

## Features

- **Block-Based Content Parsing**: Handles VC.ru's unique block content model (text, header, quote, media, list)
- **Infinite Scroll Pagination**: Uses `lastId` parameter for efficient pagination
- **Leonardo CDN Integration**: Extracts and downloads images from Leonardo CDN
- **Virtual Threads**: Leverages Java Virtual Threads for efficient I/O operations
- **Kafka Publishing**: Publishes parsed articles to Kafka topics
- **MinIO Storage**: Stores downloaded media in S3-compatible storage
- **Config Service Integration**: Dynamically fetches and manages parsing sources

## Architecture

```
┌─────────────────────────────────────────────────────┐
│            VC.ru Parser Service (8084)              │
├─────────────────────────────────────────────────────┤
│                                                     │
│  ┌──────────────┐    ┌──────────────────────┐     │
│  │ SourceManager├────►│    SourcePoller      │     │
│  └──────────────┘    └──────────┬───────────┘     │
│         ▲                        │                  │
│         │                        │                  │
│  ┌──────┴──────┐         ┌──────▼───────┐          │
│  │ConfigClient │         │VcruApiClient │          │
│  └─────────────┘         └──────┬───────┘          │
│                                  │                  │
│                          ┌───────▼──────┐           │
│                          │VcruBlockParser│          │
│                          └──────┬───────┘           │
│                                 │                   │
│                          ┌──────▼──────────┐        │
│                          │ArticleProcessor│         │
│                          └────────┬────────┘        │
│                                   │                 │
│  ┌───────────────┐               │                 │
│  │MediaDownloader├───────────────┘                 │
│  └───────┬───────┘                                 │
│          │                                          │
│   ┌──────▼──┐         ┌──────────────────┐        │
│   │  MinIO  │         │KafkaPublisher    │        │
│   └─────────┘         └──────────────────┘        │
│                                │                   │
└─────────────────────────────────┼───────────────────┘
                                  │
                                  ▼
                            [Kafka: raw-content-vcru]
```

## VC.ru API

Base URL: `https://api.vc.ru`

### Endpoints

1. **Get Subsite Info** - Resolve username to subsite ID
   ```
   GET /v2.7/subsite?uri={username}&markdown=false
   ```

2. **Get Timeline** - Fetch article list with pagination
   ```
   GET /v2.8/timeline?subsitesIds={id}&sorting=new&lastId={lastId}&markdown=false
   ```

3. **Get Article** - Fetch full article with blocks
   ```
   GET /v1.9/entry/{articleId}
   ```

### Block Types

VC.ru uses a block-based content model:

- **text**: Plain text content
- **header**: Heading with level (1-6)
- **quote**: Blockquote
- **media**: Image gallery with multiple images
- **image**: Single embedded image
- **list**: Ordered/unordered list

### Image URLs

Images are stored on Leonardo CDN:
```
Format: https://leonardo.osnova.io/{uuid}/
```

UUIDs are extracted from block data:
```json
{
  "type": "media",
  "data": {
    "items": [{
      "image": {
        "data": {
          "uuid": "abc123-def456-..."
        }
      }
    }]
  }
}
```

## Configuration

### application.yml

```yaml
server:
  port: 8084

vcru:
  api:
    base-url: https://api.vc.ru
    timeout: 10s
    rate-limit: 30  # requests per minute
  html:
    user-agent: ContentAggregator/1.0

minio:
  endpoint: http://localhost:9000
  bucket-name: vcru-media

kafka:
  topics:
    raw-content: raw-content-vcru
```

### Source Configuration

Create a source via Config Service API:

```bash
curl -X POST http://localhost:8081/api/v1/sources \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "VC.ru - User",
    "sourceType": "VCRU_USER",
    "config": {
      "username": "artem",
      "downloadMedia": true,
      "pollInterval": 300,
      "maxPages": 2,
      "sorting": "new"
    }
  }'
```

**Config Parameters:**
- `username` (required): VC.ru username or company URI
- `downloadMedia` (default: true): Whether to download images
- `pollInterval` (default: 300): Seconds between polls
- `maxPages` (default: 1): Max pages to fetch per poll
- `sorting` (default: "new"): Sort order (new, hotness, day, week, month)

## Building

```bash
# Build service
./gradlew :vcru-parser-service:build

# Build without tests
./gradlew :vcru-parser-service:build -x test

# Run locally
./gradlew :vcru-parser-service:bootRun
```

## Running

### Prerequisites

1. **Config Service** (port 8081) - Source configuration
2. **Kafka** (port 9092) - Message broker
3. **MinIO** (port 9000) - Object storage

### Start Service

```bash
java -jar vcru-parser-service/build/libs/vcru-parser-service-0.1.0-SNAPSHOT.jar
```

### Health Check

```bash
curl http://localhost:8084/actuator/health
```

Expected response:
```json
{
  "status": "UP",
  "components": {
    "vcruParser": {
      "status": "UP",
      "details": {
        "service": "vcru-parser",
        "activeSources": 1
      }
    }
  }
}
```

## API Endpoints

- `GET /actuator/health` - Health check
- `GET /actuator/metrics` - Metrics
- `GET /actuator/prometheus` - Prometheus metrics
- `GET /actuator/info` - Service info

## Key Components

### VcruApiClient
Handles HTTP communication with VC.ru API:
- Subsite info resolution
- Timeline pagination (lastId)
- Full article fetching
- Retry logic for 5xx errors
- Rate limiting

### VcruBlockParser
Parses VC.ru's block-based content:
- Extracts text from blocks
- Extracts image URLs from media blocks
- Converts blocks to plain text
- Handles all block types

### SourcePoller
Polls VC.ru API periodically:
- Resolves username to subsite ID
- Fetches timeline with pagination
- Processes articles in Virtual Threads
- Handles rate limiting

### ArticleProcessor
Processes articles for Kafka:
- Extracts text and images from blocks
- Downloads media to MinIO
- Calculates content hash
- Publishes to Kafka
- Idempotency checking

## Testing

```bash
# Run tests
./gradlew :vcru-parser-service:test

# Integration tests
./gradlew :vcru-parser-service:integrationTest
```

## Reference

Python reference implementation: `.claude/context/examples/vcru/vc_parser.py`

Key differences from Python version:
- Java Virtual Threads instead of threading
- Spring Boot WebFlux for reactive HTTP
- Kafka instead of file output
- MinIO for media storage
- Block parsing with type-safe DTOs

## Monitoring

### Metrics

Available via `/actuator/metrics`:
- `vcru.articles.processed` - Articles processed count
- `vcru.api.requests` - API requests count
- `vcru.media.downloaded` - Media files downloaded

### Logging

```yaml
logging:
  level:
    com.contentagg.vcru: DEBUG
    org.springframework.web.reactive: DEBUG
```

## Troubleshooting

### No articles processed

1. Check source configuration in Config Service
2. Verify username exists on VC.ru
3. Check VC.ru API is accessible
4. Review logs for API errors

### Images not downloading

1. Check MinIO is running and accessible
2. Verify bucket exists: `vcru-media`
3. Check Leonardo CDN URLs are valid
4. Review `downloadMedia` config setting

### Duplicate articles

- Idempotency is checked via content hash
- Hash format: `vcru:{articleId}:{title}`
- Duplicates are logged and skipped

## License

Internal use only - Content Aggregation System
