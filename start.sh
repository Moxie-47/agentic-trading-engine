#!/usr/bin/env bash
set -euo pipefail

# ──────────────────────────────────────────────────────────────────────
# start.sh — One-command startup for the entire Agentic Trading stack.
#
# Usage:   ./start.sh          (starts everything)
#          ./start.sh --no-ai  (skip LM Studio)
#          ./start.sh --stop   (tears everything down)
# ──────────────────────────────────────────────────────────────────────

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'
log()  { echo -e "${GREEN}[start]${NC} $*"; }
warn() { echo -e "${YELLOW}[start]${NC} $*"; }
err()  { echo -e "${RED}[start]${NC} $*" >&2; }

# ── Stop mode ─────────────────────────────────────────────────────────
if [[ "${1:-}" == "--stop" ]]; then
    log "Stopping all services..."
    # Frontend
    pkill -f "vite.*agentic-trading/frontend" 2>/dev/null && log "Frontend stopped" || true
    # Backend
    pkill -f "spring-boot:run.*agentic-trading" 2>/dev/null && log "Backend stopped" || true
    pkill -f "AgenticTradingApplication" 2>/dev/null || true
    # Docker
    docker-compose down 2>/dev/null && log "Docker services stopped" || true
    log "All stopped."
    exit 0
fi

SKIP_AI=false
[[ "${1:-}" == "--no-ai" ]] && SKIP_AI=true

# ── Prerequisites ─────────────────────────────────────────────────────
command -v docker >/dev/null || { err "docker not found"; exit 1; }
command -v java   >/dev/null || { err "java not found (need Java 21)"; exit 1; }
command -v node   >/dev/null || { err "node not found"; exit 1; }

JAVA_VER=$(java -version 2>&1 | head -1 | grep -oE '"[0-9]+' | tr -d '"')
[[ -n "$JAVA_VER" && "$JAVA_VER" -ge 21 ]] || { err "Java 21+ required (found ${JAVA_VER:-unknown})"; exit 1; }

# ── 1. Docker Compose (Postgres, Redis, SearXNG) ─────────────────────
log "Starting Docker services (Postgres, Redis, SearXNG)..."
docker-compose up -d

# Wait for Postgres
log "Waiting for Postgres..."
for i in $(seq 1 30); do
    docker exec trading-postgres pg_isready -U trading -d trading &>/dev/null && break
    sleep 1
done
docker exec trading-postgres pg_isready -U trading -d trading &>/dev/null || { err "Postgres not ready after 30s"; exit 1; }
log "Postgres ready."

# Wait for Redis
log "Waiting for Redis..."
for i in $(seq 1 15); do
    docker exec trading-redis redis-cli -p 6379 ping 2>/dev/null | grep -q PONG && break
    sleep 1
done
log "Redis ready."

# ── 2. LM Studio ─────────────────────────────────────────────────────
if [[ "$SKIP_AI" == false ]]; then
    if command -v lms &>/dev/null; then
        # Check if LM Studio server is already running
        if curl -s http://localhost:1234/v1/models &>/dev/null; then
            log "LM Studio already serving on :1234"
        else
            log "Starting LM Studio server..."
            lms server start 2>/dev/null || true
            sleep 2
        fi

        # Check if a model is loaded
        LOADED=$(lms ls 2>/dev/null | grep "✓ LOADED" | head -1 || true)
        if [[ -z "$LOADED" ]]; then
            log "Loading qwen3.5-9b model..."
            lms load qwen3.5-9b 2>/dev/null || warn "Could not auto-load model. Load manually in LM Studio."
            sleep 3
        else
            log "Model already loaded: $(echo "$LOADED" | awk '{print $1}')"
        fi
    else
        warn "lms CLI not found. Start LM Studio manually on port 1234, or re-run with --no-ai"
    fi
fi

# ── 3. Backend (Spring Boot) ──────────────────────────────────────────
# Kill any existing backend
pkill -f "AgenticTradingApplication" 2>/dev/null || true
sleep 1

log "Starting backend (Spring Boot on :8080)..."
cd "$ROOT"
nohup ./mvnw -q spring-boot:run > "$ROOT/backend.log" 2>&1 &
BACKEND_PID=$!
echo "$BACKEND_PID" > "$ROOT/.backend.pid"

# Wait for backend to be ready
log "Waiting for backend..."
for i in $(seq 1 60); do
    if curl -sf http://localhost:8080/actuator/health &>/dev/null; then
        break
    fi
    # Check if process died
    if ! kill -0 "$BACKEND_PID" 2>/dev/null; then
        err "Backend failed to start. Check backend.log"
        tail -20 "$ROOT/backend.log"
        exit 1
    fi
    sleep 1
done

if curl -sf http://localhost:8080/actuator/health &>/dev/null; then
    log "Backend ready on http://localhost:8080"
else
    err "Backend not ready after 60s. Check backend.log"
    exit 1
fi

# ── 4. Frontend (Vite dev server) ─────────────────────────────────────
# Kill any existing frontend
pkill -f "vite.*agentic-trading/frontend" 2>/dev/null || true
sleep 1

cd "$ROOT/frontend"
if [[ ! -d node_modules ]]; then
    log "Installing frontend dependencies..."
    npm install --silent
fi

log "Starting frontend (Vite on :3000)..."
nohup npx vite --host > "$ROOT/frontend.log" 2>&1 &
FRONTEND_PID=$!
echo "$FRONTEND_PID" > "$ROOT/.frontend.pid"

# Wait for frontend
for i in $(seq 1 15); do
    curl -sf http://localhost:3000 &>/dev/null && break
    sleep 1
done

# ── Done ──────────────────────────────────────────────────────────────
echo ""
log "═══════════════════════════════════════════════════════════"
log "  Agentic Trading is running!"
log "═══════════════════════════════════════════════════════════"
log ""
log "  Frontend:  http://localhost:3000"
log "  Backend:   http://localhost:8080"
log "  SearXNG:   http://localhost:8888"
log ""
log "  Backend log:  tail -f $ROOT/backend.log"
log "  Frontend log: tail -f $ROOT/frontend.log"
log ""
log "  Stop all:     ./start.sh --stop"
log ""
if [[ "$SKIP_AI" == true ]]; then
    warn "  AI disabled (--no-ai). News extraction will use rule-based fallback."
else
    if curl -sf http://localhost:1234/v1/models &>/dev/null; then
        log "  AI (LM Studio): ✅ serving on :1234"
    else
        warn "  AI (LM Studio): ❌ not reachable on :1234. Start it manually."
    fi
fi
log ""
