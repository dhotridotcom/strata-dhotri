# strata-dhotri Current Phase: between phases (landing first slice)

Invoke `ddc-enhance-proj` and apply the `strata-dhotri` Project Constitution.

```text
CURRENT PHASE: NONE ACTIVE — first slice (FX valuation service) is being landed on main
```

Gates 1 (Discovery) and 2 (Service Architecture) approved 2026-11-11; first-slice implementation done (ADR 0001, `modules/service`).

## Next
User direction (2026-11-12): Python client. Its design phase needs a phase artefact and explicit Gate 3 approval (PD-016) before any client code. Do not start it until the landing PR has merged and the user approves.

## Prohibitions
Do not implement the Python client, add MCP, or change the service contract without an approved phase. Do not merge PRs or add the `auto-merge` label.
