---
id: TICKET-01MB0FH7VM6EB3MPNC6B63A30R
handle: TICKET-0175
type: ticket
title: Do research and errand tickets become Tasks?
status: open
revision: 1
created: 2026-12-29T08:44:08.953744028Z
updated: 2026-12-29T08:44:08.953744028Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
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

## History

- 2026-12-29T08:44:08.898728602Z r1 agent:meta ticket create content — created
