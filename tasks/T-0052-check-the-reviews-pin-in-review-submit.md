---
id: T-01M86XGCM0QR86KKF29MGVAQXN
handle: T-0052
type: task
title: Check the reviews Pin in review submit
status: open
revision: 3
created: 2026-11-24T13:56:42.257414600Z
updated: 2026-11-24T16:05:15.244779600Z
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
rework: 0
attempts: 0
blockers: []
order: 37.75
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/History.java
---
Build items 8-10 of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md) (input `decision`) in `at-task` and `at-review`, as [Detailing the review submit Pin check](architecture/roadmap/tickets/086-detailing-the-review-submit-pin-check.md) details them (input `detail`; its items are the rules where they amend 083, 085 and 042). Pins, their stamping and `resolve`'s `revision` are T-0051's, per [Detailing pins in common](architecture/roadmap/tickets/085-detailing-pins-in-common.md) (input `pins`); the checks before them are those of [Submitting a Review Report](architecture/roadmap/tickets/030-submitting-a-review-report.md), [Refusing an unsubmitted Review Report](architecture/roadmap/tickets/042-refusing-an-unsubmitted-review-report.md) and [The review Executable](architecture/roadmap/tickets/053-the-review-executable.md).

What to build on: `at-task review submit` is `Transitions.submitReview` (task `usecase`), wired in `TaskModule`; it reads the report through the port `Documents` (`Documents.Item` has `revision` and the raw `refs`, a Pin being the key `revision` of a ref; `Pins` in `common` reads it), and its writes go through `change(t, t.revision(), ...)` without checking the Task's revision. Task History is `task.domain.History` (`append`, `entries`); `at-task log` appends through `DocumentStore.amend` without raising the revision. `at-review submit` is `doc`'s `Reviews.submit`; it reads the Task through the port `Tasks` (`Tasks.Task(id, handle, state)`, adapter `AtTaskTasks`) and calls `Tasks.submitReview(task, report)` after submitting a draft through `Lifecycle`, which raises the report's revision. `at-review create` already stamps the `reviews` Pin (`DocumentStore.normalisedRefs`). Conflicts are `Problem.conflict` (see `Revisions.require`).

What to build (086's items):

1. History marker: every write that raises a Task's revision writes `rN` right after the instant (`- <instant> r7 <author> ...`), `created` included; a `log` line has none; `History.entries` and every reader of a line treat it as optional.
2. `at-task review submit <T> --report <R> --revision <n>`, `--revision` required (`components/parameters/Revision`). Checks in order: in-review, R exists, type, `reviews` ref to T, status, R's revision (exit 4 via `Revisions.require`), Pin present (exit 5), Pin equal to T's revision (exit 4), then verdict and review mode.
3. No Pin (exit 5): `REVIEW-0003 has no Pin on its reviews ref to T-0052; add "revision: 9" to that ref, then: at-review revise REVIEW-0003 --revision 2`; the problem carries `revision` (R's) only.
4. Stale Pin (exit 4): `REVIEW-0003 is pinned at T-0052 revision 7, which is now at 9; read what changed, renew the Pin ("revision: 9" on its reviews ref), then: at-review revise REVIEW-0003 --revision 3`; fields `pinned`, `current`, `history` (the History lines after the last line marked at or below the Pin, oldest first, `log` lines included); `--format md` shows the message and the lines as a list.
5. agent+human stays strict: the Agent's link raises T's revision, so the human's report needs its Pin renewed afterwards.
6. `at-review submit`: `Tasks.Task` gains `revision`; after the in-review check and before anything is written, no Pin is exit 5 with the hint of item 3, a Pin unequal to T's revision exit 4 with `pinned` and `current`, the message naming `at-task show <T>` for the History. `doc` never parses Task History.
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
