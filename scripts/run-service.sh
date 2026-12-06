
#!/usr/bin/env bash

set -euo pipefail

# ==========================================
# CAMPUS NAKSHA - SERVICE STARTUP SCRIPT
# ==========================================

# Get project root directory
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# Get requested service name
SERVICE="${1:-}"

# ==========================================
# 1. VALIDATE SERVICE NAME
# ==========================================

if [[ -z "$SERVICE" ]]; then
    echo "Usage: ./scripts/run-service.sh <service-name>"
    echo
    echo "Available services:"
    echo "  service-registry"
    echo "  api-gateway"
    echo "  identity-service"
    echo "  incident-service"
    echo "  emergency-service"
    exit 1
fi

# ==========================================
# 2. LOAD ENVIRONMENT VARIABLES
# ==========================================

ENV_FILE="$ROOT_DIR/.env"

if [[ ! -f "$ENV_FILE" ]]; then
    echo "ERROR: .env file not found at:"
    echo "$ENV_FILE"
    exit 1
fi

# Export all variables from .env
set -a
source "$ENV_FILE"
set +a

# ==========================================
# 3. SELECT SERVICE POM
# ==========================================

case "$SERVICE" in

    service-registry)
        POM="$ROOT_DIR/infrastructure/service-registry/pom.xml"
        ;;

    api-gateway)
        POM="$ROOT_DIR/infrastructure/api-gateway/pom.xml"
        ;;

    identity-service)
        POM="$ROOT_DIR/services/identity-service/pom.xml"
        ;;

    incident-service)
        POM="$ROOT_DIR/services/incident-service/pom.xml"
        ;;

    emergency-service)
        POM="$ROOT_DIR/services/emergency-service/pom.xml"
        ;;

    *)
        echo "ERROR: Unknown service: $SERVICE"
        echo
        echo "Available services:"
        echo "  service-registry"
        echo "  api-gateway"
        echo "  identity-service"
        echo "  incident-service"
        echo "  emergency-service"
        exit 1
        ;;

esac

# ==========================================
# 4. VALIDATE JWT SECRET
# ==========================================

# JWT is required for these services:
# - Identity Service
# - Incident Service
# - Emergency Service

if [[ "$SERVICE" == "identity-service" || \
      "$SERVICE" == "incident-service" || \
      "$SERVICE" == "emergency-service" ]]; then

    if [[ -z "${JWT_SECRET:-}" ]]; then
        echo "ERROR: JWT_SECRET is not set in .env"
        exit 1
    fi

fi

# ==========================================
# 5. VALIDATE POM FILE
# ==========================================

if [[ ! -f "$POM" ]]; then
    echo "ERROR: pom.xml not found:"
    echo "$POM"
    exit 1
fi

# ==========================================
# 6. CHECK MAVEN INSTALLATION
# ==========================================

if ! command -v mvn >/dev/null 2>&1; then
    echo "ERROR: Maven is not installed or not in PATH."
    exit 1
fi

# ==========================================
# 7. START SERVICE
# ==========================================

echo
echo "=========================================="
echo " CAMPUS NAKSHA - STARTING SERVICE"
echo "=========================================="
echo "Service : $SERVICE"
echo "POM     : $POM"
echo "=========================================="
echo

exec mvn -f "$POM" spring-boot:run
