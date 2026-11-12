# strata-dhotri Current Phase: Python client design (Gate 3)

Invoke `ddc-enhance-proj` and apply the `strata-dhotri` Project Constitution.
Approved by the user 2026-11-12 (PD-016) after PR #12 landed the FX valuation service on `main`.

```text
CURRENT PHASE: PYTHON CLIENT DESIGN ONLY
```

## Scope
Design a domain-oriented Python client for `POST /v1/fx/valuations` (ADR 0001, contract v1). It hides HTTP and Java details.

1. Present the material decisions (packaging/location, HTTP library and models, API/error surface, test strategy), at most three options each, with recommendations.
2. After the user decides, write ADR 0002 and an API sketch (docs only).
3. Lightweight compatibility check against future MCP use (constraint only; no MCP abstractions).

## Prohibitions
No client code. No change to the service or its contract (a needed contract change is raised as a decision). No MCP. No merging of PRs and no `auto-merge` label. Do not advance to implementation without explicit approval.
