# ADR 0005: Measures beyond PRESENT_VALUE, and a multi-asset-ready contract

Status: **Draft** (opened 2026-11-21, D-032; decision 3 resolved by D-034 on 2026-11-23). Nothing here is approved or implemented. No code or contract change is made by this ADR.

## Context
The service (ADR 0001) accepts a `measures` list but supports only `PRESENT_VALUE`. The owner wants the remaining measures, and to assume more asset classes than FX will follow (PD-017 option B, "get rest of the measures; assume there would be more than FX"). The v1 contract is FX-specific by name (`/v1/fx/valuations`) and its result shape (`values[measure]` = list of money amounts) only fits money-valued measures.

## What Strata offers for the two trade types we price (verified in the repo)
`FxSingleTradeCalculationFunction` and `FxSwapTradeCalculationFunction` support: `PRESENT_VALUE`, `PV01_CALIBRATED_SUM`, `PV01_CALIBRATED_BUCKETED`, `PV01_MARKET_QUOTE_SUM`, `PV01_MARKET_QUOTE_BUCKETED`, `PAR_SPREAD`, `CURRENCY_EXPOSURE`, `CURRENT_CASH`, `RESOLVED_TARGET`; the single trade function also supports `FORWARD_FX_RATE`.

## Experiment (2026-11-21, throwaway test, not committed)
Every supported measure was run through `CalculationRunner` on the rolled SYNTHETIC snapshot (valuation date 2026-11-19) for one forward and one swap. Values below are illustrations of shape, not independent checks, and come from synthetic data.

| Measure | Result on rolled data | Value shape (Strata type) |
|---|---|---|
| PRESENT_VALUE | works (forward 96.98 GBP) | one currency amount |
| PV01_CALIBRATED_SUM | works (forward -0.0079 GBP) | one currency amount |
| PV01_CALIBRATED_BUCKETED | works; one entry per curve (GBP-Disc, USD-Disc) with labelled, dated parameters (1M, ...) | table of curve, parameter label, date, value |
| PV01_MARKET_QUOTE_SUM / _BUCKETED | **fails**: "Market Quote sensitivity requires Jacobian calibration information" | n/a |
| PAR_SPREAD | works (forward -0.0156) | plain double; Strata documents it as the spread added to the FX points that gives zero value |
| CURRENCY_EXPOSURE | works (forward GBP -9953.28, USD 16180.91) | multi-currency amount |
| CURRENT_CASH | works (0 here, nothing is due today) | one currency amount |
| FORWARD_FX_RATE | works for the forward (GBP/USD 1.6044); **unsupported for the swap** | FX rate with a currency pair |
| RESOLVED_TARGET | works | internal Strata object; not an externally meaningful value |

Consequences: (1) market quote PV01 needs calibrated curves, so it depends on the deferred market data work (D-028), not on the contract; (2) support differs by trade type and measure, so the contract needs a per (trade, measure) outcome; (3) five different value shapes appear; (4) PV01 "calibrated" is expressed against the curve's own parameters (here zero-rate nodes of the example curves), so its meaning depends on how the curve is built.

## Findings on the current contract
- `values[measure]` is always a list of `{currency, amount}`. It fits `PRESENT_VALUE`, `PV01_CALIBRATED_SUM`, `CURRENCY_EXPOSURE` and `CURRENT_CASH`. It does not fit `PAR_SPREAD` (a rate), `FORWARD_FX_RATE` (a pair and a rate) or bucketed PV01 (a table).
- Failures are per trade today. With several measures a trade can succeed for some and fail for others (the swap's `FORWARD_FX_RATE`).
- Nothing about the asset class is in the shape except the path (`/fx/`) and the `FX_SINGLE`/`FX_SWAP` trade types, which already carry a `type` discriminator.

## Proposed decisions (for approval, in order)
1. **Contract strategy.** Introduce a generic `POST /v2/valuations` (asset-class-agnostic: trades carry a `type`, measures are named) and leave `/v1/fx/valuations` unchanged and supported. v1 stays frozen with `PRESENT_VALUE` only. Reason: the new result shapes are not additive to v1's `values` map, and a generic path avoids per-asset endpoints. Alternatives: extend v1 additively with extra maps (money measures in `values`, others in new fields), or per-asset-class endpoints.
2. **Result shape.** Per trade, a `measures` map keyed by measure name; each entry is either a typed value or an error: `{"type": "MONEY_LIST"|"DECIMAL"|"FX_RATE"|"SENSITIVITY_TABLE", ...}` or `{"error": {code, message}}`. Decimals are strings (D-005). A trade-level error remains for trades the engine cannot build. The `marketData` block stays at response level.
3. **Measure set (resolved, D-034).** Port every measure Strata already supports for these trade types: `PRESENT_VALUE`, `PV01_CALIBRATED_SUM`, `PV01_CALIBRATED_BUCKETED`, `PV01_MARKET_QUOTE_SUM`, `PV01_MARKET_QUOTE_BUCKETED`, `PAR_SPREAD`, `CURRENCY_EXPOSURE`, `CURRENT_CASH`, `FORWARD_FX_RATE`. Where Strata cannot produce one (forward FX rate on a swap; market quote PV01 until curves are calibrated) the result carries a per-measure error rather than hiding the measure. `RESOLVED_TARGET` is an internal object and is not exposed unless the owner asks.
4. **Naming.** Use Strata's measure names as the external names for traceability to Strata documentation, and document for each its unit, sign convention and what moves (for PV01: parameters of the curve in use, bump size). Unit and sign documentation is a financial-correctness item (constitution section 7): the contract text must be checked against the Strata Javadoc and pricer behaviour, not inferred from the numbers above.
5. **Multi-asset structure.** Do not build generic abstractions ahead of a second asset class. In `modules/service`, put the shared request/response envelope, validation of (trade type, measure) support, and the measure-result shapes in a neutral package; keep FX trade mapping in the `fx` package. A second asset class then adds a trade mapper and a supported-measure table. Which asset class comes next is the owner's call and not decided here.
6. **Consumers.** The Python client gets a v2 method returning typed per-measure results (no float use); the MCP tool gains an optional `measures` argument and returns the same typed values, with the market data quality label unchanged. Both follow after the service contract is approved, as separate implementation steps.

## Open decisions for the owner
- PD-039: Contract strategy (decision 1): new generic `/v2/valuations` (recommended), additive v1, or per-asset endpoints.
- PD-040: Result shape (decision 2): per-measure typed value or error.
- PD-041: Resolved (D-034): all Strata-supported measures.
- PD-042: Naming and documentation of units and signs (decision 4), including who verifies the PV01 and par spread semantics.
- PD-043: Multi-asset structure (decision 5): neutral shared package now, versus waiting for the second asset class.
- PD-044: Consumer sequencing (decision 6).

## Consequences
- No change to the service, client or MCP server until an implementation phase is approved.
- v1 clients keep working. Market quote PV01 stays unavailable until real, calibrated market data exists (D-028).
- Results remain labelled SYNTHETIC until market data work resumes, so every sensitivity returned in the meantime is also synthetic.
