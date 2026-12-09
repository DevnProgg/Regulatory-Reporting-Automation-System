-- Regulatory Reporting Automation System (Lesotho / CBL context)
-- Single source of truth schema for simulator + calculation engine + core API.

CREATE SCHEMA IF NOT EXISTS cbs;
CREATE SCHEMA IF NOT EXISTS source_read;
CREATE SCHEMA IF NOT EXISTS snapshots;
CREATE SCHEMA IF NOT EXISTS metrics;

-- =========
-- CBS (Core Banking System) source tables
-- =========

CREATE TABLE IF NOT EXISTS cbs.customers (
    customer_id        BIGSERIAL PRIMARY KEY,
    customer_type      VARCHAR(20) NOT NULL, -- RETAIL, SME, CORP, SOVEREIGN, BANK
    country            VARCHAR(100) NOT NULL DEFAULT 'Lesotho',
    country_risk_rating INTEGER,
    internal_rating    VARCHAR(20),
    external_rating    VARCHAR(20),
    pd_value           NUMERIC(8,6),
    lgd_value          NUMERIC(8,6),
    is_financial_inst  BOOLEAN DEFAULT FALSE,
    is_public_sector   BOOLEAN DEFAULT FALSE,
    created_at         TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS cbs.accounts (
    account_id        BIGSERIAL PRIMARY KEY,
    customer_id       BIGINT NOT NULL REFERENCES cbs.customers(customer_id),
    account_type      VARCHAR(20) NOT NULL, -- SAVINGS, CURRENT, LOAN
    currency          CHAR(3) NOT NULL DEFAULT 'LSL',
    balance           NUMERIC(18,2) NOT NULL DEFAULT 0,
    available_balance NUMERIC(18,2) NOT NULL DEFAULT 0,
    status            VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    opened_at         TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS cbs.loans (
    loan_id              BIGSERIAL PRIMARY KEY,
    account_id           BIGINT NOT NULL UNIQUE REFERENCES cbs.accounts(account_id),
    principal_amount     NUMERIC(18,2) NOT NULL,
    outstanding_balance  NUMERIC(18,2) NOT NULL,
    interest_rate        NUMERIC(8,6) NOT NULL,
    origination_date     DATE NOT NULL,
    maturity_date        DATE NOT NULL,
    collateral_value     NUMERIC(18,2) DEFAULT 0,
    collateral_type      VARCHAR(50),
    product_type         VARCHAR(50), -- MORTGAGE, AUTO, PERSONAL, SME_LOAN, MICROFINANCE
    loan_purpose         VARCHAR(50), -- RESIDENTIAL, VEHICLE_PURCHASE, GENERAL_CONSUMPTION, BUSINESS
    asset_class          VARCHAR(20) NOT NULL DEFAULT 'STANDARD', -- STANDARD,WATCH,SUBSTANDARD,DOUBTFUL,LOSS
    stage                INTEGER NOT NULL DEFAULT 1, -- IFRS9 stage
    original_term_months INTEGER,
    remaining_term_months INTEGER,
    is_restructured      BOOLEAN DEFAULT FALSE,
    is_forborne          BOOLEAN DEFAULT FALSE,
    currency             CHAR(3) NOT NULL DEFAULT 'LSL'
);

CREATE TABLE IF NOT EXISTS cbs.loan_performance (
    loan_id           BIGINT PRIMARY KEY REFERENCES cbs.loans(loan_id) ON DELETE CASCADE,
    days_past_due     INTEGER NOT NULL DEFAULT 0 CHECK (days_past_due >= 0),
    last_payment_date DATE,
    last_payment_amount NUMERIC(18,2)
);

CREATE TABLE IF NOT EXISTS cbs.capital_components (
    component_id         BIGSERIAL PRIMARY KEY,
    as_of_date           DATE NOT NULL,
    component_type       VARCHAR(10) NOT NULL, -- CET1, AT1, T2
    component_name       VARCHAR(100) NOT NULL,
    amount               NUMERIC(18,2) NOT NULL,
    currency             CHAR(3) NOT NULL DEFAULT 'LSL',
    regulatory_adjustment NUMERIC(18,2) DEFAULT 0,
    UNIQUE (as_of_date, component_type, component_name, currency)
);

CREATE TABLE IF NOT EXISTS cbs.liquidity_assets (
    asset_id           BIGSERIAL PRIMARY KEY,
    as_of_date         DATE NOT NULL,
    asset_type         VARCHAR(50) NOT NULL, -- CENTRAL_BANK_RESERVES, GOVT_SECURITIES, CASH, CORP_BONDS
    currency           CHAR(3) NOT NULL DEFAULT 'LSL',
    market_value       NUMERIC(18,2) NOT NULL,
    haircut_percentage NUMERIC(6,2) NOT NULL DEFAULT 0,
    hqla_level         INTEGER NOT NULL DEFAULT 1, -- 1=Level1,2=Level2A,3=Level2B
    is_unencumbered    BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS cbs.cash_flows (
    flow_id          BIGSERIAL PRIMARY KEY,
    as_of_date       DATE NOT NULL,
    flow_type        VARCHAR(10) NOT NULL, -- INFLOW, OUTFLOW
    counterparty_type VARCHAR(30),
    product_type     VARCHAR(50),
    contractual_amount NUMERIC(18,2) NOT NULL,
    expected_date    DATE NOT NULL,
    run_off_rate     NUMERIC(6,4), -- for outflows
    inflow_rate      NUMERIC(6,4), -- for inflows
    currency         CHAR(3) NOT NULL DEFAULT 'LSL'
);

-- =========
-- Source read views (flattened inputs for batch copy)
-- =========

CREATE OR REPLACE VIEW source_read.loan_exposures AS
SELECT
    l.loan_id,
    l.account_id,
    c.customer_id,
    c.customer_type,
    c.country,
    c.country_risk_rating,
    c.internal_rating,
    c.pd_value,
    c.lgd_value,
    c.is_financial_inst,
    c.is_public_sector,
    l.principal_amount,
    l.outstanding_balance,
    l.collateral_value,
    l.collateral_type,
    l.product_type,
    l.loan_purpose,
    CASE WHEN l.collateral_value > 0 THEN (l.outstanding_balance / l.collateral_value) ELSE NULL END AS ltv_ratio,
    lp.days_past_due,
    l.asset_class,
    l.stage,
    l.is_restructured,
    l.is_forborne,
    l.maturity_date,
    l.remaining_term_months,
    l.currency
FROM cbs.loans l
JOIN cbs.accounts a ON l.account_id = a.account_id
JOIN cbs.customers c ON a.customer_id = c.customer_id
LEFT JOIN cbs.loan_performance lp ON lp.loan_id = l.loan_id;

CREATE OR REPLACE VIEW source_read.liquidity_positions AS
SELECT
    asset_id,
    as_of_date,
    asset_type,
    currency,
    market_value,
    haircut_percentage,
    hqla_level,
    (market_value * CASE
        WHEN hqla_level = 1 THEN 1.0
        WHEN hqla_level = 2 THEN (1.0 - COALESCE(haircut_percentage,0)/100.0)
        WHEN hqla_level = 3 THEN (1.0 - COALESCE(haircut_percentage,0)/100.0)
        ELSE 0 END) AS hqla_value,
    is_unencumbered
FROM cbs.liquidity_assets;

-- =========
-- Snapshot tables (immutable run inputs)
-- =========

CREATE TABLE IF NOT EXISTS snapshots.snapshot_runs (
    snapshot_id      SERIAL PRIMARY KEY,
    snapshot_date    DATE NOT NULL,
    calculation_type VARCHAR(20) NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    initiated_by     VARCHAR(100),
    created_at       TIMESTAMPTZ DEFAULT NOW(),
    validated_at     TIMESTAMPTZ,
    calculated_at    TIMESTAMPTZ,
    approved_at      TIMESTAMPTZ,
    CONSTRAINT uq_snapshot_date_type UNIQUE (snapshot_date, calculation_type)
);

CREATE TABLE IF NOT EXISTS snapshots.loan_exposures_snapshot (
    snapshot_id          INTEGER NOT NULL REFERENCES snapshots.snapshot_runs(snapshot_id) ON DELETE CASCADE,
    loan_id              BIGINT NOT NULL,
    customer_id          BIGINT,
    customer_type        VARCHAR(20),
    country              VARCHAR(100),
    country_risk_rating  INTEGER,
    internal_rating      VARCHAR(20),
    pd_value             NUMERIC(8,6),
    lgd_value            NUMERIC(8,6),
    is_financial_inst    BOOLEAN,
    is_public_sector     BOOLEAN,
    principal_amount     NUMERIC(18,2),
    outstanding_balance  NUMERIC(18,2),
    collateral_value     NUMERIC(18,2),
    collateral_type      VARCHAR(50),
    product_type         VARCHAR(50),
    loan_purpose         VARCHAR(50),
    ltv_ratio            NUMERIC(12,6),
    days_past_due        INTEGER,
    asset_class          VARCHAR(20),
    stage                INTEGER,
    is_restructured      BOOLEAN,
    is_forborne          BOOLEAN,
    maturity_date        DATE,
    remaining_term_months INTEGER,
    currency             CHAR(3),
    PRIMARY KEY (snapshot_id, loan_id)
);

CREATE TABLE IF NOT EXISTS snapshots.capital_snapshot (
    snapshot_id    INTEGER NOT NULL REFERENCES snapshots.snapshot_runs(snapshot_id) ON DELETE CASCADE,
    component_type VARCHAR(10) NOT NULL,
    component_name VARCHAR(100) NOT NULL,
    amount         NUMERIC(18,2) NOT NULL,
    currency       CHAR(3) NOT NULL DEFAULT 'LSL'
);

CREATE TABLE IF NOT EXISTS snapshots.liquidity_snapshot (
    snapshot_id INTEGER NOT NULL REFERENCES snapshots.snapshot_runs(snapshot_id) ON DELETE CASCADE,
    asset_id    BIGINT,
    asset_type  VARCHAR(50),
    hqla_value  NUMERIC(18,2),
    hqla_level  INTEGER,
    currency    CHAR(3)
);

CREATE INDEX IF NOT EXISTS idx_loan_snap_snapshot ON snapshots.loan_exposures_snapshot(snapshot_id);
CREATE INDEX IF NOT EXISTS idx_capital_snap_snapshot ON snapshots.capital_snapshot(snapshot_id);

-- =========
-- Metrics / audit
-- =========

CREATE TABLE IF NOT EXISTS metrics.regulatory_metrics (
    metric_id    BIGSERIAL PRIMARY KEY,
    snapshot_id  INTEGER NOT NULL REFERENCES snapshots.snapshot_runs(snapshot_id) ON DELETE CASCADE,
    metric_code  VARCHAR(50) NOT NULL,
    value        NUMERIC(24,6) NOT NULL,
    unit         VARCHAR(20),
    metadata     JSONB,
    calculated_at TIMESTAMPTZ DEFAULT NOW(),
    CONSTRAINT uq_metric_snapshot_code UNIQUE (snapshot_id, metric_code)
);

CREATE TABLE IF NOT EXISTS metrics.metric_components (
    snapshot_id     INTEGER NOT NULL,
    loan_id         BIGINT NOT NULL,
    exposure_amount NUMERIC(18,2) NOT NULL,
    risk_weight     NUMERIC(10,6) NOT NULL,
    rwa_value       NUMERIC(18,2) NOT NULL,
    ecl_amount      NUMERIC(18,2),
    ecl_stage       INTEGER,
    provision_amount NUMERIC(18,2),
    PRIMARY KEY (snapshot_id, loan_id),
    CONSTRAINT fk_metric_component_snapshot FOREIGN KEY (snapshot_id)
        REFERENCES snapshots.snapshot_runs(snapshot_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS metrics.calculation_audit (
    audit_id        BIGSERIAL PRIMARY KEY,
    snapshot_id     INTEGER NOT NULL REFERENCES snapshots.snapshot_runs(snapshot_id) ON DELETE CASCADE,
    calculation_step VARCHAR(100) NOT NULL,
    input_data      JSONB,
    output_data     JSONB,
    calculation_rule TEXT,
    executed_at     TIMESTAMPTZ DEFAULT NOW(),
    execution_time_ms INTEGER
);

CREATE INDEX IF NOT EXISTS idx_metrics_snapshot ON metrics.regulatory_metrics(snapshot_id);
CREATE INDEX IF NOT EXISTS idx_audit_snapshot ON metrics.calculation_audit(snapshot_id);
