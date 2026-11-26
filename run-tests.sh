#!/usr/bin/env bash
# Runs backend and frontend tests and saves logs to test-logs/ (override with LOG_DIR=...)
set -u
cd "$(dirname "$0")"
LOG_DIR="${LOG_DIR:-test-logs}"
mkdir -p "$LOG_DIR"
STAMP=$(date +%Y%m%d-%H%M%S)

# The project targets Java 17: prefer JDK 21 or 17 when installed (macOS).
if [ -x /usr/libexec/java_home ]; then
    for version in 21 17; do
        if candidate=$(/usr/libexec/java_home -v "$version" 2>/dev/null); then
            export JAVA_HOME="$candidate"
            break
        fi
    done
fi
JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}java"
echo "JDK:  $("$JAVA_BIN" -version 2>&1 | head -1)"
echo "Node: $(node -v 2>/dev/null || echo 'not found')"
docker info > /dev/null 2>&1 || echo "WARNING: Docker is not running - Testcontainers tests will fail"

echo "== Backend: ./mvnw verify"
./mvnw -B verify > "$LOG_DIR/backend-$STAMP.log" 2>&1
BACKEND=$?
echo "   exit code $BACKEND, log: $LOG_DIR/backend-$STAMP.log"

echo "== Frontend: npm test + build"
(cd frontend && npm install --no-audit --no-fund && npm test && npm run build) \
    > "$LOG_DIR/frontend-$STAMP.log" 2>&1
FRONTEND=$?
echo "   exit code $FRONTEND, log: $LOG_DIR/frontend-$STAMP.log"

if [ $BACKEND -eq 0 ] && [ $FRONTEND -eq 0 ]; then
    echo "ALL GREEN"
else
    echo "FAILED"
fi
