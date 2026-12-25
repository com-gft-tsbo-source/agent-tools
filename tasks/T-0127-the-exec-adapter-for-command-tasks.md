---
id: T-01M9TAMVHMW88QNTS03E9ZKNB1
handle: T-0127
type: task
title: The exec adapter for Command Tasks
status: done
revision: 8
created: 2026-12-14T13:07:36.135608100Z
updated: 2026-12-25T21:23:36.875524684Z
author: agent:meta
refs:
  - id: T-01M9TAMKS0PB0Q468V962YDXVS
    rel: depends-on
    handle: T-0126
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: input
    handle: TICKET-0155
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: input
    handle: TICKET-0012
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: input
    handle: TICKET-0013
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MAQB18DDZ6DF9GWZDH894882
    rel: input
    handle: TICKET-0165
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQENYVVZQXGJD2ZF7753V75
    rel: input
    handle: TICKET-0167
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MAQB18DDZ6DF9GWZDH894882
    rel: detailed-by
    handle: TICKET-0165
    pins:
      preflight:
        revision: 3
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: sets
    glob: roadmap/ticket/TICKET-0012-*.md
  - name: recovery
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: runs
    glob: roadmap/ticket/TICKET-0165-*.md
  - name: command-template
    glob: roadmap/ticket/TICKET-0167-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: tools/task/src/main/resources/openapi.yaml
  - path: assembly/src/test/java/com/gft/tsbo/agenttools/assembly/RunCommandTest.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Deliverable 7 of the phase file (input `phase`): `at-prompt-runner run --task <T>` runs a top-level Command Task through the exec adapter, as [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) item 6 decides, amending [Sets and iteration](roadmap/ticket/TICKET-0012-sets-and-iteration.md) (input `sets`). It builds on `usecase.RunTask`, `RunRecords` and `JdkProcessLauncher` of T-0125 and T-0126. The Lease, the var `run-timeout`, the output and exit codes of `run` and the place of the end-to-end tests are settled in [Detailing the Runs of at-prompt-runner](roadmap/ticket/TICKET-0165-detailing-the-runs-of-at-prompt-runner.md) (input `runs`).

- **In `at-task`**: a Task's `command` is a template and `show` outputs it rendered, as [The command of a Task as a template](roadmap/ticket/TICKET-0167-the-command-of-a-task-as-a-template.md) (input `command-template`) decides. A callable Task's command is rendered only in the scope of the Set that runs it, so its own `create` does not render it and `show` gives it as it is. Until now `show` leaves `command` out, so the runner does not recognise a Command Task and ends with a misleading exit 2.
- **The Run**: the runner reserves the Handle, starts the Task and runs the rendered command in the configured shell (`task.shell`, default `bash`), working directory the Workspace root, stdin empty, with the timeout; nothing is rendered through `at-template`. A callable Task is refused by `start` as not ready, an Update Task by `run` (exit 5): `next` does its work.
- **The environment** is that of an Agent (`AGENT_TOOLS_COMMON_RUN`, `AGENT_TOOLS_WORKSPACE`, the launchers first on the `PATH`), with `AGENT_TOOLS_COMMON_AUTHOR=agent:command`, so a command cannot call human-only commands in the name of who started the runner. The runner's own `start`, `log`, `finish` and `release` keep the caller's author.
- **The outcome**, by [Recovering from aborted Runs](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) (input `recovery`): exit 0 calls `at-task finish` (summary: the command exited 0), whose output checks and Review apply as for any Task, so missing outputs make the Run `failed`. Any other exit is `failed` with the reason `exit <n>`, 127 included, which a shell returns for an unknown command; the timeout is `failed` with the reason `timeout`. `aborted`, costing no attempt, are a shell that cannot be started and Ctrl-C. When the command ended its Run itself (`blocker add`, `finish`), the History decides as for an Agent: the runner neither finishes nor releases, and a bad end after that is a warning.
- **The records**: the Run record has `adapter: exec`, `stage: execute`, the rendered `command` verbatim, `exit-code` and an empty body; stdout and stderr lie beside it. The runner also records the command in the Task's History with `at-task log` right after `start`, so it is there for every outcome.
- `at-task`'s `Shell` port keeps Set generators, Loop filters and the Command Tasks a Set calls; nothing moves out of `at-task`.
- **Tests**: unit tests in `prompt-runner` with fake ports; rendering and `show` in `task`; end to end in `assembly` in scratch Workspaces: success, a failing command, a missing output, the timeout, a shell that cannot start, a command that raises a Blocker, the environment, the Run record. `--format md` checked; the contracts and `tools/CLAUDE.md` updated.

## History

- 2026-12-14T13:07:36.084924100Z r1 agent:meta create content — created
- 2026-12-25T20:24:06.166547839Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-25T20:36:27.200606233Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-25T20:36:29.516970069Z agent:coder log lifecycle — Preflight Q1: command is a template, rendered like outputs and shown by at-task show (TICKET-0167, amending TICKET-0011)
- 2026-12-25T20:36:32.354671209Z agent:coder log lifecycle — Preflight Q2: non-zero exit (127 included) and timeout are failed; a shell that cannot start and Ctrl-C are aborted
- 2026-12-25T20:36:35.230147816Z agent:coder log lifecycle — Preflight Q3: the command gets the Agent's environment with the author agent:command; the runner's own commands keep the caller's
- 2026-12-25T20:36:38.013381052Z agent:coder log lifecycle — Preflight Q4: Run record with adapter exec, stage execute, command, exit-code and an empty body
- 2026-12-25T20:36:40.878626354Z agent:coder log lifecycle — Preflight Q5: the runner logs the command in the History right after start
- 2026-12-25T20:36:43.732825701Z agent:coder log lifecycle — Preflight Q6: a command that ends its Run itself decides the outcome; a bad end after that is a warning
- 2026-12-25T20:36:48.420659130Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled six open points with the human (command as a template in TICKET-0167, outcomes, environment, Run record, History, a command ending its own Run) and added TICKET-0165 and TICKET-0167 as inputs.; waiting for approval
- 2026-12-25T20:42:38.734099150Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-25T20:42:55.103490701Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-25T20:53:03.275361969Z agent:coder log lifecycle — command rendered and shown by at-task; exec adapter in RunTask; tests written, not yet run
- 2026-12-25T21:01:55.136478907Z agent:coder log lifecycle — RunCommandTest end to end green; mvn verify green; contracts, schemas, tools/CLAUDE.md and architecture/README.md updated
- 2026-12-25T21:01:59.578009873Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-prompt-runner run --task runs a Command Task through the exec adapter: the command, now a template at-task renders and shows, runs in task.shell, finishes the Task on exit 0 and releases it otherwise, with a Run record. Look at: TICKET-0167 and the callable exception in RenderTask; RunEnding.problemOfCommand and the new End.NOT_STARTED (exit 127 of a command is failed, a shell that does not start aborted; an AI CLI's 127 stays aborted); RunTask.judgeCommand, where a finish refused for another reason than its outputs releases the Task as failed; the shell's argument vectors are copied from at-task's ProcessShell, since nothing moves out of at-task; show also gives an Update Task's update; tested on Linux only.; waiting for review
- 2026-12-25T21:23:36.874886128Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0125
