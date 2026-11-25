---
id: T-01M86XGCM0QR86KKF29MGVAQXN
handle: T-0052
type: task
title: Check the reviews Pin in review submit
status: done
revision: 10
created: 2026-11-24T13:56:42.257414600Z
updated: 2026-11-25T07:53:27.582995000Z
author: agent:meta
refs:
  - id: T-01M86XG030EQDD2S0Q2RF35TQT
    rel: depends-on
    handle: T-0051
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md
  - name: detail
    glob: architecture/roadmap/tickets/086-detailing-the-review-submit-pin-check.md
  - name: pins
    glob: architecture/roadmap/tickets/085-detailing-pins-in-common.md
  - name: review-exe
    glob: architecture/roadmap/tickets/053-the-review-executable.md
  - name: submit
    glob: architecture/roadmap/tickets/030-submitting-a-review-report.md
  - name: refusing
    glob: architecture/roadmap/tickets/042-refusing-an-unsubmitted-review-report.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: renewing
    glob: architecture/roadmap/tickets/088-renewing-a-stale-review-pin.md
  - name: errors
    glob: architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md
rework: 0
attempts: 0
blockers:
  - id: B1
    question: 'Two points of 086 contradict the code. (1) Item 4: --format md cannot
      show the History lines; a problem is always printed as JSON on stderr, in every
      format (Cli.fail), so only the history field carries them. Recommendation: drop
      the md part, no change in common. (2) Items 3/4 hint ''at-review revise R'',
      but revise works only on a draft, and at-task review submit only accepts a report
      in review or approved; renewing such a Pin needs rework (review -> draft) or
      supersede (approved -> new draft with the refs and pins copied), both human
      commands. Recommendation: the hint follows R''s status: draft (met only by at-review
      submit, before it submits) ''add revision: c to that ref, then at-review revise
      R --revision n''; review ''at-review rework R --revision n, add revision: c
      to that ref, then at-review revise''; approved ''at-review supersede R --revision
      n and renew the Pin in the new draft''. Same wording in at-review submit.'
    raised-by: agent:coder
    raised: 2026-11-24T16:15:23.568151300Z
    answer: 'As recommended, recorded in Renewing a stale review Pin (088) and Errors
      as JSON, reports in the requested format (087): no md rendering of the refusal,
      its History stays in the problem''s history field; the hint to renew a Pin follows
      R''s status (draft: revise; review: rework, then revise; approved: supersede).
      The lint/validate side of 087 is T-0055, not this Task.'
    resolved-by: human:tsbo
    resolved: 2026-11-24T16:25:09.812044200Z
order: 37.75
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/History.java
---
Build items 8-10 of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md) (input `decision`) in `at-task` and `at-review`, as [Detailing the review submit Pin check](architecture/roadmap/tickets/086-detailing-the-review-submit-pin-check.md) details them (input `detail`; its items are the rules where they amend 083, 085 and 042), as amended by [Renewing a stale review Pin](architecture/roadmap/tickets/088-renewing-a-stale-review-pin.md) (input `renewing`: no md rendering of a refusal, the hint by the report's status) after the Blocker B1. Pins, their stamping and `resolve`'s `revision` are T-0051's, per [Detailing pins in common](architecture/roadmap/tickets/085-detailing-pins-in-common.md) (input `pins`); the checks before them are those of [Submitting a Review Report](architecture/roadmap/tickets/030-submitting-a-review-report.md), [Refusing an unsubmitted Review Report](architecture/roadmap/tickets/042-refusing-an-unsubmitted-review-report.md) and [The review Executable](architecture/roadmap/tickets/053-the-review-executable.md).

What to build on: `at-task review submit` is `Transitions.submitReview` (task `usecase`), wired in `TaskModule`; it reads the report through the port `Documents` (`Documents.Item` has `revision` and the raw `refs`, a Pin being the key `revision` of a ref; `Pins` in `common` reads it), and its writes go through `change(t, t.revision(), ...)` without checking the Task's revision. Task History is `task.domain.History` (`append`, `entries`); `at-task log` appends through `DocumentStore.amend` without raising the revision. `at-review submit` is `doc`'s `Reviews.submit`; it reads the Task through the port `Tasks` (`Tasks.Task(id, handle, state)`, adapter `AtTaskTasks`) and calls `Tasks.submitReview(task, report)` after submitting a draft through `Lifecycle`, which raises the report's revision. `at-review create` already stamps the `reviews` Pin (`DocumentStore.normalisedRefs`). Conflicts are `Problem.conflict` (see `Revisions.require`).

What to build (086's items):

1. History marker: every write that raises a Task's revision writes `rN` right after the instant (`- <instant> r7 <author> ...`), `created` included; a `log` line has none; `History.entries` and every reader of a line treat it as optional.
2. `at-task review submit <T> --report <R> --revision <n>`, `--revision` required (`components/parameters/Revision`). Checks in order: in-review, R exists, type, `reviews` ref to T, status, R's revision (exit 4 via `Revisions.require`), Pin present (exit 5), Pin equal to T's revision (exit 4), then verdict and review mode.
3. No Pin (exit 5): `REVIEW-0003 has no Pin on its reviews ref to T-0052; ` and the hint of 088 item 2 by R's status (draft: `add "revision: 9" to its reviews ref, then: at-review revise REVIEW-0003 --revision 2`; review: rework, then revise; approved: supersede); the problem carries `revision` (R's) only.
4. Stale Pin (exit 4): `REVIEW-0003 is pinned at T-0052 revision 7, which is now at 9; read what changed, ` and the hint of 088 item 2; fields `pinned`, `current`, `history` (the History lines after the last line marked at or below the Pin, oldest first, `log` lines included). A problem is JSON on stderr in every format ([Errors as JSON, reports in the requested format](architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md)); its lint side is T-0055, not this Task.
5. agent+human stays strict: the Agent's link raises T's revision, so the human's report needs its Pin renewed afterwards.
6. `at-review submit`: `Tasks.Task` gains `revision`; after the in-review check and before anything is written, no Pin is exit 5 with the hint of item 3 (a draft here: `revise`), a Pin unequal to T's revision exit 4 with `pinned` and `current`, the message naming `at-task show <T>` for the History. `doc` never parses Task History.
7. `at-review submit` passes R's revision after its own submit (the stored one for `review` or `approved`): `Tasks.submitReview(task, report, revision)`, `AtTaskTasks` passing `revision`; the test contract `fake-at-task.yaml` and `FakeTaskModule` take it.
8. `at-review create`: no code; tests only (item 10).
9. The description of `at-task resolve` in the task contract: `log` raises no revision, every other write does.
10. Docs: `tools/CLAUDE.md` and `architecture/README.md` show `review submit` with `--revision`; the descriptions of `review.submit` in both contracts name the Pin check.

Tests (086 item 10): `TaskCliTest.ReviewSubmit` (reports carry a Pin and `--revision` is passed; a stale R revision, a missing Pin, a stale Pin whose `history` includes a `log` line, and its `--format md`); the History marker written by transitions and `created`, absent on `log`, and old lines without it still read; `ReviewCliTest.Submit` (a missing and a stale Pin refused before anything is written, the revision passed on after a draft's submit and for a reviewed report); `at-review create` stamping a Task revision other than 1 (a setter in `FakeTaskModule`); `ReviewExecutableCliTest` end to end, including a stale Pin; `agentPlusHumanNeedsTheAgentFirstAndTheHumanLast` and `aHumanReviewNeedsAHumansReportAndASecondSubmitLinksIt` renewing the human's Pin. Existing tests change only where 083 and 086 change behaviour; name each in the finish summary.

Outputs: the two contracts are what reviewers and the review Prompts rely on; `History.java` carries the marker format. No ADR, no new term.

## History

- 2026-11-24T13:56:42.240507900Z agent:meta — created
- 2026-11-24T13:57:02.124191600Z agent:meta — moved after T-0051
- 2026-11-24T16:05:15.244779600Z agent:meta — updated description, inputs, outputs
- 2026-11-24T16:09:08.373044000Z agent:coder [open → in-progress] — started
- 2026-11-24T16:15:21.907133100Z agent:coder — History marker rN (History.append/revisionOf/since, all callers), HistoryTest and TaskDomainTest; TaskCliTest call sites pinned with --revision, new ReviewSubmit cases written (red); at-task review submit not built yet
- 2026-11-24T16:15:23.569162600Z agent:coder [in-progress → open] — blocker raised: Two points of 086 contradict the code. (1) Item 4: --format md cannot show the History lines; a problem is always printed as JSON on stderr, in every format (Cli.fail), so only the history field carries them. Recommendation: drop the md part, no change in common. (2) Items 3/4 hint 'at-review revise R', but revise works only on a draft, and at-task review submit only accepts a report in review or approved; renewing such a Pin needs rework (review -> draft) or supersede (approved -> new draft with the refs and pins copied), both human commands. Recommendation: the hint follows R's status: draft (met only by at-review submit, before it submits) 'add revision: c to that ref, then at-review revise R --revision n'; review 'at-review rework R --revision n, add revision: c to that ref, then at-review revise'; approved 'at-review supersede R --revision n and renew the Pin in the new draft'. Same wording in at-review submit.
- 2026-11-24T16:25:09.812044200Z human:tsbo — blocker B1 resolved: As recommended, recorded in Renewing a stale review Pin (088) and Errors as JSON, reports in the requested format (087): no md rendering of the refusal, its History stays in the problem's history field; the hint to renew a Pin follows R's status (draft: revise; review: rework, then revise; approved: supersede). The lint/validate side of 087 is T-0055, not this Task.
- 2026-11-24T16:25:30.273725400Z agent:meta — updated description, inputs
- 2026-11-24T16:25:38.979513400Z agent:coder [open → in-progress] — started
- 2026-11-24T16:33:07.485814000Z agent:coder — at-task review submit: --revision, Pin present/equal checks with the History since the Pin and the hint by status (088); at-review submit: Tasks.Task revision, its own Pin check before writing, the report's revision passed on; FakeTaskModule revision; TaskCliTest, ReviewCliTest, ReviewExecutableCliTest green
- 2026-11-24T16:36:02.579289600Z agent:coder — contracts (task review.submit revision and description, resolve wording; doc review.submit), CONTEXT.md History, architecture/README.md, tools/CLAUDE.md; mvn verify green; md output of review submit (at-task, at-review) and show checked in a scratch Workspace
- 2026-11-24T16:36:05.598820300Z r9 agent:coder [in-progress → in-review] — finished: Review submit checks the reviews Pin as 083, 086 and 088 decide: History lines record rN, at-task review submit takes the report's --revision and refuses a missing Pin (5) or one unequal to the Task's revision (4, with pinned, current and the History since), at-review submit checks the same before writing and passes the report's revision after its submit. For review beyond the outputs: the planning changes made on the Blocker (tickets 087 and 088, Amended-by notes on 005, 029 and 086, map, phase file, new T-0055); the renewal hint is written twice, in Transitions.renewal (task) and Reviews.renewal (doc), since two Tools share no code; at-review checks the Pin in every status, not only for a draft; the revision a History line records is the stored one plus 1, taken in TaskListContext.edited; review.submit declares its revision inline, because the shared Revision parameter describes the Task's; History.since lists every line when none is marked at or below the Pin (Tasks written before the marker); existing tests changed: TaskCliTest (review helper pinned, --revision on every review submit, agentPlusHumanNeedsTheAgentFirstAndTheHumanLast now expects exit 4 and renews the human's Pin, aRunAfterAFailedRunCountsChangesSinceTheFirstStart and RecoveryCliTest.startWritesFixedWidthTimestamps match the marker), HistoryTest and TaskDomainTest (append takes the revision), ReviewCliTest (the recorded call carries the revision), ReviewExecutableCliTest.reviewSubmitNamesAtDocForADraft (--revision); aHumanReviewNeedsAHumansReportAndASecondSubmitLinksIt is unchanged, since in a human review no Agent link raises the revision.; waiting for review
- 2026-11-25T07:53:27.582995000Z r10 human:tsbo [in-review → done] — approved in REVIEW-0043
