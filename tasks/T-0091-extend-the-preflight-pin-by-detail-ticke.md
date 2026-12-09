---
id: T-01M906Q73DDHANT4KRBYER2YB7
handle: T-0091
type: task
title: Extend the Preflight Pin by Detail tickets and the Task's own Runs
status: done
revision: 9
created: 2026-12-04T09:38:43.973108900Z
updated: 2026-12-09T13:30:20.388367700Z
author: agent:meta
refs:
  - id: T-01M906Q3HWEZHBYWCKTNHA1QTW
    rel: depends-on
    handle: T-0090
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8XX5TRRK1G0XNH8A7847R5S
    rel: input
    handle: TICKET-0134
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: input
    handle: TICKET-0137
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VM5J7HD1YW3AGV4VTZHJ6V
    rel: input
    handle: TICKET-0129
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: detail-pin
    glob: roadmap/ticket/TICKET-0134-*.md
  - name: own-writes
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: pin
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: pin-detail
    glob: roadmap/ticket/TICKET-0129-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: prompts/preflight-task.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Build two amendments of [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 4 (input `pin`; the Pin's form is in input `pin-detail`):

1. [A Detail ticket naming a Task as a precondition](roadmap/ticket/TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md) (input `detail-pin`): every Detail ticket naming the Task in `tasks` is in the Pin's `refs`; a new one, or a content change of one, makes the Pin stale. `preflight-task` drops the step that asks the human for `at-task preflight` on the other Tasks a Detail ticket names. A Detail ticket counts in every status (a withdrawn one stays in `refs`; its withdrawal is a `lifecycle` line); at-task finds them through `at-roadmap list --all` filtered on `kind = detail`, keeping those whose `tasks` hold the Task's Handle exactly.
2. [A Task's own writes and its Preflight Pin](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (input `own-writes`): a change whose History line carries a `run` of one of the Task's own Runs does not make the Pin stale, and `finish` takes its revision into the Pin. The Task's own Runs are the `run`s of its History lines. This covers tickets only: `at-roadmap ticket update` and `ticket create` get `--run`, written only into the History line, with no Lease check. Documents stay as they are, since at-doc's writes take no Run (open ticket TICKET-0141, not a wait). Both `finish` commands take the own revisions into the Pin: the Preflight's pins everything anew as today; the Execute `finish` moves a pinned ref to its current revision only when every `content` line since the Pin carries one of the Task's own Runs, so a foreign change stays visible.

Tests: an open Task gets a new Detail ticket naming it and goes to `draft` on `next`; a Task's Run changes its input ticket with `at-roadmap ticket update --run` and its next `start` sees no stale Pin, while the same change without the Run does; after an Execute `finish` the Pin holds the revision the Run wrote, and not one a foreign change wrote; `ticket update` and `ticket create` with `--run` write it into the History line; the rendered `preflight-task` no longer names `at-task preflight`.

## History

- 2026-12-04T09:38:43.927335000Z r1 agent:meta create content — created
- 2026-12-04T13:15:14.886546300Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-04T13:18:27.092363700Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-04T13:18:34.757799500Z agent:coder log lifecycle — Preflight Q1: own-run writes cover tickets only; at-roadmap ticket update and ticket create get --run (History line only); Documents left to open ticket TICKET-0141, no wait
- 2026-12-04T13:18:39.094768700Z agent:coder log lifecycle — Preflight Q2: the Execute finish also moves a pinned ref forward when every content line since the Pin carries one of the Task's own Runs
- 2026-12-04T13:18:43.517998700Z agent:coder log lifecycle — Preflight Q3: Detail tickets count in every status, found through at-roadmap list --all, kind detail, exact Handle in tasks
- 2026-12-04T13:18:54.680693800Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled three points: --run on at-roadmap ticket update/create (tickets only, Documents to open TICKET-0141), the Execute finish advancing own-run refs in the Pin, Detail tickets in every status; waiting for approval
- 2026-12-04T13:25:48.608778400Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T13:26:04.702497700Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T13:49:47.065435800Z agent:coder log lifecycle — Built: Detail tickets in the Pin (port Tickets.details, one at-roadmap list per invocation), own-Run content lines ignored, Execute finish advancing own-run tickets (PreflightPins.advanced), --run on at-roadmap ticket create/update, preflight-task step dropped; mvn verify green
- 2026-12-04T13:49:52.806325800Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: The Preflight Pin now holds the Detail tickets naming the Task and ignores ticket changes by its own Runs (at-roadmap ticket create/update take --run, the Execute finish advances them); reviewer: ticket withdraw is a content line, so contrary to the description's parenthesis a withdrawal sends the Task to one more Preflight (tested as such), and stale() now makes one at-roadmap list call per invocation.; waiting for review
- 2026-12-04T13:51:18.396425600Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0089
- 2026-12-09T13:30:20.388367700Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
