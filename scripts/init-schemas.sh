#!/bin/bash
set -e

echo "Creating PostgreSQL schemas for multi-schema setup..."

# Создаём схемы для каждого сервиса
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    -- Создаём схемы для доменных областей
    CREATE SCHEMA IF NOT EXISTS config;
    CREATE SCHEMA IF NOT EXISTS parser;
    CREATE SCHEMA IF NOT EXISTS aggregator;

    -- Даём права пользователю
    GRANT ALL PRIVILEGES ON SCHEMA config TO "$POSTGRES_USER";
    GRANT ALL PRIVILEGES ON SCHEMA parser TO "$POSTGRES_USER";
    GRANT ALL PRIVILEGES ON SCHEMA aggregator TO "$POSTGRES_USER";

    -- Устанавливаем search_path для каждой схемы при необходимости
    -- ALTER USER "$POSTGRES_USER" SET search_path TO public, config, parser, aggregator;

    echo "Schemas created successfully!";
EOSQL

echo "Schema initialization completed!"
