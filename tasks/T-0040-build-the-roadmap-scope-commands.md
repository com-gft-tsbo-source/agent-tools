---
id: T-01M841PMFE9RQQ4ZJK85CRF10F
handle: T-0040
type: task
title: Build the roadmap scope commands
status: done
revision: 5
created: 2026-11-23T11:12:17.916947600Z
updated: 2026-11-26T10:30:55.858558800Z
author: agent:meta
refs:
  - id: T-01M841PJCEJ3XCDXRZE9V0H7DG
    rel: depends-on
    handle: T-0039
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: detail-scope
    glob: architecture/roadmap/tickets/098-detailing-the-roadmap-scope-commands.md
  - name: detail-claiming
    glob: architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md
  - name: detail-store
    glob: architecture/roadmap/tickets/084-detailing-the-roadmap-store.md
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: task-graph
    glob: architecture/roadmap/tickets/051-the-task-graph.md
  - name: doc-graph
    glob: architecture/roadmap/tickets/052-the-document-graph.md
  - name: detail
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: tools/roadmap/src/main/java/com/gft/tsbo/agenttools/roadmap/adapter/cli/RoadmapModule.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/operation/InvocationContext.java
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Add the scoping commands to `at-roadmap` (`tools/roadmap/`), as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 6, 8, 12 and 14 decide (input `decision`) and [Detailing the roadmap scope commands](architecture/roadmap/tickets/098-detailing-the-roadmap-scope-commands.md) details (input `detail-scope`; the item numbers below are its own). The store, its `StorePolicy` and schemas exist since T-0038 ([Detailing the roadmap store](architecture/roadmap/tickets/084-detailing-the-roadmap-store.md), input `detail-store`), the claiming commands since T-0039 ([Detailing the roadmap claiming commands](architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md), input `detail-claiming`). Change code, not schemas (084 item 15).

## Scope

1. **What exists already**: `show` generates the ruled-out lines (`gist`, else `reason`) and leaves withdrawn tickets out (`usecase.Maps`); `RoadmapPolicy` freezes `resolved`, `out-of-scope` and `withdrawn` tickets and a `reached` Map and lints `reason`; `Claims` closes a blocker on those end states and on a reached Map; `list` hides `withdrawn` without `--all`. Build on these, do not duplicate them. Use `common`'s `Lease`, `History.append`, `DocumentStore.update` and `common.domain.graph` (`Graph`, `Mermaid`, `GraphStyles`); copy nothing from `task` or `doc`. If a piece is missing, ask with `at-task blocker add`.
2. **The Agent check** (item 2): a small helper on `common`'s `InvocationContext` telling whether the author is an Agent (`agent:` prefix), with a unit test in `common`. `reach` by an Agent is exit 5 `rejected` ("reaching a Destination is a human decision"). `at-doc approve` stays unchanged.
3. **`reach <MAP> --revision n`** (item 3): on an `active` Map; already `reached` is exit 5; a Map with a `claimed` ticket is exit 5 naming the tickets. Open tickets are allowed and returned as `left-open: [handles]` beside the `Written` response. History line in the Map: `[active → reached] reached`. Afterwards the Map is frozen and closes the blockers of the tickets depending on it.
4. **`rule-out <TICKET> --revision n --reason <text> [--run R]`** (item 4): on an `open` ticket, or a `claimed` one through `Lease.checkRelease` (exit 5 not claimed, exit 4 another Run) and `Lease.end`; any other status exit 5; a blank `--reason` exit 2. Sets `reason` and the status `out-of-scope`; frozen afterwards. No `--gist`. History line `[open → out-of-scope] ruled out: <reason>` or `[claimed → out-of-scope] …`.
5. **`ticket withdraw <TICKET> --revision n --reason <text>`** (item 5): on an `open` ticket only, else exit 5 naming the status; a blank `--reason` exit 2. Sets `reason` and the status `withdrawn`; frozen afterwards. History line `[open → withdrawn] withdrawn: <reason>`.
6. **History** (item 6): the lines of `rule-out` and `ticket withdraw` go into the ticket only, with the author, the `rN` marker and, for `rule-out`, the Run; `reach` writes into the Map's History.
7. **`graph [<MAP>] [--all]`** (items 7, 8): without a Map every `active` Map, with a Map that Map alone; `--all` adds `reached` Maps and `withdrawn` tickets. No `--filter`, no `--type`. Response `{mermaid}` with `x-cli-text: mermaid` and `x-cli-fence: mermaid`, as `at-doc graph`. Each Map is a subgraph labelled with Handle and title, holding the Map as a hexagon node (class `reached` when reached, none while active) and its tickets as boxes with their status class, plus `frontier` when takeable (as `Claims` computes it). `depends-on` edges with the shared `depends-on` class, to tickets and Map nodes; `amends` and `supersedes` as dotted edges labelled with the rel; no `part-of` edges. A target outside the drawn scope is a `stub` node, also `missing` when it does not exist, as `DocumentGraph` does. `RoadmapModule.graphClasses()` returns exactly `open`, `frontier`, `claimed`, `resolved`, `out-of-scope`, `withdrawn`, `reached`.
8. **Responses** (item 9): `rule-out` and `ticket withdraw` return `Written`; `reach` returns `Written` plus `left-open`, its `--format md` adding "Left open: …" when not empty; `graph` returns `{mermaid}`.
9. **Agent Commands** (item 1): none of the four carries `x-agent`; Agents may still call every command but `reach`.

## Tests

Test-first (item 10), through `CliHarness` in a scratch Workspace on the model of `RoadmapFixture`, never the repo's own `roadmap/`, `docs/` or `tasks/`:

- `rule-out`: from `open`; from `claimed` with its Run; another Run exit 4; a blank reason exit 2; a frozen ticket exit 5; a stale revision exit 4; `show` listing the line under Out of scope; `frontier` closing the blocker without listing it in `blocked-by`.
- `ticket withdraw`: from `open`; a claimed ticket exit 5; a blank reason exit 2; in neither section of `show`; hidden by `list` without `--all`; closing its dependents' blocker.
- `reach`: an `agent:` author exit 5 (the fixture sets `agent:meta`; override the author for the human cases); `left-open` naming the open tickets; a claimed ticket exit 5; an already reached Map exit 5; the Map frozen afterwards (`update` and `log` exit 5); a ticket depending on the Map becoming takeable.
- `graph`: all active Maps and one Map; `--all` with reached Maps and withdrawn tickets; each status class and `frontier`; a `depends-on` edge to a Map node; an `amends` edge; a stub outside the scope and `missing`; a style override through `common.graph.styles.<class>`.
- The `InvocationContext` helper in a unit test in `common`; the startup contract check; `--format md` of every new command.

The tests of T-0038 and T-0039 stay green.

The human runs 'Detail T-0040' before 'Work on T-0040' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15); this description is its outcome.

## History

- 2026-11-23T11:12:17.899103000Z agent:meta — created
- 2026-11-26T10:01:29.143682100Z r2 agent:meta — updated description, inputs, outputs
- 2026-11-26T10:05:47.799699000Z r3 agent:coder [open → in-progress] — started
- 2026-11-26T10:13:26.934430400Z agent:coder — Built usecase.Scoping (rule-out, ticket withdraw, reach refusing an Agent through InvocationContext.actsAsAgent) and usecase.RoadmapGraph (graph with the seven classes), the contract operations and graphClasses(); ScopeCliTest (18 tests) and the InvocationContext unit test green, mvn verify green, --format md checked in a scratch Workspace.
- 2026-11-26T10:13:36.144314600Z r4 agent:coder [in-progress → in-review] — finished: at-roadmap scopes Roadmaps: rule-out (open or claimed of its Run) and ticket withdraw (open) with a reason, reach refusing an Agent through InvocationContext.actsAsAgent and a Map with a claimed ticket, returning left-open, and graph with Map subgraphs and the seven roadmap classes; reviewer: Claims.Graph made package-private for RoadmapGraph's frontier class, stubs drawn outside any subgraph, amends/supersedes edges styled only when an installed Tool defines that class (at-doc's supersedes), ScopeCliTest has 16 tests (the log said 18).; waiting for review
- 2026-11-26T10:30:55.855728000Z r5 human:tsbo [in-review → done] — approved in REVIEW-0051
