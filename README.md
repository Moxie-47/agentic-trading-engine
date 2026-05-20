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

### First-time flow

1. `./start.sh` — starts Docker, LM Studio, backend, frontend
2. Open http://localhost:3000 — **redirected to Kite login page**
3. Complete Zerodha OAuth → **redirected to Trading Analysis dashboard**
4. System auto-bootstraps: fetches 9780 NSE instruments → resolves 33 tracked tokens → connects ticker
5. At 9:15 AM IST, ticks flow → candles aggregate → beliefs mutate → hypotheses generate → paper trades execute

### Kite Auth Gate

The frontend **redirects to `/zerodha/login` if Kite is not connected**. No pages are accessible until OAuth is completed. After login, you're redirected to the Trading Analysis dashboard. The auth check polls every 3 seconds so the redirect happens automatically once OAuth completes.

### Intraday constraints

- **Market hours only**: Hypotheses generated 9:15–15:00 IST, no entries outside this window
- **Auto square-off**: All positions closed at **15:15 IST**
- **Max 5 concurrent positions**
- **Max 2 positions per sector**
- **Kill switch**: Trip manually from Trading Analysis page to halt all entries

### AI (LM Studio)

The system uses a local LLM (qwen3.5-9b via LM Studio) for news event extraction:
- Rate limited to 5 extractions/minute
- Semaphore of 2 concurrent LLM calls (queued, not dropped)
- Extracts: event type, tickers, sectors, sentiment, confidence, key facts
- Results published as `AI_EXTRACTED` cognitive events visible in Event Stream
- Timeout: 120s per request

### Paper trading

- **LONG**: bullish confidence > 72%, sector momentum > 52%, contradiction < 30%
- **SHORT**: bearish confidence > 72%, sector momentum < 48% (weak sector), contradiction < 30%
- **Position sizing**: `capital% = confidence × 50` (rounded). Total capital: ₹50,000
- **Stop loss**: 1% (LONG: below entry, SHORT: above entry)
- **Target**: 2% (LONG: above entry, SHORT: below entry)
- **Exit engine** (8 checks every 30s): hard SL, target, hypothesis invalidated, contradiction spike > 50%, bullish collapse < 40%, PANIC regime, time-based 15:15, trailing stop after +1%

## End-to-end smoke

After `./start.sh` and Kite OAuth:

```bash
curl http://localhost:8080/actuator/health        # {"status":"UP"}
curl http://localhost:8080/api/kite/status         # {"hasActiveSession":true,...}
curl http://localhost:8080/api/beliefs/sectors     # 9 pre-seeded sectors
curl http://localhost:8080/api/beliefs/tickers     # 35 tracked tickers
curl http://localhost:8080/api/hypotheses/active   # active trade signals
curl http://localhost:8080/api/positions/open      # open paper positions
curl http://localhost:8080/api/ai/status           # {"enabled":true,"model":"qwen3.5-9b",...}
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

### LM Studio (AI extraction — enabled by default via `start.sh`)
- `LLM_BASE_URL=http://localhost:1234/v1` (LM Studio default)
- `LLM_MODEL=qwen3.5-9b` (or any model loaded in LM Studio)
- `LLM_API_KEY=lm-studio` (default, no real key needed)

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
