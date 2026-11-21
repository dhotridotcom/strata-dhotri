# strata-dhotri Current Phase: MCP v0 (implementation)

Invoke `ddc-enhance-proj` and apply the `strata-dhotri` Project Constitution.
Approved by the user 2026-11-21 (D-031; design D-030, ADR 0004). Tracking: issue #29, project #2.

```text
CURRENT PHASE: MCP V0 — client surfaces marketData quality; clients/mcp stdio server with one read-only value_fx_trades tool
```

## Scope
1. Additive Python client change: `ValuationResponse.market_data` (quality, source, as_of), optional when the field is absent (PD-037).
2. New uv project `clients/mcp` (pins `mcp==2.3.0`, path dependency on `clients/python`): stdio MCP server, tool `value_fx_trades` (FX forward/swap), quality label always in the output, per-trade errors as results, request/transport errors as tool errors.
3. Unit tests (client MockTransport + SDK in-memory client), a front-to-back check against the real service, README, ADR 0004/0002 notes.

## Out of scope
Service or contract changes, remote transport, authentication, market data sources, registering the server in the user's Claude configuration (needs separate approval), agent workflows.

## Prohibitions
No change to financial semantics. Ask before pushing or opening a PR. Add the `auto-merge` label only after a PR is open and approved to push.
