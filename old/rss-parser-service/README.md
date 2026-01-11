# RSS Parser Service

Universal RSS/Atom feed parser for the Content Aggregation System.

## Overview

The **simplest** parser service in the system:
- ✅ No API authentication required
- ✅ Rome library handles all RSS complexity
- ✅ Standard feed formats (RSS 2.0, Atom, RSS 1.0)
- ✅ Built-in unique identifiers (GUID)
- ✅ Virtual Threads for I/O operations

## Features

- **Universal Feed Support**: RSS 2.0, Atom, RSS 1.0 via Rome library
- **GUID-based Deduplication**: Uses RSS GUID for unique identification
- **Media Extraction**: Images from multiple sources (media:content, enclosures, img tags)
- **Dynamic Source Management**: Config Service integration
- **Kafka Publishing**: Protobuf messages to `raw-content-rss` topic
- **MinIO Storage**: Images uploaded to `rss-media` bucket
- **Health Checks**: `/actuator/health` endpoint

## Architecture

```
RssParserService (Port 8085)
├── Config Client (polling feed sources)
├── Feed Manager (Virtual Threads)
│   └── Feed Pollers (one per feed)
├── RssFeedClient (Rome library)
├── Entry Processor
│   ├── Extract content & media
│   ├── GUID-based deduplication
│   ├── Download images
│   └── Transform to Protobuf
└── Kafka Publisher (raw-content-rss)
```

## Dependencies

- **Rome 2.1.0**: RSS/Atom parsing
- **JSoup**: HTML parsing for image extraction
- **MinIO**: Object storage for media
- **Kafka**: Message publishing
- **Config Client**: Dynamic configuration

## Configuration

```yaml
# application.yml
spring:
  application:
    name: rss-parser-service
  threads:
    virtual:
      enabled: true  # Virtual Threads for I/O

server:
  port: 8085

config:
  service:
    url: http://localhost:8081
    source-type: RSS_FEED

rss:
  client:
    timeout: 15000  # 15 seconds
    user-agent: ContentAggregator/1.0
    max-entries-per-poll: 20

minio:
  bucket-name: rss-media

kafka:
  topics:
    raw-content: raw-content-rss
```

## Running

### Build
```bash
./gradlew :rss-parser-service:build
```

### Run
```bash
./gradlew :rss-parser-service:bootRun
```

### Docker
```bash
./gradlew :rss-parser-service:bootBuildImage
docker run -p 8085:8085 rss-parser-service:0.1.0-SNAPSHOT
```

## Testing

### Add RSS Feed Source

```bash
curl -X POST http://localhost:8081/api/v1/sources \
  -H "Content-Type: application/json" \
  -d '{
    "sourceType": "RSS_FEED",
    "sourceName": "TechCrunch",
    "enabled": true,
    "config": {
      "feedUrl": "https://techcrunch.com/feed/",
      "pollInterval": 300,
      "downloadMedia": true
    }
  }'
```

### Popular RSS Feeds for Testing

```bash
# Technology
TechCrunch: https://techcrunch.com/feed/
The Verge: https://www.theverge.com/rss/index.xml
Ars Technica: https://feeds.arstechnica.com/arstechnica/index

# Russian Tech
Habr All: https://habr.com/ru/rss/all/all/
Habr News: https://habr.com/ru/rss/news/

# Development
Dev.to: https://dev.to/feed
GitHub Blog: https://github.blog/feed/
```

### Verify Kafka Messages

```bash
# Open Kafka UI at http://localhost:8080
# Topic: raw-content-rss
# Should see RawContent Protobuf messages
```

### Health Check

```bash
curl http://localhost:8085/actuator/health

# Expected response:
{
  "status": "UP",
  "components": {
    "rssParser": {
      "status": "UP",
      "details": {
        "service": "rss-parser",
        "activeFeeds": 2
      }
    }
  }
}
```

## Entry Processing Flow

1. **Poll Feed**: Fetch entries from RSS/Atom feed via HTTP
2. **Extract GUID**: Use `entry.getUri()` or `entry.getLink()` as unique ID
3. **Check Duplicates**: SHA-256 hash of `rss:guid`
4. **Extract Content**:
   - Title: `entry.getTitle()`
   - Content: `entry.getContents()` or `entry.getDescription()`
   - Published: `entry.getPublishedDate()`
   - Author: `entry.getAuthor()`
5. **Extract Media**:
   - Enclosures (type=image/*)
   - `<img>` tags in content/description
6. **Download Images**: HTTP GET → MinIO upload
7. **Build Protobuf**: `RawContent` message
8. **Publish**: Kafka topic `raw-content-rss`

## Key Components

### RssFeedClient
```java
// Rome library does all the work
SyndFeedInput input = new SyndFeedInput();
SyndFeed feed = input.build(new XmlReader(new URL(feedUrl)));
List<SyndEntry> entries = feed.getEntries();
```

### EntryProcessor
```java
// GUID-based unique identifier
String guid = entry.getUri() != null ? entry.getUri() : entry.getLink();
String contentHash = calculateHash("rss:" + guid);

// Extract images from multiple sources
List<String> images = extractImageUrls(entry);  // enclosures + img tags
```

### FeedPoller
```java
// Simple polling loop (no pagination needed)
while (running.get()) {
    List<SyndEntry> entries = feedClient.fetchFeed(feedUrl);
    entries.forEach(entry ->
        Thread.startVirtualThread(() -> entryProcessor.process(entry, config))
    );
    Thread.sleep(pollInterval * 1000L);
}
```

## Comparison with Other Parsers

| Feature | RSS Parser | Habr Parser | Telegram Parser |
|---------|------------|-------------|-----------------|
| Authentication | ❌ None | ❌ None | ✅ Required (TDLib) |
| API Complexity | ⭐ Very Simple | ⭐⭐ Medium | ⭐⭐⭐ Complex |
| Library | Rome (battle-tested) | WebClient + JSoup | TDLib JNI |
| Pagination | ❌ Not needed | ✅ Required | ❌ Real-time |
| Unique ID | GUID (built-in) | Article ID | Message ID |
| Media Sources | Multiple (standard) | HTML parsing | TDLib API |

## Advantages

1. **No Authentication**: Just provide feed URL
2. **Battle-tested Library**: Rome handles RSS complexity
3. **Standard Formats**: RSS 2.0, Atom, RSS 1.0 all supported
4. **GUID Standard**: Built-in unique identifiers
5. **Template Reuse**: 80% code copied from Habr Parser

## Monitoring

- **Health**: `/actuator/health`
- **Metrics**: `/actuator/metrics`
- **Prometheus**: `/actuator/prometheus`

Key metrics:
- `rss_parser_feeds_active` - Number of active feeds
- `rss_parser_entries_processed_total` - Total entries processed
- `rss_parser_entries_duplicates_total` - Duplicate entries skipped
- `rss_parser_media_downloads_total` - Images downloaded

## Troubleshooting

### Feed Parse Errors
```
ERROR RssFeedClient - Failed to parse feed: MalformedByteSequenceException
```
**Solution**: Rome handles most encoding issues automatically. If persistent, check feed URL.

### Timeout Issues
```
ERROR RssFeedClient - Failed to fetch feed: SocketTimeoutException
```
**Solution**: Increase timeout in `application.yml`:
```yaml
rss:
  client:
    timeout: 30000  # 30 seconds
```

### Media Download Failures
```
ERROR MediaDownloader - Failed to download image: HTTP 403
```
**Solution**: Some sites block non-browser user agents. Media download failures don't block entry processing.

## Reference

- **Phase Plan**: `.claude/context/phase-plans/phase-5.md` (Part 3)
- **Python Example**: `.claude/context/examples/rss/rss_feed.py`
- **Template**: `habr-parser-service/` (structure copied)
- **Rome Library**: https://rometools.github.io/rome/

## Next Steps

After RSS Parser is running:
- ✅ Add more RSS feed sources via Config Service
- ✅ Monitor Kafka topic `raw-content-rss`
- ✅ Proceed to Phase 6: Content Aggregator Service
