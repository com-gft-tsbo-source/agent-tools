---
id: TICKET-01M8XX5SS5AK7V3Q4X7XG958AT
handle: TICKET-0133
type: ticket
title: Adding one input with refine
status: resolved
revision: 3
created: 2026-12-03T12:13:27.205640200Z
updated: 2026-12-04T09:36:06.086403900Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'Adding one input with refine: refine and update get a repeatable --input <name>=<glob|Handle>
  that adds or replaces one input, and --remove-input <name>.'
resolved: 2026-12-04T09:36:06.077493000Z
---
# Adding one input with refine

## Question

A Preflight that adds an input to its Task, such as the Detail ticket it created, has to pass the whole inputs list to at-task refine --body. Should refine get an option that adds one input, e.g. --input <name>=<glob|Handle>, and should update get the same? Raised in the Preflight of T-0075; non-blocking.

## Resolution

Decided with the human on 2026-12-04 while detailing P3b (T-0079), see [Tools first: renumbering the phases after P3](TICKET-0138-tools-first-renumbering-the-phases-after.md); built in P4.

1. `at-task refine` (Agent Command) and `at-task update` (human command) get a repeatable `--input <name>=<value>`: it adds the input, or replaces the one of the same name.
2. A value with `*`, `?` or `/` is a glob, any other a Handle or Document ID.
3. A repeatable `--remove-input <name>` removes one; removing a name the Task does not have is refused (exit 5).
4. `inputs` in `--body` still replaces the whole list; given together, the body comes first, then the flags.

## History

- 2026-12-03T12:13:27.146726200Z r1 agent:meta ticket create content — created
- 2026-12-04T09:36:05.205911000Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T09:36:06.077493000Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
