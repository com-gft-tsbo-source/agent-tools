# P2b — The roadmap Tool

**Goal**: decide with a Tool of its own: a Roadmap per effort, with Map and decision tickets, kept strictly apart from the Task List and the doc store, usable by the wayfinder skill in Claude Code before prompt-runner exists.

**Scope (outline)**: the move of shared machinery into `common` per [Moving shared machinery into common](tickets/058-moving-shared-machinery-into-common.md); the `roadmap` Tool (`tools/roadmap/`) exposed as `at-roadmap` per [The roadmap contract](tickets/059-the-roadmap-contract.md); the Research Note; [A tracker doc for the wayfinder skill](tickets/060-a-tracker-doc-for-the-wayfinder-skill.md); the upstream skills adapted in the `agent-tools-core` plugin per [Adapted upstream skills](tickets/062-adapted-upstream-skills.md); this repository's own Roadmap migrated into the store. Detailed in [Detailing P2b](tickets/076-detailing-p2b.md); Group `p2b`.

**Not in P2b**: `awaiting-human`, `consult` and `dialogue` in `at-task` ([Planned dialogues with the human](tickets/057-planned-dialogues-with-the-human.md), with the Preflight in P3); grilling's recording with `at-task dialogue` and the rest of `prototype` (P3); launchers in `plugins/core/` (the release step); Prompt Templates for Roadmap work and prompt-runner driving tickets (P3, per [Re-scoping P3 and P5 to the Roadmap](tickets/061-re-scoping-p3-and-p5-to-the-roadmap.md)); Frontends `at-map`/`at-ticket`.

**In between** ([Listing and linting by name](tickets/078-listing-and-linting-by-name.md), T-0050 before T-0035): `at-task list` hides finished entries unless `--all`; `at-task lint` and `at-template lint` take what to lint by name.

**In between** ([Pinning what a ref was read at](tickets/083-pinning-what-a-ref-was-read-at.md), T-0051–T-0054 after T-0037, before T-0038): `reviews` refs and refs to a draft Document carry a Pin of the revision their writer read; writes, `lint` and `review submit` check it; `group update` raises the revisions of the Tasks it re-renders; `finish` approves only the draft Findings of the current round.

**Deferred from the P2 review** ([P2 review](reviews/phase-2-review.md), findings 17, 18, 21), each done by the Task that makes it true: "Snapshot" and "effective schema" in `CONTEXT.md` (deliverable 1); the `roadmap` Tool with `at-roadmap` in the Tools table of `architecture/README.md` (deliverable 5); the `plugins/core/` and `plugins/framework/` lines of its layout in line with what P2b builds (deliverable 11).

## Deliverables

1. **A neutral store and shared helpers** (058 items 1, 9, detailed in [Detailing the neutral store](tickets/077-detailing-the-neutral-store.md)): a `StorePolicy` per Tool (its own fields, when a Document is frozen, extra `lint` rules), the Task state order in `task`, `GraphStyles` classes per Tool; the revision check, `author()`, the request helpers and "prefix of an ID or Handle" in `common`. A pure refactor.
2. **Readiness in `common`** (058 item 2, detailed in [Detailing Readiness in common](tickets/079-detailing-readiness-in-common.md)): a generic computation of ready and blocked over blocking edges, with a per-type set of closing statuses; `task` uses it and keeps its own rules on top. A pure refactor.
3. **Run and Lease in `common`** (058 item 3, detailed in [Detailing Run and Lease in common](tickets/081-detailing-run-and-lease-in-common.md)): claim with a Run, `lease-until`, expiry, `release`, attempts and `recover`, fields and statuses per type, with an option to renew the Lease on a logged step that `at-task` does not use. A pure refactor for `task`.
4. **References across stores** (058 items 4–8, detailed in [Detailing references across stores](tickets/082-detailing-references-across-stores.md)): `x-owner: <Executable>` in each type's schema; a batch leaf operation `resolve` in `at-doc` and `at-task`; a `References` port calling it once per owner; the Stub Owner `at-prompt-runner` (`tools/prompt-runner/`, only `resolve`) owning `run`; refs written as `{id, rel, handle}`, `reindex` filling `handle` into the index only; `lint` across stores. ADR "One Handle namespace; refs resolved across stores through the owning Tool", and ADR 0006 superseded by a copy that lets a leaf operation be called again within a chain.
5. **The roadmap store** (059 items 1–9): the Tool `roadmap` with the Executable `at-roadmap`; Document Types `roadmap` (`MAP-`) and `ticket` (`TICKET-`), `x-owner: at-roadmap`, under `roadmap/<type>/`, index `roadmap`; each ticket `part-of` one Map, first in `refs`; blocking as `depends-on` refs with cycles refused; its `StorePolicy`; `create`, `list`, `show` (with the generated Decisions so far and ruled-out lines), `update`, `ticket create`, `ticket update`, `ticket show`, `resolve`, `lint`, `reindex`. ADR "Deciding is kept apart from implementing".
6. **Claiming** (059 items 10, 11, 13, 14): `frontier`, `next --claim`, `claim`, `resolve` (the ticket's Resolution), `log` (on tickets and Maps, renewing the Lease), `release`, `recover`; the stops 14, 10 and 11; one claimed ticket per Run, `research` excepted; Lease lengths per kind from the config.
7. **Scope** (059 items 6, 8, 12): `rule-out`, `ticket withdraw`, `reach` (human only), `graph` with the roadmap's own classes.
8. **Import** (076 items 10, 11): `at-roadmap import`, reading wayfinder's local-markdown format, atomic in validation, with the `part-of` refs, links rewritten, "Amended by" notes kept and turned into `amends` refs, dated map notes turned into History entries.
9. **The Research Note** (076 item 6): the Document Type `research-note` (`NOTE-`) with schema and body skeleton; the `research` skill writes one through `at-doc`.
10. **Adapted skills** (076 items 4, 5, 7): `domain-modeling` (ADR writes through `at-doc`); `grilling` (first part: Workspace-only, rounds recorded with `at-roadmap log`); `setup-matt-pocock-skills` with `issue-tracker-agent-tools.md` replacing the GitHub, GitLab and local trackers and the triage labels; `wayfinder` (research and prototype tickets without git); `prototype` (step 6 only). Each with its `ADAPTATIONS.md` entry and regenerated patch; calls fully qualified.
11. **Test chart** (076 item 8): one wayfinder session in a scratch Workspace charts a small Roadmap and works one ticket of each kind through it; a report of what did not fit in `reviews/`.
12. **Migration** (076 items 9–13): this repository's map and tickets imported into `roadmap/`; behind the gate of item 12 the old files deleted, active links updated, the tracker conventions in `architecture/CLAUDE.md` and CLAUDE.md switched to `at-roadmap` and `agent-tools-core:wayfinder`; a new Destination.

## Done when

1. `task` and `doc` pass their tests on the neutral store, the Readiness and the Lease of `common`; their behaviour is unchanged; `DocumentStore`, `FieldKind` and `GraphStyles` name no Tool's types or states.
2. Every Tool resolves refs across stores through `References` and the owners' `resolve`; `at-doc lint` reports a ref to a missing Task; a ref to a Run lints as an info; existing Handle refs still lint clean. A Review Report whose `reviews` Pin is stale is refused by `review submit` (exit 4), and `lint` warns about a stale Pin of an open Document.
3. `at-roadmap` exists, passes the startup contract checks, and its commands behave as 059 decides, including the `part-of` rule, the refused cycles, the stops, the refusals and the Lease renewal.
4. `at-roadmap import` imports wayfinder Markdown atomically.
5. `at-doc` creates, lints and submits a Research Note with a ref to a ticket.
6. The adapted skills pass `scripts/skills/check.sh`, and the test chart's report is filed.
7. This repository's Roadmap lives in `roadmap/` and `at-roadmap lint` is clean; no active file links to `architecture/roadmap/map.md` or `architecture/roadmap/tickets/`; this repository's sessions run `agent-tools-core:wayfinder`.
8. The two new ADRs and the successor of ADR 0006 are approved in `docs/adr/`.
9. `mvn verify` is green; README's Tools table lists the `roadmap` Tool, and its `plugins/` lines match what exists; `CONTEXT.md` has "Snapshot" and "effective schema".

Reviewed as [Reviewing a phase](tickets/070-reviewing-a-phase.md) decides: a reviewer Task checks these items into `reviews/phase-2b-review.md`, the human decides each finding, and a closing Task records the outcome here.
