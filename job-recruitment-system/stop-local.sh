#!/bin/bash
# Stop all locally deployed microservices

DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" >/dev/null 2>&1 && pwd )"
cd "$DIR"

echo "Stopping all microservices..."

for pidfile in logs/*.pid; do
    if [ -f "$pidfile" ]; then
        PID=$(cat "$pidfile")
        if kill -0 "$PID" 2>/dev/null; then
            echo "Stopping PID $PID ($(basename "$pidfile" .pid))..."
            kill "$PID" 2>/dev/null || true
        fi
        rm -f "$pidfile"
    fi
done

# Fallback kill by port
lsof -ti:8080,8081,8082,8083,8084,8085,8761 2>/dev/null | xargs kill -9 2>/dev/null || true

echo "All services stopped."
