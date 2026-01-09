#!/bin/bash

# Content Aggregation System - Docker Infrastructure Management Script
# This script provides convenient commands to manage the Docker infrastructure

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

print_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

print_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

check_docker() {
    if ! command -v docker &> /dev/null; then
        print_error "Docker is not installed or not in PATH"
        exit 1
    fi

    if ! docker compose version &> /dev/null; then
        print_error "Docker Compose is not available"
        exit 1
    fi
}

start_all() {
    print_info "Starting all infrastructure services..."
    docker compose up -d
    print_info "Services started. Use 'docker compose ps' to check status."
}

stop_all() {
    print_info "Stopping all infrastructure services..."
    docker compose down
    print_info "Services stopped."
}

restart_all() {
    print_info "Restarting all infrastructure services..."
    docker compose restart
    print_info "Services restarted."
}

status() {
    print_info "Infrastructure services status:"
    docker compose ps
}

logs() {
    SERVICE="${1:-}"
    if [ -z "$SERVICE" ]; then
        print_info "Showing logs for all services (Ctrl+C to exit)..."
        docker compose logs -f
    else
        print_info "Showing logs for $SERVICE (Ctrl+C to exit)..."
        docker compose logs -f "$SERVICE"
    fi
}

health_check() {
    print_info "Checking health of all services..."

    echo ""
    echo "PostgreSQL Config:"
    docker exec contentagg-postgres-config pg_isready -U contentagg -d config_db || print_error "PostgreSQL Config is not healthy"

    echo ""
    echo "PostgreSQL Content:"
    docker exec contentagg-postgres-content pg_isready -U contentagg -d content_db || print_error "PostgreSQL Content is not healthy"

    echo ""
    echo "Redis:"
    docker exec contentagg-redis redis-cli -a contentagg123 ping || print_error "Redis is not healthy"

    echo ""
    echo "ZooKeeper:"
    docker exec contentagg-zookeeper nc -z localhost 2181 && echo "imok" || print_error "ZooKeeper is not healthy"

    echo ""
    echo "Kafka:"
    docker exec contentagg-kafka kafka-broker-api-versions --bootstrap-server localhost:9093 > /dev/null 2>&1 && print_info "Kafka is healthy" || print_error "Kafka is not healthy"

    echo ""
    echo "MinIO:"
    curl -sf http://localhost:9000/minio/health/live > /dev/null && print_info "MinIO is healthy" || print_error "MinIO is not healthy"
}

clean_all() {
    print_warn "This will stop all services and remove all volumes (ALL DATA WILL BE LOST)!"
    read -p "Are you sure? (yes/no): " -r
    echo
    if [[ $REPLY == "yes" ]]; then
        print_info "Stopping services and removing volumes..."
        docker compose down -v
        print_info "All services stopped and data removed."
    else
        print_info "Operation cancelled."
    fi
}

init_buckets() {
    print_info "Initializing MinIO buckets..."
    docker compose up minio-init
    print_info "MinIO buckets initialized."
}

psql_config() {
    print_info "Connecting to Config PostgreSQL..."
    docker exec -it contentagg-postgres-config psql -U contentagg -d config_db
}

psql_content() {
    print_info "Connecting to Content PostgreSQL..."
    docker exec -it contentagg-postgres-content psql -U contentagg -d content_db
}

redis_cli() {
    print_info "Connecting to Redis..."
    docker exec -it contentagg-redis redis-cli -a contentagg123
}

kafka_topics() {
    print_info "Listing Kafka topics..."
    docker exec contentagg-kafka kafka-topics --bootstrap-server localhost:9093 --list
}

show_urls() {
    print_info "Service URLs:"
    echo ""
    echo "PostgreSQL Config:    localhost:5432 (user: contentagg, db: config_db)"
    echo "PostgreSQL Content:   localhost:5433 (user: contentagg, db: content_db)"
    echo "Redis:                localhost:6379 (password: contentagg123)"
    echo "Kafka:                localhost:9092"
    echo "Kafka UI:             http://localhost:8080"
    echo "MinIO API:            http://localhost:9000"
    echo "MinIO Console:        http://localhost:9001 (user: minioadmin)"
    echo "ZooKeeper:            localhost:2181"
}

show_help() {
    cat << EOF
Content Aggregation System - Docker Infrastructure Management

Usage: $0 <command> [options]

Commands:
    start           Start all infrastructure services
    stop            Stop all infrastructure services
    restart         Restart all infrastructure services
    status          Show status of all services
    logs [service]  Show logs (all services or specific service)
    health          Run health checks on all services
    clean           Stop services and remove all volumes (destroys data)
    init-buckets    Initialize MinIO buckets
    psql-config     Connect to Config PostgreSQL database
    psql-content    Connect to Content PostgreSQL database
    redis           Connect to Redis CLI
    kafka-topics    List Kafka topics
    urls            Show service URLs
    help            Show this help message

Examples:
    $0 start
    $0 logs kafka
    $0 health
    $0 psql-config

EOF
}

# Main command dispatcher
check_docker

case "${1:-help}" in
    start)
        start_all
        ;;
    stop)
        stop_all
        ;;
    restart)
        restart_all
        ;;
    status)
        status
        ;;
    logs)
        logs "$2"
        ;;
    health)
        health_check
        ;;
    clean)
        clean_all
        ;;
    init-buckets)
        init_buckets
        ;;
    psql-config)
        psql_config
        ;;
    psql-content)
        psql_content
        ;;
    redis)
        redis_cli
        ;;
    kafka-topics)
        kafka_topics
        ;;
    urls)
        show_urls
        ;;
    help|--help|-h)
        show_help
        ;;
    *)
        print_error "Unknown command: $1"
        echo ""
        show_help
        exit 1
        ;;
esac
