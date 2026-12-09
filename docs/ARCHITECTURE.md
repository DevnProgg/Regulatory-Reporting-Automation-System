# Architecture

## Components

1. **RealTimeDataSimulator (Python)**
   - Seeds PostgreSQL `cbs` schema with Lesotho-context data: customers (retail/SME/corp/sovereign/bank), accounts, loans, loan performance, capital components, liquidity assets, and 30-day cash flows.
   - Uses `LSL` as primary currency and realistic DPD/product distributions.

2. **Calculation Engine (Spring Boot, port 8081)**
   - Owns the regulatory batch (`regulatoryCalculationJob`).
   - Copies source data into immutable `snapshots.*` tables, validates, computes metrics, writes `metrics.*` and audit rows.
   - Exposes manual trigger/status endpoints (`/api/engine/*`).
   - Publishes RabbitMQ events best-effort (calculation still succeeds without broker).

3. **Core API (Spring Boot, port 8080)**
   - Read API for the frontend (`/api/regulatory/*`).
   - Proxies calculation triggers to the engine so the UI talks to one origin.
   - Supports snapshot approval.

4. **Frontend (React/Vite, Tailwind)**
   - Dashboard showing CAR/CET1/Tier1/LCR/NPL/ECL with CBL minimums.
   - Exports CSV/XML and uses browser print for PDF.

## Data flow

```text
cbs.* (source) + source_read.* views
        -> snapshots.snapshot_runs / loan_exposures_snapshot / capital_snapshot / liquidity_snapshot
        -> metrics.metric_components + metrics.regulatory_metrics + metrics.calculation_audit
        -> core API -> dashboard/export
```

## Key design choices

- **Snapshot isolation**: each run copies inputs into `snapshots.*` so reports are reproducible.
- **Idempotent reruns**: same `(snapshot_date, calculation_type)` replaces the previous snapshot (cascade deletes derived rows) before recalculating.
- **Defensive calculations**: null-safe numeric handling and divide-by-zero guards.
- **Boring deployment**: two Spring Boot services + one static frontend + Postgres. RabbitMQ optional.
