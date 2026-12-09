# Regulatory Notes (Lesotho / CBL context)

This project implements a practical, demo-grade Basel III reporting flow tailored to the Central Bank of Lesotho (CBL) context.

## Metrics

### Capital Adequacy (CAR)
- `CET1 = share capital + retained earnings + reserves`
- `Tier 1 = CET1 + AT1`
- `Total Capital = Tier 1 + Tier 2`
- `CAR = Total Capital / Total RWA * 100`
- CBL minimums used: **CET1 8%**, **Tier 1 10%**, **Total CAR 15%** (includes conservation buffer expectation).

### Risk Weighted Assets (RWA)
Basel III standardized approach with Lesotho overrides:
- Sovereign (Lesotho): 0%
- Bank: 20%
- Residential mortgage: 35% (LTV <= 80%), **50%** when LTV > 80% (CBL override)
- Retail other: 75%
- SME: 75% when exposure < LSL 5,000,000, else 100%
- Corporate: 100% (public-sector corporate exposure 50%)
- Default fallback: 100%

### Liquidity Coverage Ratio (LCR)
- `LCR = HQLA / Net Cash Outflows(30d) * 100`, minimum **100%**.
- HQLA haircuts: Level 1 = 0%, Level 2A = 15%, Level 2B = 50%.
- Net outflows = outflows - min(inflows, 75% of outflows) (Basel inflow cap).

### NPL ratio (CBL classification)
- Standard: 0-30 DPD
- Watch: 31-60 DPD
- Substandard: 61-90 DPD (NPL)
- Doubtful: 91-180 DPD (NPL)
- Loss: 180+ DPD (NPL)
- `NPL Ratio = (Substandard + Doubtful + Loss) / Total Loans * 100`

### ECL / IFRS 9
- `ECL = EAD * PD * LGD`, floored by CBL minimum provisioning:
  - Stage 1: 1%
  - Stage 2: 25% (minimum)
  - Stage 3: 100%
- Stage mapping:
  - Stage 3: 90+ DPD or Doubtful/Loss
  - Stage 2: 30+ DPD, Substandard, restructured/forborne
  - Stage 1: otherwise
- `NPL Coverage = Total ECL / NPL Amount * 100`

## Currency / local context
- Base currency: **LSL (Maloti)**; ZAR appears as secondary exposure (common in Lesotho).
- Sample data includes Maseru and district towns, local corporates, SMEs and microfinance products.
