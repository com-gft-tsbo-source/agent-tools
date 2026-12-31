---
id: T-01MB46TM3WBDR03JQMFW1PN7CB
handle: T-0161
type: task
title: The review Run
status: done
revision: 8
created: 2026-12-30T19:28:56.961340425Z
updated: 2026-12-31T00:11:33.987777995Z
author: agent:meta
refs:
  - id: T-01MB46TENR1714AQ7XKE6BTCH1
    rel: depends-on
    handle: T-0160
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
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: input
    handle: TICKET-0155
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQB18DDZ6DF9GWZDH894882
    rel: input
    handle: TICKET-0165
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4MQQ7YDSP086PNKSGQ45GQ
    rel: input
    handle: TICKET-0200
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
  - name: t0155
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: t0165
    glob: roadmap/ticket/TICKET-0165-*.md
  - name: t0200
    glob: roadmap/ticket/TICKET-0200-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: types/run.schema.json
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) item 3 (input `t0197`) in `at-prompt-runner run --task`, on the claim of the Task before this one and the Runs of [TICKET-0155](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) and [TICKET-0165](roadmap/ticket/TICKET-0165-detailing-the-runs-of-at-prompt-runner.md): an `in-review` Task whose review an Agent may do gets a fresh session with the Prompt `review-task`, as author `agent:reviewer`; the outcome is what the reviewer did (`review submit` finished, `blocker add` blocked), else the Run is released; the Run record has the stage `review`. The claim is `at-task review claim` ([TICKET-0200](roadmap/ticket/TICKET-0200-detailing-the-claim-of-a-review.md), input `t0200`), and the Prompt is rendered after it, since the claim raises the revision the Review Report is pinned to. A Task whose review is the human's is refused as today (exit 5, no Run recorded).

`architecture/README.md` and `tools/CLAUDE.md` describe the review Run where they describe `run --task`.

Tests, with the `stub` adapter: an approving and a rejecting review, a Blocker, an end without a verdict up to the Blocker above the limit, a timeout, the record's stage, a refused human's review, a Prompt that does not render, a Command Task under review; in `at-task` the flag `--run` of `review submit`. The end-to-end tests go into `assembly`, the unit tests into `prompt-runner`.

## Clarifications

### C1 — 2026-12-30T23:58:22.347342887Z preflight [agent, detailing]

**Question**: In which order does run --task claim the review and render its Prompt, and what happens when it does not render? [Task]

**Answer**: It claims first (at-task review claim) and renders after that. When the render fails, the claim is released as aborted, the command ends with the render's own exit code, no Run record is written, and the Run's directory stays, so that its Handle, which the History now names, is not given to another Run.

**Why**: The claim raises the Task's revision, and review submit refuses a Review Report pinned to an older one, so a Prompt rendered before the claim names a stale revision. Claiming first also makes the refusal of a human's review come before anything else, with exit 5 also for a Task without a template. A Stage still renders first.

### C2 — 2026-12-30T23:58:25.261256400Z preflight [agent, detailing]

**Question**: Which Task gets a review Run, and with which role, access level and time limit? [Task]

**Answer**: Every Task that is in-review with no Quality check pending, a Command Task included, which then gets an Agent and not its command; a pending Quality check stays a Run of its Stage as today. Whether an Agent may do the review is the answer of review claim alone. The author is agent:reviewer, the access level that of the role reviewer in the config, the time limit prompt-runner.timeout or the variable run-timeout of the Task, and the Lease follows it as for a Stage.

**Why**: One rule for whose review it is, kept in at-task; the role follows from the author TICKET-0197 names, as the role of a Stage gives both today, and run-timeout already covers every Stage.

### C3 — 2026-12-30T23:58:28.229277237Z preflight [agent, detailing]

**Question**: How does the runner tell how a review Run ended, since the status can stay in-review? [Task]

**Answer**: By the first line of the Run after its last review claim in the Task's History whose operation ends the claim: review submit is finished, whatever the verdict; blocker add is blocked; release, expire, recover, redo and cancel by somebody else are aborted, or failed for a release as failed. Other lines, such as log, end nothing. Without such a line the Run is released: failed when the Agent just ended or timed out, aborted as for a Stage.

**Why**: A line that leaves in-progress, the rule of a Stage, does not exist here: blocker add, release and the first approval under agent+human keep the status. Reading only what follows the claim keeps lines of an equally named Run of another clone out, since runs/ is not shared.

### C4 — 2026-12-30T23:58:31.193695868Z preflight [agent, detailing]

**Question**: Which tests does the Task add, and where? [Task]

**Answer**: End-to-end tests with the stub adapter in assembly, in a class of their own beside RunTaskTest: approval, changes requested, Blocker, an end without a verdict up to the Blocker above the limit, timeout, the record with stage review and the Prompt of the claimed revision, a human's review refused without a Run, a render that fails, a Command Task. Unit tests of the judging in RunEndingTest and of the steps in RunTaskTest of prompt-runner. In at-task one test for the explicit flag --run of review submit, which the review of T-0160 found missing.

**Why**: TICKET-0165 item 6 puts the end-to-end tests of run into assembly and unit tests with fake ports into prompt-runner. The review Run relies on the Run that review submit names.

## History

- 2026-12-30T19:28:56.848108801Z r1 agent:meta create content — created
- 2026-12-30T23:58:01.313573890Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T23:58:22.347342887Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-30T23:58:25.261256400Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-30T23:58:28.229277237Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-30T23:58:31.193695868Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-30T23:58:49.334093659Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-30T23:58:52.711500679Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: the claim comes before the render (C1), the Tasks, role and time limit of a review Run (C2), how its end is read (C3) and the tests (C4) settled; TICKET-0200 added as input; waiting for approval
- 2026-12-30T23:58:57.944650409Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T23:59:11.936603480Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T00:02:25.530373345Z agent:coder log lifecycle — review Run built in run --task with unit tests and the end-to-end RunReviewTest in assembly; the --run flag of review submit tested; docs next
- 2026-12-31T00:06:28.266149718Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-prompt-runner run --task holds the review Run of an in-review Task an Agent may review: claim, then render, a new session as agent:reviewer, judged by the History lines after the claim, recorded with the stage review; full mvn verify green. Beyond the outputs, look at RunTask.review, RunEnding.recordedOfReview, RunReviewTest in assembly, the --run test in ReviewClaimCliTest, and the rows in architecture/README.md and tools/CLAUDE.md; waiting for review
- 2026-12-31T00:11:33.986028354Z r8 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0159
