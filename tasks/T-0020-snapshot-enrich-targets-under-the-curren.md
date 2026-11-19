---
id: T-01M7MFYJF51D6A6G5AQ7PPSVKQ
handle: T-0020
type: task
title: Snapshot enrich targets under the current Run's key
status: done
revision: 5
created: 2026-11-17T10:13:27.161381400Z
updated: 2026-11-19T14:46:16.668026800Z
author: agent:meta
refs: []
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/TaskListContext.java
  - path: types/task.schema.json
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/RecoveryCliTest.java
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/063-snapshot-keys-and-the-end-of-a-run.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: transitions
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - name: recovery
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Recovery.java
  - name: context
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/TaskListContext.java
  - name: schema
    glob: types/task.schema.json
  - name: recovery-tests
    glob: tools/task/src/test/java/com/gft/tsbo/agenttools/task/RecoveryCliTest.java
---
Make the `enrich` snapshots of `start` safe from being overwritten, and end the `run` field with its Run, as decided in [Snapshot keys and the end of a Run](architecture/roadmap/tickets/063-snapshot-keys-and-the-end-of-a-run.md) (input decision). The snapshot serves people and the retry diff that prompt-runner builds in P3 (013 item 10), so every Run's snapshot must survive.

## Scope

1. **Key** (input transitions, `before` and `snapshotEnriched`): `start --run R` writes each `enrich` target to `runs/R/before/<Handle>.md` as today. Without `--run`, the key is the Task's Handle, a `-`, and the `started` instant that this `start` records, with every `-` and `:` removed (e.g. `T-0020-20261119T141500.123456789Z`). Take the instant once, so the key and the stored `started` are the same value. The key never comes from the `run` field, and the generated key is not written into `run`.
2. **`run` ends with its Run** (input transitions; `release` in input recovery already does it): remove `run` in a successful `finish`, in a Failed Run (`failedRun`) and when `raiseBlocker` moves a running Task back to open. `start` without `--run` keeps removing it. Afterwards `run` exists only on `in-progress` Tasks.
3. **History** (input context, `edited`): a History line takes the `run` from the frontmatter after the transition, else from before it, so "finished", "failed run", "blocker raised" and "released" name the Run they end.
4. **Schema** (input schema): the description of `run` reads that it is set by `start --run` and removed whenever the Run ends (finish, Failed Run, Blocker, release).
5. **Old snapshots stay**: nothing in `at-task` deletes in `runs/`.

## Tests

Test-first, end to end through CliHarness in a scratch Workspace with an `enrich` output (input recovery-tests shows the setup; its check of `runs/T-0001/before/SPEC-0001.md` changes to the new key):

- `start` without `--run` writes to `runs/<Handle>-<started without - and :>/before/`; the key matches the Task's `started`.
- After a Failed Run, a second `start` without `--run` (a later clock) writes a new folder and leaves the first snapshot byte for byte unchanged.
- `start --run R1`, Failed Run, `start --run R2`: two folders, R1's unchanged.
- `run` is absent after a successful `finish` (done and in-review), after a Failed Run, after `blocker add` on a running Task and after `release`; present while in progress.
- The History lines "finished", "failed run", "blocker raised" and "released" carry ` run <R>` of the ending Run; `log` during the Run keeps carrying it.

## History

- 2026-11-17T10:13:27.139660Z agent:meta — created
- 2026-11-19T14:34:35.830577700Z agent:meta — updated description, inputs, outputs
- 2026-11-19T14:39:28.283243500Z agent:coder [open → in-progress] — started
- 2026-11-19T14:40:45.979993300Z agent:coder — Tests first: CliHarness.at(Instant) for a later clock; RecoveryCliTest checks the key without --run, that a later start and each Run keep their own snapshot, and that run lives only while in progress with the ending History line naming it. All five fail as expected; the R1 test shows the overwrite.
- 2026-11-19T14:43:20.687962000Z agent:coder — Implemented: start takes one instant for started and the key (Handle plus started without - and :, never the run field); finish, failedRun and raiseBlocker on a running Task remove run; TaskListContext.edited falls back to the run before the transition; schema description of run updated. RecoveryCliTest and mvn verify green.
- 2026-11-19T14:43:22.563937900Z agent:coder [in-progress → in-review] — finished: Each start keeps its own enrich snapshot (Run key, or Handle plus start instant) and run ends with its Run; beyond the outputs, review the new CliHarness.at(Instant) in common's test-jar.; waiting for review
- 2026-11-19T14:46:16.668026800Z human:tsbo [in-review → done] — approved in REVIEW-0023
