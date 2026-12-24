---
id: TICKET-01MAKSQVGSTN5QVAZKFEW2NC8P
handle: TICKET-0161
type: ticket
title: A new glob match created by a Task's own Run
status: open
revision: 1
created: 2026-12-24T10:32:23.834118324Z
updated: 2026-12-24T10:32:23.834118324Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: derives-from
    handle: TICKET-0137
kind: grilling
---
# A new glob match created by a Task's own Run

## Question

A Task's own Run that creates a Document or ticket one of the Task's input globs matches makes its Preflight Pin stale as a new match, so the next start runs the Preflight again, although the Task made the change itself. A Task's own writes and its Preflight Pin (TICKET-0137) and A History for at-doc's Documents (TICKET-0160) exempt only changes of a pinned target. Should a new match whose first History line carries a run of one of the Task's own Runs join the Pin instead (at finish, as advanced does for changes), and what about a vanished match the Task's own Run caused? Raised in the Preflight of T-0124; non-blocking.

## History

- 2026-12-24T10:32:23.792594122Z r1 agent:coder ticket create content — created
