---
id: T-01M96HAATK0GBSCF7MQB73AY4T
handle: T-0101
type: task
title: Run the Quality-check Stage
status: done
revision: 9
created: 2026-12-06T20:39:22.711475003Z
updated: 2026-12-09T13:30:20.632482400Z
author: agent:meta
refs:
  - id: T-01M96HA7XT4DY0HDR7G78K0A9F
    rel: depends-on
    handle: T-0100
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: input
    handle: TICKET-0142
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: input
    handle: TICKET-0033
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S45QKDXVXCCJXP4VT5YXMB
    rel: input
    handle: TICKET-0121
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: input
    handle: TICKET-0019
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M96KSBZZV8090M47J2BXSMGM
    rel: input
    handle: TICKET-0145
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96J643WQBANTT8QCCA2E343
    rel: input
    handle: TICKET-0144
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: detailed-by
    handle: TICKET-0143
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96KSBZZV8090M47J2BXSMGM
    rel: detailed-by
    handle: TICKET-0145
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96J643WQBANTT8QCCA2E343
    rel: detailed-by
    handle: TICKET-0144
    pins:
      preflight:
        revision: 3
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: one-value
    glob: roadmap/ticket/TICKET-0132-*.md
  - name: preflight-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: findings
    glob: roadmap/ticket/TICKET-0019-*.md
  - name: detailing-stage
    glob: roadmap/ticket/TICKET-0145-*.md
  - name: detailing-block
    glob: roadmap/ticket/TICKET-0144-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 2 of the phase file (input `phase`): the Stage `quality-check` in the one value of status and Stage, as [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `decision`) items 1 and 2 decide and [Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detailing`) pins down. After Execute's `finish` (output checks passed) a Task with a Quality check that is due (`always: false`: after the first Execute only; `true`: after every Execute) goes to `open` with the stored `stage: quality-check`; `next` hands it out and `start` starts the Quality-check Run, its History message naming the Stage. The Run's output is a Finding of the Kind `quality-check` ([Structured Findings](roadmap/ticket/TICKET-0019-structured-findings.md), input `findings`); `finish` in this Stage reads its items: any `error` sends the Task to `open` (Execute) with `rework` + 1 (a Blocker above the rework limit) and makes the Finding an input of the next Execute; notes only let it go on to `in-review` or `done`. A successful Stage resets `attempts`. `at-template render --task` renders the block's `template` for this Stage; a missing template fails as for any Stage (the templates come with P9; tests use one in a scratch Workspace). The Preflight's `always: true` sends every rework entry into `open` (a Review's changes requested, Quality-check errors) to `draft` instead. Which Finding counts, how it becomes the next Execute's input and that a pending Quality check checks no Preflight Pin are pinned down in [Detailing the Quality-check Stage](roadmap/ticket/TICKET-0145-detailing-the-quality-check-stage.md) (input `detailing-stage`); the block itself in [Detailing the Quality-check block](roadmap/ticket/TICKET-0144-detailing-the-quality-check-block.md) (input `detailing-block`).

`always: false` means: the Quality check is due when this Execute `finish` is the Task's first successful one (`TaskHistory.finishedOnce`); rework after Quality-check errors or a Review, and a redo, run none. `TaskHistory` tells the Stage from the History message: "started the Quality check" is no Execute start, and the Execute finish into `open · quality-check` counts as a successful finish for the output contract and the round of Findings. History messages: Execute finish "finished: <summary>; Quality check due"; start "started the Quality check"; the end of the Run "finished the Quality check: <summary>" followed by "; errors, back to execute", "; waiting for review" or nothing; the Blocker above the rework limit "The Quality check found errors <n> times; decide how to go on."

`list` shows `open · quality-check` and `in-progress · quality-check`; `lint` follows the extended rule of stored Stages.

Tests: the full path with errors and with notes, `always` on both blocks, the rework limit, the History messages, `render --task` and `--stage quality-check`, a file with a stray stored Stage read and repaired. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:22.672506412Z r1 agent:meta create content — created
- 2026-12-06T21:20:56.157155794Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-06T21:22:52.501978094Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-06T21:22:55.613142412Z agent:coder log lifecycle — Preflight decision: TICKET-0144 added as input detailing-block; Detail ticket TICKET-0145 (Finding read by finish, input quality-check, no Pin check for a pending Quality check) added as detailing-stage
- 2026-12-06T21:22:59.494219700Z agent:coder log lifecycle — Preflight decision: always false = due on the first successful Execute finish; TaskHistory reads the Stage from the History message; History messages and the rework Blocker worded in the description
- 2026-12-06T21:23:08.940571005Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight added TICKET-0144 and the new Detail ticket TICKET-0145 as inputs and pinned always: false and the History messages in the description.; waiting for approval
- 2026-12-06T21:23:54.629797918Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-06T21:24:36.510035522Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-06T21:40:35.050090989Z agent:coder log lifecycle — TaskStatus: open stores stage quality-check for a pending Quality check; start/back/finish/passQualityCheck; offRule accepts it; task.schema.json stage enum extended
- 2026-12-06T21:40:37.918750010Z agent:coder log lifecycle — Transitions: Execute finish into open �� quality-check when QualityCheck.due (attempts reset); start names the Stage and checks no Pin; finishQualityCheck reads the quality-check Findings since the Run's start (none or lint errors a Failed Run), approves them, errors rework with input quality-check, notes to in-review or done; Preflight always true sends rework (also changes requested) to draft
- 2026-12-06T21:40:40.782341656Z agent:coder log lifecycle — TaskHistory reads the Stage from the messages; ReadModel shows �� quality-check and renders the block's template; at-template --stage quality-check; contracts, CONTEXT.md, README, tools/CLAUDE.md updated; tests QualityCheckStageCliTest, TaskStatusTest, QualityCheckPromptCliTest; mvn verify green; md output checked
- 2026-12-06T21:40:44.814088551Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Built the Quality-check Stage (open �� quality-check after Execute, its Run's quality-check Finding read by finish, errors as rework, notes going on, the Preflight's always on rework); a reviewer should look at TaskHistory telling the Quality-check start and the Execute finish into it by History message, Transitions.reopen now shared with review submit, the finish response showing state waiting after errors (at-doc read before the approval), and the unrelated escaped angle brackets in at-task's JSON output (TICKET-0140, T-0107).; waiting for review
- 2026-12-06T21:44:19.841380016Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0099
- 2026-12-09T13:30:20.632482400Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
