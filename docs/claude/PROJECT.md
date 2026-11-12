# strata-dhotri Project Constitution

Invoke `ddc-enhance-proj` for this re-engineering initiative. This document contains only durable, project-specific context and invariants. The DDC skill governs how the work is performed; the active phase artefact governs what is done now.

## 1. Baseline

- Repository: `strata-dhotri`
- GitHub Project: `strata-dhotri`
- Origin: fork of OpenGamma Strata
- Product baseline: the current `strata-dhotri` codebase

Continued compatibility or mergeability with upstream OpenGamma Strata is **not** a project objective. Do not conduct upstream comparison or constrain design for future upstream merges unless explicitly requested later.

The fork may evolve independently.

## 2. Re-engineering objective

Evolve `strata-dhotri` into a service-oriented financial analytics platform while retaining its valuable financial/domain capabilities.

Preserve useful financial/domain semantics by default. Inherited architecture, module structure, packaging, implementation structure and interfaces may change when justified.

Do not confuse preserving domain semantics with preserving inherited architecture.

Do not rewrite mature Strata financial/domain logic merely because surrounding architecture is being modernised.

## 3. Target evolution

1. **Service API**: create an independently running service exposing approved capabilities through a remote interface.
2. **Python client**: provide a domain-oriented Python client that abstracts transport and Java implementation details.
3. **MCP**: expose appropriate application/service capabilities through MCP.
4. **Agents**: develop approved agent workflows over the service and/or MCP capabilities.

Future phases should be considered when freezing important boundaries, but must not cause speculative implementation.

## 4. Definition of service

For this project, a service is an independently running process whose approved capabilities can be invoked by another process through a defined remote interface.

An in-process Java API alone does not satisfy Phase 1.

Do not assume HTTP/REST until the transport/protocol decision is explicitly made.

## 5. Architectural intent

Treat this only as a hypothesis to test against the baseline repository:

```text
Existing Strata financial/domain capabilities
                |
      Application/use-case boundary
                |
       Remote service transport
```

Do not create physical layers merely to satisfy this diagram. If the baseline supports a simpler or more appropriate boundary, present it.

Where useful, keep core domain/application behaviour independent of HTTP-specific, controller-specific, MCP-specific and agent-specific structures.

## 6. External contract principle

The service should expose useful financial/domain capabilities rather than serialising the internal Java object graph as an external API.

Reuse mature Strata semantics and implementation while designing contracts appropriate for remote consumers.

Consider when relevant:

- decimal/numerical representation;
- currencies;
- dates, times and time zones;
- identifiers and enums;
- collections and nullability;
- validation and structured errors;
- payload size;
- versioning and compatibility.

An inherited interface may be redesigned or broken when justified. Changing the underlying financial result or semantics is materially different and receives stronger scrutiny.

## 7. Financial/domain correctness

Treat the following as elevated-consequence areas:

- calculated financial values;
- pricing and risk measures;
- rounding, decimal precision and floating-point behaviour;
- tolerances;
- currencies;
- calendars and business-day conventions;
- day-count conventions;
- schedules;
- dates, times and time zones;
- curve construction;
- market-data interpretation;
- financial conventions;
- trade representation.

Architectural convenience alone is not a sufficient reason to change these behaviours.

Use existing Strata tests, examples, documentation and implementation behaviour as evidence.

Suspected financial/domain defects must be handled through the DDC suspected-defect process rather than silently fixed during architectural work.

## 8. Future consumers

During external contract design, perform a lightweight compatibility check for:

- ordinary remote API clients;
- the future Python client;
- future MCP integration.

These are constraints, not primary Phase 1 design drivers.

Do not introduce Python-, MCP- or agent-specific abstractions during Phase 1 unless they independently solve an approved current requirement.

## 9. GitHub lifecycle

Use the GitHub repository `strata-dhotri` and GitHub Project `strata-dhotri` as the lifecycle system of record.

Infer the repository identity from the checked-out Git configuration when unambiguous. Before the first GitHub Project mutation, verify that the targeted project is the intended `strata-dhotri` project.

Reuse existing repository/project conventions where sensible.

## 10. Project-local memory

Memory contents are specific to `strata-dhotri` and must never be carried into unrelated DDC projects.

The DDC skill governs memory behaviour. During Discovery, inspect existing repository conventions such as `CLAUDE.md`, `AGENTS.md` or equivalent mechanisms.

If existing conventions are insufficient, propose the smallest suitable memory arrangement. Establish it only after approval, before or during the Service Architecture phase so accepted decisions can be retained from that point onwards.

## 11. Current roadmap status

No phase is active: Discovery and Service Architecture are approved and the first slice is implemented; the Python client design phase is next, pending approval (see phases/CURRENT.md).

Detailed instructions for the current phase live in the separate current-phase artefact and should be replaced when the project advances to the next gate.
