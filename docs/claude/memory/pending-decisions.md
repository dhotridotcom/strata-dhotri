# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-017 | NO | Next capability after the Python client | Resolved 2026-11-20: option A (market data as request input), design phase first (issue #22, ADR 0003). B (more FX measures) and C (MCP) stay deferred | n/a | tracked in issue #15 |
| PD-030 | NO | SOFR futures: treatment of averaging vs compounding (owner framing 2026-11-20), and futures-vs-forward convexity. Illustration at constant 3%, act/360: 30d compounded-minus-averaged = 0.363 bp; 90d = 1.115 bp (91d = 1.128 bp). SUSPECTED DEFECT to confirm: Strata `USD_SOFR_1M_IMM_CME` (SR1) is `COMPOUNDED`, but CME SR1 is understood to settle on the arithmetic average (not verified against CME) | Awaiting owner | before implementation | Confirm CME SR1/SR3 settlement conventions; then keep Strata spec, use `AVERAGED_DAILY` via custom spec, or skip SR1 nodes; handle through the DDC suspected-defect process, no silent fix |
