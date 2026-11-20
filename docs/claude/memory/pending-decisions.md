# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-017 | NO | Next capability after the Python client | Resolved 2026-11-20: option A (market data as request input), design phase first (issue #22, ADR 0003). B (more FX measures) and C (MCP) stay deferred | n/a | tracked in issue #15 |
| PD-026 | NO | ADR 0003 decisions 1-4: separate market data component boundary, quality labelling (REAL/PROXY/SYNTHETIC), dating/refresh, source policy | Awaiting owner | before implementation | Approve / amend |
| PD-027 | NO | USD curve: NY Fed SOFR + CME SR1/SR3 futures if licence allows, else synthetic beyond fixing | Awaiting owner | before implementation | Verify CME licence first |
| PD-028 | NO | GBP curve: Bank of England OIS archive (inspect ZIP) else SONIA + synthetic | Awaiting owner | before implementation | |
| PD-029 | NO | FX spot from ECB reference rates; GBP/USD as derived cross via EUR | Awaiting owner | before implementation | ECB endpoint returned 503; retry |
| PD-030 | NO | Convexity treatment for SOFR futures nodes (none / fixed spread via `additionalSpread` / model) | Awaiting owner | before implementation | Financial-correctness item |
| PD-031 | NO | Expose data-quality label in the response: change v1 or add v2 | Awaiting owner | before implementation | |
