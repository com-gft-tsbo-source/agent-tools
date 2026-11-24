---
id: T-01M841PC8JHXZGB71XZ7NQDSMH
handle: T-0036
type: task
title: Move Run and Lease into common
status: done
revision: 5
created: 2026-11-23T11:12:09.509495100Z
updated: 2026-11-24T11:16:03.657046300Z
author: agent:meta
refs:
  - id: T-01M841PA82W49S9J7F7CZERZZ9
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md
  - name: detail-lease
    glob: architecture/roadmap/tickets/081-detailing-run-and-lease-in-common.md
  - name: recovery
    glob: architecture/roadmap/tickets/013-recovering-from-aborted-runs.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: detail-readiness
    glob: architecture/roadmap/tickets/079-detailing-readiness-in-common.md
  - name: detail
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/Lease.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/usecase/LeaseTest.java
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Move Run and Lease from the task Tool into common, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) item 3 decides (input `decision`) and [Detailing Run and Lease in common](architecture/roadmap/tickets/081-detailing-run-and-lease-in-common.md) details (input `detail-lease`, its items are the rules). The rules of Runs, outcomes, attempts and Leases are in [Recovering from aborted Runs](architecture/roadmap/tickets/013-recovering-from-aborted-runs.md) (input `recovery`). The roadmap Tool will reuse the Lease for tickets ([The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 8, 9, 13, input `contract`: the status `claimed`, the field `claimed`, a Lease length per kind renewed by `log`). Build like [Detailing Readiness in common](architecture/roadmap/tickets/079-detailing-readiness-in-common.md) did (input `detail-readiness`, `common/usecase/Readiness.java` beside it). A pure refactor: the behaviour of `at-task` is unchanged and its existing tests pass unchanged.

What to build:

- `com.gft.tsbo.agenttools.common.usecase.Lease` (081 items 1, 2, 3, 7): a pure class over a Document's frontmatter map (`Map<String, Object>`), built with a record `Lease.Fields(claimedStatus, releasedStatus, startField)`; `task` passes `in-progress`, `open`, `started`, roadmap's ticket will pass `claimed`, `open`, `claimed`. The names `run`, `lease-until` and `attempts` are fixed. It neither reads nor writes Documents. Operations: `claim(fm, run, now, length)` (claimed status, start field, `lease-until` = now plus length, `run` set or removed); `expired(fm, now)` (not before `lease-until`; an unparsable one counts as expired, a missing one does not); `release(fm, outcome, limit)` returning `Released(attempts, overLimit)` (released status, `attempts` raised for `failed` only, `run`, start field and `lease-until` removed); `end(fm)` (only those three removed, no attempt); `renew(fm, now, length)` (081 item 6). `Lease.OUTCOMES` is `aborted` and `failed`; the release line wording `released (<outcome>): <reason>` and the reason `lease expired` are constants of `Lease`.
- Renewal (081 item 6): `renew` sets `lease-until` to now plus the length when the node is in its claimed status, an expired but unreleased Lease included, and does nothing otherwise. The length is always passed by the caller; `common` knows no kinds and no config keys. `at-task log` does not call it.
- The release checks (081 item 8): `checkRelease(handle, fm, run)` throws the `ToolException`s `Recovery.release` throws today, word for word: not in the claimed status, "X is done, not in-progress." (exit 5, the status from `Fields.claimedStatus`); another Run than the recorded one, "X runs in RUN-1, not RUN-9." (exit 4). The check of `--outcome` (exit 2) moves with them.
- `task` (081 items 3, 4, 5): `Transitions.start` claims through `Lease`; `Recovery.release`, `releaseExpired` and `recover` release through it, the loop over the Tasks, the write through `context.change` and the History staying in `Recovery`; `Transitions.failedRun` is `release(fm, failed, limit)`; `finish` and `raiseBlocker` on a running Task call `end(fm)`. `task` adds its Blocker in the same edit when `overLimit`, with its wording unchanged ("Failed N times; last Run R: reason", "Failed N times; last: violations"). `Iteration.attempt` (no Run) stays as it is. `task.lease-minutes` and `task.attempts-limit` stay `task`'s config keys, passed in as length and limit.
- `tools/CLAUDE.md` (081 item 10): `Lease` in the line of `common`'s `usecase` package, and in the `task` paragraph that `Recovery` and `Transitions` claim and release through it.

Tests (081 item 9): `LeaseTest` in common covers claim (the fields, with and without a Run), expiry (before, exactly at `lease-until`, after, missing, unparsable), release `aborted` (no attempt) and `failed` (an attempt, over the limit), the two refusals, `end`, and renewal (claimed, not claimed, expired). No CLI changes, so no new `--format md` output; `task`'s tests, `RecoveryCliTest` above all, pass without edits.

The human runs 'Detail T-0036' before 'Work on T-0036' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15); this is that detail.

## History

- 2026-11-23T11:12:09.490974200Z agent:meta — created
- 2026-11-24T11:00:51.557087400Z agent:meta — updated description, inputs, outputs
- 2026-11-24T11:07:30.882405600Z agent:coder [open → in-progress] — started
- 2026-11-24T11:09:14.244025800Z agent:coder — common.usecase.Lease and LeaseTest written test-first (claim, expiry, release, checks, end, renew); green.
- 2026-11-24T11:11:37.117992600Z agent:coder — task claims, ends and releases through common's Lease (TaskListContext.LEASE): Recovery.release/releaseExpired/recover, Transitions.start/finish/failedRun/raiseBlocker; Blocker wording kept in task; tools/CLAUDE.md updated; mvn verify green, task tests unchanged.
- 2026-11-24T11:11:39.937382100Z agent:coder [in-progress → in-review] — finished: Run and Lease live in common.usecase.Lease (claim, expired, checkRelease, release, end, renew; Fields per type) with LeaseTest, and task's Recovery and Transitions go through it unchanged in behaviour; beyond the outputs, review Recovery.java, Transitions.java (start, finish, failedRun, raiseBlocker) and TaskListContext.LEASE.; waiting for review
- 2026-11-24T11:16:03.657046300Z human:tsbo [in-review → done] — approved in REVIEW-0040
