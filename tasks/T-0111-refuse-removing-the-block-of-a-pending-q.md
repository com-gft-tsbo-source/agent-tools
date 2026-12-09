---
id: T-01M9AHQCA7ZBHQM7FTZJKNT831
handle: T-0111
type: task
title: Refuse removing the block of a pending Quality check
status: done
revision: 9
created: 2026-12-08T10:03:27.967230400Z
updated: 2026-12-09T13:30:20.835308200Z
author: agent:meta
refs:
  - id: T-01M96HAYQMS2YNEMNNKERDQFRS
    rel: depends-on
    handle: T-0108
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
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
  - id: TICKET-01M96KSBZZV8090M47J2BXSMGM
    rel: input
    handle: TICKET-0145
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
  - id: TICKET-01M8S45QKDXVXCCJXP4VT5YXMB
    rel: input
    handle: TICKET-0121
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-5-review.md
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-{0143,0144,0145}-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: decisions
    glob: roadmap/ticket/TICKET-{0033,0121,0132}-*.md
outputs:
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/QualityCheckBlockCliTest.java
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Fix finding 1 of the P5 review (input `review`), decided by the human on 2026-12-08 as 'fix in P5', refusing the update.

1. `at-task update` with `quality-check: null` on a Task in `open · quality-check` (a pending Quality check after Execute) is refused with exit 5, and the message says the block can be removed once the check has run. Today `Planning.setQualityCheck` removes the block and keeps `stage: quality-check`, so `next` hands the Task out, `at-template render --task` fails with "No template 'null'" and `finish` is a Failed Run. Every other update of the block keeps its current behaviour; a merge that keeps a `template` stays allowed.
2. `at-task lint` reports a Task storing `stage: quality-check` on `open` without a `quality-check` block (a hand edit) as an error that stays, unlike the other off-rule Stages, which are warnings the next write removes: no Stage is right to repair to, and dropping the stage would run Execute again. The message names both ways out: give the Task a block again with `at-task update`, which keeps the check pending, or remove the stage by hand, which makes it an Execute Task. Reading and writing the status stay as they are (`TaskStatus.of` unchanged); decided by the human in the Preflight on 2026-12-08.
3. Add the tests Done when 1 lacks: the Preflight's `always` inherited from a Group's defaults and from a Loop's own block (a Group's defaults reach no Loop, finding 6), in `QualityCheckBlockCliTest`.

Work test-first: a failing CLI test for each item first. `at-task update --help` and the task contract name the refusal. Run `mvn verify`.

## History

- 2026-12-08T10:03:27.903878200Z r1 agent:meta create content — created
- 2026-12-08T10:11:51.939234500Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-08T10:16:08.860258700Z r3 agent:coder refine content {description} — refined
- 2026-12-08T10:16:12.057719100Z agent:coder log lifecycle — Preflight: lint reports open + stage quality-check without a block as an error that stays (no repair on write, TaskStatus.of unchanged); the human gives a block again or removes the stage by hand
- 2026-12-08T10:16:17.957969100Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled item 2 (lint error that stays, no repair on write) and named the Loop's own block for item 3.; waiting for approval
- 2026-12-08T10:16:40.682377400Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-08T10:16:54.160279100Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-08T10:29:55.461754300Z agent:coder log lifecycle — Tests first (3 red: update refusal, its help, lint error; the 2 always tests green on existing behaviour); Planning.update refuses quality-check null on a pending Quality check (exit 5), ReadModel.lint reports stage quality-check without a block as an error; contract and tools/CLAUDE.md updated
- 2026-12-08T10:35:29.831264600Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: update refuses quality-check null on a pending Quality check (exit 5) and lint reports stage quality-check without a block as an error no write repairs, with CLI tests for both and for the Preflight's always from a Group and a Loop; beyond the outputs a reviewer should look at Planning.update, ReadModel.lint (the lint error covers every stored stage quality-check without a block, not only on open) and the clause added to tools/CLAUDE.md.; waiting for review
- 2026-12-08T10:41:22.085512400Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0107
- 2026-12-09T13:30:20.835308200Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
