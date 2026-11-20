# Public ARR Data Sources & Direct APIs

Research notes covering free/public ARR fixings, futures data and machine-readable endpoints.

> Provenance: converted from the owner-supplied Word document `ARR_Public_Data_Sources_and_APIs.docx` (2026-11-20). Content is unchanged apart from Markdown formatting. URLs, series IDs and licence/usage terms are **unverified** research leads (see issue #22 and ADR 0003 when written).

## 1. Free public sources for ARR rates and curves

For personal curve-building research, separate the published overnight benchmark fixing from the forward market instruments used to build a curve. Official administrators are generally the cleanest source of historical fixings, while exchange settlements provide useful futures nodes. Full long-dated OIS quote sets are harder to obtain free.

| CCY | ARR | Public source | Use |
|---|---|---|---|
| USD | SOFR | Federal Reserve Bank of New York | Fixings, SOFR Index/averages |
| USD | SOFR | CME | SR1/SR3 futures settlements |
| GBP | SONIA | Bank of England | Historical SONIA / index |
| EUR | €STR | ECB Data Portal | Historical €STR |
| CHF | SARON | SIX / SNB | SARON/reference-rate data |
| CAD | CORRA | Bank of Canada | Historical CORRA |
| JPY | TONA / TONAR | Bank of Japan | Overnight call-rate series |
| AUD | AONIA | Reserve Bank of Australia | Cash/overnight-rate statistics |
| SGD | SORA | Monetary Authority of Singapore | Historical SORA |
| HKD | HONIA | Hong Kong Monetary Authority | Money-market / HONIA data |

### Practical curve-building pattern

```text
overnight fixing -> futures / short-dated instruments -> convexity treatment -> bootstrap -> DF(t), zero rates and forward rates
```

A pragmatic first implementation is USD SOFR: New York Fed fixings plus CME SR1/SR3 settlements. Then add €STR/ECB and CORRA/Bank of Canada to test whether the framework is provider- and currency-independent.

Design suggestion: keep `OvernightFixing`, `Future` and `OIS` as instrument abstractions, with provider-specific data adapters. This lets you replace a static OIS source later without changing the curve bootstrap layer.

## 2. Direct URLs and APIs for each ARR source

The endpoints below are intended as research starting points. Provider schemas and download surfaces can change, so keep URLs, series IDs and resource IDs configurable rather than embedding them in pricing logic.

### USD SOFR — New York Fed

- https://www.newyorkfed.org/markets/reference-rates
- https://www.newyorkfed.org/markets/reference-rates/sofr
- https://markets.newyorkfed.org/static/docs/markets-api.html
- https://markets.newyorkfed.org/api/rates/secured/sofr/last/1.json
- https://markets.newyorkfed.org/api/rates/secured/sofr/search.json?startDate=2024-01-01&endDate=2024-12-31&type=rate
- https://markets.newyorkfed.org/api/rates/secured/sofr/search.csv?startDate=2024-01-01&endDate=2024-12-31&type=rate
- https://www.cmegroup.com/market-data/daily-bulletin.html

### GBP SONIA — Bank of England

- https://www.bankofengland.co.uk/markets/sonia-benchmark
- https://www.bankofengland.co.uk/boeapps/database/
- Series code: `IUDERB6`
- https://www.bankofengland.co.uk/boeapps/database/_iadb-fromshowcolumns.asp?csv.x=yes&Datefrom=01/Jan/2024&Dateto=31/Dec/2024&SeriesCodes=IUDERB6&CSVF=TN&UsingCodes=Y&VPD=Y&VFD=N

### EUR €STR — European Central Bank

- https://www.ecb.europa.eu/stats/financial_markets_and_interest_rates/euro_short-term_rate/html/index.en.html
- https://data.ecb.europa.eu/
- https://data-api.ecb.europa.eu/
- Series key: `EST/B.EU000A2X2A25.WT`
- https://data-api.ecb.europa.eu/service/data/EST/B.EU000A2X2A25.WT?format=csvdata
- https://data-api.ecb.europa.eu/service/data/EST/B.EU000A2X2A25.WT?startPeriod=2024-01-01&endPeriod=2024-12-31&format=jsondata
- https://www.eurex.com/ex-en/markets/int/fix/estr-futures

### CAD CORRA — Bank of Canada

- https://www.bankofcanada.ca/rates/interest-rates/corra/
- https://www.bankofcanada.ca/valet/docs
- https://www.bankofcanada.ca/valet/observations/CORRA/json
- https://www.bankofcanada.ca/valet/observations/CORRA/json?start_date=2024-01-01&end_date=2024-12-31
- https://www.bankofcanada.ca/valet/observations/CORRA/csv?start_date=2024-01-01&end_date=2024-12-31

### CHF SARON — SIX / Swiss National Bank

- https://www.six-group.com/en/products-services/the-swiss-stock-exchange/market-data/indices/swiss-reference-rates.html
- https://data.snb.ch/en
- https://data.snb.ch/en/help/webservice
- https://data-api.snb.ch/api/cube/
- https://www.eurex.com/ex-en/markets/int/fix/saron-futures

### JPY TONA / TONAR — Bank of Japan

- https://www.boj.or.jp/en/statistics/market/short/index.htm
- https://www.stat-search.boj.or.jp/index_en.html
- https://www.stat-search.boj.or.jp/ssi/cgi-bin/famecgi2

### AUD AONIA — Reserve Bank of Australia

- https://www.rba.gov.au/statistics/interest-rates/
- https://www.rba.gov.au/statistics/tables/
- https://www.rba.gov.au/statistics/tables/csv/f01d.csv

### SGD SORA — Monetary Authority of Singapore

- https://www.mas.gov.sg/monetary-policy/sora
- https://eservices.mas.gov.sg/statistics/
- https://eservices.mas.gov.sg/api/
- API pattern: `https://eservices.mas.gov.sg/api/action/datastore/search.json?resource_id=RESOURCE_ID`

### HKD HONIA — Hong Kong Monetary Authority

- https://www.hkma.gov.hk/eng/data-publications-and-research/data-and-statistics/daily-monetary-statistics/
- https://apidocs.hkma.gov.hk/
- https://api.hkma.gov.hk/public/
- https://api.hkma.gov.hk/public/market-data-and-statistics/monthly-statistical-bulletin/er-ir/hk-interbank-ir-daily?offset=0

## Recommended implementation order

1. SOFR / New York Fed
2. CORRA / Bank of Canada Valet
3. €STR / ECB SDMX
4. SONIA / Bank of England CSV
5. AONIA / RBA CSV
6. HONIA / HKMA
7. TONA / BOJ
8. SORA / MAS
9. SARON / SIX-SNB (after reviewing data-use terms)

Research note: official overnight fixings do not by themselves constitute a forward OIS curve. A research curve typically combines fixing history with futures and/or OIS market quotes, applies the appropriate futures/forward treatment, then bootstraps discount and forward factors.
