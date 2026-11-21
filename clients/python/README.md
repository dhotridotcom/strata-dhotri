# strata-dhotri-client

Python client for the strata-dhotri FX valuation service (`POST /v1/fx/valuations`).
Design: [`docs/adr/0002-python-client.md`](../../docs/adr/0002-python-client.md). Contract: [`docs/adr/0001-contract-fx-valuations-v1.md`](../../docs/adr/0001-contract-fx-valuations-v1.md).

```python
from datetime import date
from strata_dhotri import StrataClient, Money, FxForward, FxSwap, FxLeg

with StrataClient("http://localhost:8080") as client:
    response = client.value_fx(
        [FxForward("t1", receive=Money("USD", "16200.00"), pay=Money("GBP", "10000"),
                   payment_date=date(2027, 9, 14))],
        valuation_date=date(2026, 11, 19),   # the date the service is configured for (strata.market-data.valuation-date)
    )
    for result in response.results:
        if result.ok:
            print(result.id, result.present_value)
        else:
            print(result.id, result.error.code, result.error.message)
```

- Amounts are `Decimal`. Pass `str`, `int` or `Decimal`; `float` raises `TypeError`.
- A trade the engine cannot value comes back as a failed `TradeResult` (`unwrap()` raises `TradeError`).
- `ValidationError` (HTTP 400), `ServiceUnavailable` (connection, timeout, 5xx) and `UnexpectedResponse` (contract mismatch) are raised for request-level problems.
- The service calculates in `double`; the client only guarantees that decimal strings are not altered in transit.

## Develop

```
cd clients/python
uv run pytest                      # unit tests, no service needed
```

Integration test against a locally started service (from the repository root):

```
mvn -pl modules/service -am install -DskipTests      # once: builds and installs the Strata modules
mvn -pl modules/service spring-boot:run              # in one terminal (port 8080)
STRATA_SERVICE_URL=http://localhost:8080 uv run pytest   # in clients/python, second terminal
```
