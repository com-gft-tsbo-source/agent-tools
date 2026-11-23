# P2b — The roadmap Tool

**Goal**: decide with a Tool of its own: a Roadmap per effort, with Map and decision tickets, kept strictly apart from the Task List and the doc store, usable by the wayfinder skill in Claude Code before prompt-runner exists.

**Scope (outline)**: the move of shared machinery into `common` per [Moving shared machinery into common](tickets/058-moving-shared-machinery-into-common.md), as amended by [Resolving refs through their owner](tickets/076-resolving-refs-through-their-owner.md); the `roadmap` Tool (`tools/roadmap/`) exposed as `at-roadmap` per [The roadmap contract](tickets/059-the-roadmap-contract.md); [A tracker doc for the wayfinder skill](tickets/060-a-tracker-doc-for-the-wayfinder-skill.md); four of the six upstream skills adapted in the `agent-tools-core` plugin per [Adapted upstream skills](tickets/062-adapted-upstream-skills.md); this repository's own Roadmap migrated into the store. Detailed in [Detailing P2b](tickets/075-detailing-p2b.md).

**Not in P2b**: `awaiting-human`, `consult` and `dialogue` in `at-task` ([Planned dialogues with the human](tickets/057-planned-dialogues-with-the-human.md), with the Preflight in P3); adapting `research` and `prototype`, and grilling's recording with `at-task dialogue` (P3); launchers in `plugins/core/` (the release step); Prompt Templates for Roadmap work and prompt-runner driving tickets (P3, per [Re-scoping P3 and P5 to the Roadmap](tickets/061-re-scoping-p3-and-p5-to-the-roadmap.md)); Frontends `at-map`/`at-ticket`.

**Deferred from the P2 review** ([P2 review](reviews/phase-2-review.md), findings 17, 18, 21), each done by the Task that makes it true: "Snapshot" and "effective schema" in `CONTEXT.md` (deliverable 1); the `roadmap` Tool with `at-roadmap` in the Tools table of `architecture/README.md` (deliverable 4); the `plugins/core/` and `plugins/framework/` lines of its layout in line with what P2b builds (deliverable 8).

## Deliverables

1. **Readiness in `common`** (058 items 1, 3; 076 items 5, 6): first a neutral `DocumentStore` (a `StorePolicy` per Tool for its own fields, freezing and extra `lint` rules; the state order as a parameter of `FilterType`; `GraphStyles` classes per Tool) and the shared helpers (revision check, `author()`, request helpers, prefix of an ID or Handle); then a generic computation of ready and blocked over blocking edges, with a per-type set of closing statuses; `task` uses it and keeps its own rules on top. Pure refactors.
2. **Run and Lease in `common`** (058 items 2, 3): claim with a Run, `lease-until`, expiry, `release` and `recover`, fields and statuses per type, with an option to renew the Lease on a logged step that `at-task` does not use. A pure refactor for `task`.
3. **References across stores** (058 items 4–8, 076 items 1–4): `x-owner: <Executable>` in each type's schema, read by the `TypeRegistry` and by the doc Tool's `Scope`; a batch leaf operation `resolve` in `at-doc` and `at-task`; a `References` port in `common` calling `resolve` once per owner; the Stub Owner `at-prompt-runner` (`tools/prompt-runner/`, only `resolve`) owning `run`; refs written as `{id, rel, handle}`, Handle refs normalised on writes that happen anyway, `reindex` filling `handle` into the index only; `lint` errs on a missing target in any store, warns on a stale `handle` and reports a Stub Owner's answer as an info. ADR "One Handle namespace; refs resolved across stores through the owning Tool".
4. **The roadmap store** (059 items 1–5): the Tool `roadmap` in `tools/roadmap/` with the Executable `at-roadmap`; Document Types `roadmap` (`MAP-`) and `ticket` (`TICKET-`) with schemas and body skeletons under `roadmap/<type>/`, index `roadmap`; `create`, `list`, `show` (with the generated Decisions so far and ruled-out lines), `update`, `ticket create`, `ticket update`, `ticket show`, `resolve`, `lint`, `reindex`. ADR "Deciding is kept apart from implementing".
5. **Claiming** (059 items 6–9): `frontier`, `next --claim`, `claim`, `resolve`, `log` (on tickets and Maps, renewing the Lease), `release`, `recover`; the stops 14, 10 and 11; one claimed ticket per Run, `research` excepted; Lease lengths per kind from the config.
6. **Scope** (059 items 4, 6): `rule-out`, `ticket withdraw`, `reach` (human only), `graph`.
7. **Import** (075 items 9–11): `at-roadmap import`, reading wayfinder's local-markdown format, atomic in validation, with links rewritten, "Amended by" notes kept and turned into `amends` refs, dated map notes turned into History entries.
8. **Adapted skills** (075 items 4–6, 060): `domain-modeling` (ADR writes through `at-doc`); `grilling` (Workspace-only, rounds recorded with `at-roadmap log`); `setup-matt-pocock-skills` with `issue-tracker-agent-tools.md` replacing the GitHub, GitLab and local trackers and the triage labels; `wayfinder` (research findings into the Resolution, no git branch). Each with its `ADAPTATIONS.md` entry and regenerated patch.
9. **Test chart** (075 item 7): one wayfinder session in a scratch Workspace charts a small Roadmap and works one ticket of each kind through it; a report of what did not fit in `reviews/`.
10. **Migration** (075 items 8, 12, 13): this repository's map and tickets imported into `roadmap/`, the old files deleted, active links updated, the tracker conventions in `architecture/CLAUDE.md` and CLAUDE.md switched to `at-roadmap`, a new Destination.

## Done when

1. `task` passes its tests on the Readiness and Lease of `common`; `at-task`'s behaviour is unchanged.
2. Every Tool resolves refs across stores through `References` and the owners' `resolve`; `at-doc lint` reports a ref to a missing Task; a ref to a Run lints as an info; existing Handle refs still lint clean; `DocumentStore`, `FieldKind` and `GraphStyles` name no Tool's types or states.
3. `at-roadmap` exists, passes the startup contract checks, and its commands behave as 059 decides, including the stops, the refusals and the Lease renewal.
4. `at-roadmap import` imports wayfinder Markdown atomically.
5. The four adapted skills pass `scripts/skills/check.sh`, and the test chart's report is filed.
6. This repository's Roadmap lives in `roadmap/` and `at-roadmap lint` is clean; no active file links to `architecture/roadmap/map.md` or `architecture/roadmap/tickets/`.
7. Both ADRs are approved in `docs/adr/`.
8. `mvn verify` is green; README's Tools table lists the `roadmap` Tool, and its `plugins/` lines match what exists; `CONTEXT.md` has "Snapshot" and "effective schema".

Reviewed as [Reviewing a phase](tickets/070-reviewing-a-phase.md) decides: a reviewer Task checks these items into `reviews/phase-2b-review.md`, the human decides each finding, and a closing Task records the outcome here.
