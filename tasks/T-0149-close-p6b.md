---
id: T-01MB139ZSCECG87XJCR7PRGFQ0
handle: T-0149
type: task
title: Close P6b
status: done
revision: 14
created: 2026-12-29T14:29:42.832367920Z
updated: 2026-12-30T18:59:04.861692309Z
author: agent:meta
refs:
  - id: T-01MB139V141TZHFG80PT80JEQA
    rel: depends-on
    handle: T-0148
  - id: T-01MB30BCTECF4MJ6RF2030C1G6
    rel: depends-on
    handle: T-0154
  - id: T-01MB432EVXR3T4A6AHH9A6H8XW
    rel: depends-on
    handle: T-0155
  - id: REVIEW-01MB3CH65JT8RA190AX9VGW458
    rel: input
    handle: REVIEW-0150
    via:
      - id
    pins:
      preflight:
        revision: 2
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
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: input
    handle: TICKET-0070
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYGQRKESWS4SEEJ6HS0
    rel: input
    handle: TICKET-0073
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYGZR8ATRJQ4XA389N4
    rel: input
    handle: TICKET-0069
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
group: p6b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-6b-review.md
  - name: plan-rules
    glob: roadmap/ticket/TICKET-0069-*.md
  - name: next-phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: vision
    glob: architecture/VISION.md
  - name: verdict
    id: REVIEW-0150
  - name: tracker
    glob: docs/agents/issue-tracker.md
outputs:
  - path: architecture/roadmap/phase-6b-interaction-modes.md
  - path: architecture/roadmap/reviews/phase-6b-review.md
  - path: architecture/roadmap/phase-7-orchestration-tools.md
  - path: architecture/VISION.md
  - path: CLAUDE.md
  - path: architecture/README.md
  - path: architecture/roadmap/phase-9-prompts-and-running-agents.md
  - path: architecture/roadmap/phase-10-coding-and-review.md
  - path: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
  - path: plugins/core/skills/setup-matt-pocock-skills/ADAPTATIONS.md
  - path: patches/setup-matt-pocock-skills.patch
rework: 0
attempts: 0
blockers:
  - id: B1
    question: 'Everything that needs no human is done. The Transformation Plan needs
      the Group p6b (finding 1), and only the human supersedes an approved Plan: please
      run dist/bin/at-doc supersede PLAN-0004 --revision 4. I then edit, revise and
      submit the new draft, which you approve after this Task''s review.'
    raised-by: agent:meta
    raised: 2026-12-30T18:55:32.079017853Z
    answer: PLAN-0004 is superseded by the draft PLAN-0005
    resolved-by: human:brunko
    resolved: 2026-12-30T18:56:38.927878641Z
task-type: group-close
preflight-validation:
  revision: 7
  policy: v2
---
Close P6b as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`), with the outcomes the human decided for the findings of `architecture/roadmap/reviews/phase-6b-review.md` (input `review`): REVIEW-0150 (input `verdict`) accepted all of them as proposed. No code changes.

1. Carry out the findings to be fixed here, give the deferred ones to their phase files and fill the Decision lines of the review file. Finding 4: the human adds `verify` as a required status check to the ruleset `to-main`; check with `gh api` that it is active before recording it as fixed. Finding 9: bring the setup skill's tracker doc up to its installed copy (input `tracker`), without the link to this repository's ticket, record it in `ADAPTATIONS.md` and run `scripts/skills/refresh.sh`. Finding 11 is done in T-0155.
2. P7's phase file (input `next-phase`) says that the loop needs a review Run for a Task without the human, which `at-prompt-runner run` does not have ([Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 16, input `decision`).
3. When everything that needs no human is done, raise one Blocker asking the human for `! dist/bin/at-doc supersede <Plan> --revision <n>` on the approved Transformation Plan (PLAN-0004 when this was written), as [The framework's Transformation Plan](roadmap/ticket/TICKET-0069-the-framework-s-transformation-plan.md) (input `plan-rules`) says. Then edit the draft: the Group `p6b: P6b - Interaction Modes` between `p6` and `p7`, depending on `p6`, goal and scope from the phase file (input `phase`); `p7` depends on `p6b`; its `derives-from` ref names this Task. Record it with `at-doc revise`, check it with `at-doc lint` and `at-doc submit` it; the human approves it after this Task's review.
4. The phase file gets its Status line, `CLAUDE.md`'s State line and VISION's phase table (input `vision`) say that P6b is done and reviewed.

No Task details the next phase: 'Detail P7' (T-0136) waits for this one in the Group `p7`. Checks: `at-task lint`, `at-roadmap lint` and `at-doc lint` are clean, `scripts/skills/check.sh` passes, and every relative link written resolves. The finish summary names the draft and the command that approves it.

## Clarifications

### C1 — 2026-12-30T18:51:16.704830814Z preflight [agent, grilling]

**Question**: Finding 4: does the CI check verify become required for a merge, or does it stay as it is? [Task]

**Answer**: Required: the human adds verify as a required status check to the ruleset to-main, which so far only requires a PR; this Task checks that it is active and records finding 4 as fixed in P6b

**Why**: tools/CLAUDE.md relies on a green main; a PR waits about 3 minutes

### C2 — 2026-12-30T18:51:19.833789260Z preflight [agent, grilling]

**Question**: Which outputs and inputs do the findings 6, 8 and 9 add to the Task? [Task]

**Answer**: Outputs: architecture/README.md, the phase files of P9 and P10, issue-tracker-agent-tools.md and ADAPTATIONS.md of the setup skill and its patch; inputs: REVIEW-0150 and docs/agents/issue-tracker.md; scripts/skills/check.sh joins the checks

**Why**: The findings change these files, and the Task did not name them

## History

- 2026-12-29T14:29:42.788832375Z r1 agent:meta create content — created
- 2026-12-30T08:16:40.702665012Z r2 agent:meta update content {depends-on} — updated
- 2026-12-30T09:58:42.260324225Z r3 agent:meta update content {task-type} — updated
- 2026-12-30T18:23:23.553166271Z r4 agent:meta update content {depends-on} — updated
- 2026-12-30T18:46:16.235739517Z r5 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-30T18:51:16.704830814Z agent:meta log lifecycle — decision C1 [agent, grilling]
- 2026-12-30T18:51:19.833789260Z agent:meta log lifecycle — decision C2 [agent, grilling]
- 2026-12-30T18:51:28.498813411Z r6 agent:meta refine content {description, outputs, inputs} — refined
- 2026-12-30T18:51:33.813542135Z r7 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled finding 4 (verify becomes a required check) and added the outputs and inputs of the findings 6, 8 and 9; waiting for approval
- 2026-12-30T18:54:20.851681138Z r8 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T18:54:34.358441129Z r9 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-30T18:55:28.454434688Z agent:meta log lifecycle — Carried out the findings 2 to 9 of the P6b review, filled every Decision line, wrote the Status line, CLAUDE.md's State line and VISION's row; the ruleset to-main requires verify since 2026-12-30T18:53Z; at-task, at-roadmap and at-doc lint clean, check.sh passes, every relative link resolves. Left: the Plan
- 2026-12-30T18:55:32.081305990Z r10 agent:meta [in-progress → open] blocker add lifecycle — blocker raised: Everything that needs no human is done. The Transformation Plan needs the Group p6b (finding 1), and only the human supersedes an approved Plan: please run dist/bin/at-doc supersede PLAN-0004 --revision 4. I then edit, revise and submit the new draft, which you approve after this Task's review.
- 2026-12-30T18:56:38.929623773Z r11 human:brunko blocker resolve lifecycle — blocker B1 resolved: PLAN-0004 is superseded by the draft PLAN-0005
- 2026-12-30T18:56:50.932332695Z r12 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-30T18:57:21.937447130Z agent:meta log lifecycle — PLAN-0005 has the Group p6b between p6 and p7, p7 depends on it; revised and submitted; the review file and the phase file name it
- 2026-12-30T18:57:27.480733712Z r13 agent:meta [in-progress → in-review] finish lifecycle — finished: P6b is closed: all findings of its review carried out as accepted in REVIEW-0150, P7 has the deferred one and the open points; the draft Plan PLAN-0005 with the Group p6b is submitted, and the human approves it after this Task's review with: dist/bin/at-doc approve PLAN-0005 --revision 3. For the review, beyond the outputs: docs/transformation-plan/PLAN-0005-agent-tools-framework.md, and VISION's step 5, which now names at-prompt-runner next.; waiting for review
- 2026-12-30T18:59:04.861158401Z r14 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0152
