# strata-dhotri Current Phase: Python client design complete — awaiting implementation approval

Invoke `ddc-enhance-proj` and apply the `strata-dhotri` Project Constitution.

```text
CURRENT PHASE: NONE ACTIVE — Python client design done (ADR 0002); implementation needs explicit approval (PD-022)
```

Gates 1 (Discovery), 2 (Service Architecture) and 3 (Python client design) are approved. The FX valuation service is on `main` (ADR 0001, `modules/service`).

## Next
On approval, an implementation phase for `clients/python/` exactly as ADR 0002 describes: models/errors/client, fixtures and unit tests, one opt-in integration run. The phase artefact for it replaces this file.

## Prohibitions
No client code, MCP, or service contract change without an approved phase. Do not merge PRs or add the `auto-merge` label.
