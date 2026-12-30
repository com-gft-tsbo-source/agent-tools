---
id: T-01MB46T0Q6F4SRS7Y4T98ST8C8
handle: T-0156
type: task
title: The human's report after an Agent's approval
status: done
revision: 9
created: 2026-12-30T19:28:37.098895245Z
updated: 2026-12-30T20:33:02.844475591Z
author: agent:meta
refs:
  - id: T-01M9TAPJBH5R8CWJBTDPWTHCF1
    rel: depends-on
    handle: T-0136
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: input
    handle: TICKET-0198
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB33W8RHV7GGT5XGQSA0CR9H
    rel: input
    handle: TICKET-0196
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYG025136B6ST4NT1RJ
    rel: input
    handle: TICKET-0065
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: detailed-by
    handle: TICKET-0198
    pins:
      preflight:
        revision: 4
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0196
    glob: roadmap/ticket/TICKET-0196-*.md
  - name: t0065
    glob: roadmap/ticket/TICKET-0065-*.md
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: prompts/review-task.md
rework: 0
attempts: 0
blockers: []
interaction-mode: automatic
preflight-validation:
  revision: 5
  policy: v2
---
Build [TICKET-0196](roadmap/ticket/TICKET-0196-the-human-s-report-after-an-agent-s-appr.md) (input `t0196`), which amends the rule of [TICKET-0065](roadmap/ticket/TICKET-0065-detailing-the-human-frontends.md) (input `t0065`) that a Task has one open Review Report: a report `at-task review submit` has linked to its Task no longer counts as open, neither in `at-review create` nor in the check of `at-doc`'s writes and `lint`. An unlinked one counts as before.

A report is linked when a `review submit` line of the Task's History, as `at-task show` returns it, names its Handle (Clarification C1); it then never counts as open again, also after `rework` (C2). `at-task` itself does not change.

Tests: under `review: agent+human` an Agent's approving report is submitted, then the human's `at-review create` works at once and their approval moves the Task to `done` (in the task Tool, against the real `at-task`); a second report beside an unlinked one is still refused; `lint` is clean after the first case. Existing tests that assert the old rule for a linked report are rewritten. Bring the help texts and the Prompt `review-task` (C3), where they describe the rule, in line.

## Clarifications

### C1 — 2026-12-30T20:18:50.007158341Z preflight [agent, detailing]

**Question**: How does the doc Tool learn that at-task review submit has linked a Review Report to its Task? [Task]

**Answer**: From the Task's History as at-task show returns it: a line of the operation 'review submit' that names the report's Handle. The adapter AtTaskTasks reads it; at-task gets no new field or command. at-doc asks only when another report in draft or review collides. A Task at-task does not know has no linked report, so the rule holds as before.

**Why**: The History is the only place that records every link, whatever the verdict: agent-approval holds only an Agent's approval and is removed later, and an approval leaves no input. The port already calls show. No call cycle arises, since at-task has at-doc lint only Findings. Alternatives were a new field or leaf command of at-task (more contract for the same fact) and a mark in the report (at-task never changes it).

### C2 — 2026-12-30T20:18:52.701674905Z preflight [agent, detailing]

**Question**: Does a linked report that is sent back to draft with rework count as open again? [Task]

**Answer**: No. Once linked, a report never counts as open for the rule, in draft as in review, whatever its verdict.

**Why**: TICKET-0196 item 1 names the link alone as the condition, and the History line does not say which revision of the report was linked. A linked report with changes requested therefore needs no supersedes ref from the next review's report either.

### C3 — 2026-12-30T20:18:55.212100689Z preflight [agent, detailing]

**Question**: What does the Prompt review-task say about supersedes? [Task]

**Answer**: Only an earlier report in draft or review that was never handed to the Task with at-task review submit is superseded; one already submitted needs no ref. If the reviewer cannot tell, the refusal of at-doc submit names the report to supersede. A supersedes ref to a linked report stays allowed.

**Why**: at-task show is no Agent Command and the Prompt shows only the History since the last Stage entry, so the refusal is the reliable source for an Agent.

### C4 — 2026-12-30T20:22:42.442147556Z execute [agent, detailing]

**Question**: Which call of at-task tells the doc Tool the linked reports, since at-task show cannot be called from at-doc? (corrects C1) [Task]

**Answer**: A new leaf operation 'at-task review list <task>' (x-leaf, no Agent Command, GET on the path of review submit): the Review Reports linked to the Task, one per 'review submit' line of its History, read by at-task itself. The doc Tool calls it only when two open reports collide; a Task at-task does not know has none.

**Why**: show reads Documents through at-doc, so at-doc lint or submit calling it is a refused call cycle (at-doc, at-task, at-doc); a test against the real Tools showed it. A leaf operation is the existing way out (resolve), and at-task then interprets its own History lines. Extending resolve instead would change the answer every Tool shares.

### C5 — 2026-12-30T20:24:13.882758370Z execute [agent, detailing]

**Question**: Does 'lint is clean' in the tests also mean no stale-pin warning on the linked report? [Task]

**Answer**: No, it means no errors. A linked report that stays in review keeps the stale-pin warning once the Task moves on, as before.

**Why**: The warning belongs to the Pin rules, which TICKET-0196 does not touch; it never fails lint. The finish summary names it for the human.

## History

- 2026-12-30T19:28:37.048342173Z r1 agent:meta create content — created
- 2026-12-30T20:16:36.990670121Z r2 agent:meta workmode lifecycle — automatic: Complete T-0156
- 2026-12-30T20:16:51.974361897Z r3 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T20:18:50.007158341Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-30T20:18:52.701674905Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-30T20:18:55.212100689Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-30T20:19:01.207814921Z r4 agent:coder refine content {description, outputs} — refined
- 2026-12-30T20:19:04.568497837Z r5 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The inputs left open how the doc Tool sees a link; settled in C1 to C3 (the Task's History, a linked report never counts again, the Prompt's supersedes step), and prompts/review-task.md added as an output.; waiting for approval
- 2026-12-30T20:19:08.903163638Z r6 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T20:19:19.874443446Z r7 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T20:22:42.442147556Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-30T20:24:13.882758370Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-30T20:28:38.629939693Z agent:coder log lifecycle — Built the leaf operation at-task review list, the rule in at-review create and in the doc Tool's checks, help texts, the Prompt review-task; mvn verify green
- 2026-12-30T20:28:42.163342629Z r8 agent:coder [in-progress → in-review] finish lifecycle — finished: A Review Report linked to its Task no longer counts as open in at-review create, at-doc's writes and lint, told by the new leaf operation at-task review list; mvn verify is green. Look beyond the outputs at C4 (at-task show cannot be called from at-doc, so C1 and the description's 'at-task itself does not change' no longer hold), the contract of at-task, and C5: a linked report left in review keeps its stale-pin warning in lint.; waiting for review
- 2026-12-30T20:33:02.842495344Z r9 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0154
