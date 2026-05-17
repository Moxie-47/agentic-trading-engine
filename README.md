# Agentic Trading System

Recursive cognition engine for Indian equity markets. Java 21 + Spring Boot 3 backend, React + Vite + TS dashboard, TimescaleDB + Valkey (Redis-compatible) + SearXNG infrastructure.

The system ingests Zerodha Kite ticks, aggregates candles, maintains event-sourced belief states (market/sector/ticker), runs autonomous cognitive agents that mutate beliefs (never trade directly), generates probabilistic trade hypotheses, and executes paper trades through a recursive exit engine guarded by a kill switch.

## Quick start

```bash
# 1. Bring up infrastructure (Postgres/TimescaleDB pg16, Valkey, SearXNG)
docker-compose up -d

# 2. Configure environment (see "Required env vars" below)
# Create .env in repo root (gitignored). Do NOT commit it.

# 3. Build + run backend (Java 21 required; Maven wrapper bundled)
JAVA_HOME=/path/to/java-21 ./mvnw spring-boot:run

# 4. Run frontend (separate terminal)
cd frontend && npm install && npm run build  # production build
cd frontend && npm run dev                    # dev server on 5173
```

Backend: http://localhost:8080 — Frontend: http://localhost:5173 — SearXNG: http://localhost:8888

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
- `KITE_ACCESS_TOKEN` — daily access token (rotate each morning)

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
