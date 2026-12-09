import os
import random
from datetime import datetime, timedelta

import psycopg2
from dotenv import load_dotenv
from faker import Faker

load_dotenv()

DB_CONFIG = {
    "dbname": os.getenv("DB_NAME", os.getenv("DBNAME", "RegulatoryReportingSystem")),
    "user": os.getenv("DB_USER", os.getenv("USERNAME", "lauren")),
    "password": os.getenv("DB_PASSWORD", os.getenv("PASSWORD", "dev")),
    "host": os.getenv("DB_HOST", "localhost"),
    "port": int(os.getenv("DB_PORT", os.getenv("PORT", "5432"))),
}

fake = Faker()
random.seed(42)

TOWNS = ["Maseru", "Teyateyaneng", "Mafeteng", "Hlotse", "Mohale's Hoek", "Maputsoe", "Qacha's Nek", "Quthing", "Butha-Buthe", "Mokhotlong", "Thaba-Tseka"]
FIRST_NAMES = ["Thabo", "Mpho", "Lerato", "Tsepo", "Moshoeshoe", "Nthabiseng", "Refiloe", "Khotso", "Palesa", "Rethabile", "Bokang", "Neo", "Limpho", "Teboho", "Karabo", "Maseeiso", "Lineo"]
SURNAMES = ["Mokoena", "Dlamini", "Molapo", "Ramabanta", "Phiri", "Radebe", "Mosoeu", "Maqelepo", "Letsie", "Chabeli", "Nhlapo", "Sehloho", "Tau", "Moloi", "Tlali", "Majara"]
CORPORATES = ["Maluti Mountain Brewery", "Letseng Diamonds", "Lesotho Flour Mills", "Matekane Group", "Lesotho Electricity Company", "Water and Sewerage Company", "Econet Telecom Lesotho", "Vodacom Lesotho", "Alliance Insurance", "Lesotho Post Bank", "Loti Brick", "Basotho Canners", "Maseru Toyota", "Standard Lesotho Bank SME Desk"]
MICROFINANCE = ["Letshego Lesotho", "Rural Finance Lesotho", "Thaba Microfinance", "Maseru Credit Union"]


def get_db_connection():
    return psycopg2.connect(**DB_CONFIG)


def determine_asset_class(dpd: int) -> str:
    if dpd <= 30:
        return "STANDARD"
    if dpd <= 60:
        return "WATCH"
    if dpd <= 90:
        return "SUBSTANDARD"
    if dpd <= 180:
        return "DOUBTFUL"
    return "LOSS"


def determine_ifrs9_stage(asset_class: str, dpd: int, restructured: bool) -> int:
    if asset_class in ("DOUBTFUL", "LOSS") or dpd >= 90:
        return 3
    if asset_class in ("WATCH", "SUBSTANDARD") or dpd >= 30 or restructured:
        return 2
    return 1


def insert_customers(conn, count=120):
    print(f"--- Generating {count} customers ---")
    cur = conn.cursor()
    customer_ids = []
    for _ in range(count):
        r = random.random()
        if r < 0.10:
            cust_type = "SME"
        elif r < 0.18:
            cust_type = "CORP"
        elif r < 0.21:
            cust_type = "SOVEREIGN"
        elif r < 0.23:
            cust_type = "BANK"
        else:
            cust_type = "RETAIL"

        if cust_type == "SOVEREIGN":
            name_hint = "Government of Lesotho"
            country = "Lesotho"
            is_public = True
            is_fin = False
        elif cust_type == "BANK":
            name_hint = random.choice(["Standard Lesotho Bank", "FNB Lesotho", "Nedbank Lesotho", "South African Reserve Bank"])
            country = "Lesotho" if "Lesotho" in name_hint else "South Africa"
            is_public = False
            is_fin = True
        elif cust_type in ("CORP", "SME"):
            name_hint = random.choice(CORPORATES + MICROFINANCE)
            country = "Lesotho" if random.random() < 0.9 else "South Africa"
            is_public = random.random() < 0.1
            is_fin = False
        else:
            name_hint = f"{random.choice(FIRST_NAMES)} {random.choice(SURNAMES)}"
            country = "Lesotho" if random.random() < 0.95 else "South Africa"
            is_public = False
            is_fin = False

        internal_rating = random.choice(["AAA", "AA", "A", "BBB", "BB", "B", "CCC"])
        pd_value = round(random.uniform(0.005, 0.20), 6)
        lgd_value = round(random.uniform(0.25, 0.65), 6)
        cur.execute(
            """
            INSERT INTO cbs.customers (
                customer_type, country, country_risk_rating, internal_rating, external_rating,
                pd_value, lgd_value, is_financial_inst, is_public_sector
            ) VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s) RETURNING customer_id
            """,
            (cust_type, country, random.randint(1, 6), internal_rating, None, pd_value, lgd_value, is_fin, is_public),
        )
        customer_ids.append(cur.fetchone()[0])
    conn.commit()
    print("Customers inserted.")
    return customer_ids


def insert_accounts(conn, customer_ids):
    print(f"--- Generating accounts for {len(customer_ids)} customers ---")
    cur = conn.cursor()
    loan_account_ids = []
    for cust_id in customer_ids:
        for _ in range(random.randint(1, 3)):
            acc_type = random.choices(["SAVINGS", "CURRENT", "LOAN"], weights=[35, 25, 40])[0]
            currency = "LSL" if random.random() < 0.85 else "ZAR"
            balance = round(random.uniform(500, 800000), 2)
            if acc_type == "LOAN":
                balance = 0
            cur.execute(
                """
                INSERT INTO cbs.accounts (customer_id, account_type, currency, balance, available_balance, status)
                VALUES (%s,%s,%s,%s,%s,'ACTIVE') RETURNING account_id, account_type
                """,
                (cust_id, acc_type, currency, balance, balance),
            )
            account_id, account_type = cur.fetchone()
            if account_type == "LOAN":
                loan_account_ids.append((account_id, cust_id))
    conn.commit()
    print(f"Accounts inserted. Loan accounts: {len(loan_account_ids)}")
    return loan_account_ids


def insert_loans_and_performance(conn, loan_account_ids):
    print(f"--- Generating loans/performance for {len(loan_account_ids)} loan accounts ---")
    cur = conn.cursor()
    # Map account -> customer type for product realism
    cur.execute("SELECT a.account_id, c.customer_type FROM cbs.accounts a JOIN cbs.customers c ON a.customer_id=c.customer_id")
    acct_type = {row[0]: row[1] for row in cur.fetchall()}

    for account_id, _cust_id in loan_account_ids:
        cust_type = acct_type.get(account_id, "RETAIL")
        if cust_type == "SME":
            product_type = random.choice(["SME_LOAN", "MORTGAGE", "AUTO"])
            principal = round(random.uniform(200000, 8000000), 2)
        elif cust_type == "CORP":
            product_type = random.choice(["SME_LOAN", "MORTGAGE"])
            principal = round(random.uniform(1000000, 15000000), 2)
        elif cust_type in ("SOVEREIGN", "BANK"):
            product_type = "GOVT_BOND_LOAN"
            principal = round(random.uniform(2000000, 20000000), 2)
        else:
            product_type = random.choices(["PERSONAL", "MORTGAGE", "AUTO", "SME_LOAN", "MICROFINANCE"], weights=[40, 20, 15, 15, 10])[0]
            principal = round(random.uniform(5000, 1500000), 2)

        outstanding = round(principal * random.uniform(0.15, 1.0), 2)
        rate = round(random.uniform(0.095, 0.32), 6)
        origination = fake.date_between(start_date="-5y", end_date="-3m")
        term_months = random.choice([6, 12, 24, 36, 60, 120, 240])
        maturity = origination + timedelta(days=term_months * 30)
        remaining = max(0, term_months - random.randint(0, term_months))

        if product_type == "MORTGAGE":
            collateral_type = "PROPERTY"
            collateral_value = round(principal * random.uniform(0.9, 1.4), 2)
            purpose = "RESIDENTIAL"
        elif product_type == "AUTO":
            collateral_type = "VEHICLE"
            collateral_value = round(principal * random.uniform(0.7, 1.1), 2)
            purpose = "VEHICLE_PURCHASE"
        elif product_type in ("SME_LOAN", "MICROFINANCE"):
            collateral_type = random.choice(["NONE", "EQUIPMENT", "PROPERTY"])
            collateral_value = round(principal * random.uniform(0.0, 0.9), 2) if collateral_type != "NONE" else 0
            purpose = "BUSINESS"
        else:
            collateral_type = "NONE"
            collateral_value = 0
            purpose = "GENERAL_CONSUMPTION"

        # Realistic delinquency distribution for Lesotho retail/microfinance mix
        roll = random.random()
        if roll < 0.78:
            dpd = random.randint(0, 15)
        elif roll < 0.88:
            dpd = random.randint(31, 60)
        elif roll < 0.94:
            dpd = random.randint(61, 90)
        elif roll < 0.98:
            dpd = random.randint(91, 180)
        else:
            dpd = random.randint(181, 360)

        is_restructured = random.random() < 0.06
        is_forborne = random.random() < 0.03
        asset_class = determine_asset_class(dpd)
        stage = determine_ifrs9_stage(asset_class, dpd, is_restructured)

        cur.execute(
            """
            INSERT INTO cbs.loans (
                account_id, principal_amount, outstanding_balance, interest_rate, origination_date, maturity_date,
                collateral_value, collateral_type, product_type, loan_purpose, asset_class, stage,
                original_term_months, remaining_term_months, is_restructured, is_forborne, currency
            ) VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s)
            RETURNING loan_id
            """,
            (
                account_id, principal, outstanding, rate, origination, maturity,
                collateral_value, collateral_type, product_type, purpose, asset_class, stage,
                term_months, remaining, is_restructured, is_forborne, "LSL" if random.random() < 0.9 else "ZAR",
            ),
        )
        loan_id = cur.fetchone()[0]
        last_pay = datetime.now().date() - timedelta(days=dpd if dpd > 0 else random.randint(0, 20))
        last_amount = round(min(outstanding, principal / max(term_months, 1) * random.uniform(0.5, 1.2)), 2)
        cur.execute(
            """
            INSERT INTO cbs.loan_performance (loan_id, days_past_due, last_payment_date, last_payment_amount)
            VALUES (%s,%s,%s,%s)
            """,
            (loan_id, dpd, last_pay, last_amount),
        )

    conn.commit()
    print("Loans and performance inserted.")


def insert_capital_components(conn, as_of_date):
    print("--- Generating capital components ---")
    cur = conn.cursor()
    rows = [
        ("CET1", "Paid Up Ordinary Shares", 500_000_000, 0),
        ("CET1", "Retained Earnings", 250_000_000, 0),
        ("CET1", "Statutory Reserves", 50_000_000, 0),
        ("CET1", "General Reserves", 35_000_000, 0),
        ("AT1", "Perpetual Non-Cumulative Pref Shares", 100_000_000, 0),
        ("T2", "Subordinated Debt", 150_000_000, 0),
        ("T2", "General Provisions (Stage 1)", 25_000_000, 0),
    ]
    for comp_type, name, amount, adj in rows:
        cur.execute(
            """
            INSERT INTO cbs.capital_components (as_of_date, component_type, component_name, amount, currency, regulatory_adjustment)
            VALUES (%s,%s,%s,%s,'LSL',%s)
            ON CONFLICT (as_of_date, component_type, component_name, currency)
            DO UPDATE SET amount=EXCLUDED.amount, regulatory_adjustment=EXCLUDED.regulatory_adjustment
            """,
            (as_of_date, comp_type, name, amount, adj),
        )
    conn.commit()
    print("Capital components inserted.")


def insert_liquidity_assets(conn, as_of_date):
    print("--- Generating liquidity assets ---")
    cur = conn.cursor()
    assets = [
        ("CENTRAL_BANK_RESERVES", "LSL", 120_000_000, 0.00, 1),
        ("GOVT_SECURITIES", "LSL", 300_000_000, 0.00, 1),
        ("GOVT_SECURITIES", "ZAR", 150_000_000, 0.00, 1),
        ("CASH", "LSL", 45_000_000, 0.00, 1),
        ("CORP_BONDS", "ZAR", 50_000_000, 15.00, 2),
        ("EQUITIES", "LSL", 20_000_000, 50.00, 3),
    ]
    for asset_type, currency, market_value, haircut, level in assets:
        cur.execute(
            """
            INSERT INTO cbs.liquidity_assets (as_of_date, asset_type, currency, market_value, haircut_percentage, hqla_level, is_unencumbered)
            VALUES (%s,%s,%s,%s,%s,%s,true)
            """,
            (as_of_date, asset_type, currency, market_value, haircut, level),
        )
    conn.commit()
    print("Liquidity assets inserted.")


def insert_cash_flows(conn, as_of_date):
    print("--- Generating 30-day cash flows ---")
    cur = conn.cursor()
    # Outflows: retail deposits runoff, wholesale, maturing term deposits
    outflow_specs = [
        ("RETAIL_DEPOSIT", "SAVINGS", 180_000_000, 0.05),
        ("RETAIL_DEPOSIT", "CURRENT", 90_000_000, 0.10),
        ("SME_DEPOSIT", "CURRENT", 60_000_000, 0.25),
        ("CORP_DEPOSIT", "CURRENT", 70_000_000, 0.40),
        ("SECURED_FUNDING", "REPO", 30_000_000, 0.15),
    ]
    for cpty, product, amount, run_off in outflow_specs:
        for i in range(6):
            day = as_of_date + timedelta(days=random.randint(1, 30))
            cur.execute(
                """
                INSERT INTO cbs.cash_flows (as_of_date, flow_type, counterparty_type, product_type, contractual_amount, expected_date, run_off_rate, inflow_rate, currency)
                VALUES (%s,'OUTFLOW',%s,%s,%s,%s,%s,NULL,'LSL')
                """,
                (as_of_date, cpty, product, round(amount / 6, 2), day, run_off),
            )

    inflow_specs = [
        ("RETAIL_LOAN", "LOAN_REPAYMENT", 120_000_000, 0.50),
        ("SME_LOAN", "LOAN_REPAYMENT", 45_000_000, 0.50),
        ("CORP_LOAN", "LOAN_REPAYMENT", 35_000_000, 0.50),
    ]
    for cpty, product, amount, inflow_rate in inflow_specs:
        for i in range(6):
            day = as_of_date + timedelta(days=random.randint(1, 30))
            cur.execute(
                """
                INSERT INTO cbs.cash_flows (as_of_date, flow_type, counterparty_type, product_type, contractual_amount, expected_date, run_off_rate, inflow_rate, currency)
                VALUES (%s,'INFLOW',%s,%s,%s,%s,NULL,%s,'LSL')
                """,
                (as_of_date, cpty, product, round(amount / 6, 2), day, inflow_rate),
            )
    conn.commit()
    print("Cash flows inserted.")


def clear_existing(conn):
    cur = conn.cursor()
    # Clear in dependency order; keep schema objects.
    cur.execute("DELETE FROM metrics.calculation_audit")
    cur.execute("DELETE FROM metrics.metric_components")
    cur.execute("DELETE FROM metrics.regulatory_metrics")
    cur.execute("DELETE FROM snapshots.liquidity_snapshot")
    cur.execute("DELETE FROM snapshots.capital_snapshot")
    cur.execute("DELETE FROM snapshots.loan_exposures_snapshot")
    cur.execute("DELETE FROM snapshots.snapshot_runs")
    cur.execute("DELETE FROM cbs.cash_flows")
    cur.execute("DELETE FROM cbs.liquidity_assets")
    cur.execute("DELETE FROM cbs.capital_components")
    cur.execute("DELETE FROM cbs.loan_performance")
    cur.execute("DELETE FROM cbs.loans")
    cur.execute("DELETE FROM cbs.accounts")
    cur.execute("DELETE FROM cbs.customers")
    conn.commit()


def main():
    as_of_date = datetime.now().date()
    conn = get_db_connection()
    try:
        print("Connected to database:", DB_CONFIG["dbname"])
        clear_existing(conn)
        customer_ids = insert_customers(conn, count=120)
        loan_accounts = insert_accounts(conn, customer_ids)
        insert_loans_and_performance(conn, loan_accounts)
        insert_capital_components(conn, as_of_date)
        insert_liquidity_assets(conn, as_of_date)
        insert_cash_flows(conn, as_of_date)
        print(f"\nSUCCESS: Lesotho CBS sample data generated for as_of_date={as_of_date}.")
        print("Next: trigger calculation engine POST /api/engine/calculate with snapshotDate=" + str(as_of_date))
    finally:
        conn.close()


if __name__ == "__main__":
    main()
