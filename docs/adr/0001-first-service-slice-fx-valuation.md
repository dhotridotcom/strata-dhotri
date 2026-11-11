# ADR 0001: First service slice — FX valuation over HTTP/JSON

Status: Accepted (user approval 2026-11-11: D-001, D-003..D-006, PD-006, PD-007)

## Context
`strata-dhotri` has no remote interface. Discovery found a mature in-process engine (`CalculationRunner`) and no HTTP/JSON code. The first slice must prove a remotely invocable capability with low financial risk.

## Decision
1. **Slice:** present value of FX forward (`FxSingle`) and FX swap (`FxSwap`) trades on the built-in example market data. Excludes calibration, CSV loading and bulk valuation.
2. **Transport:** HTTP + JSON (gRPC not precluded later).
3. **Framework:** Spring Boot 3.5.x on Java 17, in new module `modules/service` of the existing reactor. Existing modules remain `maven.compiler.release=8`.
4. **Numbers:** amounts accepted as decimal string or JSON number; always returned as decimal strings. The engine computes in `double`; the contract guarantees transport precision only.
5. **Errors:** RFC 9457 problem-details for request-level errors; per-trade structured errors; one bad trade does not fail the others.

## Structure
- One shared `CalculationRunner` for process lifetime, closed on shutdown.
- `ReferenceData.standard()` and the example market-data snapshot (valuation date 2014-01-22) loaded once at startup.
- A use-case class takes plain request objects and builds Strata trades, columns and rules. The Spring controller only maps HTTP to that class; core behaviour does not depend on Spring.
- Spring Boot dependencies are confined to `modules/service`.
- The external contract is its own set of request/response types, not Strata beans.

## Domain semantics protected
Strata pricing, calendars and `double` arithmetic are reused unchanged. Payment dates are used exactly as supplied, with no business-day adjustment in this slice. No financial behaviour is altered.

## Consequences
- Enables: an OpenAPI-described contract usable by ordinary clients, a future Python client and MCP tool wrappers.
- Constrains: valuation date is limited to 2014-01-22 until market data becomes a request input (a later decision).
- Risks to verify at implementation: parent POM enforcer/checkstyle rules vs Spring Boot; Guava and other dependency versions vs Spring Boot management.

## Implementation notes (2026-11-11)
- `modules/service` is registered in the root `pom.xml` (not `modules/pom.xml`) because it depends on `strata-examples` for the example market data.
- `strata-examples` sets `maven.install.skip`/`maven.deploy.skip`, so it is never published. A released `strata-service` could therefore not resolve it. Open issue: replace this dependency before the service is released (PD-011).
- The inherited checkstyle rule requires an "OpenGamma Inc." copyright header; see PD-012.

## Contract
See `docs/adr/0001-contract-fx-valuations-v1.md`.
