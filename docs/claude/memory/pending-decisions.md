# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-017 | NO | Next capability after the Python client | Resolved 2026-11-20: option A (market data as request input), design phase first (issue #22, ADR 0003). B (more FX measures) stays deferred. Market data deferred 2026-11-21 (D-028); C (MCP) design phase opened 2026-11-21 (D-029) | n/a | tracked in issue #15 |
| PD-033 | NO | ASW spread assumption for USD (owner to supply a few days of spreads) | Deferred with market data (D-028); awaiting owner data | before real USD proxy curve | constant spread per tenor |
| PD-039 | NO | Contract strategy: new generic `/v2/valuations` (recommended) vs additive v1 vs per-asset endpoints (ADR 0005 decision 1) | Awaiting owner | before measures implementation | v2 generic; v1 additive; per-asset |
| PD-040 | NO | Result shape: per-measure typed value or error (ADR 0005 decision 2) | Awaiting owner | before measures implementation | typed per-measure envelope; separate maps per shape |
| PD-041 | NO | First-slice measure set: tier 1 PV, PV01_CALIBRATED_SUM, CURRENCY_EXPOSURE, CURRENT_CASH; tier 2 FORWARD_FX_RATE, PAR_SPREAD, PV01_CALIBRATED_BUCKETED; defer market-quote PV01 and RESOLVED_TARGET (ADR 0005 decision 3) | Awaiting owner | before measures implementation | tier 1 only; tiers 1+2 |
| PD-042 | NO | Measure naming (Strata names) and documentation of units/signs; who verifies PV01 and par spread semantics (ADR 0005 decision 4) | Awaiting owner | before measures implementation | Strata names; curated names |
| PD-043 | NO | Multi-asset structure: neutral shared package now vs wait for the second asset class (ADR 0005 decision 5) | Awaiting owner | before measures implementation | neutral package; defer |
| PD-044 | NO | Consumer sequencing: client v2 method and MCP `measures` argument follow the service (ADR 0005 decision 6) | Awaiting owner | before measures implementation | follow service; in same phase |
