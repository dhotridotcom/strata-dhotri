# Contract: `POST /v1/fx/valuations` (v1)

Dates are ISO `yyyy-MM-dd`. Currencies are uppercase ISO-4217 codes. Amounts are decimal strings or JSON numbers on input, decimal strings on output.

## Request
```json
{
  "valuationDate": "2026-11-19",
  "measures": ["PRESENT_VALUE"],
  "trades": [
    { "id": "t1", "type": "FX_SINGLE",
      "receive": {"currency": "USD", "amount": "16200.00"},
      "pay":     {"currency": "GBP", "amount": "10000.00"},
      "paymentDate": "2027-09-14" },
    { "id": "t2", "type": "FX_SWAP",
      "nearLeg": {"receive": {"currency":"USD","amount":"16200.00"}, "pay": {"currency":"GBP","amount":"10000"}, "paymentDate":"2027-06-14"},
      "farLeg":  {"receive": {"currency":"GBP","amount":"10000"}, "pay": {"currency":"USD","amount":"16230.00"}, "paymentDate":"2027-09-14"} }
  ]
}
```
Rules: `trades` non-empty with unique `id`; both amounts positive; currencies differ; `measures` contains only `PRESENT_VALUE`; `valuationDate` must equal the service's configured market data date (property `strata.market-data.valuation-date`, default 2026-11-19). The market data is the built-in 2014 LIBOR-era example curves re-dated by tenor and is labelled SYNTHETIC (ADR 0003).

## Response (200)
```json
{
  "apiVersion": "v1",
  "valuationDate": "2026-11-19",
  "marketData": { "quality": "SYNTHETIC", "source": "built-in example curves observed 2014-01-22 (LIBOR-era), re-dated by tenor; GBP/USD fixed at 1.61", "asOf": "2026-11-19" },
  "results": [
    { "id": "t1", "values": { "PRESENT_VALUE": [ {"currency": "GBP", "amount": "-9876.54"}, {"currency": "USD", "amount": "15999.99"} ] } },
    { "id": "t3", "error": { "code": "UNSUPPORTED_CURRENCY", "message": "..." } }
  ]
}
```
Amount values above are illustrative only.

`marketData` (additive to v1, market data v0, issue #24) states the weakest data quality used (`REAL`, `PROXY` or `SYNTHETIC`), its source and as-of date. Clients that ignore unknown fields, including the Python client, are unaffected.

`PRESENT_VALUE` is a list for forward compatibility. With Strata's default "natural" reporting currency, the engine returns **one** entry: the PV converted to the base currency of the trade's market-convention currency pair (e.g. GBP for GBP/USD). This is Strata's own behaviour and matches `FxPricingExample`; it is not altered by the service. Returning unconverted per-currency amounts or a caller-chosen reporting currency would be an additive change (not in v1).

Per-trade `error.code` is the Strata `FailureReason` name (e.g. `ERROR`, `MISSING_DATA`); `message` is the engine's text. Request-level `errors[].code` values: `REQUIRED`, `UNSUPPORTED_VALUATION_DATE`, `UNSUPPORTED_MEASURE`, `UNSUPPORTED_TYPE`, `INVALID_CURRENCY`, `NON_POSITIVE_AMOUNT`, `SAME_CURRENCY`, `DUPLICATE_ID`, `INVALID_DATES`, `INVALID_FIELD`.

## Request-level errors
HTTP 400 `application/problem+json` (RFC 9457) with `type`, `title`, `status`, `detail` and an `errors[]` list of `{field, code, message}`.

## Versioning
Path prefix `/v1`. Additive changes allowed within v1; breaking changes need `/v2`.
