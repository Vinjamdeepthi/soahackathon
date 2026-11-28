#!/bin/bash
# Local Multi-Service Deployment Script
# Online Job Recruitment System

set -e

DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" >/dev/null 2>&1 && pwd )"
cd "$DIR"

echo "=========================================================="
echo " Starting Full Microservices Deployment (Local)"
echo "=========================================================="

# 1. Check/Build JARs if missing
if [ ! -f "api-gateway/target/api-gateway-0.1.0-SNAPSHOT.jar" ]; then
    echo "[1/8] Packaging microservice JARs..."
    mvn clean package -DskipTests -q
else
    echo "[1/8] Jars already packaged."
fi

mkdir -p logs

# 2. Start Eureka Server
echo "[2/8] Starting Eureka Server on port 8761..."
java -jar eureka-server/target/eureka-server-0.1.0-SNAPSHOT.jar > logs/eureka.log 2>&1 &
EUREKA_PID=$!
echo $EUREKA_PID > logs/eureka.pid
echo "Waiting for Eureka Server to initialize..."
sleep 12

# 3. Start Auth Service
echo "[3/8] Starting Auth Service on port 8084..."
java -jar auth-service/target/auth-service-0.1.0-SNAPSHOT.jar > logs/auth.log 2>&1 &
echo $! > logs/auth.pid

# 4. Start Job Service - Instance 1 (Port 8081)
echo "[4/8] Starting Job Service (Instance 1) on port 8081..."
java -jar job-service/target/job-service-0.1.0-SNAPSHOT.jar > logs/job-1.log 2>&1 &
echo $! > logs/job-1.pid

# 5. Start Job Service - Instance 2 (Port 8085 - Load Balancing)
echo "[5/8] Starting Job Service (Instance 2) on port 8085..."
PORT=8085 java -jar job-service/target/job-service-0.1.0-SNAPSHOT.jar --server.port=8085 > logs/job-2.log 2>&1 &
echo $! > logs/job-2.pid

# 6. Start Application Service (Port 8082)
echo "[6/8] Starting Application Service on port 8082..."
java -jar application-service/target/application-service-0.1.0-SNAPSHOT.jar > logs/application.log 2>&1 &
echo $! > logs/application.pid

# 7. Start Recruitment Service (Port 8083)
echo "[7/8] Starting Recruitment Service on port 8083..."
java -jar recruitment-service/target/recruitment-service-0.1.0-SNAPSHOT.jar > logs/recruitment.log 2>&1 &
echo $! > logs/recruitment.pid

# Wait for services to register with Eureka
echo "Allowing microservices to register with Eureka..."
sleep 10

# 8. Start API Gateway (Port 8080)
echo "[8/8] Starting API Gateway on port 8080..."
java -jar api-gateway/target/api-gateway-0.1.0-SNAPSHOT.jar > logs/gateway.log 2>&1 &
echo $! > logs/gateway.pid

echo "Waiting for API Gateway startup..."
sleep 6

echo "=========================================================="
echo " DEPLOYMENT COMPLETE! All services running in background."
echo "=========================================================="
echo " - Eureka Dashboard : http://localhost:8761"
echo " - API Gateway      : http://localhost:8080"
echo " - Auth Service     : http://localhost:8084"
echo " - Job Service (1)  : http://localhost:8081"
echo " - Job Service (2)  : http://localhost:8085 (Load Balanced)"
echo " - Application Svc  : http://localhost:8082"
echo " - Recruitment Svc  : http://localhost:8083"
echo "=========================================================="
echo " Logs are streaming to ./logs/*.log"
echo " To stop all services, run: ./stop-local.sh"
