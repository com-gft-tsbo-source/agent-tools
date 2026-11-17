---
id: T-01M7MAPFZPJ073H3WCTA5QQSF1
handle: T-0018
type: task
title: Make outputs a contract of named files
status: open
revision: 2
created: 2026-11-17T08:41:39.592822100Z
updated: 2026-11-17T09:26:06.807198600Z
author: agent:meta
refs: []
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - glob: types/task.schema.json
  - glob: prompts/work-on-task.md
  - glob: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/041-outputs-as-a-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: task-model
    glob: architecture/roadmap/tickets/007-task-model.md
  - name: recovery
    glob: architecture/roadmap/tickets/013-recovering-from-aborted-runs.md
  - name: done-review
    glob: architecture/roadmap/tickets/028-reviewing-a-done-task.md
  - name: vision
    glob: architecture/VISION.md
  - name: tools-guide
    glob: tools/CLAUDE.md
---
at-task treats a Task's outputs as a contract: they name what the Task promises (files by path, Documents, enrich targets), are checked for being produced until the Task's first successful finish and only for existing afterwards, and transitions mark their state change in the History. The decisions are in 'Outputs as a contract' (input decision); read it first, together with the principle in architecture/VISION.md and the terms Output and History in CONTEXT.md.

## What to build on

Not on main: T-0006 (PR #30, branch p2/at-doc-handover) rewrote finish, checkOutput, checkEnriched and start, which this Task changes again. Branch `p2/output-contract` off `p2/at-doc-handover` (an exception to the Group's branch rule). T-0006 itself stays blocked until this Task is done; its PR is merged before this one.

## Scope

1. Output shapes (decision items 1, 2): an output is exactly one of path (a file relative to the Workspace), type with optional kind, or id with mode enrich. types/task.schema.json describes the three shapes and drops glob from outputs (inputs keep glob). create and update refuse any other shape, glob included, with exit 5; update checks outputs as create does (today Planning.update calls no output check).
2. History markers (items 11, 12): every History line written by a transition that changes status carries `[<from> → <to>]` between the author (and run) and the dash: start, finish, a Failed Run, raiseBlocker on an in-progress Task, release, review request, review submit (both verdicts), redo and any other status change. log and update never write one. domain.History gets the parsing: the instant of the first change into in-progress, whether a change in-progress → done or in-progress → in-review exists, and lastRunFailed on markers. Unmarked lines count by their text (started, finished, failed run:) only before the Task's first marked line; keep that rule in one place in History, marked as transitional (item 12).
3. finish (items 3, 4): before the Task's first successful finish, a path output must exist and be modified after the first start (from the History, not started), a type output needs a Document of that type (and kind) deriving from the Task, an enrich target's revision must have risen (enriched in the Task, as T-0006 built it). After the first successful finish, each output only has to exist: the file, a Document of the type (and kind) deriving from the Task, the enrich target. Findings keep T-0006's kind check, lint and approval on every finish. Keep started and lease-until for the Lease; the output checks no longer read started.
4. Overlap (item 5): two Tasks overlap if they name the same path or the same Document id; Overlap.globsOverlap and fixedPrefix go.
5. Lint (item 7): at-task lint reports an output with glob on a Task not done or cancelled (error), and a Task with review none and no outputs (warning).
6. Prompt (item 8): prompts/work-on-task.md shows each output by its shape: the file path, a type Document (with its kind) deriving from the Task, extend the Document id (enrich). Run at-template lint --dir prompts.
7. Migration (item 9): convert every output of an open Task that is a glob naming exactly one file into path (T-0014, T-0018 itself, and T-0006 on its branch). Set T-0006's outputs on its branch to tools/CLAUDE.md, types/task.schema.json, tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/operation/InvocationContext.java and tools/task/src/main/java/com/gft/tsbo/agenttools/task/port/Documents.java (update as agent:meta while T-0006 is open). Done Tasks keep their globs.
8. tools/CLAUDE.md: describe outputs and the History markers where it describes at-task.

## Tests

Test-first, end to end through CliHarness. Cover: create and update refusing a glob or mixed output; a path output that was not changed fails the first Run; a Failed Run followed by a Run that changes nothing else finishes (the output changed after the first start); after a rework (changes-requested), a Run that changes no output finishes as long as every output exists, and fails when one is missing; History lines carry markers for each transition and none for log and update; a log message that reads like a transition does not fool lastRunFailed or the first-finish check; an old History without markers (written by hand in the fixture) is read by its text; the overlap rule on the same path and the same Document; lint's error and warning. Rewrite the tests that use glob outputs (RecoveryCliTest.readyReturnsOnlyTasksWhoseOutputsDoNotOverlap, TaskCliTest.recoversATaskWhoseLastRunFailedOnlyItsOutputChecks and refusesEveryOtherState, IterationDomainTest.outputsOverlapOnTheSameDocumentOrOverlappingGlobs). Check the --format md output of finish and show.

## History

- 2026-11-17T08:41:39.571208900Z agent:meta — created
- 2026-11-17T09:26:06.805191500Z agent:meta — updated title, description, inputs, outputs
