---
id: T-01M8S4B9QFQ1GC0YPSYYN1EGG0
handle: T-0068
type: task
title: Add the ticket kind detail to at-roadmap
status: done
revision: 5
created: 2026-12-01T15:42:35.266817900Z
updated: 2026-12-02T13:21:00.932543800Z
author: agent:meta
refs:
  - id: T-01M8S4B7C7562EG9WSFV48GY6Z
    rel: depends-on
    handle: T-0067
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: detailing-kind
    glob: roadmap/ticket/TICKET-0126-*.md
outputs:
  - path: types/ticket.schema.json
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: docs/agents/issue-tracker.md
rework: 0
attempts: 0
blockers: []
---
Build the kind `detail` of [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) items 4 and 5 in `at-roadmap`, as [Detailing T-0068](roadmap/ticket/TICKET-0126-detailing-t-0068-the-kind-detail.md) pins it down. T-0076 migrates the Detailing tickets to this kind and relies on the schema, the contract and the lint rules.

**The kind and its fields**

- `types/ticket.schema.json`: `detail` in the `kind` enum; a field `tasks` (`{type: array, items: {type: string}}`); a rel `details` in `x-rels` with targets `["ticket"]`. Declaring `tasks` makes `tasks ~ T-NNNN` filterable (`FilterExpression` matches any element of a list) and lists it in `--help` without further code.
- `openapi.yaml`: `NewTicket.kind` gets `detail` and `NewTicket` an array `tasks`, which the CLI derives as a repeatable `--tasks`. `TicketChanges` gets `tasks` but not `detail` in its `kind` enum (exit 2).
- `TicketKind.DERIVED` gets `detail -> human`. `RoadmapModule` gets the default `roadmap.lease-minutes.detail` of 240, as for `grilling`, so a Detail ticket can be claimed.
- `tasks` is required for a Detail ticket and checked wherever it is written: on `ticket create` and on `ticket update` (changeable until the ticket is resolved: add it to `UNTIL_RESOLVED` in `Tickets`, so the update's History line names it). Each entry is resolved through `store.references().resolve(…)` as `Writes.otherRefs` does (`OwnerReferences` calls `at-task resolve` for `T-`); a missing Task is refused (exit 5), nothing written. Each entry is recorded as the Task's Handle, also when given by Document ID.
- `ticket update` refuses to change a Detail ticket's kind to another one (exit 5); T-0076 settles the migration's kind change.

**Rules** (in `RoadmapPolicy.issues`, so create, update, `import-batch` and `lint` share them; errors, exit 5 on a write)

- A Detail ticket without `tasks`.
- A Detail ticket with `amends`.
- A `details` ref from a ticket that is not of kind `detail`, or to a Detail ticket. `details` is optional and may repeat.
- `lint` additionally resolves `tasks` and reports a Handle that no longer resolves as an error.

**Where Detail tickets show**

- A Detail ticket stays `part-of` its Map. `Maps.show` leaves it out of Decisions so far and adds a section `## Details` (after Decisions so far, through the `before` list of `Sections`; no section when there is none): one sub-list per Task Handle, sorted by Handle; a Detail ticket naming several Tasks appears under each; under each Task one line per ticket, sorted by Handle, with Handle, title (linked) and status. Every Detail ticket `part-of` the Map is listed, whatever its status.
- Out of the frontier: exclude Detail tickets in the loop of `Claims.frontier` (and so from `next`), from the list state `frontier` in `Claims.states` and from the graph's frontier class. Not in `reasons()`/`takeable`, which `claim` shares: a Detail ticket can still be claimed and resolved. Whether an open Detail ticket makes a Task wait is T-0073's.
- `ticket show` of a decision ticket prints `> Detailed by [title](link)` beside `Amended by`, computed on read from the `details` refs that name it, as `Tickets.amends` does; the response gets the key `detailed-by`.
- `at-roadmap graph` leaves Detail tickets and their edges out by default. A flag `--details` brings them in: drawn as a note shape, their `details` edges dotted (add `details` to `DOTTED` in `RoadmapGraph`), never in the frontier class.

**Contract and docs**

- `--help`, the OpenAPI contract texts (`ticket create`, `ticket update`, `ticket show`, `show`, `frontier`, `next`, `graph`, `lint`) and `--format md` say all of this. New and changed operations write the marked History of T-0067; `detail` needs no new operation.
- `docs/agents/issue-tracker.md` and its copy `plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md`: the kind `detail` in the kind list, and that Detail tickets stay out of the frontier. Commit the copy under `plugins/core` through the Bash tool (pre-commit hook, see CLAUDE.md).
- The roadmap section of `tools/CLAUDE.md`: `TicketKind` with `detail`, Detailed by, the lease of `detail`.
- Not in this Task: the Detail step in the root `CLAUDE.md` and the templates (T-0075), the migration (T-0076), `CONTEXT.md` and ADR-0011 (already name the Detail ticket and the kind), the wayfinder import (no `detail` label).

**Tests** (CLI tests through `CliHarness` in the scratch Workspace of `RoadmapFixture`; Tasks are made known through the stand-in `OtherOwnersModule.document("T-0001", …, "task", …)`, as for ADRs today; no crossing test in `tools/task`)

- `ticket create --kind detail`: missing `tasks` (exit 5), an unknown Task (exit 5, nothing written), `amends` refused (exit 5), driver derived as `human`, a Task given by Document ID recorded as its Handle.
- `details` from a non-Detail ticket and to a Detail ticket refused; `ticket update` of `tasks` checked the same way; a kind change of a Detail ticket refused; `detail` refused as the new kind of an update.
- `list --filter 'tasks ~ T-0001'`.
- `show` of the Map: the Details section grouped by Task, a ticket under each of its Tasks, open and resolved Detail tickets listed, none in Decisions so far; `--format md`.
- `frontier` and `next` without Detail tickets, while `claim` and `resolve` of one work (with its lease).
- `ticket show` with Detailed by and the key `detailed-by`.
- `graph` without and with `--details`.
- `lint` with each of the four Detail errors.

## History

- 2026-12-01T15:42:35.223578900Z r1 agent:meta — created
- 2026-12-02T12:59:13.888529700Z r2 agent:meta update content {inputs, outputs, description} — updated
- 2026-12-02T13:05:23.415854900Z r3 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-02T13:07:22.912555500Z agent:coder log lifecycle — Wrote DetailCliTest (create, update, filter, show, frontier, graph, lint) test-first
- 2026-12-02T13:12:05.451462100Z agent:coder log lifecycle — Implemented kind detail: schema, contract, TicketKind, lease, Detail rules in RoadmapPolicy, tasks via Writes.tasks, frontier/state/graph exclusion, Details section, Detailed by, lint; roadmap tests green
- 2026-12-02T13:15:41.562881700Z agent:coder log lifecycle — Docs updated (issue-tracker.md and copy, tools/CLAUDE.md); mvn verify green; md output of create, show, ticket show, frontier, list, graph --details, lint checked in a scratch Workspace with real at-task
- 2026-12-02T13:15:43.895561000Z r4 agent:coder [in-progress → in-review] finish lifecycle — finished: Kind detail in at-roadmap: tasks resolved through at-task, Detail rules on create/update/resolve/lint/import, off frontier/next/list state, Details section per Task, Detailed by, graph --details; review RoadmapPolicy.detailProblems, Tickets.update, Maps.show, the flag shape for Detail nodes and that import-batch does not resolve tasks (only lint does).; waiting for review
- 2026-12-02T13:21:00.931544000Z r5 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0068
