# Config Client Library

Production-ready client library for fetching parser source configurations from the Config Service.

## Features

✅ **Scheduled Polling**: Automatically fetches configuration every 30 seconds (configurable)  
✅ **In-Memory Caching**: Caffeine cache with configurable TTL to reduce load  
✅ **Retry Logic**: Exponential backoff with Resilience4j (3 attempts by default)  
✅ **Circuit Breaker**: Prevents cascading failures when Config Service is down  
✅ **Change Detection**: Callback notifications when configuration changes  
✅ **Virtual Threads**: Non-blocking I/O operations using Java 21+ virtual threads  
✅ **Graceful Shutdown**: Proper resource cleanup with timeout handling  
✅ **Thread-Safe**: Safe for concurrent access across multiple threads  

## Usage

### Basic Example

```java
// Configure the client
ConfigClientProperties properties = ConfigClientProperties.builder()
    .configServiceUrl("http://localhost:8081")
    .sourceType(SourceType.TELEGRAM_CHANNEL)
    .pollInterval(Duration.ofSeconds(30))
    .build();

// Create client instance
ConfigClient client = new ConfigClient(properties);

// Get current configurations
List<SourceConfig> configs = client.getConfigs();

// Listen for configuration changes
client.addChangeListener(newConfigs -> {
    log.info("Configuration changed! {} sources found", newConfigs.size());
    // Restart parsers, update state, etc.
});

// Shutdown when done
client.shutdown();
```

### With try-with-resources

```java
try (ConfigClient client = new ConfigClient(properties)) {
    List<SourceConfig> configs = client.getConfigs();
    // Use configs...
}
// Auto-shutdown on close
```

### Advanced Configuration

```java
ConfigClientProperties properties = ConfigClientProperties.builder()
    .configServiceUrl("http://config-service:8081")
    .sourceType(SourceType.TELEGRAM_CHANNEL)
    .pollInterval(Duration.ofSeconds(30))
    .cacheTtl(Duration.ofMinutes(1))
    .maxRetryAttempts(3)
    .retryBackoff(Duration.ofSeconds(2))
    .circuitBreakerFailureThreshold(50)  // 50%
    .circuitBreakerWaitDuration(Duration.ofSeconds(30))
    .httpConnectTimeout(Duration.ofSeconds(5))
    .httpReadTimeout(Duration.ofSeconds(10))
    .build();
```

## Configuration Properties

| Property | Default | Description |
|----------|---------|-------------|
| `configServiceUrl` | `http://localhost:8081` | Config Service base URL |
| `sourceType` | *(required)* | Type of sources to fetch |
| `pollInterval` | `30s` | How often to poll for updates |
| `cacheTtl` | `1m` | Cache time-to-live |
| `maxRetryAttempts` | `3` | Max retry attempts on failure |
| `retryBackoff` | `2s` | Initial retry backoff duration |
| `circuitBreakerFailureThreshold` | `50` | Failure % to trip circuit breaker |
| `circuitBreakerWaitDuration` | `30s` | Wait time in open state |
| `httpConnectTimeout` | `5s` | HTTP connection timeout |
| `httpReadTimeout` | `10s` | HTTP read timeout |

## SourceConfig Model

```java
public class SourceConfig {
    private UUID id;
    private SourceType sourceType;
    private String sourceName;
    private Boolean enabled;
    private Map<String, Object> config;  // Source-specific configuration
    private Instant updatedAt;
    
    // Helper methods
    public Object getConfigValue(String key);
    public <T> T getConfigValue(String key, Class<T> type);
}
```

## Error Handling

The client handles errors gracefully:

- **Network Errors**: Retries with exponential backoff
- **5xx Server Errors**: Retries up to configured max attempts
- **4xx Client Errors**: No retry (except 404 which returns empty list)
- **Circuit Breaker Open**: Falls back to stale cache if available
- **No Cache Available**: Throws `ConfigClientException`

## Monitoring

### Circuit Breaker State

```java
CircuitBreaker.State state = client.getCircuitBreakerState();
log.info("Circuit breaker state: {}", state);  // CLOSED, OPEN, HALF_OPEN
```

### Manual Refresh

```java
// Force immediate fetch, bypassing cache
List<SourceConfig> configs = client.refreshConfigs();
```

## Integration with Spring Boot

```java
@Configuration
public class ConfigClientConfig {
    
    @Bean
    public ConfigClient configClient() {
        ConfigClientProperties properties = ConfigClientProperties.builder()
            .configServiceUrl(configServiceUrl)
            .sourceType(sourceType)
            .build();
            
        return new ConfigClient(properties);
    }
    
    @PreDestroy
    public void cleanup() {
        configClient().shutdown();
    }
}
```

## Testing

The library includes comprehensive integration tests using WireMock:

```bash
./gradlew :common:common-config-client:test
```

Tests cover:
- ✅ Successful configuration fetch
- ✅ Cache behavior (hit/miss)
- ✅ Retry on transient failures  
- ✅ Change listener notifications
- ✅ Fallback to stale cache
- ✅ 404 handling
- ✅ Graceful shutdown
- ✅ Concurrent access safety

## Dependencies

- **Spring Web**: REST client
- **Resilience4j**: Retry + Circuit Breaker
- **Caffeine**: High-performance caching
- **Jackson**: JSON parsing
- **SLF4J**: Logging

## License

Part of the Content Aggregation System project.
