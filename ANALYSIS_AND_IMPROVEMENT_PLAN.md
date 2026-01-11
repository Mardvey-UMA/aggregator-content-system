# Анализ и план доработок Content Aggregation System

**Дата анализа:** 2026-01-09
**Версия:** 0.1.0-SNAPSHOT

---

## Содержание

1. [Общая архитектура](#общая-архитектура)
2. [Анализ соответствия требованиям](#анализ-соответствия-требованиям)
3. [Выявленные проблемы](#выявленные-проблемы)
4. [Детальный анализ по компонентам](#детальный-анализ-по-компонентам)
5. [План доработок](#план-доработок)
6. [Сценарии работы](#сценарии-работы)

---

## Общая архитектура

### Текущая структура

Система состоит из трёх микросервисов:

| Сервис | Порт | Назначение |
|--------|------|------------|
| **config-service** | 8081 | Управление конфигурациями источников |
| **content-parser-service** | 8083 | Парсинг контента из источников |
| **content-aggregator-service** | 8086 | Агрегация и хранение контента |

### Технологический стек

- **Java 25** с Virtual Threads
- **Spring Boot 3.5.6**
- **PostgreSQL** с Liquibase миграциями
- **Apache Kafka** для асинхронной коммуникации
- **Jackson** для JSON сериализации
- **Caffeine** для кэширования
- **Quartz** для планирования задач
- **Micrometer + Prometheus** для метрик

---

## Анализ соответствия требованиям

### ❌ КРИТИЧЕСКИЕ ПРОБЛЕМЫ

#### 1. jOOQ НЕ используется

**Требование:** Использовать jOOQ для типобезопасного SQL

**Реальность:**
- Плагин `nu.studer.jooq` подключён в `build.gradle.kts`
- Source sets настроены: `src/main/generated/jooq`
- **НО** все репозитории используют Spring Data JPA (`JpaRepository`)

**Доказательства:**
```java
// config-service/src/main/java/com/contentagg/config/repository/SourceRepository.java:19
public interface SourceRepository extends JpaRepository<Source, UUID> {
    // JPA queries, not jOOQ!
}
```

**Проблемы:**
- Нет конфигурации jOOQ codegen в `build.gradle.kts`
- Нет задачи генерации классов из БД
- Нет скриптов `generate-jooq.sh` (хотя есть в git status как untracked)
- Используется JPA вместо jOOQ DSL

---

#### 2. Protobuf НЕ используется для Kafka

**Требование:** Обязательно использовать Protobuf для Kafka

**Реальность:**
- Proto файлы существуют: `content-parser-service/src/main/proto/content.proto`
- **НО** в `build.gradle.kts` Protobuf зависимости закомментированы:
```kotlin
//val protobufVersion: String by project // Using JSON instead
//val grpcVersion: String by project // Using JSON instead
```

**Доказательства:**
```java
// content-parser-service/src/main/java/com/contentagg/parser/dto/ContentParsedEvent.java:14
public record ContentParsedEvent(
    @JsonProperty("content_hash")  // Jackson annotation!
    String contentHash,
    ...
)
```

**Проблемы:**
- Kafka использует JSON сериализацию через Jackson
- Proto файлы не компилируются в Java классы
- Нет Proto Serializer/Deserializer для Kafka

---

### ⚠️ ВАЖНЫЕ ПРОБЛЕМЫ

#### 3. Нет docker-compose для локальной разработки

**Проблема:**
- Нет `docker-compose.yml` в корне проекта
- Нет возможности поднять всю инфраструктуру одной командой
- Каждому сервису нужен отдельный Dockerfile

**Последствия:**
- Сложно запускать систему локально
- Нет автоматизированного поднятия БД для генерации jOOQ
- Сложно тестировать интеграцию между сервисами

---

#### 4. Логика парсеров не реализована

**Доказательства:**
```java
// content-parser-service/src/main/java/com/contentagg/parser/parser/HabrContentParser.java:24
@Override
public List<ContentParsedEvent> parse(SourceConfigResponse sourceConfig) {
    log.warn("Habr parser not yet implemented for source: {}", sourceConfig.name());
    // TODO: Implement Habr API parsing similar to old habr-parser-service
    return new ArrayList<>();
}
```

**Проблема:**
- Все парсеры возвращают пустой список
- Нет реальной логики парсинга из источников
- Система не может собирать контент

---

#### 5. Нет jOOQ Codegen конфигурации

**Проблема:**
В `build.gradle.kts` плагин подключён, но нет конфигурации:

```kotlin
plugins {
    id("nu.studer.jooq") version "8.2.1"
}

// НО НЕТ конфигурации jooq {}
```

**Что должно быть:**
```kotlin
jooq {
    configuration {
        generateSchemaSourceOnCompilation = true
        jdbc {
            url = "jdbc:postgresql://localhost:5432/configdb"
            user = "user"
            password = "password"
        }
        generator {
            database {
                name = "org.jooq.meta.postgres.PostgresDatabase"
                inputSchema = "public"
            }
            target {
                packageName = "com.contentagg.config.db"
                directory = "src/main/generated/jooq"
            }
        }
    }
}
```

---

#### 6. Нет Liquibase master changelog

**Проблема:**
В `application.yaml` указан:
```yaml
spring:
  liquibase:
    change-log: classpath:changelog/changelog.yaml
```

Но нет главного `changelog.yaml` файла, который включает все миграции.

**Текущая структура:**
```
src/main/resources/changelog/
├── changelog.yaml          # СУЩЕСТВУЕТ?
└── migrations/
    ├── 09_01_2026_config_service_01.sql
    └── ...
```

---

### ✅ ЧТО РАБОТАЕТ ХОРОШО

1. **Миграции Liquibase** - корректно написаны, есть rollback
2. **Spring Boot конфигурация** - правильно настроена
3. **Kafka топики** - используются правильные паттерны
4. **Метрики** - Micrometer настроен корректно
5. **Health checks** - Actuator endpoints настроены
6. **Dockerfiles** - многоэтапная сборка работает

---

## Детальный анализ по компонентам

### Config Service

**Файл:** `config-service/src/main/java/com/contentagg/config/`

**Назначение:** Управление конфигурациями источников контента

#### ✅ Плюсы:
- Чистая архитектура с разделением на слои
- REST API для CRUD операций над источниками
- Kafka producer для уведомлений об изменениях
- Валидация входных данных

#### ❌ Проблемы:
1. **Использует JPA вместо jOOQ**
   - Файл: `repository/SourceRepository.java`
   - Должен быть: `src/main/generated/jooq/.../Tables.java`

2. **Нет генерации jOOQ классов**
   - Нет задачи в Gradle
   - Нет скрипта для генерации

3. **Хардкод типов источников**
   ```java
   // enums/SourceType.java - но в БД это CHECK constraint
   ```

#### 🔧 Требуемые изменения:

```java
// ДО (текущее):
@Repository
public interface SourceRepository extends JpaRepository<Source, UUID> {
    @Query("SELECT s FROM Source s WHERE s.isActive = true")
    List<Source> findActive();
}

// ПОСЛЕ (должно быть):
public class SourceRepository {
    private final DSLContext dsl;

    public List<SourceRecord> findActive() {
        return dsl.selectFrom(SOURCES)
                  .where(SOURCES.IS_ACTIVE.isTrue())
                  .fetch();
    }
}
```

---

### Content Parser Service

**Файл:** `content-parser-service/src/main/java/com/contentagg/parser/`

**Назначение:** Парсинг контента из внешних источников

#### ✅ Плюсы:
- Стратегия паттерна для парсеров (`ContentParser` interface)
- Quartz для планирования задач
- Kafka producer для отправки распаршенного контента
- Интеграция с config-service через REST

#### ❌ Проблемы:

1. **Парсеры не реализованы**
   ```
   parser/HabrContentParser.java - пустой
   parser/TelegramContentParser.java - пустой
   parser/VcruContentParser.java - пустой
   parser/RssContentParser.java - пустой
   ```

2. **Использует JSON вместо Protobuf**
   ```java
   // dto/ContentParsedEvent.java - Jackson annotations
   ```

3. **Нет jOOQ** для работы с `parser_tasks`

4. **Нет интеграции с Telegram API**
   - В конфиге есть `TELEGRAM_API_ID`, `TELEGRAM_API_HASH`
   - Но нет реального кода для работы с Telegram

5. **Нет загрузки медиа в S3/MinIO**
   - В старой версии (old/) был `MediaDownloader`
   - В новой версии нет

---

### Content Aggregator Service

**Файл:** `content-aggregator-service/src/main/java/com/contentagg/aggregator/`

**Назначение:** Агрегация, хранение и поиск контента

#### ✅ Плюсы:
- Deduplication по SHA-256 хешу
- Корректная обработка race conditions
- Manual ack для Kafka
- Метрики производительности

#### ❌ Проблемы:

1. **Использует JPA вместо jOOQ**
   ```java
   // repository/AggregatedContentRepository.java:19
   public interface AggregatedContentRepository extends JpaRepository<AggregatedContent, UUID>
   ```

2. **JSON вместо Protobuf**
   ```java
   // dto/ContentParsedEvent.java - Jackson
   ```

3. **Нет обработки ошибок парсинга**
   - Если парсер падает, сообщения остаются в Kafka
   - Нет DLQ (dead letter queue)

4. **Нет батчинг для вставки**
   ```java
   // service/ContentProcessingService.java:76
   AggregatedContent saved = contentRepository.save(content);
   // Сохраняется по 1 записи!
   ```

---

## Сценарии работы

### Сценарий 1: Добавление нового источника

**Описание:** Администратор добавляет Telegram канал

**Шаги:**
1. Admin → POST `/api/sources` → config-service
2. config-service → сохраняет в PostgreSQL
3. config-service → publish event `source.config.updated` → Kafka
4. content-parser-service → poll config-service → получает источник
5. content-parser-service → Quartz scheduler → запускает парсинг

**❌ Проблемы:**
- TelegramContentParser не реализован
- Нет реального подключения к Telegram API
- Используется JSON вместо Protobuf для события

---

### Сценарий 2: Парсинг контента

**Описание:** Периодический сбор контента из источников

**Шаги:**
1. Quartz job → `parseAllActiveSources()`
2. ConfigServiceClient → GET `/api/sources/active`
3. Для каждого источника → вызов соответствующего парсера
4. Парсер → возвращает `List<ContentParsedEvent>`
5. KafkaTemplate → send `content.parsed` topic

**❌ Проблемы:**
- Все парсеры возвращают пустой список
- Нет реального HTTP вызова к внешним API
- Нет retry механизма при ошибках API

---

### Сценарий 3: Агрегация контента

**Описание:** Обработка распаршенного контента

**Шаги:**
1. Kafka listener → `processParsedContent()`
2. Проверка дедупликации по `content_hash`
3. Сохранение в `aggregated_content`
4. Запись метрик в `parser_metrics`
5. Acknowledge сообщения

**✅ Работает:**
- Дедупликация реализована корректно
- Race condition обработан

**❌ Проблемы:**
- Нет jOOQ для батч операций
- JSON вместо Protobuf
- Нет батчинг для вставки

---

## План доработок

### Приоритет 1: КРИТИЧЕСКИЕ проблемы

#### 1.1 Внедрить jOOQ вместо JPA

**Затронутые файлы:**
- `config-service/build.gradle.kts`
- `content-parser-service/build.gradle.kts`
- `content-aggregator-service/build.gradle.kts`
- Все `*Repository.java` файлы

**Действия:**

1. **Добавить jOOQ codegen конфигурацию** в каждый `build.gradle.kts`:

```kotlin
jooq {
    version.set("3.19.1")
    edition.set(nu.studer.jooq.gradle.plugin.JooqEdition.OSS)

    configurations {
        create("main") {
            generateSchemaSourceOnCompilation.set(true)

            jdbc {
                url.set("jdbc:postgresql://localhost:5432/\${project.name}_db")
                username.set("postgres")
                password.set("postgres")
            }

            generator {
                database {
                    name.set("org.jooq.meta.postgres.PostgresDatabase")
                    inputSchema.set("public")
                    includes.set(".*")
                    excludes.set("")
                }

                target {
                    packageName.set("com.contentagg.\${project.name}.db")
                    directory.set("src/main/generated/jooq")
                }
            }
        }
    }
}
```

2. **Создать скрипты `generate-jooq.sh`**:

```bash
#!/usr/bin/env bash
set -e

# Поднимаем БД в Docker
docker-compose up -d postgres

# Ждём готовности БД
until pg_isready -h localhost -p 5432 -U postgres; do
  echo "Waiting for postgres..."
  sleep 2
done

# Применяем миграции Liquibase
./gradlew :config-service:update :content-parser-service:update :content-aggregator-service:update

# Генерируем jOOQ классы
./gradlew jooqCodegen

echo "jOOQ code generation completed!"
```

3. **Переписать репозитории на jOOQ**:

```java
// config-service/src/main/java/com/contentagg/config/repository/SourceRepository.java
package com.contentagg.config.repository;

import com.contentagg.config.db.tables.Sources;
import com.contentagg.config.db.tables.records.SourceRecord;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jooq.Result;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.contentagg.config.db.tables.Sources.SOURCES;

@Repository
public class SourceRepository {

    private final DSLContext dsl;

    public SourceRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    public List<SourceRecord> findAll() {
        return dsl.selectFrom(SOURCES)
                  .fetch();
    }

    public List<SourceRecord> findActive() {
        return dsl.selectFrom(SOURCES)
                  .where(SOURCES.IS_ACTIVE.isTrue())
                  .fetch();
    }

    public Optional<SourceRecord> findById(UUID id) {
        return dsl.selectFrom(SOURCES)
                  .where(SOURCES.ID.eq(id))
                  .fetchOptional();
    }

    public SourceRecord insert(SourceRecord record) {
        dsl.attach(record);
        record.store();
        return record;
    }

    public SourceRecord update(SourceRecord record) {
        dsl.attach(record);
        record.update();
        return record;
    }

    public void deleteById(UUID id) {
        dsl.deleteFrom(SOURCES)
           .where(SOURCES.ID.eq(id))
           .execute();
    }

    // Batch operations
    public void insertBatch(List<SourceRecord> records) {
        dsl.transaction(config -> {
            for (SourceRecord record : records) {
                dsl.attach(record);
                record.store();
            }
        });
    }
}
```

---

#### 1.2 Внедрить Protobuf для Kafka

**Затронутые файлы:**
- `content-parser-service/build.gradle.kts`
- `content-aggregator-service/build.gradle.kts`
- `content-parser-service/src/main/proto/content.proto`
- `content-aggregator-service/src/main/proto/content.proto`
- Все DTO файлы для Kafka событий

**Действия:**

1. **Раскомментировать Protobuf зависимости** в `build.gradle.kts`:

```kotlin
val protobufVersion: String by project
val grpcVersion: String by project

dependencies {
    implementation("com.google.protobuf:protobuf-java:${protobufVersion}")
    implementation("io.grpc:grpc-protobuf:${grpcVersion}")
    implementation("io.grpc:grpc-stub:${grpcVersion}")
}
```

2. **Добавить Protobuf компиляцию**:

```kotlin
plugins {
    id("com.google.protobuf") version "0.9.4"
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:${protobufVersion}"
    }

    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                create("java")
            }
        }
    }
}

sourceSets {
    main {
        java {
            srcDirs("build/generated/source/proto/main/java")
        }
    }
}
```

3. **Создать Proto Serializer/Deserializer**:

```java
// content-parser-service/src/main/java/com/contentagg/parser/kafka/ProtobufSerializer.java
package com.contentagg.parser.kafka;

import com.contentagg.parser.domain.proto.ContentProto;
import org.apache.kafka.common.serialization.Serializer;

public class ProtobufSerializer implements Serializer<ContentProto.RawContent> {
    @Override
    public byte[] serialize(String topic, ContentProto.RawContent data) {
        if (data == null) return null;
        return data.toByteArray();
    }
}
```

```java
// content-aggregator-service/src/main/java/com/contentagg/aggregator/kafka/ProtobufDeserializer.java
package com.contentagg.aggregator.kafka;

import com.contentagg.parser.domain.proto.ContentProto;
import org.apache.kafka.common.serialization.Deserializer;

public class ProtobufDeserializer implements Deserializer<ContentProto.RawContent> {
    @Override
    public ContentProto.RawContent deserialize(String topic, byte[] data) {
        if (data == null) return null;
        try {
            return ContentProto.RawContent.parseFrom(data);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialize protobuf", e);
        }
    }
}
```

4. **Обновить Kafka конфигурацию**:

```yaml
# content-parser-service/src/main/resources/application.yaml
kafka:
  producer:
    key-serializer: org.apache.kafka.common.serialization.StringSerializer
    value-serializer: com.contentagg.parser.kafka.ProtobufSerializer

# content-aggregator-service/src/main/resources/application.yaml
kafka:
  consumer:
    key-deserializer: org.apache.kafka.common.serialization.StringDeserializer
    value-deserializer: com.contentagg.aggregator.kafka.ProtobufDeserializer
```

5. **Обновить Kafka listeners**:

```java
// content-aggregator-service/src/main/java/com/contentagg/aggregator/service/ContentProcessingService.java
@KafkaListener(
    topics = "#{@contentParsedTopic}",
    groupId = "#{@kafkaConsumerConfig.groupId}",
    containerFactory = "kafkaListenerContainerFactory"
)
public void processParsedContent(
    @Payload ContentProto.RawContent protoEvent,
    @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
    @Header(KafkaHeaders.OFFSET) long offset,
    Acknowledgment acknowledgment) {

    // Конвертируем Proto в Entity
    AggregatedContent content = mapFromProto(protoEvent);
    // ... rest of logic
}

private AggregatedContent mapFromProto(ContentProto.RawContent proto) {
    AggregatedContent content = new AggregatedContent();
    content.setContentHash(proto.getContentHash());
    content.setTitle(proto.getTitle());
    // ... map all fields
    return content;
}
```

---

#### 1.3 Создать docker-compose для локальной разработки

**Создать файл:** `docker-compose.yml` в корне проекта

```yaml
version: '3.8'

services:
  # PostgreSQL для каждого сервиса
  config-db:
    image: postgres:16-alpine
    container_name: contentagg-config-db
    environment:
      POSTGRES_DB: config_service_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5432:5432"
    volumes:
      - config-db-data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 10s
      timeout: 5s
      retries: 5

  parser-db:
    image: postgres:16-alpine
    container_name: contentagg-parser-db
    environment:
      POSTGRES_DB: parser_service_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5433:5432"
    volumes:
      - parser-db-data:/var/lib/postgresql/data

  aggregator-db:
    image: postgres:16-alpine
    container_name: contentagg-aggregator-db
    environment:
      POSTGRES_DB: aggregator_service_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5434:5432"
    volumes:
      - aggregator-db-data:/var/lib/postgresql/data

  # Kafka
  zookeeper:
    image: confluentinc/cp-zookeeper:7.5.0
    container_name: contentagg-zookeeper
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
      ZOOKEEPER_TICK_TIME: 2000
    ports:
      - "2181:2181"

  kafka:
    image: confluentinc/cp-kafka:7.5.0
    container_name: contentagg-kafka
    depends_on:
      - zookeeper
    ports:
      - "9092:9092"
      - "29092:29092"
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://kafka:29092,PLAINTEXT_HOST://localhost:9092
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: PLAINTEXT:PLAINTEXT,PLAINTEXT_HOST:PLAINTEXT
      KAFKA_INTER_BROKER_LISTENER_NAME: PLAINTEXT
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1

  # MinIO для S3 совместимого хранилища медиа
  minio:
    image: minio/minio:latest
    container_name: contentagg-minio
    command: server /data --console-address ":9001"
    ports:
      - "9000:9000"
      - "9001:9001"
    environment:
      MINIO_ROOT_USER: minioadmin
      MINIO_ROOT_PASSWORD: minioadmin
    volumes:
      - minio-data:/data

volumes:
  config-db-data:
  parser-db-data:
  aggregator-db-data:
  minio-data:
```

**Создать файл:** `docker-compose.dev.yml` для сервисов приложения

```yaml
version: '3.8'

services:
  config-service:
    build:
      context: ./config-service
      dockerfile: Dockerfile
    container_name: contentagg-config-service
    ports:
      - "8081:8081"
    environment:
      SPRING_PROFILES_ACTIVE: dev
      DB_URL: jdbc:postgresql://config-db:5432/config_service_db
      DB_USERNAME: postgres
      DB_PASSWORD: postgres
      KAFKA_BOOTSTRAP_SERVERS: kafka:29092
    depends_on:
      - config-db
      - kafka
    restart: unless-stopped

  content-parser-service:
    build:
      context: ./content-parser-service
      dockerfile: Dockerfile
    container_name: contentagg-parser-service
    ports:
      - "8083:8083"
    environment:
      SPRING_PROFILES_ACTIVE: dev
      DB_URL: jdbc:postgresql://parser-db:5432/parser_service_db
      DB_USERNAME: postgres
      DB_PASSWORD: postgres
      KAFKA_BOOTSTRAP_SERVERS: kafka:29092
      CONFIG_SERVICE_URL: http://config-service:8081
    depends_on:
      - parser-db
      - kafka
      - config-service
    restart: unless-stopped

  content-aggregator-service:
    build:
      context: ./content-aggregator-service
      dockerfile: Dockerfile
    container_name: contentagg-aggregator-service
    ports:
      - "8086:8086"
    environment:
      SPRING_PROFILES_ACTIVE: dev
      DB_URL: jdbc:postgresql://aggregator-db:5432/aggregator_service_db
      DB_USERNAME: postgres
      DB_PASSWORD: postgres
      KAFKA_BOOTSTRAP_SERVERS: kafka:29092
    depends_on:
      - aggregator-db
      - kafka
    restart: unless-stopped
```

---

#### 1.4 Реализовать парсеры

**Задача:** Реализовать реальную логику парсинга

**Файлы:**
- `content-parser-service/src/main/java/com/contentagg/parser/parser/HabrContentParser.java`
- `content-parser-service/src/main/java/com/contentagg/parser/parser/TelegramContentParser.java`
- `content-parser-service/src/main/java/com/contentagg/parser/parser/VcruContentParser.java`
- `content-parser-service/src/main/java/com/contentagg/parser/parser/RssContentParser.java`

**Пример реализации для RSS:**

```java
package com.contentagg.parser.parser;

import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import com.contentagg.parser.dto.ContentParsedEvent;
import com.contentagg.parser.dto.SourceConfigResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URL;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.HexFormat;
import java.util.stream.Collectors;

@Component
public class RssContentParser implements ContentParser {

    private static final Logger log = LoggerFactory.getLogger(RssContentParser.class);

    @Override
    public List<ContentParsedEvent> parse(SourceConfigResponse sourceConfig) {
        try {
            String url = sourceConfig.url();
            log.info("Parsing RSS feed: {}", url);

            SyndFeedInput input = new SyndFeedInput();
            SyndFeed feed = input.build(new XmlReader(new URL(url)));

            List<ContentParsedEvent> events = feed.getEntries().stream()
                .map(this::mapEntry)
                .collect(Collectors.toList());

            log.info("Parsed {} entries from RSS feed: {}", events.size(), url);
            return events;

        } catch (Exception e) {
            log.error("Failed to parse RSS feed: {}", sourceConfig.url(), e);
            return List.of();
        }
    }

    private ContentParsedEvent mapEntry(SyndEntry entry) {
        String content = entry.getDescription() != null
            ? entry.getDescription().getValue()
            : entry.getTitle();

        String hash = generateHash(
            entry.getUri() != null ? entry.getUri() : entry.getLink(),
            content
        );

        return new ContentParsedEvent(
            hash,
            entry.getTitle(),
            entry.getDescription() != null ? entry.getDescription().getValue() : null,
            extractSourceId(entry.getUri()),
            com.contentagg.parser.enums.SourceType.RSS_FEED,
            entry.getLink(),
            entry.getPublishedDate() != null
                ? entry.getPublishedDate().toInstant()
                : Instant.now(),
            entry.getAuthor(),
            null, // media
            null, // metadata
            Instant.now(),
            System.currentTimeMillis()
        );
    }

    private String generateHash(String url, String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = url + content;
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate hash", e);
        }
    }

    private String extractSourceId(String uri) {
        // Extract feed/channel ID from URI
        if (uri != null && uri.contains("/")) {
            String[] parts = uri.split("/");
            return parts[parts.length - 1];
        }
        return "unknown";
    }

    @Override
    public boolean supports(String sourceType) {
        return sourceType.equals(com.contentagg.parser.enums.SourceType.RSS_FEED.name());
    }
}
```

---

### Приоритет 2: ВАЖНЫЕ улучшения

#### 2.1 Оптимизация батчинг операций

**Проблема:** Вставка по одной записи

**Решение:** Использовать jOOQ batch operations

```java
// content-aggregator-service/src/main/java/com/contentagg/aggregator/service/ContentProcessingService.java

@KafkaListener(
    topics = "#{@contentParsedTopic}",
    containerFactory = "batchKafkaListenerContainerFactory"  // ВАЖНО!
)
public void processParsedContentBatch(
    @Payload List<ContentParsedEvent> events,
    Acknowledgment acknowledgment) {

    List<AggregatedContentRecord> records = new ArrayList<>();

    for (ContentParsedEvent event : events) {
        // Check duplicates
        if (!contentRepository.existsByContentHash(event.contentHash())) {
            records.add(mapToRecord(event));
        }
    }

    // Batch insert with jOOQ
    if (!records.isEmpty()) {
        dsl.transaction(config -> {
            dsl.batchInsert(records).execute();
        });
    }

    acknowledgment.acknowledge();
}
```

---

#### 2.2 Добавить DLQ для ошибочных сообщений

**Файл:** `content-aggregator-service/src/main/resources/application.yaml`

```yaml
kafka:
  topics:
    content-parsed: ${KAFKA_TOPIC_CONTENT_PARSED:content.parsed}
    content-dlq: ${KAFKA_TOPIC_CONTENT_DLQ:content.dlq}
```

**Java:**

```java
@KafkaListener(
    topics = "#{@contentParsedTopic}",
    errorHandler = "kafkaErrorHandler"
)
public void processParsedContent(...) {
    try {
        // processing logic
    } catch (Exception e) {
        // Send to DLQ
        kafkaTemplate.send(dlqTopic, event);
        acknowledgment.acknowledge();
    }
}
```

---

#### 2.3 Добавить retry механизм

```java
// content-parser-service/src/main/java/com/contentagg/parser/parser/AbstractContentParser.java

@Component
public abstract class AbstractContentParser implements ContentParser {

    private final RestTemplate restTemplate;
    private final RetryTemplate retryTemplate;

    protected AbstractContentParser() {
        this.retryTemplate = RetryTemplate.builder()
            .maxAttempts(3)
            .exponentialBackoff(1000, 2, 10000)
            .retryOn(IOException.class)
            .build();
    }

    protected <T> T executeWithRetry(String url, Class<T> responseType) {
        return retryTemplate.execute(ctx -> {
            ResponseEntity<T> response = restTemplate.getForEntity(url, responseType);
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new IllegalStateException("HTTP error: " + response.getStatusCode());
            }
            return response.getBody();
        });
    }
}
```

---

#### 2.4 Создать Liquibase master changelog

**Файл:** `config-service/src/main/resources/changelog/changelog.yaml`

```yaml
databaseChangeLog:
  - changeSet:
      id: 09-01-2026-config-service-01
      author: system
      changes:
        - include:
            file: migrations/09_01_2026_config_service_01.sql
            relativeToChangelogFile: true
```

Аналогично для других сервисов.

---

### Приоритет 3: ПОЛЕЗНЫЕ улучшения

#### 3.1 Добавить интеграционные тесты

```java
// config-service/src/test/java/com/contentagg/config/integration/SourceIntegrationTest.java

@SpringBootTest
@Testcontainers
class SourceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
        .withDatabaseName("test")
        .withUsername("test")
        .withPassword("test");

    @Test
    void shouldCreateAndRetrieveSource() {
        // Test implementation
    }
}
```

---

#### 3.2 Добавить API документацию

```java
// config-service/src/main/java/com/contentagg/config/api/SourceController.java

@RestController
@RequestMapping("/api/sources")
@Tag(name = "Sources", description = "Source configuration management")
public class SourceController {

    @PostMapping
    @Operation(summary = "Create new source")
    @ApiResponse(responseCode = "201", description = "Source created")
    public ResponseEntity<SourceResponse> createSource(
        @RequestBody @Valid SourceRequest request) {
        // ...
    }
}
```

---

#### 3.3 Добавить логирование запросов

```java
@Aspect
@Component
public class LoggingAspect {

    @Around("@annotation(org.springframework.web.bind.annotation.PostMapping)")
    public Object logPost(ProceedingJoinPoint joinPoint) throws Throwable {
        String method = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();
        log.info("POST {} with args: {}", method, Arrays.toString(args));
        return joinPoint.proceed();
    }
}
```

---

#### 3.4 Оптимизировать connection pools

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20  # Было 10
      minimum-idle: 10       # Было 5
      connection-timeout: 10000  # Было 30000
      idle-timeout: 300000   # Было 600000
      max-lifetime: 900000   # Было 1800000
```

---

## Итоговые рекомендации

### Срочные действия (Priority 1):

1. ✅ **Внедрить jOOQ** вместо JPA во всех сервисах
2. ✅ **Внедрить Protobuf** для Kafka сериализации
3. ✅ **Создать docker-compose** для локальной разработки
4. ✅ **Реализовать парсеры** для реального сбора контента

### Важные действия (Priority 2):

5. ✅ **Оптимизировать батчинг** операций
6. ✅ **Добавить DLQ** для ошибочных сообщений
7. ✅ **Добавить retry** механизм
8. ✅ **Создать Liquibase master changelog**

### Полезные действия (Priority 3):

9. ✅ **Добавить интеграционные тесты**
10. ✅ **Добавить API документацию**
11. ✅ **Добавить логирование запросов**
12. ✅ **Оптимизировать connection pools**

---

## Статистика проекта

| Метрика | Значение |
|---------|----------|
| **Всего сервисов** | 3 |
| **Java файлов** | ~50 |
| **Proto файлов** | 2 (не используются) |
| **SQL миграций** | 4 |
| **Парсеров реализовано** | 0 из 4 |
| **jOOQ используется** | ❌ Нет |
| **Protobuf используется** | ❌ Нет |
| **Docker Compose** | ❌ Нет |
| **Интеграционных тестов** | ❌ Нет |

---

## Заключение

Проект имеет **хорошую архитектурную основу**, но критически отстаёт от требований:

1. **jOOQ** - полностью не используется, несмотря на требования
2. **Protobuf** - определены, но не применяются для Kafka
3. **Парсеры** - отсутствуют реальная логика сбора данных
4. **Инфраструктура** - нет docker-compose для разработки

**Рекомендуется:**
1. Начать с внедрения jOOQ (это займёт больше всего времени)
2. Затем Protobuf (займёт ~1-2 дня)
3. Затем docker-compose (займёт ~1 день)
4. Затем реализовать парсеры (займёт ~5-7 дней)

**Общий estimation:** 15-20 рабочих дней на Priority 1 задачи.
