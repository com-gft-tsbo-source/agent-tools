---
id: TICKET-01MAKSQVGSTN5QVAZKFEW2NC8P
handle: TICKET-0161
type: ticket
title: A new glob match created by a Task's own Run
status: resolved
revision: 3
created: 2026-12-24T10:32:23.834118324Z
updated: 2026-12-30T19:27:20.344538897Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: derives-from
    handle: TICKET-0137
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: amends
    handle: TICKET-0137
kind: grilling
gist: a new glob match created by one of the Task's own Runs joins the Preflight Pin
  at `finish`; a vanished match always makes it stale
resolved: 2026-12-30T19:27:20.340206107Z
---
# A new glob match created by a Task's own Run

## Question

A Task's own Run that creates a Document or ticket one of the Task's input globs matches makes its Preflight Pin stale as a new match, so the next start runs the Preflight again, although the Task made the change itself. A Task's own writes and its Preflight Pin (TICKET-0137) and A History for at-doc's Documents (TICKET-0160) exempt only changes of a pinned target. Should a new match whose first History line carries a run of one of the Task's own Runs join the Pin instead (at finish, as advanced does for changes), and what about a vanished match the Task's own Run caused? Raised in the Preflight of T-0124; non-blocking.

## Resolution

Decided with the human on 2026-12-30 in the Detailing of P7 (T-0136, its Clarifications hold the questions); built in P7. Amends [A Task's own writes and its Preflight Pin](TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md).

1. A new match of an input glob whose first History line carries a `run` of one of the Task's own Runs does not make the Preflight Pin stale; it joins the Pin at that Run's `finish`.
2. A new match from anybody else, or without a `run`, counts as before.
3. A vanished match always makes the Pin stale: nothing proves who caused it.

## History

- 2026-12-24T10:32:23.792594122Z r1 agent:coder ticket create content — created
- 2026-12-30T19:27:19.193948814Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-30T19:27:20.340620423Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
