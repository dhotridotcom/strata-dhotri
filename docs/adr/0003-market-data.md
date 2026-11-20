# ADR 0003: Market data for FX valuation (sources, labelling, refresh)

Status: **Partly accepted** (owner 2026-11-20: decisions 1-7 and PD-026..029, PD-031 approved as recommended, D-022; PD-030 resolved as D-024). Nothing here is implemented. No code or contract change is made by this ADR.

## Context
The service (ADR 0001) values FX forwards/swaps from built-in market data: copied example zero curves for USD and GBP and a fixed GBP/USD of 1.61, valid only for valuation date 2014-01-22 (`modules/service` class `ExampleFxMarketData`). Option A of PD-017 is to supply real, recent market data so valuations are not tied to 2014.

Owner constraints (2026-11-20):
- Single-user framing, but data refresh must be automated (minimal manual action).
- Data should be recent, not necessarily latest; historical valuations and t-1, t-1w, t-1m snapshots are fine.
- (Superseded by D-025) Do not use US Treasury yields as a proxy for the USD curve.
- Record where data is real, proxied or synthetic, and use that record to drive later decisions.
- A separate market data component to encapsulate sourcing and workarounds is the likely path.

## What FX valuation needs
Per currency pair in a request: one spot FX rate, and one discount curve per currency (zero rates or discount factors out to the trade maturities). Forward/index curves are not used for FX forwards or FX swaps. Everything else in the copied example data (LIBOR forward curves) is unused.

## Source findings
Verified by fetching on 2026-11-20 unless marked unverified. Terms were read from the pages and must be re-read by the owner before relying on them; they are not legal advice. The research leads come from `docs/research/arr-public-data-sources.md`.

| Need | Candidate | Status | Notes |
|---|---|---|---|
| USD overnight fixing | NY Fed Markets API `.../api/rates/secured/sofr/last/1.json` | Verified: HTTP 200 JSON, no login (SOFR 3.91, effective 2026-11-19) | Terms (last updated 2023-06-09) permit automated access and "Download, store, and use Content in any format or media"; copies must carry "Content from the New York Fed subject to the Terms of Use at newyorkfed.org"; reference-rate use needs a notice and disclaimer; SOFR is calculated under a DTCC Solutions licence. Published about 08:00 ET with one business day lag. |
| USD curve beyond overnight | CME SR1/SR3 futures settlements (daily bulletin) | **Partly verified** from the owner-supplied CME STIR inter-commodity spreads deck (June 2026): prices are quoted 100 minus rate; SR3 is described as "expected 3-Month compounded SOFR"; SR1 and Fed Funds are $41.67 DV01 contracts, SR3 $25 DV01. CME Rulebook chapters 460 and 461 (owner-supplied PDFs) now confirm the settlement rules: **SR1** settles at 100 minus the *arithmetic average* of daily SOFR over the delivery month (actual days/360, non-publication days take the prior value; Rule 46103.A); **SR3** settles at 100 minus *compounded daily* SOFR over the Reference Quarter, from the third Wednesday of the third preceding month to the third Wednesday of the delivery month, actual days/360 (Rule 46003.A), so the quarter length is not always 90 days. Neither source covers data licensing. The daily bulletin endpoint is blocked to scripts (HTTP 403 / timeouts). CME's STIR Analytics tool (`cmegroup.com/stiranalytics`) is named for historical fixings and futures curves; its terms are unread. | Main licence risk. If automated free use is not allowed, the USD curve beyond the fixing/averages is synthetic (see decisions). |
| GBP overnight fixing | Bank of England IADB CSV | The series code `IUDERB6` in the research note **failed** ("Invalid series code"); the SONIA benchmark page suggests `IUDSOIA` (unverified) | Open Government Licence v3.0; attribution text required; the BoE may restrict "excessive use". |
| GBP discount curve | BoE OIS curve archive (`oisddata.zip` daily, `oismonthedata.zip` monthly) | Page verified; ZIP contents not inspected | Spreadsheet archive, no API. FAQ: "no objection to electronic storage" if copyright conditions are followed; data subject to revision; published about noon next business day (daily) or by the second working day of the month (monthly). Sources cited include Bloomberg, so third-party copyright applies. Whether the daily file is the spot curve is not stated. |
| FX spot (EUR crosses, GBP/USD via EUR) | ECB euro reference rates (Data API `EXR/D.USD.EUR.SP00.A`, `D.GBP.EUR.SP00.A`) | **Unverified**: both endpoints returned HTTP 503 twice | ECB page: updated each TARGET day around 16:00 CET; "for information purposes only"; free use with citation. Retry before relying on it. |
| Aggregator | FRED API | Terms conflict | General legal terms prohibit storing, caching or archiving FRED content, while the licence allows personal downloads. Not resolvable without a human reading the full text. Use only as a non-storing fallback, if at all. |
| USD curve proxy | US Treasury par yields (public; 2Y, 5Y, 7Y, 10Y, 20Y, 30Y) | **Accepted as PROXY (D-025, reverses the earlier rejection)** when combined with asset swap (ASW) spreads to imply swap levels | ASW spreads have no free source: the owner will supply spreads for a few days and a constant assumption will be derived and labelled SYNTHETIC. Treasury endpoint not yet tested. |

Gap that remains: no free source of a full USD (or any) OIS/swap curve was found. Any curve point not sourced from a verified free instrument must be labelled synthetic.

## Strata reuse (verified in the repo)
- `OvernightFutureCurveNode` plus `StandardOvernightFutureContractSpecs.USD_SOFR_1M_IMM_CME` / `USD_SOFR_3M_IMM_CME` exist, and `RatesCurveCalibrator` and the CSV `RatesCalibrationCsvLoader` (type `ONF`/`OvernightFuture`) can calibrate curves from fixings and futures. Reuse these; do not write a new bootstrap.
- `DiscountingOvernightFutureProductPricer` contains no convexity adjustment, but `OvernightFutureCurveNode` accepts an `additionalSpread`, so any convexity treatment is a documented, labelled input. Whether to apply one, and how large, is an open decision and a financial-correctness item (constitution section 7).

## Proposed decision (for approval, in order)
1. **Component boundary.** Treat market data sourcing as a separate component with a stable interface that returns a dated, labelled snapshot (curves, FX spot, per-item provenance). The valuation service consumes snapshots and never talks to providers. First step is a module or package behind that interface; a separate process comes later only if refresh or isolation needs it.
2. **Labelling.** Every snapshot item carries `quality = REAL | PROXY | SYNTHETIC`, `source`, `asOf` (publication/observation date) and `retrievedAt`. The valuation response must expose the weakest quality used so a client cannot mistake a proxy or synthetic number for a market quote. Contract change requires its own approval.
3. **Dating.** A snapshot is dated by its observation date; t-1, t-1w and t-1m are retained snapshots. Refresh is automated (scheduler choice deferred to implementation); on source failure the previous snapshot is kept and flagged stale.
4. **Source policy.** Prefer primary official sources (NY Fed, Bank of England, ECB); store only what each licence allows and carry the required attribution in the snapshot; FRED only as non-storing fallback; no US Treasury proxy.
5. **USD curve.** Real SOFR fixing and averages from the NY Fed; add CME SR1/SR3 futures nodes only if their licence permits automated free use (not yet verified); otherwise the USD curve beyond the fixing is SYNTHETIC with a documented assumption.
6. **GBP curve.** Bank of England OIS spot curve if the archive contents and daily file are confirmed; otherwise SONIA fixing plus synthetic extension.
7. **FX spot.** ECB reference rates, with GBP/USD derived through EUR and labelled as a derived cross (PROXY-grade note: it is not a direct GBP/USD quote), once the ECB endpoint is confirmed.

## Open decisions for the owner
- PD-026: Approve decisions 1-4 (boundary, labelling, dating, source policy).
- PD-027: USD curve approach (decision 5) and whether to spend effort verifying the CME licence.
- PD-028: GBP curve approach (decision 6); needs inspection of the BoE ZIP.
- PD-029: FX spot approach (decision 7) and acceptance of a derived GBP/USD cross.
- PD-030: Resolved (D-024): no convexity adjustment initially; SR1 uses an averaged spec; assumptions listed in D-024 are to be revisited in the testing phase.
- PD-031: Exposing the quality label in the v1 response (contract change) versus a new version.

## Consequences
- Valuations can move off 2014-01-22 once an implementation phase is approved; until then the service is unchanged.
- Results may include SYNTHETIC inputs; this is explicit rather than hidden.
- Source licences, endpoints and series codes are configuration, not code, so changes in providers do not touch pricing logic.
- Residual risks: unverified CME and ECB access, BoE series code and archive layout, FRED terms ambiguity, and the absence of a free full OIS curve.

## Addendum 2026-11-20 (D-025)
Owner decisions:
1. Treasury (and similar government) yields are allowed as PROXY curve inputs, with ASW spreads applied to imply swap levels. Spreads are owner-supplied for a few days, then held constant as a documented assumption. Government data is public and easier to source than swap data.
2. Curves must extend to at least 10 years: other asset classes will follow FX, so FX-only horizons are not the design limit.
3. The built-in curves are understood to be LIBOR-derived. LIBOR has ceased, so any real data must be ARR-based (SOFR, SONIA, etc.). Rolled copies of the 2014 curves are legacy and SYNTHETIC.
4. Start by rolling the existing data to a recent date behind the snapshot interface so work is not blocked on sourcing; replace pieces with real sources incrementally. This direction needs an approved implementation phase before any code.
5. Crude fallback if futures data is not licensed: ARR fixings for the near past (one to two years where available), then Treasury yields minus assumed ASW spreads at 2Y, 5Y, 7Y, 10Y, 20Y, 30Y, interpolated; fixings used as forward path only for historical dates and labelled as look-ahead.
