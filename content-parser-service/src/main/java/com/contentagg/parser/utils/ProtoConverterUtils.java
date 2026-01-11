package com.contentagg.parser.utils;

import com.contentagg.parser.enums.ContentFormat;
import com.contentagg.parser.enums.MediaType;
import com.contentagg.parser.enums.SourceType;
import com.contentagg.parser.proto.ContentParsedEvent;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.*;

/**
 * Utility class for converting between Java and Protobuf types
 */
public final class ProtoConverterUtils {

    // Private constructor to prevent instantiation
    private ProtoConverterUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Конвертация Java enum SourceType в Protobuf enum
     */
    public static com.contentagg.parser.proto.SourceType toProtoSourceType(SourceType sourceType) {
        if (sourceType == null) {
            return com.contentagg.parser.proto.SourceType.SOURCE_TYPE_UNSPECIFIED;
        }

        return switch (sourceType) {
            case HABR -> com.contentagg.parser.proto.SourceType.SOURCE_TYPE_HABR;
            case VCRU -> com.contentagg.parser.proto.SourceType.SOURCE_TYPE_VCRU;
            case TELEGRAM -> com.contentagg.parser.proto.SourceType.SOURCE_TYPE_TELEGRAM;
            case RSS -> com.contentagg.parser.proto.SourceType.SOURCE_TYPE_RSS;
        };
    }

    /**
     * Обратная конвертация: Protobuf enum -> Java enum
     */
    public static SourceType fromProtoSourceType(com.contentagg.parser.proto.SourceType protoSourceType) {
        if (protoSourceType == null) {
            return null;
        }

        return switch (protoSourceType) {
            case SOURCE_TYPE_HABR -> SourceType.HABR;
            case SOURCE_TYPE_VCRU -> SourceType.VCRU;
            case SOURCE_TYPE_TELEGRAM -> SourceType.TELEGRAM;
            case SOURCE_TYPE_RSS -> SourceType.RSS;
            default -> null;
        };
    }

    /**
     * Конвертация Java enum ContentFormat в Protobuf enum
     */
    public static com.contentagg.parser.proto.ContentFormat toProtoContentFormat(ContentFormat format) {
        if (format == null) {
            return com.contentagg.parser.proto.ContentFormat.CONTENT_FORMAT_UNSPECIFIED;
        }

        return switch (format) {
            case HTML -> com.contentagg.parser.proto.ContentFormat.CONTENT_FORMAT_HTML;
            case MARKDOWN -> com.contentagg.parser.proto.ContentFormat.CONTENT_FORMAT_MARKDOWN;
            case PLAIN -> com.contentagg.parser.proto.ContentFormat.CONTENT_FORMAT_PLAIN;
        };
    }

    /**
     * Конвертация Java enum MediaType в Protobuf enum
     */
    public static com.contentagg.parser.proto.MediaType toProtoMediaType(MediaType mediaType) {
        if (mediaType == null) {
            return com.contentagg.parser.proto.MediaType.MEDIA_TYPE_UNSPECIFIED;
        }

        return switch (mediaType) {
            case IMAGE -> com.contentagg.parser.proto.MediaType.MEDIA_TYPE_IMAGE;
            case VIDEO -> com.contentagg.parser.proto.MediaType.MEDIA_TYPE_VIDEO;
            case DOCUMENT -> com.contentagg.parser.proto.MediaType.MEDIA_TYPE_DOCUMENT;
            case AUDIO -> com.contentagg.parser.proto.MediaType.MEDIA_TYPE_AUDIO;
        };
    }

    /**
     * Конвертация ContentParsedEvent из Protobuf в DTO
     */
    public static Map<String, Object> protoToMap(ContentParsedEvent event) {
        Map<String, Object> result = new HashMap<>();

        result.put("content_id", event.getContentId());
        result.put("external_id", event.getExternalId());
        result.put("source_type", fromProtoSourceType(event.getSourceType()));
        result.put("title", event.getTitle());
        result.put("url", event.getUrl());
        result.put("author_id", event.getAuthorId());
        result.put("author_name", event.getAuthorName());
        result.put("published_at", event.getPublishedAt());
        result.put("content_format", event.getContentFormat().name());
        result.put("parsed_at", event.getParsedAt());

        return result;
    }

    /**
     * Генерация SHA256 хеша контента
     */
    public static String generateContentHash(String content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(content.getBytes());
            return bytesToHex(encodedHash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    /**
     * Конвертация массива байтов в hex строку
     */
    public static String bytesToHex(byte[] hash) {
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }

    /**
     * Получение текущего Unix timestamp (milliseconds)
     */
    public static long getCurrentTimestamp() {
        return Instant.now().toEpochMilli();
    }

    /**
     * Конвертация Java timestamp в наши временные метки
     */
    public static long toProtoTimestamp(Date date) {
        if (date == null) {
            return getCurrentTimestamp();
        }
        return date.getTime();
    }

    /**
     * Парсинг Protobuf timestamp в Date
     */
    public static Date fromProtoTimestamp(long timestamp) {
        return new Date(timestamp);
    }

    /**
     * Проверка является ли строка валидным UUID
     */
    public static boolean isValidUUID(String uuid) {
        try {
            UUID.fromString(uuid);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Генерация UUID v4
     */
    public static String generateUUID() {
        return UUID.randomUUID().toString();
    }
}
