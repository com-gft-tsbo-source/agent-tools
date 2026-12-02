---
id: T-01M8S4BCAE4BWZCGY1B28AGWSG
handle: T-0069
type: task
title: Add the draft status, the stage field and approve to at-task
status: open
revision: 1
created: 2026-12-01T15:42:37.933120200Z
updated: 2026-12-01T15:42:37.933120200Z
author: agent:meta
refs:
  - id: T-01M8S4B7C7562EG9WSFV48GY6Z
    rel: depends-on
    handle: T-0067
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
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
outputs:
  - path: types/task.schema.json
  - path: types/review-report.schema.json
rework: 0
attempts: 0
blockers: []
---
Build the state model of the Preflight, without the Preflight itself (T-0070), as [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) items 2, 4, 5, 6, 14 and 17 and [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 3 decide, as amended by [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) and the decision ticket on the Preflight in P3 (input `preflight-in-p3`):

- **Status `draft`** before `open`: not done, so its dependants wait; it never stops the line. `create --draft` makes one.
- **Field `stage`**: `preflight | execute` in P3 (`quality-check` comes with P3b); `draft` means `stage: preflight`, `open` after a Preflight means `stage: execute`.
- **Status `awaiting-approval`**: entered at the end of a Preflight (T-0070); the human command `approve <task> --revision n` moves it to `open` with `stage: execute`. `approve` also releases a draft whose Task has no Preflight (`preflight: none`), never one that has a Preflight.
- **Human command `preflight <task> --revision n [--reason]`**: moves an `open` or `done` Task that has a Preflight to `draft` (a done Task's dependants wait again); anything else exit 5. Until T-0070 exists, no Task has a Preflight, so it accepts none.
- **`redo --to draft|open`**, default `open` (0080 item 5 calls it `reopen --to`; at-task's reopening command is `redo`); no `reopen` command.
- **`reopen-to: draft|open`** on a Review Report with verdict `changes-requested` (`types/review-report.schema.json`, at-doc); `review submit` sends the Task there and raises `rework` as for `open`.
- **`next` when nothing is Ready**: exit 10 with a list `waiting-for-human`, one entry per Task with its kind (`draft` without a Preflight, `awaiting-approval`, `in-review`, `blocked`) and its reason; drafts whose predecessors are not done are not listed; exit 11 only once no draft is left.
- **Order of `state`** in Filter Expressions: `draft` first, before `waiting`, `ready`, `blocked` and `open`; `awaiting-approval` shares the rank of `in-progress`.
- New operations write the marked History of T-0067; `approve` and `preflight` are human commands (no `x-agent`).

Tests: CLI tests of each transition and refusal, of `next`'s waiting list and of a Review Report with `reopen-to: draft`.

## History

- 2026-12-01T15:42:37.884080300Z r1 agent:meta — created
