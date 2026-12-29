---
id: T-01MB138VJJM3GF9B71PAQGD401
handle: T-0140
type: task
title: Approval and review by Interaction Mode
status: done
revision: 8
created: 2026-12-29T14:29:05.750562986Z
updated: 2026-12-29T16:39:37.020117384Z
author: agent:meta
refs:
  - id: T-01MB138QEDQ1WM5MSEH4DB8EZK
    rel: depends-on
    handle: T-0139
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: input
    handle: TICKET-0183
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: input
    handle: TICKET-0184
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: input
    handle: TICKET-0185
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: input
    handle: TICKET-0033
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: input
    handle: TICKET-0053
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: input
    handle: TICKET-0186
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB19ESDRDJHN101XA25RCQNM
    rel: input
    handle: TICKET-0188
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB19EN8WHTWWRK99TZDP8XBJ
    rel: input
    handle: TICKET-0187
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: detailed-by
    handle: TICKET-0186
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB19ESDRDJHN101XA25RCQNM
    rel: detailed-by
    handle: TICKET-0188
    pins:
      preflight:
        revision: 3
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: preflight
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: enforcing
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: review
    glob: roadmap/ticket/TICKET-0053-*.md
  - name: shown
    glob: roadmap/ticket/TICKET-0186-*.md
  - name: run-mode
    glob: roadmap/ticket/TICKET-0188-*.md
  - name: consult
    glob: roadmap/ticket/TICKET-0187-*.md
outputs:
  - path: types/task.schema.json
  - path: tools/task/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Let the mode decide who approves and who reviews. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do; [Detailing what interaction shows](roadmap/ticket/TICKET-0186-detailing-what-interaction-shows.md) (input `shown`) says when the human takes part, [Detailing the mode of a Run](roadmap/ticket/TICKET-0188-detailing-the-mode-of-a-run.md) (input `run-mode`) how a Run's mode is recorded, and [Consult Levels without the human](roadmap/ticket/TICKET-0187-consult-levels-without-the-human.md) (input `consult`) what it does to the Consult Levels.

- `start` of every Stage records the mode that applies as `run-mode`, removed when the Run ends in any way (finish, Failed Run, Blocker, `consult`, release, expired Lease, cancel or redo); `show` and the Prompt data carry it beside `interaction`. A change of the mode does not affect the Run in progress. A Run without `run-mode`, started before this Task, counts as with the human.
- In a Run without the human `finish` asks for no Dialogue under the Consult Level `required`, and `consult` is refused (exit 5), naming `log` and `blocker add`. The stored levels do not change.
- `finish` of a Preflight that changed the Task ends in `awaiting-approval` in every mode under `approve: human`. `approve: agent` goes straight to `open` in every mode, and `co-work` leaves a stored `approve: agent` or `review: agent` as it is: a mode only takes the human out, it never adds them.
- `at-task approve` by an Agent confirms a Task in `awaiting-approval` where the mode that applies at that moment means without the human (`decision` item 6), also when the mode changed while the Task waited. Everything else is refused to an Agent as today, releasing a draft without a Preflight included. It is a formality: `at-task` asks for no Review Report and starts none. `approve` becomes an Agent Command (`x-agent`), its help text saying when an Agent is refused; `at-template lint` then accepts it in every Prompt, and `at-task` alone enforces the mode.
- `review submit` counts a stored `human` or `agent+human` as `agent` where the mode means without the human (item 7), by the mode at the submit; `none` stays `none`, and stored values never change. A Task of `agent+human` that an Agent already approved stays `in-review` when the mode changes, until an Agent submits an approving Report again, a new one or the earlier one with its Pin renewed; `workmode` never moves a Task. The rework limit raises its Blocker in every mode.
- `supported` keeps the human for `group-detail`, `group-review` and `group-close`, and a `roadmap` Task always has the human.

Outside its scope: `next` handing out approvals and reviews (T-0143) and the Prompts by mode (T-0145).

Builds on the Task before it (the mode that applies, `task-type`) and on the inputs `preflight`, `enforcing` and `review`. Tests: `CliHarness` tests that take a Task from draft to `done` as an Agent under `automatic` and as an ordinary Task under `supported`, the refusals under `co-work` and for each special Task, a mode changed during a Run, during `awaiting-approval` and during `in-review` (`agent+human` already approved by an Agent included), `run-mode` gone after each way a Run ends, `required` and `consult` in both kinds of mode, stored `agent` values under `co-work`, and the rework limit. Help texts, README's `task` row and `CONTEXT.md` (Interaction Mode, Consult Level) follow.

## History

- 2026-12-29T14:29:05.708281266Z r1 agent:meta create content — created
- 2026-12-29T16:14:30.672839922Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T16:17:19.761937794Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-29T16:17:22.901535317Z agent:coder log lifecycle — Preflight decision: the Run's mode is recorded as run-mode, shown beside interaction, followed by the Prompts during a Run (TICKET-0188).
- 2026-12-29T16:17:26.639239134Z agent:coder log lifecycle — Preflight decision: without the human the mode overrides the Consult Levels: no Dialogue under required, consult refused (TICKET-0187).
- 2026-12-29T16:17:30.342044337Z agent:coder log lifecycle — Preflight decision: approve: agent goes straight to open in every mode, and co-work leaves stored agent values; a mode never adds the human.
- 2026-12-29T16:17:33.995611568Z agent:coder log lifecycle — Preflight decision: a Task of agent+human an Agent already approved stays in-review after a mode change until an Agent submits an approving Report again; workmode moves no Task.
- 2026-12-29T16:17:37.700582183Z agent:coder log lifecycle — Preflight decision: approve becomes an Agent Command; at-task alone enforces the mode.
- 2026-12-29T16:17:43.831586363Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight added TICKET-0186 as an input and settled five open points with the human: the field run-mode (TICKET-0188), the Consult Levels without the human (TICKET-0187), stored agent values, agent+human after a mode change, and approve as an Agent Command.; waiting for approval
- 2026-12-29T16:18:42.524789786Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T16:19:02.516855608Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T16:23:00.851974204Z agent:coder log lifecycle — Built run-mode, the Agent's approve, the review by mode and the Consult Level override with CliHarness tests; help texts, schema, README and CONTEXT.md follow; full build running
- 2026-12-29T16:38:05.242294095Z agent:coder log lifecycle — mvn verify green; run-mode, the Agent's approve, the refused consult and the md output checked with the built launchers in a scratch Workspace
- 2026-12-29T16:38:11.039286319Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: The Interaction Mode decides who approves and who reviews: start records run-mode, an Agent confirms a Task awaiting-approval and its review counts without the human, and such a Run neither consults nor needs a Dialogue; a reviewer should also look at TaskListContext.edited, where run-mode is removed for every way a Run ends, approve as an Agent Command (the at-template lint tests now use preflight as their human command), and TICKET-0187, which amends 0184 and 0080.; waiting for review
- 2026-12-29T16:39:37.019514290Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0137
