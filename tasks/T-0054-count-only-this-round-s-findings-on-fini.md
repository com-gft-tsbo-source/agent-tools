---
id: T-01M86XGGZ1DHESJ1X86MMB68QZ
handle: T-0054
type: task
title: Count only this round's Findings on finish
status: done
revision: 6
created: 2026-11-24T13:56:46.706384800Z
updated: 2026-11-25T13:16:58.015893700Z
author: agent:meta
refs:
  - id: T-01M841PEEBKY3TWK0J8TB8SQZK
    rel: depends-on
    handle: T-0037
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md
  - name: detail
    glob: architecture/roadmap/tickets/091-detailing-which-findings-finish-counts.md
  - name: outputs
    glob: architecture/roadmap/tickets/041-outputs-as-a-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: tools
    glob: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
order: 37.9375
outputs:
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/History.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/TaskCliTest.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/domain/HistoryTest.java
  - path: tools/CLAUDE.md
---
Build item 12 of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md) (input `decision`) in `at-task`, as [Detailing which Findings finish counts](architecture/roadmap/tickets/091-detailing-which-findings-finish-counts.md) details it (input `detail`; its items are the rules where they amend 083 and [Outputs as a contract](architecture/roadmap/tickets/041-outputs-as-a-contract.md), input `outputs`): `finish` approves only the draft Findings deriving from the Task whose file changed since the start of the current round, plus the approved ones.

Scope:

- The start of the current round is the first start after the last successful `finish`, or the first start when the Task never finished (091 item 1). Failed Runs within a round do not move it. A draft written between rounds (e.g. a human's `supersede` successor while the Task is `in-review` or `done`) does not count.
- "Changed" is the Finding file's mtime, strictly after the round's start (item 2).
- Drafts outside the window are neither counted, approved nor reported; the `finish` response does not change (item 3).
- Only `finding` outputs change; `path`, `enrich` and other `type` outputs keep 041's rule: produced since the first start until the first successful `finish`, afterwards only existing (item 4).
- Approved Findings always count. The violation, when neither an approved Finding nor a draft in the window exists, names the start that applies: `No finding Document written since the first start has a derives-from reference to T-...` in the first round, `No finding Document written since the start of this round has a derives-from reference to T-...` once the Task has finished before (item 5).

What to build on: `Transitions.finish` computes `since` from `History.firstStart` and `History.finishedOnce` (`null` after the first successful finish) and passes it to `checkOutput`, whose `finding` branch counts the approved Findings and the drafts whose file `files.modified` is after `since` (any draft when `since` is `null`), lints them through `context.documents().lint` and approves the drafts. `History.changes` reads the marked History lines; `Change.isStart` and `Change.isFinish` tell starts and successful finishes. Add a pure `History.roundStart(body)` (an `Optional` instant, empty when never started) in task `domain` and use it for the `finding` branch only, keeping `since` for the other outputs (item 6).

Tests, test-first (item 7):

- `HistoryTest` for `roundStart`: never started; never finished (the first start, a failed Run not moving it); finished then started again; several rounds.
- `TaskCliTest.Findings` through CliHarness in a scratch Workspace, the Finding mtimes set by hand since the harness clock is fixed: after a review rework a draft dated before the new round's start stays `draft` and does not count, while a new draft is approved; a draft written between the finish and the next start (a `supersede` successor) is not approved; a rework round without a new draft finishes on the approved Findings of round 1; the violation text names the start of this round once the Task has finished before. The existing Findings tests stay green.

Docs: update the sentence on what `finish` checks in `tools/CLAUDE.md` ("The Tools so far", `tools/task`) to say that draft Findings count from the start of the current round (item 8).

## History

- 2026-11-24T13:56:46.684136000Z agent:meta — created
- 2026-11-24T13:57:03.889449100Z agent:meta — moved after T-0053
- 2026-11-25T10:27:58.965601000Z r3 agent:meta — updated description, inputs, outputs
- 2026-11-25T13:03:53.743026400Z r4 agent:coder [open → in-progress] — started
- 2026-11-25T13:06:03.527943700Z agent:coder — History.roundStart with HistoryTest; Transitions counts draft Findings from the round start, the violation naming the start; TaskCliTest.Findings: draft before the round not approved, later round on approved ones, round message; tools/CLAUDE.md updated. Running mvn verify.
- 2026-11-25T13:07:44.136481400Z r5 agent:coder [in-progress → in-review] — finished: finish counts the approved Findings and the drafts changed since History.roundStart (first start after the last successful finish), naming that start in the violation; reviewers should also look at roundStart being empty between a finish and the next start (never reached by finish), and at the CLI tests dating files before CliHarness.NOW because every History line shares the fixed clock; waiting for review
- 2026-11-25T13:16:58.015893700Z r6 human:tsbo [in-review → done] — approved in REVIEW-0045
