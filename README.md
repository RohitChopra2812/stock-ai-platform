# Stock AI Platform

An AI-powered stock market analyzer built with Java Spring Boot, integrating Claude AI, real-time market data, event streaming, and vector search.

## Features

- **JWT Authentication** — secure register/login with BCrypt password hashing
- **Real-time Stock Prices** — live data from Alpaca Markets API with Redis caching
- **AI Sentiment Analysis** — financial news analyzed by Claude AI via Kafka pipeline
- **PDF Document RAG** — upload financial reports, ask questions using vector similarity search
- **Claude AI Agent** — conversational agent with tool use (stock price, news, document search)
- **Price Alerts** — set price thresholds, auto-triggered by background scheduler
- **Swagger UI** — interactive API documentation

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Backend | Java 21, Spring Boot 4 |
| Security | Spring Security 6, JWT (JJWT) |
| Database | PostgreSQL 16 + pgvector |
| Cache | Redis 7 |
| Messaging | Apache Kafka |
| AI | Claude AI (Anthropic) |
| Market Data | Alpaca Markets API |
| News | NewsAPI |
| PDF Processing | Apache PDFBox 3 |
| Migrations | Flyway |
| Docs | SpringDoc OpenAPI (Swagger) |
| Containerization | Docker Compose |

## Architecture

```
Client → Spring Boot API
           ├── Auth (JWT)
           ├── Stock Service → Alpaca API → Redis Cache
           ├── News Service → NewsAPI → Kafka → Claude AI → PostgreSQL
           ├── Document Service → PDFBox → pgvector (RAG)
           ├── Agent Service → Claude AI (Tool Use)
           └── Alert Service → Scheduler → Redis
```

## Getting Started

### Prerequisites

- Java 21
- Docker & Docker Compose
- Alpaca Markets account (free)
- NewsAPI key (free)
- Claude AI API key

### Setup

1. **Clone the repository**
   ```bash
   git clone https://github.com/RohitChopra2812/stock-ai-platform.git
   cd stock-ai-platform
   ```

2. **Create `.env` file** (copy from `.env.example`)
   ```bash
   cp .env.example .env
   ```
   Fill in your API keys in `.env`.

3. **Run with Docker Compose**
   ```bash
   docker compose up --build
   ```

4. **Access the API**
   - Base URL: `http://localhost:8080/api`
   - Swagger UI: `http://localhost:8080/api/swagger-ui/index.html`

### Running Locally (without Docker)

1. Start infrastructure only:
   ```bash
   docker compose up postgres redis zookeeper kafka
   ```

2. Run the app:
   ```bash
   mvn spring-boot:run
   ```

## API Endpoints

### Auth
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register new user |
| POST | `/api/auth/login` | Login and get JWT token |

### Stocks
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/stocks/search?query=AAPL` | Search stocks |
| GET | `/api/stocks/{symbol}/price` | Get real-time price |
| GET | `/api/stocks/{symbol}/history` | Get full price history |
| GET | `/api/stocks/{symbol}/news` | Fetch and analyze news |
| POST | `/api/stocks/watchlist` | Add stock to watchlist |
| GET | `/api/stocks/watchlist` | Get watchlist |
| DELETE | `/api/stocks/watchlist/{symbol}` | Remove from watchlist |

### Documents (RAG)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/documents/upload` | Upload PDF document |
| GET | `/api/documents` | List documents |
| POST | `/api/documents/{id}/query` | Ask question about document |

### AI Agent
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/agent/chat` | Chat with AI agent |

### Alerts
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/alerts` | Create price alert |
| GET | `/api/alerts` | Get all alerts |
| DELETE | `/api/alerts/{id}` | Delete alert |

## Environment Variables

| Variable | Description |
|----------|-------------|
| `JWT_SECRET` | Secret key for JWT signing |
| `ALPACA_API_KEY` | Alpaca Markets API key |
| `ALPACA_SECRET_KEY` | Alpaca Markets secret key |
| `NEWSAPI_KEY` | NewsAPI key |
| `CLAUDE_API_KEY` | Claude AI API key |
| `CLAUDE_BASE_URL` | Claude API base URL |
| `CLAUDE_MODEL` | Claude model name |
| `DB_USERNAME` | PostgreSQL username |
| `DB_PASSWORD` | PostgreSQL password |
| `UPLOAD_DIR` | Directory for uploaded PDFs |

## Project Structure

```
src/main/java/com/stockai/stock_ai_platform/
├── client/          # External API clients (Alpaca, NewsAPI, Claude)
├── config/          # Spring configuration (Security, Kafka, Redis)
├── controller/      # REST controllers
├── dto/             # Data transfer objects
├── entity/          # JPA entities
├── event/           # Kafka event models
├── exception/       # Global exception handling
├── repository/      # Spring Data JPA repositories
├── scheduler/       # Background schedulers
├── security/        # JWT filter and utilities
└── service/         # Business logic
```

## Future Scope

### Price History Audit & Analytics
- `price_snapshots` already stores every price fetch with volume and timestamp — the data layer is complete
- Planned: `GET /api/stocks/{symbol}/history?from=&to=` with date range filtering
- Planned: Aggregated OHLCV endpoints (hourly/daily candlestick data) for charting
- Planned: Price change % and volatility metrics derived from snapshot history

### Embedding Model Upgrade
- `EmbeddingService` currently uses a custom hash-based algorithm (lexical overlap only)
- Planned: Replace with a real pretrained model (e.g. `all-MiniLM-L6-v2` via ONNX Runtime) for true semantic similarity in document RAG queries

### Alert Notifications
- `PriceAlert` marks alerts as `triggered` in the DB but sends no notification
- Planned: Email (via Spring Mail) or WebSocket push when an alert fires

### Price History Chart API
- Expose `price_snapshots` as a time-series endpoint for frontend charting libraries
- Planned: `GET /api/stocks/{symbol}/chart?interval=1h` returning bucketed OHLCV data
