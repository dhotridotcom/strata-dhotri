# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-017 | NO | Next capability after the Python client | Resolved 2026-11-20: option A (market data as request input), design phase first (issue #22, ADR 0003). B (more FX measures) stays deferred. Market data deferred 2026-11-21 (D-028); C (MCP) design phase opened 2026-11-21 (D-029) | n/a | tracked in issue #15 |
| PD-033 | NO | ASW spread assumption for USD (owner to supply a few days of spreads) | Deferred with market data (D-028); awaiting owner data | before real USD proxy curve | constant spread per tenor |
| PD-034 | NO | MCP server location: Python wrapper over `StrataClient` (recommended) vs Java in-service (ADR 0004 decision 1) | Awaiting owner | before MCP implementation | Python wrapper; Java in `modules/service` |
| PD-035 | NO | MCP transport: stdio first (recommended) vs streamable HTTP (ADR 0004 decision 2) | Awaiting owner | before MCP implementation | stdio; HTTP later |
| PD-036 | NO | MCP tool surface: one read-only `value_fx_trades` tool, quality label mandatory in output (ADR 0004 decisions 3, 4) | Awaiting owner | before MCP implementation | one tool; per-instrument tools |
| PD-037 | NO | Approve additive client change surfacing `marketData` quality (ADR 0004 decision 5) | Awaiting owner | before MCP implementation | change client first; or read raw JSON in MCP |
| PD-038 | NO | MCP exposure/auth stance: local stdio, no auth; remote needs a separate decision (ADR 0004 decision 6) | Awaiting owner | before MCP implementation | local only; token auth later |
