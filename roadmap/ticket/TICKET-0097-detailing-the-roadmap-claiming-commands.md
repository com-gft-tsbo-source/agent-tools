---
id: TICKET-01M8EGSPYG9EP6DK7V1NKADANG
handle: TICKET-0097
type: ticket
title: Detailing the roadmap claiming commands
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: depends-on
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYGAY6QBFDCQKJH5CFV
    rel: depends-on
    handle: TICKET-0081
  - id: TICKET-01M8EGSPYGVX95VFV2PJJF58TP
    rel: depends-on
    handle: TICKET-0084
  - id: TICKET-01M8EGSPYGHDJZVDS35EZ039E8
    rel: depends-on
    handle: TICKET-0093
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: amends
    handle: TICKET-0059
  - id: TICKET-01M8EGSPYGVX95VFV2PJJF58TP
    rel: amends
    handle: TICKET-0084
kind: grilling
gist: 'T-0039: without a Map, `frontier` and `next` span all active Maps in creation
  order; resolved, out-of-scope and withdrawn tickets and reached Maps close a blocker;
  stops 11, 14, 10, blocked from outside the Map stopping as 10; `--run` optional,
  one non-research claim per Run checked when given; `roadmap.lease-minutes` keyed
  by kind; expired Leases released first, attempts without a limit; `ticket resolve`
  and `release` only on a claimed ticket; `log` renews without a revision bump; only
  `frontier` is an Agent Command.'
resolved: 2026-11-27T12:48:31.627411800Z
---
# Detailing the roadmap claiming commands

## Question

Detailing T-0039, which adds the commands that work through a Map to `at-roadmap`, as [The roadmap contract](TICKET-0059-the-roadmap-contract.md) items 7, 10, 11, 13 and 14 decide. `common` offers `Lease` (`claim`, `expired`, `checkRelease`, `release`, `end`, `renew`) and `Readiness` (`open`, `ready`, `closesCycle`), but no frontier; `at-task` takes the Run as a free, optional string and knows no "one claimed Task per Run". 059 states the stops for "the Map" although a Workspace may hold several active Maps chained through their tickets, leaves open which end states close a blocker and where a ticket blocked from outside its Map stops, names `roadmap.lease-minutes` "with overrides per kind" without a key shape, and stars five writing commands as Agent Commands where [Detailing the roadmap store](TICKET-0084-detailing-the-roadmap-store.md) item 14 marks writes only when a Prompt Template needs them. The ticket body skeleton has no `## Resolution`. Open: those points, what `ticket resolve`, `claim`, `next`, `log`, `release` and `recover` take and refuse, expired Leases and attempts, the History lines, the tests and the outputs.

## Resolution

Grilled with the human on 2026-11-26. Amends [The roadmap contract](TICKET-0059-the-roadmap-contract.md) (item 10: without a Map the frontier spans all active Maps; item 11: the stops across Maps, a ticket blocked from outside its Map stops as `waiting-for-human`; item 13: `roadmap.lease-minutes` is a mapping keyed by kind) and [Detailing the roadmap store](TICKET-0084-detailing-the-roadmap-store.md) (item 14: of the new commands only `frontier` is an Agent Command). No new term, no ADR.

1. **Which Maps**: `frontier [<MAP>]` and `next [<MAP>]`. Without a Map they span every `active` Map: Maps in creation order, tickets in creation order within each, each entry naming its `map`; `next` takes the first entry. A ticket blocked by another active Map or by an open ticket in one is simply not takeable, so a dependent Map is skipped only as far as its blocked tickets go, and `next` steps through all open Maps. There is no Map-level dependency (047 item 12). Choosing the first Map and skipping a whole Map that depends on another active one was rejected: it hides the dependent Map's other takeable tickets and stops on `busy` while a later Map has work. With a Map they look at that Map alone.
2. **Closed blockers**: a ticket closes a blocker once `resolved`, `out-of-scope` or `withdrawn`, a Map once `reached`; a missing target counts as open, as in `common`'s `Readiness`. A ticket is takeable when it is `open`, its Map is `active` and all its `depends-on` targets are closed. The frontier's `blocked-by` lists only the `resolved` blockers with `{handle, gist}`; a ruled-out or withdrawn blocker closes but contributed no decision. The response is `{tickets: [{handle, title, kind, driver, map, blocked-by}]}`, `driver` derived for the kinds other than `errand` (084 item 7); `--format md` groups the tickets under one heading per Map.
3. **Stops** when nothing is takeable, in this order: 11 `done` when the given Map is `reached`, or without a Map when no `active` Map is left; 14 `busy` when a ticket in scope is `claimed` or an open ticket in scope is blocked, directly or transitively, by a claimed ticket (data `{claimed: [handles]}`); 10 `waiting-for-human` otherwise, which covers "nothing open" and open tickets blocked only by open work outside the Map (data `{blocked: [{handle, open-blockers}]}`): the human decides which Map to work, or turns fog into tickets, or reaches the Map. `next --claim` stops the same way.
4. **The Run**: `--run <Run>` is an optional free string on `next --claim`, `claim`, `ticket resolve`, `log` and `release`, as in `at-task`. The refusal of a second claim (409, exit 4 `conflict`, naming the ticket the Run holds) applies only when a Run is given; the wayfinder skill in Claude Code runs without one. `research` tickets neither count nor are refused: a Run holds any number of `research` tickets and at most one other. A required `--run` was rejected.
5. **Lease lengths**: `roadmap.lease-minutes` is a mapping keyed by kind, `configDefaults` `{grilling: 240, prototype: 240, research: 120, errand: 120}`; a single kind is overridden alone (`AGENT_TOOLS_ROADMAP_LEASE_MINUTES__GRILLING`). A kind missing from the mapping or a value that is no positive integer is exit 2. A scalar default with a separate per-kind key was rejected.
6. **Expired Leases and attempts**: `frontier`, `next` and `claim` first release expired Leases (`aborted`, `Lease.EXPIRED`), as `at-task` does. `release --outcome failed` counts an attempt; there is no limit, since the roadmap has no Blockers to raise (`Lease.release` with `Long.MAX_VALUE`).
7. **`ticket resolve <TICKET> --revision n --resolution <text> --gist <text> [--ref <rel>=<Handle>]... [--run R]`**: only on a `claimed` ticket, through `Lease.checkRelease` (exit 5 when not claimed, exit 4 when another Run holds it); a human resolves by claiming first. It inserts `## Resolution` before `## History`, sets `gist` and the instant `resolved`, ends the Lease with `Lease.end` and moves the status to `resolved`, after which the ticket is frozen. `--ref` adds to the refs and refuses `part-of` and `depends-on` (exit 2), as `ticket create`; an empty `--resolution` or `--gist` is exit 2. Resolving an open, unclaimed ticket directly was rejected.
8. **`log <TICKET|MAP> --message <text> [--run R]`**: on every Document that is not frozen; a frozen ticket or a `reached` Map is refused with exit 5. It writes through `DocumentStore.amend`, without a revision bump, as `at-task log`, although it renews `lease-until`, so a grilling session logging each round keeps the `--revision` it read. On a `claimed` ticket it calls `Lease.renew` with the length of the ticket's kind, an expired Lease included ([Detailing Run and Lease in common](TICKET-0081-detailing-run-and-lease-in-common.md) item 6); it does not check the Run.
9. **`claim <TICKET> --revision n [--run R]`** claims only a takeable ticket, else exit 5 with the reasons (not `open`, blocked and by which tickets, its Map `reached`). **`next [<MAP>] [--claim] [--run R]`** returns the first frontier ticket as `ticket show` does. There is no `--driver` filter; it comes with an AFK Agent in P3 if one needs it.
10. **Agent Commands**: of the new commands only `frontier` carries `x-agent`; `next`, `claim`, `ticket resolve`, `log`, `release` and `recover` stay unmarked until a Prompt Template needs them (084 item 14). The wayfinder skill may call every command.
11. **`release` and `recover`** mirror `at-task`: `release <TICKET> --outcome aborted|failed [--reason <text>] [--run R]` through `Lease.requireOutcome`, `checkRelease` and `release`; `recover` releases every expired Lease and returns `{released: [handles]}`. History lines carry the status change: `[open → claimed] claimed`, `[claimed → resolved] resolved`, `[claimed → open] released (<outcome>): <reason>`; a `log` line is the message without a revision marker. A claim or a resolve writes nothing into the Map's History.
12. **Tests**, through `CliHarness` in a scratch Workspace: `frontier` (creation order across two Maps, `blocked-by` with gists, an out-of-scope or withdrawn blocker closing but not listed, a missing target blocking, `--format md`); the stops 11, 14 (a claimed ticket, a ticket blocked transitively by a claimed one), 10 (nothing open, blocked from outside the Map), each with and without a Map; `next` with and without `--claim`, and taking a ticket of the second Map while the first is blocked by it; `claim` (off the frontier exit 5 with reasons, a second claim in one Run exit 4, a `research` ticket beside another claim allowed, no check without a Run, an expired Lease released first); `ticket resolve` (Resolution before History, frozen afterwards, `--ref` adding, `part-of` and `depends-on` exit 2, unclaimed exit 5, another Run exit 4, an empty gist exit 2); `log` (renewing `lease-until` by the kind's length, an expired Lease too, on a Map, frozen exit 5, no revision bump); `release` `aborted` and `failed` (an attempt counted); `recover`; a per-kind override of `roadmap.lease-minutes` taking effect and a bad value exit 2; the startup contract check; `--format md` of every new command.
13. **Outputs of T-0039**: `tools/roadmap/src/main/resources/openapi.yaml` (the new operations); `RoadmapModule.java` (`configDefaults` with `roadmap.lease-minutes`); `tools/CLAUDE.md` ("The Tools so far": `at-roadmap`'s claiming commands, `log` renewing the Lease). Its inputs add 081, 084, 093 and this ticket.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/097-detailing-the-roadmap-claiming-commands.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.627411800Z r1 agent:author — imported
