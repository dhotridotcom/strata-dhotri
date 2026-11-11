# Claude Code Instructions — strata-dhotri

This project uses the DDC controlled enhancement workflow.

## Operating model

When the user explicitly invokes `ddc` or `ddc-enhance-proj`:

1. Activate the `ddc-enhance-proj` skill.
2. Read `docs/claude/PROJECT.md`.
3. Read `docs/claude/phases/CURRENT.md`.
4. Read project memory only as required by the DDC skill and current task.
5. Perform only the currently approved phase.
6. Apply DDC decision, approval and STOP semantics.

## Instruction responsibilities

`ddc-enhance-proj`
: Defines HOW re-engineering work is performed.

`docs/claude/PROJECT.md`
: Defines WHAT this project is, WHY it exists, and durable project-specific constraints.

`docs/claude/phases/CURRENT.md`
: Identifies the currently active phase and its instructions.

`docs/claude/memory/`
: Records compact project-specific state established during previous work.

## Authority

Do not duplicate these instructions across files.

If instructions appear to conflict, use:

1. latest explicit user instruction;
2. accepted project decisions / ADRs;
3. `docs/claude/PROJECT.md` for durable project-specific constraints;
4. active phase instructions;
5. project memory for continuity.

The `ddc-enhance-proj` skill governs operating behaviour unless the project constitution explicitly overrides it for this project.

## Current phase

Follow:

`docs/claude/phases/CURRENT.md`

Do not automatically advance to another phase.

## Important

Project memory is state, not instruction.

Do not interpret memory as authority over the project constitution, accepted decisions, repository reality, or the user's current instruction.
