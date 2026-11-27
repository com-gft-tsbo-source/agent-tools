# P1 — task Tool + template Tool

**Goal**: the two Tools needed to build everything after them (self-hosting). From the end of P1 on, the work of this Roadmap is tracked as Tasks and Prompts are rendered from templates.

**Status**: split by the human on 2026-11-11 into two sub-phases, each with its own review:

- [P1a — template engine, Document handling, `at-task` core, `at-template`](phase-1a-task-core-and-template.md): done, reviewed 2026-11-11.
- [P1b — Sets, Loops, recovery](phase-1b-sets-loops-recovery.md): done, reviewed 2026-11-11.

The handover to self-hosting below was done on 2026-11-11: the repo root is the framework's Workspace, and P2 is tracked as Tasks in `tasks/` (Group `p2`).

[Extensible frontmatter and references](../../roadmap/ticket/TICKET-0016-extensible-frontmatter-and-references.md) and [Structured Findings](../../roadmap/ticket/TICKET-0019-structured-findings.md) are folded into P1a deliverables 2, 3 and 5.

## Prerequisites

- P0 done and reviewed.
- No new Whitelist entries: the template engine is built in-house ([ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md)).

## Decisions this phase builds on

- [Document identity and types](../../roadmap/ticket/TICKET-0006-document-identity-and-types.md) · [ADR 0001](../../docs/adr/ADR-0001-two-identities-per-document-internal-doc.md)
- [Task model](../../roadmap/ticket/TICKET-0007-task-model.md) · [ADR 0003](../../docs/adr/ADR-0003-a-single-open-blocker-stops-all-processi.md)
- [Template tool syntax and features](../../roadmap/ticket/TICKET-0008-template-tool-syntax-and-features.md) · [ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md)
- [Templated Task definitions](../../roadmap/ticket/TICKET-0011-templated-task-definitions.md)
- [Sets and iteration](../../roadmap/ticket/TICKET-0012-sets-and-iteration.md) (P1b)
- [Recovering from aborted Runs](../../roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) (Failed Runs and attempts in P1a, the rest in P1b)
- [Group definitions and variables](../../roadmap/ticket/TICKET-0014-group-definitions-and-variables.md)
- [CLI conventions](../../roadmap/ticket/TICKET-0005-cli-conventions.md), [OpenAPI to CLI mapping](../../roadmap/ticket/TICKET-0004-openapi-to-cli-mapping.md), [Declaring executables in the contract](../../roadmap/ticket/TICKET-0020-declaring-executables-in-the-contract.md)

## Handover to self-hosting (per [Self-hosting Workspace](../../roadmap/ticket/TICKET-0010-self-hosting-workspace.md))

After the P1b review:

- Initialise `.agent-tools/` at the repo root (by hand; `at-workspace` arrives in P3) and add the gitignore entries for `index/`, `logs/`, `runs/`.
- Turn the P2 deliverables into Tasks in `at-task`; P2 is the first phase tracked there.
