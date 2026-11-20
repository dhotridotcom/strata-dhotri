# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-017 | NO | Next capability after the Python client | Resolved 2026-11-20: option A (market data as request input), design phase first (issue #22, ADR 0003). B (more FX measures) and C (MCP) stay deferred | n/a | tracked in issue #15 |
| PD-030 | NO | Remaining: (a) futures-vs-forward convexity for SOFR futures nodes (none / fixed `additionalSpread` / model); (b) disposition of suspected defect: Strata `USD_SOFR_1M_IMM_CME` (SR1) is `COMPOUNDED` but owner states SR1 is averaged like Fed Funds futures (CONFIRMED by CME Rulebook ch. 461, Rule 46103.A: SR1 = 100 minus arithmetic average of daily SOFR; SR3 per ch. 460 is compounded, so Strata's SR3 spec is right and its SR1 spec is wrong; also verify how Strata `AVERAGED_DAILY` weights non-business days vs CME's calendar-day carry-forward) | Awaiting owner | before implementation | (a) default proposal: none initially, documented and labelled; (b) custom `AVERAGED_DAILY` SR1 spec, or skip SR1 nodes; via DDC suspected-defect process, no silent fix |
