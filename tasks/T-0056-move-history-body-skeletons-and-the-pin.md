---
id: T-01M8BABJRMYEVB86YAHFDHCYW4
handle: T-0056
type: task
title: Move History, body skeletons and the pin and lint helpers into common
status: done
revision: 7
created: 2026-11-26T06:58:13.934452100Z
updated: 2026-11-26T07:20:08.491645900Z
author: agent:meta
refs:
  - id: T-01M875YS7ES9ES2A2RFQC99EZN
    rel: depends-on
    handle: T-0055
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: detail
    glob: architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md
  - name: port
    glob: architecture/roadmap/tickets/095-body-skeletons-read-through-the-file-port.md
  - name: store
    glob: architecture/roadmap/tickets/084-detailing-the-roadmap-store.md
  - name: pins
    glob: architecture/roadmap/tickets/085-detailing-pins-in-common.md
  - name: reports
    glob: architecture/roadmap/tickets/092-detailing-reports-in-the-requested-format.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: tools
    glob: tools/CLAUDE.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/History.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/TaskHistory.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/BodySkeletons.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/RefArgument.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/LintReport.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/DocumentStore.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/StorePolicy.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/domain/document/HistoryTest.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/usecase/BodySkeletonsTest.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/domain/document/LintReportTest.java
rework: 0
attempts: 0
blockers: []
order: 37.984375
---
Move the pieces a second store needs from `task` and `doc` into `common`, as [Shared pieces for the roadmap store](architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md) items 2-4 and 7-10 decide (input `detail`; the item numbers below are its own). This is a refactor that prepares T-0038 ([Detailing the roadmap store](architecture/roadmap/tickets/084-detailing-the-roadmap-store.md), input `store`): the behaviour of `doc` and `task` does not change, apart from item 9's new seam, whose default keeps today's behaviour.

## Scope

1. **History is split** (item 2):
   - `common.domain.document.History` gets the generic part:
     - the line format and `append` with the `rN` marker (both overloads)
     - `entries`
     - `changes`, whose record `Change(instant, from, to, text)` has no Task predicates
     - `description` and `withDescription`
     - `revisionOf` and `since`
   - `task.domain.TaskHistory` keeps the Task semantics over `TaskState`:
     - `isStart`, `isFinish` and `isFailedRun`, as static methods taking a `Change`
     - `lastRunFailed`, `firstStart`, `roundStart` and `finishedOnce`

   Every user in `task` switches to one of the two. `task.domain.History` is deleted.
2. **`common.usecase.BodySkeletons`** (item 4, as amended by [Body skeletons read through the file port](architecture/roadmap/tickets/095-body-skeletons-read-through-the-file-port.md), input `port`): `new BodySkeletons(TextFiles files, List<Path> dirs)` with `render(String name, String title)`. It reads `<name>.body.md` through the `TextFiles` port from the first directory that has it, fills the title placeholder (`.title` between double braces), and returns `""` when none has one. `DocModule.drafts` builds `new BodySkeletons(context.files(), skeletons)` from today's directory list (the Workspace's `types/`, then the installation's) and passes it to `Drafts` in place of the `List<Path> skeletons` parameter. `Drafts` uses it in place of its private `skeleton` and the `replace` at its call site, keeping `skeletonName` (the per-verdict `review-report.approved`); it no longer knows the directories.
3. **`common.domain.document.RefArgument`** (item 7): moved from `doc.domain` unchanged, with its test. `Drafts` and every other user import it from `common`.
4. **`DocumentStore.putStalePins(Stored written, Map<String, Object> response)`** (item 8): the static `Writes.putStalePins(store, written, response)` becomes this instance method of `common`'s store, with the same behaviour. `Drafts`, `Imports` and `Lifecycle` call it.
5. **`StorePolicy.openStatuses`** (item 9): a new component, the statuses of a writer whose stale pins `lint` warns about. It is `Pins.OPEN` (`draft`, `review`) by default, through a constructor that keeps today's four-argument calls. The stale-pin check in `DocumentStore`'s `lint` (today `Pins.OPEN.contains(status)`) reads the policy's set.
6. **`common.domain.document.LintReport`** (item 10): `LintReport.of(int documents, List<DocumentIssue> issues)` returns the map `{documents, errors, warnings, infos, issues}` with rows `severity`, `document`, `message`, built as `Checks.report` builds it today. `Checks` uses it and drops its own copy.

What to build on:
- `tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/History.java` and its `HistoryTest`.
- `Drafts.skeleton` and `skeletonName` in `doc/usecase/Drafts.java`, and `DocModule.drafts`.
- `doc/domain/RefArgument.java` and `RefArgumentTest`.
- `Writes.putStalePins` in `doc/usecase/Writes.java`.
- The `StorePolicy` record in `common/usecase`, and `Pins.OPEN` with its use in `DocumentStore`'s `lint`.
- `Checks.report` in `doc/usecase/Checks.java`.
- 092 item 2's helper that turns a report into `Result.Report` (unchanged).

## Tests

Test-first (item 14). In `common`:
- `HistoryTest` with the generic cases moved from `task`'s `HistoryTest`, the `rN` marker included.
- `BodySkeletonsTest`, reading through `NioTextFiles` in a `@TempDir`: Workspace before built-in, the title placeholder filled, a per-verdict name, `""` when none.
- `RefArgumentTest`, moved.
- `LintReportTest`: the counts per severity and the row order.
- In `DocumentStoreTest`, a `StorePolicy` with its own `openStatuses` decides which writer's stale pin warns, and the default keeps today's rule. `putStalePins` adds `stale-pins` only when a pin is stale.

In `task`, `TaskHistoryTest` holds the Task predicates moved from `HistoryTest`.

The CLI tests of `doc` and `task` stay unchanged and green. They are the proof of unchanged behaviour.

Name in the finish summary any test that had to change beyond its package or imports, and why.

## History

- 2026-11-26T06:58:13.904352100Z r1 agent:meta — created
- 2026-11-26T06:58:23.792559300Z r2 agent:meta — moved before T-0038
- 2026-11-26T07:06:33.315493900Z r3 agent:meta — updated description, inputs
- 2026-11-26T07:09:37.924860100Z r4 agent:coder [open → in-progress] — started
- 2026-11-26T07:10:44.904100400Z r5 agent:meta — updated description
- 2026-11-26T07:11:28.223279000Z agent:coder — Baseline mvn verify green on p2b/shared-pieces (off the planning branch of PR #111, which holds the Task's revision 3). Corrected the BodySkeletonsTest line with the human: NioTextFiles in a @TempDir, not a fake.
- 2026-11-26T07:16:04.430439600Z agent:coder — Split History into common.domain.document.History and task.domain.TaskHistory; added common.usecase.BodySkeletons (TextFiles + dirs) used by Drafts via DocModule; moved RefArgument; DocumentStore.putStalePins replaces Writes.putStalePins; StorePolicy.openStatuses (Pins.OPEN by default) drives lint's stale-pin warning; LintReport replaces Checks.report. Tests written first; mvn verify green; tools/CLAUDE.md updated.
- 2026-11-26T07:16:06.702974800Z r6 agent:coder [in-progress → in-review] — finished: History, BodySkeletons, RefArgument, LintReport, putStalePins and StorePolicy.openStatuses now live in common, with TaskHistory in task, and mvn verify is green with the doc and task CLI tests unchanged; tests changed beyond package or imports: task's HistoryTest became TaskHistoryTest (generic cases moved to common's HistoryTest, plus a direct test of the three Change predicates) and TaskDomainTest gained only an import; reviewer, look also at Drafts' constructor (BodySkeletons replaces TextFiles and the dir list), tools/CLAUDE.md, and the correction of ticket 095 item 3 and the Task's test line (NioTextFiles in a TempDir, no fake).; waiting for review
- 2026-11-26T07:20:08.491645900Z r7 human:tsbo [in-review → done] — approved in REVIEW-0047
