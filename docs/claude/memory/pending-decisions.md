# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-018 | YES | Python client location/packaging | Waiting for user | Gate 3 | `clients/python/` own uv project; root stub; separate repo |
| PD-019 | YES | HTTP library and model style | Waiting for user | Gate 3 | httpx + stdlib dataclasses; httpx + pydantic v2; requests + dataclasses |
| PD-020 | YES | Result/error surface | Waiting for user | Gate 3 | result objects with `unwrap()`; raise on any error; both via flag |
| PD-021 | YES | Test strategy | Waiting for user | Gate 3 | mock transport + shared fixtures + opt-in integration; integration only |
| PD-017 | NO | Later: market data as request input, more FX measures, MCP | Deferred | after Python client | to be proposed |
