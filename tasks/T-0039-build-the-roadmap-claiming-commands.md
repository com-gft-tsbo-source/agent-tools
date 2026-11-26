---
id: T-01M841PJCEJ3XCDXRZE9V0H7DG
handle: T-0039
type: task
title: Build the roadmap claiming commands
status: done
revision: 7
created: 2026-11-23T11:12:15.774382300Z
updated: 2026-11-26T09:24:58.677046000Z
author: agent:meta
refs:
  - id: T-01M841PGGT8Z59MJFQ5BKDBQ2G
    rel: depends-on
    handle: T-0038
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: detail-claiming
    glob: architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md
  - name: detail-store
    glob: architecture/roadmap/tickets/084-detailing-the-roadmap-store.md
  - name: shared
    glob: architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md
  - name: lease
    glob: architecture/roadmap/tickets/081-detailing-run-and-lease-in-common.md
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: detail
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: tools/roadmap/src/main/java/com/gft/tsbo/agenttools/roadmap/adapter/cli/RoadmapModule.java
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Add the commands that work through a Map to `at-roadmap` (`tools/roadmap/`), as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 7, 10, 11, 13 and 14 decide (input `decision`) and [Detailing the roadmap claiming commands](architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md) details (input `detail-claiming`; the item numbers below are its own). The store, its `StorePolicy`, the schemas and the other commands exist since T-0038 ([Detailing the roadmap store](architecture/roadmap/tickets/084-detailing-the-roadmap-store.md), input `detail-store`; [Shared pieces for the roadmap store](architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md), input `shared`). Change code, not schemas (084 item 15).

## Scope

1. **Built on `common`**: `Lease` with `new Lease.Fields("claimed", "open", "claimed")` for claim, expiry, `checkRelease`, `release`, `end` and `renew` ([Detailing Run and Lease in common](architecture/roadmap/tickets/081-detailing-run-and-lease-in-common.md), input `lease`); a `Readiness` instance for the frontier, beside the one `Blocking` builds for the cycle check; `History.append` with `from` and `to` for the status lines; `DocumentStore.update` for the writes with a revision and `amend` for `log`; `ExitCode` and `StopReason` for the stops. Copy nothing from `task`. If a piece is missing, ask with `at-task blocker add`.
2. **`frontier [<MAP>]`** (items 1, 2): without a Map, the takeable tickets of every `active` Map, Maps in creation order and tickets in creation order within each; with a Map, that Map alone. Takeable: `open`, its Map `active`, every `depends-on` target closed; a ticket is closed once `resolved`, `out-of-scope` or `withdrawn`, a Map once `reached`, a missing target counts as open. Response `{tickets: [{handle, title, kind, driver, map, blocked-by}]}`; `driver` derived for the kinds other than `errand`; `blocked-by` lists only the `resolved` blockers as `{handle, gist}`. `--format md` groups the tickets under one heading per Map. `x-agent`.
3. **Stops** of `frontier` and `next` when nothing is takeable (item 3), in this order: 11 `done` when the given Map is `reached`, or without a Map when no `active` Map is left; 14 `busy` when a ticket in scope is `claimed` or an open ticket in scope is blocked, directly or transitively, by a claimed one (data `{claimed: [handles]}`); 10 `waiting-for-human` otherwise, including open tickets blocked only from outside the Map (data `{blocked: [{handle, open-blockers}]}`).
4. **The Run** (item 4): `--run` is an optional free string on `next --claim`, `claim`, `ticket resolve`, `log` and `release`, recorded in the ticket and its History. When a Run is given, a claim of a non-`research` ticket while the Run holds another claimed non-`research` ticket is refused: 409, exit 4 `conflict`, naming the held ticket. `research` tickets neither count nor are refused.
5. **Lease lengths** (item 5): `RoadmapModule.configDefaults` gives `roadmap.lease-minutes` as a mapping `{grilling: 240, prototype: 240, research: 120, errand: 120}`; a kind can be overridden alone (`AGENT_TOOLS_ROADMAP_LEASE_MINUTES__GRILLING`). A kind missing from the mapping, or a value that is no positive integer, is exit 2.
6. **Expired Leases** (item 6): `frontier`, `next` and `claim` first release expired Leases as `aborted` with `Lease.EXPIRED`. `release --outcome failed` counts an attempt; there is no limit (`Lease.release` with `Long.MAX_VALUE`).
7. **`claim <TICKET> --revision n [--run R]`** (item 9): claims a takeable ticket with the Lease length of its kind; anything else is exit 5 with the reasons (not `open`, blocked and by which tickets, its Map `reached`). **`next [<MAP>] [--claim] [--run R]`**: the first frontier ticket, as `ticket show` returns it, claimed with `--claim`; the stops of 3. No `--driver` filter.
8. **`ticket resolve <TICKET> --revision n --resolution <text> --gist <text> [--ref <rel>=<Handle>]... [--run R]`** (item 7): only on a `claimed` ticket, through `Lease.checkRelease` (exit 5 not claimed, exit 4 another Run). Inserts `## Resolution` before `## History`, sets `gist` and the instant `resolved`, calls `Lease.end`, moves the status to `resolved`; the ticket is frozen afterwards. `--ref` adds to the refs with `RefArgument`'s form and refuses `part-of` and `depends-on` (exit 2); an empty `--resolution` or `--gist` is exit 2. `ticket resolve` sits beside `ticket create`, `update` and `show`; `resolve` stays the batch leaf.
9. **`log <TICKET|MAP> --message <text> [--run R]`** (item 8): on any Document that is not frozen; a frozen ticket or a `reached` Map is exit 5. Writes through `amend`, without a revision bump. On a `claimed` ticket it calls `Lease.renew` with the length of the ticket's kind, an expired Lease included; it does not check the Run.
10. **`release <TICKET> --outcome aborted|failed [--reason <text>] [--run R]`** and **`recover`** (item 11) mirror `at-task`: `Lease.requireOutcome`, `checkRelease`, `release`; `recover` releases every expired Lease and returns `{released: [handles]}`.
11. **History** (item 11): `[open → claimed] claimed`, `[claimed → resolved] resolved`, `[claimed → open] released (<outcome>): <reason>` with the author, the `rN` marker and the Run; a `log` line is the message without a revision marker. A claim or a resolve writes nothing into the Map's History.
12. **Agent Commands** (item 10): only `frontier` carries `x-agent`; `next`, `claim`, `ticket resolve`, `log`, `release` and `recover` stay unmarked.

## Tests

Test-first (item 12), through `CliHarness` in a scratch Workspace on the model of `RoadmapFixture`, never the repo's own `roadmap/`, `docs/` or `tasks/`:

- `frontier`: creation order across two Maps; `blocked-by` with gists; an out-of-scope or withdrawn blocker closing but not listed; a missing target blocking; `--format md`.
- Stops: 11, 14 (a claimed ticket; a ticket blocked transitively by a claimed one), 10 (nothing open; blocked only from outside the Map), each with and without a Map.
- `next` with and without `--claim`; taking a ticket of the second Map while the first Map's tickets are blocked by it.
- `claim`: a ticket off the frontier exit 5 with reasons; a second claim in one Run exit 4; a `research` ticket beside another claim allowed; no check without a Run; an expired Lease released first.
- `ticket resolve`: Resolution before History, the ticket frozen afterwards; `--ref` adding; `part-of` and `depends-on` exit 2; unclaimed exit 5; another Run exit 4; an empty gist exit 2.
- `log`: renewing `lease-until` by the kind's length, an expired Lease too; on a Map; on a frozen ticket exit 5; no revision bump.
- `release` `aborted` and `failed` (an attempt counted); `recover`.
- A per-kind override of `roadmap.lease-minutes` taking effect; a bad value exit 2.
- The startup contract check; `--format md` of every new command.

The tests of T-0038 stay green.

The human runs 'Detail T-0039' before 'Work on T-0039' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15); this description is its outcome.

## History

- 2026-11-23T11:12:15.752056600Z agent:meta — created
- 2026-11-24T14:47:28.340695300Z agent:meta — updated description
- 2026-11-24T14:52:26.478852000Z agent:meta — updated description, inputs
- 2026-11-26T08:38:57.060331600Z r4 agent:meta — updated description, inputs, outputs
- 2026-11-26T09:02:49.252486100Z r5 agent:coder [open → in-progress] — started
- 2026-11-26T09:05:23.056647500Z agent:coder — Human decided: frontier's JSON is grouped per Map, {maps: [{handle, title, tickets: [...]}]} with x-cli-lines: tickets (as at-task list's groups), so --format md groups by Map; deviates from 097 item 2's flat {tickets}.
- 2026-11-26T09:14:05.811595800Z agent:coder — Built usecase.Claims (frontier, next, claim, ticket resolve, log, release, recover) on common's Lease and Readiness, the contract operations, roadmap.lease-minutes in configDefaults; ClaimCliTest (34 tests) green, mvn verify green, --format md checked in a scratch Workspace.
- 2026-11-26T09:14:08.971420300Z r6 agent:coder [in-progress → in-review] — finished: at-roadmap works through Maps: frontier (grouped per Map) and its stops, next, claim with one non-research claim per Run, ticket resolve, log renewing the Lease, release and recover, Lease lengths per kind from roadmap.lease-minutes; reviewer: the grouped frontier JSON (decided with the human, deviates from 097 item 2), frontier md mixing a table with a section per ticket that has resolved blockers, Writes.instant, and the Contract test's x-agent set.; waiting for review
- 2026-11-26T09:24:58.673647900Z r7 human:tsbo [in-review → done] — approved in REVIEW-0050
