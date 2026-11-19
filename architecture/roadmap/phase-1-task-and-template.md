# P1 — task Tool + template Tool

**Goal**: the two Tools needed to build everything after them (self-hosting). From the end of P1 on, the work of this Roadmap is tracked as Tasks and Prompts are rendered from templates.

**Status**: split by the human on 2026-11-11 into two sub-phases, each with its own review:

- [P1a — template engine, Document handling, `at-task` core, `at-template`](phase-1a-task-core-and-template.md): done, reviewed 2026-11-11.
- [P1b — Sets, Loops, recovery](phase-1b-sets-loops-recovery.md): done, reviewed 2026-11-11.

The handover to self-hosting below was done on 2026-11-11: the repo root is the framework's Workspace, and P2 is tracked as Tasks in `tasks/` (Group `p2`).

[Extensible frontmatter and references](tickets/016-extensible-frontmatter-and-references.md) and [Structured Findings](tickets/019-structured-findings.md) are folded into P1a deliverables 2, 3 and 5.

## Prerequisites

- P0 done and reviewed.
- No new Whitelist entries: the template engine is built in-house ([ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md)).

## Decisions this phase builds on

- [Document identity and types](tickets/006-document-identity-and-types.md) · [ADR 0001](../../docs/adr/ADR-0001-two-identities-per-document-internal-doc.md)
- [Task model](tickets/007-task-model.md) · [ADR 0003](../../docs/adr/ADR-0003-a-single-open-blocker-stops-all-processi.md)
- [Template tool syntax and features](tickets/008-template-tool.md) · [ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md)
- [Templated Task definitions](tickets/011-templated-task-definitions.md)
- [Sets and iteration](tickets/012-sets-and-iteration.md) (P1b)
- [Recovering from aborted Runs](tickets/013-recovering-from-aborted-runs.md) (Failed Runs and attempts in P1a, the rest in P1b)
- [Group definitions and variables](tickets/014-group-definitions-and-variables.md)
- [CLI conventions](tickets/005-cli-conventions.md), [OpenAPI to CLI mapping](tickets/004-openapi-cli-mapping.md), [Declaring executables in the contract](tickets/020-declaring-executables.md)

## Handover to self-hosting (per [Self-hosting Workspace](tickets/010-self-hosting-workspace.md))

After the P1b review:

- Initialise `.agent-tools/` at the repo root (by hand; `at-workspace` arrives in P3) and add the gitignore entries for `index/`, `logs/`, `runs/`.
- Turn the P2 deliverables into Tasks in `at-task`; P2 is the first phase tracked there.
