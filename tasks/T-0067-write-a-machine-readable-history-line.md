---
id: T-01M8S4B7C7562EG9WSFV48GY6Z
handle: T-0067
type: task
title: Write a machine-readable History line
status: open
revision: 2
created: 2026-12-01T15:42:32.861359400Z
updated: 2026-12-02T09:18:29.670345200Z
author: agent:meta
refs:
  - id: T-01M8V0R576VZK82GH3YVT5QYDH
    rel: depends-on
    handle: T-0080
  - id: T-01M8V0R7R65HJMF4GGWHJHY6W0
    rel: depends-on
    handle: T-0081
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: shared
    glob: roadmap/ticket/TICKET-0093-*.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/History.java
rework: 0
attempts: 0
blockers: []
---
Give the History line in `common` the fixed structure of [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 6, in the grammar the Detailing ticket of P3 (input `detailing`) settles:

`- <instant> [r<rev>] <author> [run <Run>] [[<from> → <to>]] <operation> <content|lifecycle> [{<field>, …}] — <message>`

- Every new line carries the operation and its class, `log` entries included. The class follows from the operation: `start`, `finish`, `approve`, `submit`, `claim`, `release`, `log`, `review submit` and Blockers are `lifecycle`; `create`, `update`, `revise`, `refine`, a re-rendering `group update` and `ticket resolve` are `content`. Operations added later in P3 (`approve`, `preflight`, `refine`, `redo --to`) mark themselves the same way.
- `{fields}` lists the changed fields and replaces today's free text `updated description, inputs, …`; the message stays free (reason, summary).
- `History.java` writes and parses the line; a line is structured only when its operation is known. Old entries are not migrated; an entry without the marker counts as `content`. `History.changes` and `TaskHistory` keep reading the transition as today.
- Every Tool that writes History marks its operations: `task` and `roadmap` (Tickets, Maps, Claims, Scoping, Imports). History that `at-wayfinder` hands to `import-batch` is marked `import content`.

Tests: unit tests of `History` for writing and parsing, old unmarked lines included; CLI tests that a sample of operations of each store writes the marked line.

## History

- 2026-12-01T15:42:32.813787900Z r1 agent:meta — created
- 2026-12-02T09:18:29.669359000Z r2 agent:meta — updated depends-on
