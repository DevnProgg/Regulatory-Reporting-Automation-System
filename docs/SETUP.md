# Setup & operations

## Docker (recommended)

```bash
cp .env.example .env          # optional
docker compose up --build -d  # db, rabbitmq, calculation-engine, core-api, frontend
docker compose --profile seed run --rm simulator  # seed Lesotho sample data
```

- Frontend: http://localhost:3000
- Core API: http://localhost:8080
- Calculation engine: http://localhost:8081
- RabbitMQ UI: http://localhost:15672 (guest/guest)

The Postgres schema is applied automatically on first boot from `db/init.sql` (`docker-entrypoint-initdb.d`).

## Local (without Docker)

### Environment variables

**Calculation engine** (`Backend/calculation_engine/.env`)
- `DATABASE_URL` (default `jdbc:postgresql://localhost:5432/RegulatoryReportingSystem`)
- `DATABASE_USER` / `DATABASE_PASSWORD`
- `RABBITMQ_HOST_IP` / `RABBITMQ_PORT` / `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` (optional; best-effort)
- `SERVER_PORT` (default `8081`)
- `SCHEDULING_ENABLED` (`false` by default)

**Core API** (`Backend/core_api/.env`)
- `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`
- `SERVER_PORT` (default `8080`)
- `CALC_ENGINE_URL` (default `http://localhost:8081`)

**Frontend** (`frontend/.env`)
- `VITE_API_URL` (default `/api/regulatory`; Vite proxies to `:8080` in dev)
- `VITE_ENGINE_URL` (default `/api/engine`)

**Simulator** (`RealTimeDataSimulator/.env`)
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`

### Run order
1. Postgres up + `db/init.sql` applied.
2. `RealTimeDataSimulator/main.py` to seed data (uses today's date for `as_of_date`).
3. Start calculation engine (`8081`).
4. Start core API (`8080`).
5. Start frontend (`npm run dev`).

## Typical demo flow
1. Seed data (`python RealTimeDataSimulator/main.py` or the `simulator` compose profile).
2. Open dashboard and click **Run calculation** for today's date (Monthly).
3. Review CAR/LCR/NPL/ECL cards and CBL compliance table.
4. Export CSV/XML or Print-to-PDF.

## Troubleshooting
- **Dashboard shows "No snapshots available"**: run the simulator, then trigger a calculation.
- **Trigger fails**: confirm engine is running on `:8081` and DB credentials match.
- **Batch fails on DB**: confirm `db/init.sql` was applied to the same DB the services point to.
- **RabbitMQ connection errors**: safe to ignore for local demo; events are best-effort and calculations persist to Postgres.
- **Docker port conflict**: override ports in `.env` (`FRONTEND_PORT`, `API_PORT`, `ENGINE_PORT`, `POSTGRES_PORT`).
