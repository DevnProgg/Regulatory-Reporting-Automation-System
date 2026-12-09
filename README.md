# Regulatory Reporting Automation System (Lesotho / CBL)

A finished, demo-ready regulatory reporting stack for a Lesotho bank. It ingests core-banking-style data, calculates Basel III/CBL regulatory metrics, stores an auditable snapshot, and presents/exports reports for supervisors.

## What it delivers

- **Transactional/source ingestion**: PostgreSQL `cbs` schema (customers, accounts, loans, loan performance, capital components, liquidity assets, 30-day cash flows) populated by a real-time-style simulator.
- **Regulatory calculations** (calculation engine, Spring Batch):
  - **RWA** (Basel III standardized approach, Lesotho overrides)
  - **CAR / CET1 / Tier 1** (CBL minimums: CAR 15%, Tier 1 10%, CET1 8%)
  - **LCR** (HQLA / 30-day net cash outflows, minimum 100%)
  - **NPL ratio & buckets** (CBL days-past-due classification)
  - **ECL / IFRS 9 staging** with Lesotho minimum provisioning floors
- **Auditability**: immutable snapshot runs + per-step `metrics.calculation_audit` + metric components.
- **API**: Core API for dashboard/snapshots/metrics and a proxy trigger to the engine.
- **Frontend**: dashboard with CBL compliance view and export to **CSV / XML / PDF (print)**.
- **Real-time data simulator**: generates realistic Lesotho-flavoured customers/loans (LSL/ZAR, Maseru towns, SMEs/microfinance, mortgages) and liquidity/capital inputs.

## Architecture

```text
RealTimeDataSimulator (Python)  -->  PostgreSQL (cbs/source_read)
                                           |
                                           v
                              Calculation Engine (Spring Boot, :8081)
                                - Spring Batch snapshot job
                                - RWA/CAR/LCR/NPL/ECL services
                                - writes snapshots + metrics + audit
                                           |
                                           v
                              Core API (Spring Boot, :8080)  <-- Frontend/Nginx (:3000)
                                - /api/regulatory/dashboard
                                - /api/regulatory/snapshots
                                - /api/regulatory/calculate (proxy)
```

## Lesotho / CBL realism baked in

- Currency: **LSL (Maloti)** (with some ZAR exposure).
- Local context: Lesotho names/towns, local corporates, SME & microfinance products.
- CBL-style thresholds: **CAR 15%**, **Tier 1 10%**, **CET1 8%**, **LCR 100%**.
- NPL classification (DPD): Standard 0-30, Watch 31-60, Substandard 61-90, Doubtful 91-180, Loss 180+.
- Risk-weight overrides: Lesotho sovereign 0%, public-sector corp 50%, high-LTV residential mortgage 50%, SME < LSL 5m at 75%.
- LCR HQLA haircuts (Level 1/2A/2B) and 30-day inflow cap at 75% of outflows.

## Run with Docker (recommended)

Prerequisite: Docker + Docker Compose.

```bash
# 1) Start the full stack (db + rabbitmq + engine + core api + frontend)
docker compose up --build -d

# 2) Seed Lesotho sample data (one-shot; run after db is healthy)
docker compose --profile seed run --rm simulator
```

Then open:
- Dashboard (frontend): http://localhost:3000
- Core API: http://localhost:8080/api/regulatory/dashboard
- Calculation engine: http://localhost:8081/api/engine/snapshots
- RabbitMQ management (optional): http://localhost:15672 (guest/guest)

In the dashboard, pick today's date, choose a calculation type, and click **Run calculation**. Export CSV/XML/PDF from the UI.

Stop: `docker compose down` (add `-v` to also remove the Postgres volume).

Configuration: copy `.env.example` to `.env` to override ports/credentials.

## Run locally (without Docker)

### Prerequisites
- Java 21+ / Maven wrapper (`./mvnw`)
- Node 20+ / npm
- PostgreSQL 14+
- Python 3.10+ (for simulator)
- RabbitMQ (optional; engine runs even if RabbitMQ is down — events are best-effort)

### 1) Database
```bash
createdb RegulatoryReportingSystem
psql -d RegulatoryReportingSystem -f db/init.sql
```

### 2) Seed sample data
```bash
cd RealTimeDataSimulator
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env   # adjust if needed
python main.py
```

### 3) Run services
```bash
cd Backend/calculation_engine && ./mvnw spring-boot:run   # :8081
cd Backend/core_api && ./mvnw spring-boot:run             # :8080
cd frontend && npm install && npm run dev                  # Vite dev server
```

## Key endpoints

Core API (`:8080`):
- `GET /api/regulatory/dashboard` – latest snapshot + metrics
- `GET /api/regulatory/snapshots` – snapshot runs
- `GET /api/regulatory/snapshot/{id}/metrics`
- `POST /api/regulatory/calculate` – triggers engine (proxy)
- `POST /api/regulatory/snapshot/{id}/approve`

Calculation Engine (`:8081`):
- `POST /api/engine/calculate` – run batch `{ snapshotDate, calculationType, initiatedBy }`
- `GET /api/engine/snapshots`, `/api/engine/snapshots/{id}/metrics`, `/api/engine/snapshots/{id}/audit`

## Reports / exports
- **CSV / XML**: downloaded from the dashboard (includes CAR/CET1/Tier1/LCR/NPL/ECL/RWA and identifiers).
- **PDF**: browser print-to-PDF of the report view (no server-side PDF dependency).

## Notes on correctness & safety
- Calculations are **snapshot-isolated** and **idempotent per run** (re-running the same date/type replaces the previous snapshot atomically at the snapshot level).
- Ratios handle divide-by-zero safely; NPL logic handles missing DPD/classification defensively.
- RabbitMQ publish is best-effort so metric calculation works in environments without a broker.
- Schema is defined once in `db/init.sql`.

## Project layout

- `Backend/calculation_engine` – Spring Batch + calculation services + engine API
- `Backend/core_api` – read/approval API consumed by the frontend
- `frontend` – React + Vite + Tailwind dashboard (nginx in Docker)
- `RealTimeDataSimulator` – Python data generator (Lesotho context)
- `db/init.sql` – canonical Postgres schema
- `docker-compose.yml` – full-stack deployment
- `docs/` – architecture and regulatory notes

## Tests

```bash
cd Backend/calculation_engine && ./mvnw test
cd Backend/core_api && ./mvnw test
cd frontend && npm run build
```

> The Spring `*ApplicationTests` are context-smoke tests and require a reachable Postgres (and, for full context, RabbitMQ). The calculation logic is isolated in services for unit testing.
