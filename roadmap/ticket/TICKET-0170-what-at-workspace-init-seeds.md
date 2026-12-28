---
id: TICKET-01MAZ8V3KQY7M03RZM96ZR2EZV
handle: TICKET-0170
type: ticket
title: What at-workspace init seeds
status: resolved
revision: 3
created: 2026-12-28T21:27:57.821045405Z
updated: 2026-12-28T21:28:01.745758146Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
    rel: amends
    handle: TICKET-0061
  - id: TICKET-01M8EGSPY9QF98G6EVNN0PNS07
    rel: amends
    handle: TICKET-0040
  - id: ADR-01M86SNBT4XJ4ANC7AAGX6F0YT
    rel: derives-from
    handle: ADR-0008
kind: grilling
gist: '`at-workspace init` per kind: no `analysis` Group for `creation`, no `target-adr`
  ticket for `documentation`; `--target-architecture` (default `to-be-proposed`) picks
  the ticket''s kind; the Detail Task uses `work-on-task` until P9; a context for
  a named Workspace lets `init` call Tools in the Workspace it creates.'
resolved: 2026-12-28T21:28:01.737010661Z
---
# What at-workspace init seeds

## Question

Raised in the Preflight of T-0130 (2026-12-28). [Re-scoping P3 and P5 to the Roadmap](TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) item 9 has `init` seed an `analysis` Group "none for `creation`", while [Detailing P6](TICKET-0156-detailing-p6.md) item 6 names it for every kind. It chooses the tickets "by the Brief's `kinds` and `target-architecture`" without saying how, and `init` knows only `--kind`, although a `brief` requires `target-architecture`. It names the template `meta/detail-group`, which comes in P9 and without which `at-task create` refuses the Task. And a called Tool gets the Workspace its caller was started in ([In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md) item 4), which `init` has only just created. What does `init` seed for each kind, and how does it call the other Tools?

## Resolution

Decided with the human on 2026-12-28 in the Preflight of T-0130; built in T-0130. Amends [Re-scoping P3 and P5 to the Roadmap](TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) (item 9) and [In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md) (item 4).

1. **The `analysis` Group**: `migration` and `documentation` get the Group `analysis` with its one Detail Task; `creation` gets neither, since there is no source to analyse. Item 6 of [Detailing P6](TICKET-0156-detailing-p6.md) is read so.
2. **The tickets**: `migration` and `creation` get a `target-adr` ticket (template `author/target-adr`) and a `transformation-plan` ticket (template `meta/transformation-plan`) blocked by it. `documentation` gets only the `transformation-plan` ticket: it has no target architecture to decide.
3. **`--target-architecture given|to-be-proposed`**: an optional flag of `init`, default `to-be-proposed`, written into the Brief. With `given` the `target-adr` ticket is an `errand` with driver `agent`, with `to-be-proposed` a `grilling` ticket. For `documentation` the Brief gets `given`, and the flag is refused (exit 2). The `transformation-plan` ticket is always `grilling`.
4. **The Detail Task's template**: until P9 it is `work-on-task` with the role `meta`, its description saying how the Group's Tasks are derived with the human. P9 brings `meta/detail-group` and switches `init` to it.
5. **Calls into a new Workspace**: `InvocationContext` gets a method that returns a context for a named Workspace; the calls made through it run in that Workspace, with its configuration. Everything else of a call stays. Only `init` uses it. The consequence in [ADR 0008](../../docs/adr/ADR-0008-tools-call-each-other-in-process-through.md) that a callee gets the caller's Workspace holds for every other call.

## History

- 2026-12-28T21:27:57.761518917Z r1 agent:coder ticket create content — created
- 2026-12-28T21:27:59.634871769Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-28T21:28:01.740125325Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
