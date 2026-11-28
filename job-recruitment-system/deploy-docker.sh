#!/bin/bash
# 1-Click Docker Compose Deployment

set -e

DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" >/dev/null 2>&1 && pwd )"
cd "$DIR"

echo "=========================================================="
echo " Building and Deploying via Docker Compose"
echo "=========================================================="

# 1. Package JARs
echo "[1/3] Packaging JARs..."
mvn clean package -DskipTests -q

# 2. Setup .env if missing
if [ ! -f .env ]; then
    echo "[2/3] Creating .env from .env.example..."
    cp .env.example .env
fi

# 3. Deploy via Docker Compose
echo "[3/3] Launching Docker containers..."
docker compose down --remove-orphans 2>/dev/null || true
docker compose up --build -d

echo "=========================================================="
echo " DOCKER DEPLOYMENT SUCCESSFUL!"
echo "=========================================================="
echo " View containers: docker compose ps"
echo " View logs:       docker compose logs -f api-gateway"
echo " Stop containers: docker compose down"
echo "=========================================================="
