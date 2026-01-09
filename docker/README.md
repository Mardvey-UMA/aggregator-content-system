# Content Aggregation System - Docker Infrastructure

This directory contains Docker Compose configuration for the complete infrastructure stack required to run the Content Aggregation System locally.

## Services Overview

### Databases
- **postgres-config** (port 5432) - PostgreSQL 15 for Config Service
- **postgres-content** (port 5433) - PostgreSQL 15 for Content Aggregator
- **redis** (port 6379) - Redis 7 for caching and distributed locking

### Message Broker
- **zookeeper** (port 2181) - ZooKeeper for Kafka coordination
- **kafka** (ports 9092, 9093) - Apache Kafka for asynchronous messaging
- **kafka-ui** (port 8080) - Kafka UI for monitoring and management

### Object Storage
- **minio** (ports 9000, 9001) - MinIO S3-compatible storage for media files
- **minio-init** - One-time initialization container to create buckets

## Quick Start

### 1. Start All Services

```bash
cd docker
docker-compose up -d
```

### 2. Verify Services are Running

```bash
docker-compose ps
```

All services should show status as "healthy".

### 3. Check Logs

```bash
# All services
docker-compose logs -f

# Specific service
docker-compose logs -f kafka
docker-compose logs -f postgres-config
```

### 4. Stop Services

```bash
docker-compose down
```

### 5. Stop and Remove All Data

```bash
docker-compose down -v
```

## Service Details

### PostgreSQL (Config Service)
- **Host**: localhost
- **Port**: 5432
- **Database**: config_db
- **User**: contentagg
- **Password**: contentagg123
- **Connection String**: `jdbc:postgresql://localhost:5432/config_db`

### PostgreSQL (Content Service)
- **Host**: localhost
- **Port**: 5433
- **Database**: content_db
- **User**: contentagg
- **Password**: contentagg123
- **Connection String**: `jdbc:postgresql://localhost:5433/content_db`

### Apache Kafka
- **Bootstrap Servers (External)**: localhost:9092
- **Bootstrap Servers (Internal)**: kafka:9093
- **ZooKeeper**: localhost:2181
- **JMX Port**: 9999

**Pre-configured Topics** (auto-created on first use):
- `raw-content-telegram`
- `raw-content-habr`
- `raw-content-vcru`
- `raw-content-rss`
- `unified-content`
- `dead-letter-queue`

### MinIO (S3 Storage)
- **API Endpoint**: http://localhost:9000
- **Console**: http://localhost:9001
- **Access Key**: minioadmin
- **Secret Key**: minioadmin123
- **Region**: us-east-1

**Pre-created Buckets**:
- `telegram-media` (public read)
- `habr-media` (public read)
- `vcru-media` (public read)
- `rss-media` (public read)

### Redis
- **Host**: localhost
- **Port**: 6379
- **Password**: contentagg123
- **Connection String**: `redis://:contentagg123@localhost:6379`

### Kafka UI
- **URL**: http://localhost:8080
- **Features**:
  - Browse topics and messages
  - View consumer groups
  - Monitor cluster health
  - Manage schemas
  - Create/delete topics

## Health Checks

All services include health checks. Check health status:

```bash
docker-compose ps
```

Individual health check commands:

```bash
# PostgreSQL Config
docker exec contentagg-postgres-config pg_isready -U contentagg -d config_db

# PostgreSQL Content
docker exec contentagg-postgres-content pg_isready -U contentagg -d content_db

# Kafka
docker exec contentagg-kafka kafka-broker-api-versions --bootstrap-server localhost:9093

# MinIO
curl http://localhost:9000/minio/health/live

# Redis
docker exec contentagg-redis redis-cli -a contentagg123 ping

# ZooKeeper
docker exec contentagg-zookeeper nc -z localhost 2181
```

## Troubleshooting

### Service Won't Start

Check logs for the specific service:
```bash
docker-compose logs <service-name>
```

### Port Already in Use

If you get "port already in use" errors, either:
1. Stop the conflicting service on your host
2. Modify ports in docker-compose.yml

### Kafka Connection Issues

Ensure Kafka is fully started (may take 30-60 seconds):
```bash
docker-compose logs -f kafka
```

Wait for: "INFO [KafkaServer id=1] started"

### Data Persistence

All data is stored in named Docker volumes:
- `contentagg-postgres-config-data`
- `contentagg-postgres-content-data`
- `contentagg-kafka-data`
- `contentagg-zookeeper-data`
- `contentagg-minio-data`
- `contentagg-redis-data`

To completely reset (delete all data):
```bash
docker-compose down -v
docker volume prune -f
```

### Memory Issues

If services crash due to memory, increase Docker memory allocation:
- Docker Desktop: Settings → Resources → Memory (recommended: 4GB+)

## Database Initialization

PostgreSQL databases are initialized with:
- UUID extension (`uuid-ossp`)
- Full-text search extensions (`pg_trgm`, `unaccent`)
- Russian text search configuration
- Proper timezone (UTC)

Initialization scripts:
- `init-scripts/config-db-init.sql`
- `init-scripts/content-db-init.sql`

## MinIO Bucket Initialization

MinIO buckets are automatically created by the `minio-init` container:
1. Creates 4 buckets for different media sources
2. Sets public read access for media download
3. Exits after initialization

To re-initialize buckets:
```bash
docker-compose up minio-init
```

## Network

All services run on a dedicated bridge network: `contentagg-network`

This allows:
- Service-to-service communication by name (e.g., `kafka:9093`)
- Isolation from other Docker networks
- Consistent DNS resolution

## Production Considerations

This Docker Compose setup is designed for **local development**. For production:

1. **Use Kubernetes** or managed services
2. **Enable authentication** on all services
3. **Use TLS/SSL** for all connections
4. **Increase replication factors** (Kafka, PostgreSQL)
5. **Configure proper backup** strategies
6. **Set resource limits** (CPU, memory)
7. **Use secrets management** (Vault, K8s Secrets)
8. **Enable monitoring** (Prometheus, Grafana)
9. **Configure log aggregation** (ELK, Loki)

## Useful Commands

```bash
# Start in foreground (see logs)
docker-compose up

# Start specific services
docker-compose up postgres-config postgres-content

# Restart a service
docker-compose restart kafka

# View resource usage
docker stats

# Execute SQL on PostgreSQL
docker exec -it contentagg-postgres-config psql -U contentagg -d config_db

# Execute Redis commands
docker exec -it contentagg-redis redis-cli -a contentagg123

# List Kafka topics
docker exec contentagg-kafka kafka-topics --bootstrap-server localhost:9093 --list

# Create a Kafka topic manually
docker exec contentagg-kafka kafka-topics --bootstrap-server localhost:9093 \
  --create --topic test-topic --partitions 3 --replication-factor 1
```

## Environment Variables

Copy `.env.example` to `.env` and customize:

```bash
cp .env.example .env
```

Then modify values as needed. Docker Compose will automatically load `.env` file.

## Support

For issues related to this Docker setup, check:
1. Service logs: `docker-compose logs <service>`
2. Docker daemon logs
3. Available system resources
4. Port conflicts

---

**Document Version**: 1.0
**Last Updated**: 2025-11-12
**Maintainer**: Development Team
