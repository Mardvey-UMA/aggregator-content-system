package com.contentagg.aggregator.utils.jooq;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jooq.Converter;
import org.jooq.JSONB;

import java.util.Map;

public class JsonbToMapConverter implements Converter<JSONB, Map<String, String>> {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final TypeReference<Map<String, String>> mapType = new TypeReference<Map<String, String>>() {};

    @Override
    public Map<String, String> from(JSONB databaseObject) {
        if (databaseObject == null) {
            return null;
        }
        try {
            return objectMapper.readValue(databaseObject.data(), mapType);
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert JSONB to Map", e);
        }
    }

    @Override
    public JSONB to(Map<String, String> userObject) {
        if (userObject == null) {
            return null;
        }
        try {
            return JSONB.valueOf(objectMapper.writeValueAsString(userObject));
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert Map to JSONB", e);
        }
    }

    @Override
    public Class<JSONB> fromType() {
        return JSONB.class;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Class<Map<String, String>> toType() {
        return (Class<Map<String, String>>) (Class<?>) Map.class;
    }
}
