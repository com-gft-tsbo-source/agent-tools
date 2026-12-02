---
id: T-01M8S4E6ASXJM6W9870AEQJ2TX
handle: T-0071
type: task
title: Pin the preconditions at the end of a Preflight
status: open
revision: 3
created: 2026-12-01T15:44:10.101509000Z
updated: 2026-12-02T14:19:40.468256300Z
author: agent:meta
refs:
  - id: T-01M8S4B7C7562EG9WSFV48GY6Z
    rel: depends-on
    handle: T-0067
  - id: T-01M8S4E3E8EKT41A1AC63NMN5T
    rel: depends-on
    handle: T-0070
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: preflight-in-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: pins
    glob: roadmap/ticket/TICKET-0083-*.md
  - name: history-detail
    glob: roadmap/ticket/TICKET-0125-*.md
  - name: classes
    glob: roadmap/ticket/TICKET-0124-*.md
  - name: detailing-preflight
    glob: roadmap/ticket/TICKET-0128-*.md
outputs:
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
---
Build the Preflight Pin of [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 4, 5 and 7, in the form the Detailing ticket of P3 (input `detailing`) settles. It reads the marked History of T-0067.

- **The field** `preflight-pin: {revision, refs: {<Handle>: <rev>}, matches: [<Handle>…]}`, written by the Tool at the end of a Preflight Run (the `finish` of T-0070) and printed by `show`. `revision` is the Task's own revision, `refs` the revisions of the input Documents and tickets the Task names by Handle or matches by glob, `matches` the Documents and tickets the input globs matched. Globs that match plain files are ignored. Changes the Preflight made through `refine` lie within its own Pin.
- **Stale**: a newer revision of the Task or of a pinned Document or ticket counts only if a History entry written since the pinned revision is of class `content` (an unmarked entry counts as `content`); a new or vanished glob match counts always. A status change (`submit`, `approve`, `claim`, a `log` entry) never does. Read tickets through the shared ref resolution (`at-roadmap resolve`) and their History as `common` offers it.
- **Where it is checked**: `next` and `start` check the Pin of an `open` Task that has a Preflight and move it to `draft` with `stage: preflight` when it is stale; such a Task without a Pin counts as stale (decision ticket on the Preflight in P3). An `update` of a precondition field (`description`, `inputs`, `outputs`, `depends-on`, `vars`, also through its Group's `vars` and `defaults` on `group update`) moves an `open` Task to `draft` at once. `in-progress`, `in-review` and `done` stay untouched.

Tests: CLI tests in a scratch Workspace: a content change of the Task, of an input Document and of an input ticket makes the Pin stale, a lifecycle change does not; a new glob match does; an old unmarked History entry counts as content; `update` and `group update` move an open Task to draft; an open Task with a Preflight and no Pin goes to draft on `next`.

## History

- 2026-12-01T15:44:10.059580600Z r1 agent:meta — created
- 2026-12-02T12:06:09.054639600Z r2 agent:meta — updated inputs
- 2026-12-02T14:19:40.468256300Z r3 agent:meta update content {inputs} — updated
