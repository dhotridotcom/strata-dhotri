# Pending Decisions

<!-- Unresolved items only. -->

| ID | Blocking | Decision / Question | Status | Needed by | Known options |
|---|---|---|---|---|---|
| PD-011 | YES (before release) | How the service obtains example market data, since `strata-examples` is never installed/deployed | Waiting for user | before merge/release | copy data+loader into `modules/service`; make examples installable; new shared market-data module |
| PD-012 | YES (blocks CI build) | Copyright header on new files: inherited checkstyle only accepts "OpenGamma Inc." | Waiting for user | before merge | keep OpenGamma header; relax checkstyle for `modules/service`; change rule project-wide |
| PD-013 | NO | Push `feature/fx-valuation-service` and open implementation PR | Waiting for user | after PD-012 | |
