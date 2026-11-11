# Contract: `POST /v1/fx/valuations` (v1)

Dates are ISO `yyyy-MM-dd`. Currencies are uppercase ISO-4217 codes. Amounts are decimal strings or JSON numbers on input, decimal strings on output.

## Request
```json
{
  "valuationDate": "2014-01-22",
  "measures": ["PRESENT_VALUE"],
  "trades": [
    { "id": "t1", "type": "FX_SINGLE",
      "receive": {"currency": "USD", "amount": "16200.00"},
      "pay":     {"currency": "GBP", "amount": "10000.00"},
      "paymentDate": "2014-09-14" },
    { "id": "t2", "type": "FX_SWAP",
      "nearLeg": {"receive": {"currency":"USD","amount":"16200.00"}, "pay": {"currency":"GBP","amount":"10000"}, "paymentDate":"2014-06-14"},
      "farLeg":  {"receive": {"currency":"GBP","amount":"10000"}, "pay": {"currency":"USD","amount":"16230.00"}, "paymentDate":"2014-09-14"} }
  ]
}
```
Rules: `trades` non-empty with unique `id`; both amounts positive; currencies differ; `measures` contains only `PRESENT_VALUE`; `valuationDate` must be 2014-01-22 (the only available snapshot).

## Response (200)
```json
{
  "apiVersion": "v1",
  "valuationDate": "2014-01-22",
  "results": [
    { "id": "t1", "values": { "PRESENT_VALUE": [ {"currency": "GBP", "amount": "-9876.54"}, {"currency": "USD", "amount": "15999.99"} ] } },
    { "id": "t3", "error": { "code": "UNSUPPORTED_CURRENCY", "message": "..." } }
  ]
}
```
Amount values above are illustrative only.

## Request-level errors
HTTP 400 `application/problem+json` (RFC 9457) with `type`, `title`, `status`, `detail` and an `errors[]` list of `{field, code, message}`.

## Versioning
Path prefix `/v1`. Additive changes allowed within v1; breaking changes need `/v2`.
