---
id: T-01M96HAATK0GBSCF7MQB73AY4T
handle: T-0101
type: task
title: Run the Quality-check Stage
status: draft
revision: 1
created: 2026-12-06T20:39:22.711475003Z
updated: 2026-12-06T20:39:22.711475003Z
author: agent:meta
refs:
  - id: T-01M96HA7XT4DY0HDR7G78K0A9F
    rel: depends-on
    handle: T-0100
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
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 2 of the phase file (input `phase`): the Stage `quality-check` in the one value of status and Stage, as [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `decision`) items 1 and 2 decide and [Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detailing`) pins down. After Execute's `finish` (output checks passed) a Task with a Quality check that is due (`always: false`: after the first Execute only; `true`: after every Execute) goes to `open` with the stored `stage: quality-check`; `next` hands it out and `start` starts the Quality-check Run, its History message naming the Stage. The Run's output is a Finding of the Kind `quality-check` ([Structured Findings](roadmap/ticket/TICKET-0019-structured-findings.md), input `findings`); `finish` in this Stage reads its items: any `error` sends the Task to `open` (Execute) with `rework` + 1 (a Blocker above the rework limit) and makes the Finding an input of the next Execute; notes only let it go on to `in-review` or `done`. A successful Stage resets `attempts`. `at-template render --task` renders the block's `template` for this Stage; a missing template fails as for any Stage (the templates come with P9; tests use one in a scratch Workspace). The Preflight's `always: true` sends every rework entry into `open` (a Review's changes requested, Quality-check errors) to `draft` instead. `list` shows `open · quality-check` and `in-progress · quality-check`; `lint` follows the extended rule of stored Stages.

Tests: the full path with errors and with notes, `always` on both blocks, the rework limit, the History messages, `render --task` and `--stage quality-check`, a file with a stray stored Stage read and repaired. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:22.672506412Z r1 agent:meta create content — created
