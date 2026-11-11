# strata-dhotri Current Phase: Service Architecture (first vertical slice)

Invoke `ddc-enhance-proj` and apply the `strata-dhotri` Project Constitution.
Replaces the Discovery artefact (Gate 1 approved 2026-11-11).

```text
CURRENT PHASE: SERVICE ARCHITECTURE ONLY
```

## Approved scope (user, 2026-11-11)
Slice: FX forward (`FxSingle`) / FX swap PV on built-in example market data (D-001). Excludes calibration, CSV loading, bulk valuation.

1. Transport and framework: at most three options each, with recommendation.
2. External contract draft: currencies, dates, number representation, structured errors, versioning; lightweight check vs ordinary clients, Python client, MCP.
3. Service shape: `CalculationRunner` lifecycle; market-data supply (service owns example snapshot).
4. Populate memory (done).
5. Build check on JDK 21 (blocked: only a JRE is installed, see PD-005).

## Prohibitions
No production service code. No remote GitHub mutation. Do not choose transport, framework, contract or module placement for the user. Do not advance to implementation; STOP at the Gate 2 proposal.
