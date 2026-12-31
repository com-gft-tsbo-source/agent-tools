---
id: T-01MB46V3P2ABQQWSDW0P9H0QGW
handle: T-0165
type: task
title: Approvals and reviews in at-task ready
status: done
revision: 8
created: 2026-12-30T19:29:12.902014548Z
updated: 2026-12-31T02:08:38.249617596Z
author: agent:meta
refs:
  - id: T-01MB46V0AK2CRP335K0PAVQ8HZ
    rel: depends-on
    handle: T-0164
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: input
    handle: TICKET-0198
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: input
    handle: TICKET-0197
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
  - id: TICKET-01MB1F5GFKNZCQ5WT8504NWWPY
    rel: input
    handle: TICKET-0190
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: input
    handle: TICKET-0013
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB4MQQ7YDSP086PNKSGQ45GQ
    rel: input
    handle: TICKET-0200
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4WQ3KD6RVBHDH78DFCK69B
    rel: input
    handle: TICKET-0206
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: detailed-by
    handle: TICKET-0198
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB4MQQ7YDSP086PNKSGQ45GQ
    rel: detailed-by
    handle: TICKET-0200
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4WQ3KD6RVBHDH78DFCK69B
    rel: detailed-by
    handle: TICKET-0206
    pins:
      preflight:
        revision: 3
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: t0184
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: t0190
    glob: roadmap/ticket/TICKET-0190-*.md
  - name: t0013
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: t0200
    glob: roadmap/ticket/TICKET-0200-*.md
  - name: t0206
    glob: roadmap/ticket/TICKET-0206-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) item 11 (input `t0197`) and the first rule of item 13, as [TICKET-0206](roadmap/ticket/TICKET-0206-detailing-the-set-at-task-ready-returns.md) (input `t0206`) details them: `at-task ready` returns the approvals and reviews an Agent may do with `action: approve` or `action: review`, before the Ready Tasks, as `next` does ([TICKET-0184](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 11, [TICKET-0190](roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md)), no longer in `waiting-for-human`; it gets `--group <key>` with the exit codes of `next --group`; and it holds back a Task whose Execute Run has no declared outputs, so that it runs alone. A review already claimed ([TICKET-0200](roadmap/ticket/TICKET-0200-detailing-the-claim-of-a-review.md)) is not returned.

It builds on `Transitions.ready`, `next` and `TaskReadiness` in `tools/task`. `next`, `start`, `review claim` and the derived `state` stay as they are (C4). Sets and Loops, with `--group` only those of the Group, are advanced before the set is collected, and a failing one stops `ready` as today (C5). The help texts of `ready` and `next` say what `ready` returns; the rows on `at-task` in `architecture/README.md` and `tools/CLAUDE.md` name it. `at-prompt-runner` is not changed: its loop uses `ready` in the next Task.

Tests, through the CLI: both actions and their order before Ready Tasks, also with `--format md` and `fields:`; the human's approvals and reviews still in `waiting-for-human`; `--group` with exits 0, 10, 11 and 14; overlapping outputs with a running Task, with a claimed review and between a due review and a Ready Task; a Task without outputs beside others, alone, while it runs, and in its Preflight; an approval beside it; the kind `waiting` for a Task held back by a Run of another Group.

## Clarifications

### C1 — 2026-12-31T01:51:03.548437493Z preflight [agent, detailing]

**Question**: Does ready mark a Task without declared outputs or hold it back? [detail]

**Answer**: It holds it back. A Task whose next Run is Execute and whose rendered outputs are empty is returned only while no other Run is active and none is in the set before it; it is then the only Run in the set. While such an Execute Run is active, ready returns no other Run. Its Preflight Run and its Quality check follow the ordinary rules. A Task held back is skipped and the walk goes on, so later Tasks may run before it.

**Why**: What ready returns can then be started at once as it is, which is what the set of Recovering from aborted Runs item 8 means already; a mark would leave the check against the running Tasks to the loop. Skipping, not stopping there, is how overlapping Tasks are treated.

### C2 — 2026-12-31T01:51:06.375303800Z preflight [agent, detailing]

**Question**: What do approvals and reviews mean for the conflict-free set of ready? [detail]

**Answer**: A review counts like a Run: its Task's outputs belong to the set, so a review or Ready Task whose outputs overlap with one before it is left out, and an Execute Run without declared outputs is not returned beside it. An approval is no Run: it takes no outputs, holds nothing back and is never held back, not even by an Execute Run without declared outputs. Approvals and reviews come first, in Planned Order among themselves, then the Ready Tasks in Planned Order.

**Why**: TICKET-0197 item 13 counts a Task under review as running and speaks of Runs only; item 2 has the loop approve without an Agent.

### C3 — 2026-12-31T01:51:09.495657975Z preflight [agent, detailing]

**Question**: What does ready --group answer when Runs of another Group hold its Tasks back? [detail]

**Answer**: The exit codes of next --group: 14 only for a running Task or claimed review of the Group, 11 when nothing of it is left, 10 otherwise. A Task of the Group held back by a Run of another Group, since one of the two is an Execute Run without declared outputs, is listed in waiting-for-human as kind waiting with waits-for and the reason, as for overlapping outputs. An open Blocker of any Group stops it.

**Why**: Interaction Modes in the Tools item 10 and TICKET-0200 item 3 decide it so for next; the Task would otherwise be missing from the answer without a word.

### C4 — 2026-12-31T01:51:12.456445074Z preflight [agent, detailing]

**Question**: Do next, start and review claim follow the rule on Tasks without declared outputs too? [Task]

**Answer**: No. Only ready does; the derived state in list and show stays ready as well.

**Why**: The rule stands under Parallel Mode in TICKET-0197 and the Task names only ready. next hands out one Task while nothing of its scope runs, and start claims what it is given.

### C5 — 2026-12-31T01:51:15.433609113Z preflight [agent, detailing]

**Question**: Does ready still produce Sets and expand Loops when approvals or reviews are due? [Task]

**Answer**: Yes, before it collects the set, limited to the Group with --group; a failing one stops it with exit 10 as today.

**Why**: next returns one step and can put the Loops off, ready has to fill the free places with everything that can run now; the stop on a failure is unchanged.

## History

- 2026-12-30T19:29:12.844454010Z r1 agent:meta create content — created
- 2026-12-31T01:50:50.183142112Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T01:51:03.548437493Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-31T01:51:06.375303800Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-31T01:51:09.495657975Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-31T01:51:12.456445074Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-31T01:51:15.433609113Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-31T01:51:34.493595237Z agent:coder log lifecycle — recorded in TICKET-0206: C1, C2, C3
- 2026-12-31T01:51:54.887641775Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-31T01:51:58.724801296Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Settled what at-task ready returns together and holds back (C1 to C5, TICKET-0206); description and inputs completed.; waiting for approval
- 2026-12-31T01:52:10.069069797Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T01:52:17.555237154Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T01:56:55.157562494Z agent:coder log lifecycle — ready returns approvals and reviews with action, takes --group and holds back a Task whose Execute Run has no declared outputs; ReadyCliTest added, the affected tests of tools/task green but for one test body being fixed; README and tools/CLAUDE.md updated
- 2026-12-31T02:02:07.615934805Z agent:coder log lifecycle — Full mvn verify green (2524 tests, 1 skipped); Markdown and help of ready checked in a scratch Workspace
- 2026-12-31T02:02:14.036114038Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-task ready returns an Agent's approvals and reviews with action before the Ready Tasks, takes --group with the exit codes of next --group, and returns a Task whose Execute Run has no declared outputs only as the one Run (TICKET-0206). Beyond the outputs look at Transitions.ready with RunSet, TaskReadiness.runsAlone and heldBack, agentSteps now shared with next, ReadyCliTest, and the changed tests in NextForAGroupCliTest (ready no longer lists the review as waiting) and ReviewClaimCliTest (its free Task now declares an output). ready checks no Preflight Pin, so start may still send a returned Task to draft.; waiting for review
- 2026-12-31T02:08:38.247847988Z r8 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0164
