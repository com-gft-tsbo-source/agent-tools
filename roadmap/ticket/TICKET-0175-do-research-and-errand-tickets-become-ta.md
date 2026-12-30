---
id: TICKET-01MB0FH7VM6EB3MPNC6B63A30R
handle: TICKET-0175
type: ticket
title: Do research and errand tickets become Tasks?
status: resolved
revision: 3
created: 2026-12-29T08:44:08.953744028Z
updated: 2026-12-30T19:27:27.376379434Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'no: `research` and `errand` tickets stay tickets, `prototype` is not split,
  no ticket waits on a Task; `run --ticket` runs the agent-driven ones headless already'
resolved: 2026-12-30T19:27:27.369771618Z
---
# Do research and errand tickets become Tasks?

## Question

Charted from I3 of the Impact handling proposal in T-0133; to be decided in Detail P7, since the answer shapes the Orchestrator's loop. Input, not truth: the proposal's [I3](../../architecture/impact-handling/I3-decision-and-work-model.md).

Today a ticket has one of the kinds `research`, `prototype`, `grilling`, `errand` and `detail`, and no blocking edge points from a ticket to a Task ([ADR 0011](../../docs/adr/ADR-0011-deciding-is-kept-apart-from-implementing.md), which rejected such edges because a deadlock through a Blocker would go unseen). `at-prompt-runner run --ticket` and `next`, built in P6, follow these kinds ([One next across Tasks and tickets](TICKET-0117-one-next-across-tasks-and-tickets.md)). The proposal makes executable work a Task whatever its purpose, and leaves tickets the decisions. Decide:

1. Does the current model stay, unchanged or with a smaller change, or do `research` and `errand` tickets become Tasks? What does the change buy that `run --ticket` does not give already?
2. Does `prototype` split into a Task that builds it and a ticket that evaluates it? `detail` tickets stay as they are unless a reason is found.
3. How is a Task done by a human represented, completed and checked, without a Run it never had?
4. May a ticket then wait on a Task? If so: a successor to ADR 0011, and a cycle check over the effective waits of both stores (`depends-on`, `awaits`, input globs, Blockers naming a ticket) that also holds for concurrent writes.
5. What does the answer change in `at-prompt-runner next`, in P7's loop, in reaching a Map and in the wayfinder skill, and how do open and resolved tickets migrate?

## Resolution

Decided with the human on 2026-12-30 in the Detailing of P7 (T-0136, its Clarifications hold the questions).

1. **The model stays as it is**: `research` and `errand` tickets do not become Tasks. `at-prompt-runner run --ticket` runs the agent-driven ones headless already; the change would buy little and cost a migration and a cycle check over the waits of both stores.
2. `prototype` is not split, and `detail` tickets stay.
3. Human work is an `errand` with `driver human`; there is no Task without a Run for it.
4. No ticket waits on a Task, so [ADR 0013](../../docs/adr/ADR-0013-deciding-is-kept-apart-from-implementing.md) keeps its principle and needs no successor.
5. Nothing changes in `at-prompt-runner next`, in reaching a Map, in the wayfinder skill or in existing tickets; P7's loop runs agent-driven tickets as `run --ticket` does.

## History

- 2026-12-29T08:44:08.898728602Z r1 agent:meta ticket create content — created
- 2026-12-30T19:27:26.260247524Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-30T19:27:27.370398268Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
