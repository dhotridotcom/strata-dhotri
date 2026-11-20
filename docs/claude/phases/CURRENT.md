# strata-dhotri Current Phase: market data v0 (implementation)

Invoke `ddc-enhance-proj` and apply the `strata-dhotri` Project Constitution.
Approved by the user 2026-11-20 (PD-032, D-026). Tracking: issue #24, project #2.

```text
CURRENT PHASE: MARKET DATA V0 — snapshot interface + rolled data + quality label
```

## Scope
Snapshot interface with REAL/PROXY/SYNTHETIC quality; rolled 2014 curves re-dated by tenor to a configured date (default 2026-11-19), labelled SYNTHETIC/legacy; service accepts that date; response shows weakest quality (additive field on v1 unless a new version is approved); tests. Roll date and FX 1.61 are placeholders.

## Out of scope
Real data sources (NY Fed, ECB, BoE, CME, Treasury), ASW spreads (PD-033), other contract changes, edits to Strata classes, MCP.

## Prohibitions
No change to financial semantics. Do not merge PRs or add `auto-merge`. Ask before pushing.
