# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-017 | NO | Next capability after the Python client | Resolved 2026-11-20: option A (market data as request input), design phase first (issue #22, ADR 0003). B (more FX measures) and C (MCP) stay deferred | n/a | tracked in issue #15 |
| PD-032 | NO | Implementation phase 'market data v0': snapshot interface + rolled 2014 data (SYNTHETIC) + quality label | Proposal to be approved | before any code | See proposal in chat 2026-11-20; includes how to roll dates (tenor-based regeneration) and whether the response label is additive to v1 |
| PD-033 | NO | ASW spread assumption for USD (owner to supply a few days of spreads) | Awaiting owner data | before real USD proxy curve | constant spread per tenor |
