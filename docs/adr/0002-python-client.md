# ADR 0002: Python client for the FX valuation service

Status: Accepted (user approval 2026-11-12: PD-016, PD-018..PD-021 — all recommended options)

## Context
ADR 0001 delivered `POST /v1/fx/valuations` (contract: `docs/adr/0001-contract-fx-valuations-v1.md`). The project constitution calls for a domain-oriented Python client that hides transport and Java details. The service has no OpenAPI document and no packaged jar yet.

## Decision
1. **Location:** `clients/python/`, a self-contained `uv` project. Distribution name `strata-dhotri-client`, import name `strata_dhotri`, `requires-python >=3.12`, build backend `uv_build`. The untracked repo-root stub (`pyproject.toml`, `.python-version`, `src/strata_dhotri/`) is superseded and is not committed.
2. **Library and models:** `httpx` (synchronous first) plus standard-library frozen dataclasses and `decimal.Decimal`. No pydantic. `httpx` is the only runtime dependency.
3. **Errors:** per-trade failures are returned as result objects, not raised; request-level and transport failures raise.
4. **Tests:** unit tests on `httpx.MockTransport` with shared JSON fixtures; one opt-in integration test run only when `STRATA_SERVICE_URL` is set.

## Design constraints
- Money is `Money(currency: str, amount: Decimal)`. Inputs may be `str`, `int` or `Decimal`; **`float` raises `TypeError`**. Amounts are sent as decimal strings and parsed from decimal strings, matching D-005.
- The client sends no more than the contract defines; it does not compute or round financial values.
- The client checks `apiVersion == "v1"` and raises `UnexpectedResponse` on mismatch or malformed bodies.
- No MCP- or agent-specific code. The function-style API (`value_fx(...)` returning plain results) maps one-to-one onto an MCP tool later.

## API sketch (not code to commit as-is)
```python
from datetime import date
from strata_dhotri import StrataClient, Money, FxForward, FxSwap, FxLeg

with StrataClient("http://localhost:8080") as client:
    response = client.value_fx(
        [
            FxForward("t1", receive=Money("USD", "16200.00"), pay=Money("GBP", "10000"),
                      payment_date=date(2014, 9, 14)),
            FxSwap("s1",
                   near=FxLeg(Money("USD", "16200"), Money("GBP", "10000"), date(2014, 6, 14)),
                   far=FxLeg(Money("GBP", "10000"), Money("USD", "16230"), date(2014, 9, 14))),
        ],
        valuation_date=date(2014, 1, 22),   # the only supported date today
    )
    for result in response.results:         # request order
        if result.ok:
            print(result.id, result.present_value)       # Money; one entry in v1
        else:
            print(result.id, result.error.code, result.error.message)
    money = response.by_id("t1").unwrap().present_value   # unwrap() raises TradeError
```

Types: `Money`, `FxLeg`, `FxForward`, `FxSwap` (requests); `ValuationResponse` (`api_version`, `valuation_date`, `results`, `by_id()`), `TradeResult` (`id`, `ok`, `present_values: tuple[Money, ...]`, `present_value` (exactly one, else `UnexpectedResponse`), `error`, `unwrap()`), `TradeFailure` (`code`, `message`).

Exceptions (all subclass `StrataError`): `ValidationError` (HTTP 400, carries `errors: tuple[FieldError(field, code, message)]`), `ServiceUnavailable` (connection, timeout, 5xx), `UnexpectedResponse`, `TradeError` (from `unwrap()`).

## Layout
```
clients/python/
  pyproject.toml          # strata-dhotri-client, httpx>=0.28,<1
  README.md
  src/strata_dhotri/{__init__,client,models,errors}.py
  tests/
    fixtures/             # request/response JSON taken from the v1 contract and real service output
    test_client.py        # MockTransport unit tests
    test_integration.py   # skipped unless STRATA_SERVICE_URL is set
```

## Consequences
- Enables: a stable Python entry point for the FX slice, usable from notebooks, scripts and later agents/MCP.
- Constrains: valuation date is fixed to 2014-01-22 by the service; client examples and integration tests use it.
- Drift risk: the contract is described in prose; fixtures plus the opt-in integration test are the guard. An OpenAPI document from the service would be a later improvement (not in this ADR).
- Integration tests need a running service, started today with `mvn -pl modules/service -am install -DskipTests` once, then `mvn -pl modules/service spring-boot:run` (no packaged jar yet; `-am` cannot be combined with `spring-boot:run`).
- No CI workflow exists in the repo; client tests are run manually (`uv run pytest` in `clients/python/`) until CI is decided.

## Implementation record (2026-11-12, issue #14)
Implemented as designed in `clients/python/`, with no change to the sketch. `uv run pytest` there: 30 tests pass — 28 unit tests on `MockTransport` and 2 integration tests against a locally started service. The integration run matched the recorded fixture exactly (forward USD 16,200 / GBP 10,000 paying 2014-09-14: PV `87.13921197842137` GBP).

## Addendum 2026-11-21 (D-030, D-031)
`ValuationResponse` gains an optional `market_data` (`MarketDataInfo`: `quality`, `source`, `as_of`), parsed from the additive `marketData` field of the v1 response. It is `None` when the service sends no such field; a present but malformed block raises `UnexpectedResponse`. No other behaviour changes.
