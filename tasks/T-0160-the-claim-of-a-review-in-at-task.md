---
id: T-01MB46TENR1714AQ7XKE6BTCH1
handle: T-0160
type: task
title: The claim of a review in at-task
status: done
revision: 10
created: 2026-12-30T19:28:51.388642879Z
updated: 2026-12-30T23:55:38.698693688Z
author: agent:meta
refs:
  - id: T-01MB46TB35PSCQ20EKQKB6T90A
    rel: depends-on
    handle: T-0159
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
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: input
    handle: TICKET-0053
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
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: input
    handle: TICKET-0033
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
  - id: TICKET-01MB4MQQ7YDSP086PNKSGQ45GQ
    rel: detailed-by
    handle: TICKET-0200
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
  - name: t0053
    glob: roadmap/ticket/TICKET-0053-*.md
  - name: claim
    glob: roadmap/ticket/TICKET-0200-*.md
  - name: t0033
    glob: roadmap/ticket/TICKET-0033-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 7
  policy: v2
---
Build the part of [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) item 3 (input `t0197`) that belongs to `at-task`, on the Agent's review of [TICKET-0184](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 7 and [TICKET-0190](roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md): a Run claims the review of an `in-review` Task an Agent may review; the Run and a Lease are recorded while the status stays `in-review`. `review submit` and `blocker add` end the Run; `release` as `failed` counts an attempt and above the limit raises a Blocker, as `aborted` it counts none; an expired Lease is released as [TICKET-0013](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) item 4 says. While the claim is held, nobody else gets the review from `next`, and a Task under review counts as running for the overlap of outputs (item 13).

The command is `at-task review claim`; [TICKET-0200](roadmap/ticket/TICKET-0200-detailing-the-claim-of-a-review.md) (input `claim`) decides its form, its refusals, what `next` and `ready` answer, what ends the claim and how attempts count ([TICKET-0033](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 6). Runs that claimed a review are not the Task's own Runs for its Preflight Pin. A review in a session, without a claim, works as before.

It builds on the Lease of `common` and on `Recovery`, `Transitions` and `TaskReadiness` in `tools/task`. `types/task.schema.json`, `CONTEXT.md` (Lease, Review Run), `architecture/README.md` and `tools/CLAUDE.md` follow. The Prompt `review-task` and `at-prompt-runner` stay as they are; the review Run is T-0161.

Tests: a second claim is a conflict; every end of the Run; the expired Lease; `next` and `next --group` while a review is claimed; a Ready Task whose outputs overlap waits; each refusal of the claim; `review submit` by another Run and without one, also through `at-review submit`; the attempts of a review after failed Execute Runs; `redo`, `cancel` and `quality-check` on a claimed review.

## Clarifications

### C1 — 2026-12-30T23:29:36.648536144Z preflight [agent, detailing]

**Question**: What is the command that claims a review called, and what does it take? [detail]

**Answer**: at-task review claim <task> --revision <n> --run <Run> [--lease-minutes <m>]. --run is required, --revision is the Task's as for start, and the Lease lasts task.lease-minutes unless --lease-minutes says otherwise. It is no Agent Command: the prompt-runner calls it, as it calls release. It writes run, started and lease-until, the fields start writes, and a lifecycle line 'review claim'; the status stays in-review and no run-mode is recorded.

**Why**: The other review commands are review request, review list and review submit, and 'claim' is the word the tickets of the roadmap use for taking something under a Lease. A flag of start was the alternative, but start means a Run of a Stage that moves the Task to in-progress. A Run is required because only a Run needs the claim; a session reviews without one.

### C2 — 2026-12-30T23:29:39.673713860Z preflight [agent, detailing]

**Question**: When is a claim refused? [detail]

**Answer**: Exit 4 when another Run holds the review (named, with the end of its Lease) or the revision is stale. Exit 5 when the Task is not in-review, its review is the human's by the rule of TICKET-0190, a Quality check is pending on it, it has an open Blocker, its Group is disabled, or its outputs overlap with those of a running Task. Expired Leases are released first, as start does.

**Why**: These are the conditions start checks, applied to a review. The overlap has to hold in both directions: a review that starts while another Task is changing the same outputs would judge a moving state, which TICKET-0197 item 13 wants to prevent.

### C3 — 2026-12-30T23:29:42.743264621Z preflight [agent, detailing]

**Question**: What do next and ready answer while a review is claimed? [detail]

**Answer**: A claimed review counts as a running Task: next stops with exit 14 and names it in running, next --group only when it is in that Group; ready goes on handing out the Tasks whose outputs do not overlap with it and stops with exit 14 only when there are none. next hands out no review that review claim would refuse because of an overlap with a running Task of another Group; it goes on with the next item and, when nothing else is left, lists that Task as kind waiting with waits-for.

**Why**: next serves the sequential mode, in which one Run at a time is held; handing out another Task beside a running review would be Parallel Mode without its grant (TICKET-0197 item 9). A review handed out but refused at the claim would make the loop repeat the same step.

### C4 — 2026-12-30T23:29:45.687484859Z preflight [agent, detailing]

**Question**: Who may end a claimed review, and what about a review submit from another session? [detail]

**Answer**: review submit gets --run, by default common.run. A Run other than the one holding the claim is refused with exit 4. A caller without a Run is accepted as before and ends the claim. blocker add ends it whoever raises it, as for a running Task. redo releases it first as aborted, cancel ends it, and quality-check is refused with exit 5 while a review is claimed.

**Why**: release and consult already treat a missing Run this way, and the human must stay able to decide a review. A pending Quality check would refuse the review submit of the reviewer who is at work, and its start would overwrite the claim.

### C5 — 2026-12-30T23:29:48.845611037Z preflight [agent, detailing]

**Question**: Which attempts does a review Run count against? [detail]

**Answer**: Against the Task's one counter attempts, which starts at 0 for each review: every successful finish of Execute, review request and every review submit set it to 0. A failed release of a review Run adds one, and above task.attempts-limit it raises a Blocker; the Task stays in-review with it.

**Why**: TICKET-0033 item 6 decides that a successful Stage resets attempts, so that each gets its own; finish of Execute did so only before a Quality check. Without the reset one failed review after two failed Execute Runs would already raise a Blocker, and failed reviews would count against the rework.

### C6 — 2026-12-30T23:29:51.931552967Z preflight [agent, detailing]

**Question**: Is a review Run one of the Task's own Runs, whose changes to an input leave the Preflight Pin fresh? [Task]

**Answer**: No. Runs that claimed a review are left out of the Task's own Runs, so what a reviewer writes counts like a change by anybody else, as it does for a review in a session.

**Why**: The own Runs are the Preflight and Execute Runs, and CONTEXT.md says the review Run is no Stage of the Task. Its Run now appears in the Task's History, so without this rule it would be taken for an own one.

## History

- 2026-12-30T19:28:51.312880789Z r1 agent:meta create content — created
- 2026-12-30T23:29:17.766550176Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T23:29:36.648536144Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-30T23:29:39.673713860Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-30T23:29:42.743264621Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-30T23:29:45.687484859Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-30T23:29:48.845611037Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-30T23:29:51.931552967Z agent:coder log lifecycle — decision C6 [agent, detailing]
- 2026-12-30T23:32:05.402986180Z agent:coder log lifecycle — recorded in TICKET-0200: C1, C2, C3, C4, C5
- 2026-12-30T23:32:12.139466034Z r3 agent:coder refine content {description, outputs, inputs} — refined
- 2026-12-30T23:32:16.335189295Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled the command review claim, its refusals and ends, next and ready beside it and the attempts of a review, recorded them in TICKET-0200 and named it as an input.; waiting for approval
- 2026-12-30T23:32:34.977522168Z r5 agent:coder [awaiting-approval → draft] update content {description} — updated
- 2026-12-30T23:32:38.564297408Z agent:coder log lifecycle — The refine of the first Preflight Run wrote the description of T-0158 by mistake (a stale scratch file); this update puts T-0160's own back, with what C1 to C6 settled.
- 2026-12-30T23:32:55.301626210Z r6 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T23:32:57.241500542Z agent:coder log lifecycle — Preflight: nothing found; checked the restored description, inputs and outputs against C1 to C6, TICKET-0200, TICKET-0197 and the code
- 2026-12-30T23:33:02.317792542Z r7 agent:coder [in-progress → open] finish lifecycle — finished the Preflight: The second Preflight confirmed the restored description; nothing changed.
- 2026-12-30T23:33:13.977765136Z r8 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T23:37:33.912001653Z agent:coder log lifecycle — review claim, its ends, next/ready/overlap and the attempts built in tools/task with ReviewClaimCliTest; contract, schema, CONTEXT.md, README and tools/CLAUDE.md follow; next the full build
- 2026-12-30T23:48:10.653867884Z agent:coder log lifecycle — mvn verify green after the last change: 2371 tests, 0 failures, 1 skipped, 3:47 min
- 2026-12-30T23:48:17.713267555Z r9 agent:coder [in-progress → in-review] finish lifecycle — finished: at-task review claim holds the review of an in-review Task for a Run under a Lease; review submit, blocker add, release, cancel, redo and an expired Lease end it, and meanwhile the Task counts as running. Reviewer: look also at attempts, now reset by every successful Execute finish, review request and review submit (TICKET-0033 item 6), at next no longer handing out a review whose outputs a running Task of another Group shares, at review Runs left out of the own Runs in PreflightPins, and at the two Preflight Runs (the first refine wrote a wrong description, put back by update).; waiting for review
- 2026-12-30T23:55:38.696871241Z r10 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0158
