# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-017 | NO | Next capability after the Python client | Resolved 2026-11-20: option A (market data as request input), design phase first (issue #22, ADR 0003). B (more FX measures) and C (MCP) stay deferred | n/a | tracked in issue #15 |
| PD-030 | NO | Remaining: (a) futures-vs-forward convexity for SOFR futures nodes (none / fixed `additionalSpread` / model); (b) disposition of suspected defect: Strata `USD_SOFR_1M_IMM_CME` (SR1) is `COMPOUNDED` but owner states SR1 is averaged like Fed Funds futures (owner recollection; the CME deck of 2026-06 confirms SR3 is compounded but does not state SR1's method, so SR1 averaging is still not CME-verified) | Awaiting owner | before implementation | (a) default proposal: none initially, documented and labelled; (b) custom `AVERAGED_DAILY` SR1 spec, or skip SR1 nodes; via DDC suspected-defect process, no silent fix |
