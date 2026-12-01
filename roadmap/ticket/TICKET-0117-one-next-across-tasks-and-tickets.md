---
id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
handle: TICKET-0117
type: ticket
title: One next across Tasks and tickets
status: resolved
revision: 3
created: 2026-12-01T11:52:47.970229300Z
updated: 2026-12-01T12:02:36.795691300Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: amends
    handle: TICKET-0116
kind: grilling
gist: 'One `at-prompt-runner next` (P3) for the loop and the human: first the tickets
  that concern a not-done Task (named by a Blocker, matched by an input glob while
  unresolved, or by the new ref `awaits` set at triage, read only by `next`), then
  a ready Task, then the Map''s frontier, last the Map; it only shows `{kind, handle,
  driver, reason}`, hands out agent-driven tickets and stops with exit 10 on human-driven
  ones and the Map; until P3 the same order by hand.'
resolved: 2026-12-01T12:02:36.785142200Z
---
# One next across Tasks and tickets

## Question

`at-task next` hands out a ready Task without knowing the Roadmap, and `at-roadmap next` a frontier ticket without knowing the Task List ([ADR 0009](../../docs/adr/ADR-0009-deciding-is-kept-apart-from-implementing.md): the human or `prompt-runner` bridges the stores). So an unresolved ticket can concern a Task that `at-task next` hands out, as long as no Blocker names it ([An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md)). The human wants one `next` that hands out a ready Task, or the ticket or the Map that has to be finished first. Where does it live, how does it know that a ticket concerns a Task without a blocking edge across the stores, in which order does it hand out tickets, Tasks and the Map, and what does handing out a ticket for a human mean?

## Resolution

Grilled with the human on 2026-12-01; the rounds are in the History. This ticket amends [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) item 8 (it decides the mechanism of the per-Task wait). No new term. The successor of [ADR 0009](../../docs/adr/ADR-0009-deciding-is-kept-apart-from-implementing.md) that TICKET-0116 calls for covers this ticket too.

1. **Where and for whom**: `at-prompt-runner next`, built in P3, since ADR 0009 names `prompt-runner` as the bridge between the stores and the Orchestrator's loop of P5 builds on it. The loop and the human use it alike, one order, no modes.
2. **What concerns a Task**: a ticket concerns a not-done Task when an open Blocker of the Task names it, when an input glob of the Task matches it while it is unresolved, or when the Task has a new ref `awaits` to it. `awaits` is set at the human's triage (phase 2 of TICKET-0116 item 8) and is that item's per-Task wait. Only `next` reads these three; `at-task` treats `awaits` as no dependency and only checks that its target exists, so no blocking edge crosses the stores. No deadlock can arise while no ticket waits on a Task, which the Roadmap ensures (`depends-on` targets only tickets and Maps).
3. **Order**: (1) the tickets that concern a not-done Task, in frontier order, a concerning ticket's own blockers first; (2) a ready Task (`at-task next`); (3) after the Task List, the rest of the Map's frontier; (4) last the Map itself, when the Task List is empty and its frontier is exhausted. Tickets that concern no Task (future features, independent questions) never hold up the Task List.
4. **Handing out**: `next` only shows, it neither claims nor starts. It returns one entry `{kind: task|ticket|map, handle, driver, reason}`, e.g. reason "awaited by T-0049"; the owning Tool takes it (`at-task start`, `at-roadmap claim`). An agent-driven ticket (`research`, an `errand` with `driver agent`) is handed out; a human-driven one (`grilling`, `prototype`, an `errand` with `driver human`) stops. The Map always stops, naming the three ways on: graduating fog into tickets, deriving the next phase ("Detail P<N>" as a Task), or `reach`. `at-roadmap next` stays as it is; only the combined `next` heeds `driver`.
5. **Exit codes**: 0 a Task or an agent-driven ticket; 10 the human is needed (a ticket, the Map, Blockers), listing everything that waits on the human; 14 busy, something runs and the rest waits on it; 11 done, the Task List is empty and the Map is reached.
6. **Until P3**: the human walks the same order by hand, as written into `CLAUDE.md`, with the Blockers and the input globs as the only sources, since `awaits` comes with P3.
7. **Around it**: [Re-scoping P3 and P5 to the Roadmap](TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) is blocked by this ticket and takes its answer to "how prompt-runner drives tickets next to Tasks" as settled. ADR 0009's rejected shared `next` ("would hand a grilling ticket to an Agent") goes into the successor as a Considered Option: `driver` answers it.

Parked: about 50 done Tasks still glob the pre-migration path `architecture/roadmap/tickets/NNN-*.md`.

## History

- 2026-12-01T11:52:47.904738600Z r1 agent:meta — created
- 2026-12-01T11:55:41.599411500Z agent:meta — Round 1: Q1 Callers - the Orchestrator's loop and the human, one order, no modes; Q2 Handing out a ticket - agent-driven tickets are handed out, human-driven ones stop with exit 10 naming the ticket; Q3 Which tickets go first - only tickets concerning a not-done Task (named by a Blocker, an input or a ref), all others after the Task List via the Map's frontier; Q4 The Map - last result when the Task List is empty and the frontier is exhausted, always stops naming fog to tickets, Detail Pn or reach
- 2026-12-01T11:59:07.499675900Z agent:meta — Round 2: Q5 Where - at-prompt-runner next, built in P3; Q6 Concerning - an open Blocker naming a ticket, an input glob matching an unresolved ticket, a new ref awaits from Task to ticket set at triage (TICKET-0116 phase 2), read only by next, no blocking edge in at-task; Q7 TICKET-0061 - blocked by TICKET-0117; Q8 Order - frontier order, a concerning ticket's own blockers first, at-roadmap next unchanged; Q9 Interim order in CLAUDE.md - unanswered; Parked: about 50 done Tasks still glob the pre-migration path architecture/roadmap/tickets/NNN-*.md
- 2026-12-01T12:00:51.886584000Z agent:meta — Round 3: Q9 Interim - the same order by hand, written into CLAUDE.md (Blockers and input globs only, awaits comes in P3); Q10 next only shows - {kind, handle, driver, reason}, the owning Tool starts or claims; Q11 Exit codes - 0 Task or agent ticket, 10 human needed (ticket, Map, Blockers) listing all, 14 busy, 11 Task List empty and Map reached; Q12 ADR - one successor of ADR 0009 covering this and TICKET-0116, the old rejection as a Considered Option
- 2026-12-01T12:02:10.712065000Z agent:meta — Closing: shared understanding confirmed by the human; Parked: about 50 done Tasks still glob the pre-migration path architecture/roadmap/tickets/NNN-*.md
- 2026-12-01T12:02:35.942258400Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T12:02:36.790859900Z r3 agent:meta [claimed → resolved] — resolved
