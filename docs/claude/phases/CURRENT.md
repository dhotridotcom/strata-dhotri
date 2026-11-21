# strata-dhotri Current Phase: MCP design (docs only)

Invoke `ddc-enhance-proj` and apply the `strata-dhotri` Project Constitution.
Approved by the user 2026-11-21 (D-029; PD-017 option C, project.md section 3 stage 3). Tracking: issue #28, project #2.

```text
CURRENT PHASE: MCP DESIGN (docs only) — ADR 0004 accepted (D-030); STOP for owner approval of an implementation phase before any code
```

## Context
Market data work is deferred (D-028). Market data v0 (rolled SYNTHETIC curves, PR #27) is complete and verified end to end and merged (PR #27) along with the Spring Boot pin (PR #26); this docs PR is #25. The Python client (ADR 0002) is already on `main`.

## Scope
`docs/adr/0004-mcp.md`: which service capabilities to expose through MCP, where the MCP server lives, transport, tool surface, error mapping, authentication. Design only.

## Out of scope
Any code, any change to the service contract (ADR 0001), real market data sources (deferred), agent workflows.

## Prohibitions
No code or contract change. Do not merge PRs or add `auto-merge`. Ask before pushing or opening a PR.
