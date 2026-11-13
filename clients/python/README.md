# strata-dhotri-client

Python client for the strata-dhotri FX valuation service (`POST /v1/fx/valuations`).
Design: `docs/adr/0002-python-client.md`. Contract: `docs/adr/0001-contract-fx-valuations-v1.md`.

```python
from datetime import date
from strata_dhotri import StrataClient, Money, FxForward

with StrataClient("http://localhost:8080") as client:
    response = client.value_fx(
        [FxForward("t1", receive=Money("USD", "16200.00"), pay=Money("GBP", "10000"),
                   payment_date=date(2014, 9, 14))],
        valuation_date=date(2014, 1, 22),  # the only date the service supports today
    )
    for result in response.results:
        print(result.id, result.present_value if result.ok else result.error)
```

- Amounts are `Decimal`. `float` raises `TypeError`; pass `str`, `int` or `Decimal`.
- A failing trade comes back as a result (`result.ok` is false); `result.unwrap()` raises `TradeError`.
- `ValidationError` (HTTP 400), `ServiceUnavailable` (connection, timeout, 5xx) and `UnexpectedResponse` (contract drift) are raised for request-level and transport problems.
- The client never computes or rounds financial values.

## Tests
```
uv run pytest                                   # unit tests
STRATA_SERVICE_URL=http://localhost:8080 uv run pytest   # plus integration
```
Start the service with `mvn -pl modules/service spring-boot:run` (after `mvn -pl modules/service -am install -DskipTests`).
