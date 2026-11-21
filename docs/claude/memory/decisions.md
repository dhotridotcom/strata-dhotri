# Decision Index

<!-- Settled decisions only: Accepted, Rejected or Superseded. -->

| ID | Status | Decision | Authority / Reference | Short rationale |
|---|---|---|---|---|
| D-001 | Accepted | First vertical slice = FX forward/swap PV on built-in example data (Discovery candidate 2) | User, 2026-11-11 | Small, low numeric risk; proves transport and contract before calibration/market-data questions |
| D-002 | Accepted | Gate 1 Discovery approved; proceed to Service Architecture | User, 2026-11-11 | |
| D-003 | Accepted | Transport: HTTP + JSON | User, 2026-11-11 (PD-001 A) | Broadest client/MCP compatibility; gRPC not precluded later |
| D-004 | Accepted | Runtime/framework: Spring Boot (service module targets Java 17; existing modules stay release 8) | User, 2026-11-11 (PD-002 C; recommendation was Javalin) | User preference for ecosystem |
| D-005 | Accepted | Contract numbers: accept decimal string or JSON number on input; return decimal strings | User, 2026-11-11 (PD-003 C) | Client convenience without precision loss on output; engine still `double` |
| D-006 | Accepted | Service lives in new `modules/service` in the existing reactor | User, 2026-11-11 (PD-004 A) | Reuse build and versioning |
| D-007 | Accepted | Gate 2 deliverable: ADR 0001 + v1 FX valuation contract (`docs/adr/`) | User, 2026-11-11 (PD-006) | |
| D-008 | Accepted | Spring Boot 3.5.x line, Java 17 | User, 2026-11-11 (PD-007) | |
| D-009 | Accepted | PD-008 Gate 2 approved; PD-009 GitHub issue #9, project #2 item, docs PR #10; PD-010 stub Python files/PNGs excluded | User, 2026-11-11 | |
| D-010 | Accepted | New/touched files carry header `Copyright (C) <year> - present by DhotriDotCom Ltd`; local checkstyle rule copies in `modules/checkstyle/` accept it and the OpenGamma header | User, 2026-11-11 (PD-012) | Inherited rule rejected the new header |
| D-011 | Accepted | Copy example curve data + small loader into `modules/service`; `strata-examples` test-scope only | User, 2026-11-11 (PD-011) | examples is never published |
| D-012 | Accepted | Push `feature/fx-valuation-service` and open implementation PR (base: docs branch until #10 merges) | User, 2026-11-11 (PD-013) | |
| D-013 | Accepted | Land the implementation on `main` via a PR from the docs-branch tip (PR from `land-fx-service`); user reviews/merges | User, 2026-11-12 (PD-015) | PR #11 merged into the wrong base |
| D-014 | Accepted | Next capability direction: Python client (design phase first; not yet started) | User, 2026-11-12 (PD-014) | |
| D-015 | Accepted | Python client design phase (Gate 3) approved; PR #12 merged, issue #9 closed | User, 2026-11-12 (PD-016) | |
| D-016 | Accepted | Python client: `clients/python/` own uv project, dist `strata-dhotri-client`, import `strata_dhotri` | User, 2026-11-12 (PD-018 A); ADR 0002 | Avoids README/src clash with the Java layout |
| D-017 | Accepted | httpx (sync first) + stdlib dataclasses/Decimal; floats rejected | User, 2026-11-12 (PD-019 A); ADR 0002 | One dependency; contract is small |
| D-018 | Accepted | Per-trade failures as result objects with `unwrap()`; request-level and transport errors raise | User, 2026-11-12 (PD-020 A); ADR 0002 | Matches service "one bad trade does not fail others" |
| D-019 | Accepted | Tests: MockTransport + shared fixtures + opt-in integration (`STRATA_SERVICE_URL`) | User, 2026-11-12 (PD-021 A); ADR 0002 | No running Java service needed for unit tests |
| D-020 | Accepted | Python client implementation phase approved; issue + project item for it; delete the untracked repo-root Python stub | User, 2026-11-12 (PD-022, PD-023, PD-024) | ADR 0002 |
| D-021 | Accepted | Next capability = market data as request input (PD-017 option A); design phase first, issue #22, ADR 0003. Constraints: single-user with automated refresh; no US Treasury proxy for USD; recent (not latest) data; record real/proxy/synthetic; separate market data component likely | User, 2026-11-20 | Removes the fixed 2014 limit |
| D-022 | Accepted | ADR 0003 decisions 1-7 and open items PD-026, PD-027, PD-028, PD-029, PD-031 approved as recommended (component boundary and labelling, USD/GBP/FX-spot approaches, quality label exposed with v1 vs v2 decided at implementation) | User, 2026-11-20 | PD-030 (futures averaging/compounding, convexity) remains open |
| D-023 | Accepted | SOFR futures conventions for curve design: SR1 = arithmetic averaging (like Fed Funds futures); SR3 = compounding, modelled as always 90 days (the 1-2 front monthly-maturity SR3 are ignored for simplicity). Averaging-vs-compounding illustration at 3% act/360: 0.363 bp (30d), 1.115 bp (90d) | User, 2026-11-20 (PD-030 part) | Confirmed against CME Rulebook ch. 460/461 on 2026-11-20; SR3 reference quarter is third Wednesday to third Wednesday, so not always 90 days (90 remains an accepted simplification) |
| D-024 | Accepted | PD-030 resolved: (a) no futures-vs-forward convexity adjustment initially, documented and labelled; (b) SR1 nodes use a custom `AVERAGED_DAILY` spec (Strata's `USD_SOFR_1M_IMM_CME` is not changed without the suspected-defect process); SR3 as `COMPOUNDED`, 90-day simplification. ASSUMPTIONS TO REVISIT in the testing phase: convexity omitted; SR3 90-day; Strata `AVERAGED_DAILY` calendar-day weighting vs CME carry-forward; derived GBP/USD cross; synthetic USD extension | User, 2026-11-20 ("revisit assumptions during testing") | Accuracy is deferred to testing |
| D-025 | Accepted | Treasuries allowed as PROXY with owner-supplied ASW spreads (constant assumption) to imply USD swap levels (reverses earlier no-Treasury rule); curves must reach >=10Y for future asset classes; built-in curves are LIBOR-era so real data must be ARR-based; start by rolling existing data behind the snapshot interface so sourcing does not block (implementation phase still needs approval) | User, 2026-11-20 | See ADR 0003 addendum |
| D-026 | Accepted | Implementation phase 'market data v0' approved (issue #24): snapshot interface + rolled 2014 curves (SYNTHETIC/legacy) + quality label; roll date default 2026-11-19; tenor-based date regeneration; no real sources, no other contract change | User, 2026-11-20 (PD-032) | Roll-first so sourcing does not block |
| D-027 | Accepted | Spring Boot pinned to 3.5.16; dependabot ignores major Spring Boot updates; Boot 4 (Jackson 3 `tools.jackson` packages) needs a deliberate migration | User delegated the call to the agent, 2026-11-21; PR #26 | PR #20 (Boot 4.1.2) broke the service build and CI on main |
