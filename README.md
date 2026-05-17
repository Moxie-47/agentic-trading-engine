# Agentic Trading System

Recursive cognition engine for Indian equity markets. Java 21 + Spring Boot 3 backend, React + Vite + TS dashboard, TimescaleDB + Valkey (Redis-compatible) + SearXNG infrastructure.

The system ingests Zerodha Kite ticks, aggregates candles, maintains event-sourced belief states (market/sector/ticker), runs autonomous cognitive agents that mutate beliefs (never trade directly), generates probabilistic trade hypotheses, and executes paper trades through a recursive exit engine guarded by a kill switch.

## Quick start

```bash
# One command — starts Docker, LM Studio, backend, frontend:
./start.sh

# Without AI:
./start.sh --no-ai

# Stop everything:
./start.sh --stop
```

### Manual start (if you prefer)

```bash
docker-compose up -d                          # 1. Infrastructure
# Create .env in repo root (see env vars below)
./mvnw spring-boot:run                        # 2. Backend (:8080)
cd frontend && npm install && npm run dev      # 3. Frontend (:3000)
```

Backend: http://localhost:8080 — Frontend: http://localhost:3000 — SearXNG: http://localhost:8888

## End-to-end smoke

After `docker-compose up -d` and `./mvnw spring-boot:run`:

```bash
curl http://localhost:8080/actuator/health        # {"status":"UP"}
curl http://localhost:8080/api/system/health      # market regime + counts
curl http://localhost:8080/api/beliefs/sectors    # 9 pre-seeded sectors
curl http://localhost:8080/api/propagation/graph  # 42 dependency edges
curl http://localhost:8080/api/agents             # 5 registered agents
curl http://localhost:8080/api/ai/status          # {"enabled":false,...}
```

## Required environment variables

Create `.env` in the repo root. **Do not commit it.** `.gitignore` already excludes `.env`.

### Zerodha Kite Connect
- `KITE_API_KEY` — from Kite Connect developer console
- `KITE_API_SECRET` — paired secret
- `KITE_ACCESS_TOKEN` — optional. Seeds the first session if you already have a token from a manual exchange. Otherwise use the frontend OAuth flow (below).
- `KITE_USER_ID` — optional. Convenience only; auto-populated on successful FE exchange.

#### Daily token rotation via the frontend

Kite access tokens expire ~6 AM IST. To refresh without editing `.env`:

1. On Zerodha's developer console, set the app's **Redirect URL** to
   `http://localhost:3000/zerodha/login` (or your deployed frontend equivalent).
2. In the dashboard sidebar, open **admin → Kite Session**.
3. Click **Open Kite Login** → log in with Zerodha credentials + 2FA.
4. Kite redirects back to `/zerodha/login?request_token=…`. The page auto-detects
   the token, calls `POST /api/kite/auth/exchange`, and persists the new
   `access_token` into the `kite_sessions` table. The backend `KiteSessionManager`
   prefers the active DB row over `KITE_ACCESS_TOKEN`, so the ticker picks up
   the new token on next reconnect (no app restart required).

The `access_token` never leaves the server — only `userId` and `issuedAt`
metadata are returned to the frontend.

### Database (matches docker-compose defaults)
- `POSTGRES_HOST=localhost`
- `POSTGRES_PORT=5432`
- `POSTGRES_DB=trading`
- `POSTGRES_USER=trading`
- `POSTGRES_PASSWORD=trading`

### Redis / Valkey (docker host port 6380 → container 6379 to avoid colliding with system Redis on 6379)
- `REDIS_HOST=localhost`
- `REDIS_PORT=6380`

### SearXNG
- `SEARXNG_BASE_URL=http://localhost:8888`

### Ollama (Phase 14 — disabled by default; install Ollama locally if you want to enable)
- `OLLAMA_BASE_URL=http://localhost:11434`
- `OLLAMA_MODEL=qwen2.5:7b`

### Spring
- `SPRING_PROFILES_ACTIVE=local`

## Architecture phases

The system is built in 14 phases. Each phase is one git commit. See `/Users/sahilin/Downloads/agentic-trading-phases.md` for the full specification.

| Phase | Package | Purpose |
|------:|---------|---------|
| 1  | `candle/`, `kite/` | Market data ingestion + candle hypertable |
| 2  | `eventsourcing/`, `beliefs/`, `cognition/`, `memory/` | Event store + belief states + decay/contradiction |
| 3  | `news/`, `search/`, `scrape/` | RSS + SearXNG + Jsoup scraping |
| 4  | `propagation/` | Recursive belief cascade across dependency graph |
| 5  | `frontend/` | React dashboard v1 |
| 6  | `agents/` | 5 cognitive agents + orchestration |
| 7  | `intelligence/` | SearXNG-triggered context retrieval |
| 8  | `frontend/` extended | Causality graph, replay, heatmap |
| 9  | `hypothesis/` | Trade hypothesis generator + reevaluator |
| 10 | `execution/` | Paper trading + recursive exits + kill switch |
| 11 | `portfolio/` | Portfolio-level cognition + metrics |
| 12 | `metacognition/` | Self-evaluation + reliability + calibration |
| 13 | `replay/` | Time-travel debugging |
| 14 | `ai/` | LangChain4j + Ollama (disabled by default) |

## Critical non-negotiables

1. **Never** skip paper trading. Minimum 30 trading days before live.
2. **Never** remove the kill switch.
3. **Never** allow belief propagation depth > 6.
4. **Never** call LLM in synchronous execution path.
5. **Never** raise `max-positions` above 5 initially.
6. **Always** replay before diagnosing unexpected behavior.

## Infrastructure notes

- **TimescaleDB pg16** (Postgres 16 + Timescale 2.27) on host port 5432
- **Valkey 7-alpine** on host port 6380 (Redis-compatible; chosen over `redis:7-alpine` due to Docker Hub pull failures during build)
- **SearXNG** on host port 8888 with minimal JSON-enabled config in `searxng/`
