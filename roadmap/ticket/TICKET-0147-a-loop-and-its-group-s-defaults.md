---
id: TICKET-01M9CX01CJY17FYG0VX54VHBFC
handle: TICKET-0147
type: ticket
title: A Loop and its Group's defaults
status: resolved
revision: 3
created: 2026-12-09T07:58:54.891923700Z
updated: 2026-12-14T13:03:38.462242900Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'A Loop and its Group''s defaults: a Loop takes them as a Task does, its own
  block merged over them field by field, and its Instance Tasks inherit the merged
  block; built in P6.'
resolved: 2026-12-14T13:03:38.449658900Z
---
# A Loop and its Group's defaults

## Question

A Group's defaults set the Preflight, Quality-check and consult blocks of the Tasks created in it ([Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) item 2), but they reach neither a Loop nor its Instance Tasks: Planning applies defaults to type task only, and Loop expansion copies only the Loop's own blocks. A Group with preflight.always: true and a quality-check default gives a Loop's Instance Task always: false and no Quality check; so it has been for the Preflight since P3 ([P5 review](../../architecture/roadmap/reviews/phase-5-review.md) finding 6). Does a Loop take its Group's defaults, and do its Instance Tasks then inherit them, with the Loop's own block merged over them field by field? Or does a Loop stay outside them, and the docs say so? Expected in P6, the next phase to touch at-task.

## Resolution

Decided with the human on 2026-12-14 in the Detailing of P6 (T-0110, its History holds the rounds); built in P6.

1. **A Loop takes its Group's defaults** as a Task does: Planning applies them to type `loop` too, including `defaults.preflight`, `defaults.quality-check` and `defaults.consult`.
2. **Its Instance Tasks inherit them**: the block a Loop stores is its own block's fields over a copy of the Group's default over the built-in block, merged field by field as for a Task ([Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) item 2; a `when` list replaces the Group's), and Loop expansion copies that merged block. A Loop step still takes no block of its own.
3. The merged block is stored when the Loop is created, as for a Task; Loops created before keep the blocks they store. `at-task create`'s help says so.

## History

- 2026-12-09T07:58:54.822092600Z r1 agent:meta ticket create content — created
- 2026-12-14T13:03:37.431566100Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-14T13:03:38.453656800Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
