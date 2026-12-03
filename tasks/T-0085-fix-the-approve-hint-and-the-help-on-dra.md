---
id: T-01M8Y59R6J0EKZKD8QTBCW1X4X
handle: T-0085
type: task
title: Fix the approve hint and the help on drafts and reopen-to
status: draft
revision: 1
created: 2026-12-03T14:35:25.302835000Z
updated: 2026-12-03T14:35:25.302835000Z
author: agent:meta
refs:
  - id: T-01M8S4EP5B25EPNHTNS1NMJ1H9
    rel: depends-on
    handle: T-0077
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-3-review.md
  - name: decisions
    glob: docs/review-report/REVIEW-0079-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: existing-tasks
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: detailing-template
    glob: roadmap/ticket/TICKET-0131-*.md
outputs:
  - path: prompts/preflight-task.md
  - path: tools/template/src/test/java/com/gft/tsbo/agenttools/template/PreflightPromptCliTest.java
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Fix findings 4, 5 and 6 of the P3 review (input `review`), decided as proposed in REVIEW-0079 (input `decisions`). Read `tools/CLAUDE.md` before you start.

## Scope

1. **The approve hint of `preflight-task`** (finding 4, Drift row 12): step 4 of `prompts/preflight-task.md` asks the human for `approve --revision <n>` "with `n` the revision after your last `refine`", but `finish` writes a revision of its own, so the hint is always one too low and the approve fails with exit 4. Say instead that `n` is the revision `finish` wrote (in its output and in the Task's frontmatter). Step 5's refusal hint ("the human approves it with … --revision <n>") follows the same wording.
2. **`create --draft`'s help** (finding 5, Drift row 13): `tools/task/src/main/resources/openapi.yaml` says a draft is one "next never hands … out" that "a human details … and releases … with approve", and that a Task "with a preflight block" is created as a draft. Since [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 1 (input `decision`) every Task with a prompt has the Preflight by default, resolved when it is read ([Detailing T-0072](roadmap/ticket/TICKET-0131-detailing-t-0072-the-preflight-task-temp.md), input `detailing-template`). Say so in `create`'s description, and that `--draft` alone gives a draft that `next` hands out for its Preflight Run; only a draft without a Preflight (`--draft --no-preflight`, a human's) waits for the human's `approve` ([The Preflight in P3](roadmap/ticket/TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) item 3, input `existing-tasks`). Check the flag texts of `--draft` and `--preflight` against the same rule.
3. **`reopen-to` in the help** (finding 6, Drift row 14): [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) item 6 (input `drafts`) makes `reopen-to: draft|open` a core field of a Review Report, but no help text names it. Add one sentence to `at-task review submit` (task `openapi.yaml`) and to `at-review create` (doc `openapi.yaml`, where `--field` reads "Fields a Workspace Type Extension adds"): a changes-requested report sends the Task back to `open` by default, or to `draft` for a new Preflight with `--field reopen-to=draft`. A dedicated `--reopen-to` flag is deferred to P3b and not part of this Task.

## Tests

- `PreflightPromptCliTest`: the rendered approve hint names the revision `finish` wrote (extend `$TheBuiltInTemplate#theApproveHintComesOnlyUnderApproveHuman` or add one).
- The startup checks of `task` and `doc` still pass with the changed contract texts; `--help` of `create`, `review submit` and `at-review create` shows the new sentences.
- `mvn verify` is green.

## History

- 2026-12-03T14:35:25.230080100Z r1 agent:meta create content — created
