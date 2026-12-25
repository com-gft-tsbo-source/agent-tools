---
id: T-01M9TAMKS0PB0Q468V962YDXVS
handle: T-0126
type: task
title: at-prompt-runner run --task
status: done
revision: 8
created: 2026-12-14T13:07:28.183535500Z
updated: 2026-12-25T20:05:44.152164518Z
author: agent:meta
refs:
  - id: T-01M9TAMDF97WVEVWWW9ZBHNQX5
    rel: depends-on
    handle: T-0125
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
  - id: TICKET-01M8EGSPXZ98JQT143B6GH3JCA
    rel: input
    handle: TICKET-0003
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: input
    handle: TICKET-0007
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
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: input
    handle: TICKET-0033
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: input
    handle: TICKET-0142
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: input
    handle: TICKET-0080
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: input
    handle: TICKET-0137
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQB14Q1GM3BCR7ZR0HXG5G2
    rel: input
    handle: TICKET-0164
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQB18DDZ6DF9GWZDH894882
    rel: input
    handle: TICKET-0165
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
  - name: cli
    glob: roadmap/ticket/TICKET-0003-*.md
  - name: task-model
    glob: roadmap/ticket/TICKET-0007-*.md
  - name: recovery
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-{0033,0142}-*.md
  - name: consult-levels
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: own-writes
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: run-environment
    glob: roadmap/ticket/TICKET-0164-*.md
  - name: runs
    glob: roadmap/ticket/TICKET-0165-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: assembly/src/test/java/com/gft/tsbo/agenttools/assembly/RunTaskTest.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Deliverable 6 of the phase file (input `phase`): `at-prompt-runner run --task <T>` runs one Run of a Task, as [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) items 1 to 4 decide, on the stop rules of [Task model](roadmap/ticket/TICKET-0007-task-model.md) and [Recovering from aborted Runs](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) (inputs `task-model`, `recovery`), the Stages of [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) and [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `stages`) and the consult of [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) (input `consult-levels`). It builds on the runner core of T-0125 (`usecase.ExecuteRun`, `RunRecords`, the adapters `claude` and `stub`) and on [The Run in the Agent's environment](roadmap/ticket/TICKET-0164-the-run-in-the-agent-s-environment.md) (input `run-environment`) and [Detailing the Runs of at-prompt-runner](roadmap/ticket/TICKET-0165-detailing-the-runs-of-at-prompt-runner.md) (input `runs`), both settled in this Task's Preflight.

- **One Stage, one Run**: the runner reserves the Run's Handle, renders the Prompt of the Task's current Stage (`at-template render --task`), starts the Task (`at-task start` with the Run and `--lease-minutes`) and gives the Prompt to the adapter on stdin; working directory the Workspace root, the access level from the role of the Stage through the config; nothing is staged. Rendering comes first, so a Prompt that does not render leaves the Task untouched. When `start` finds the Preflight Pin stale (exit 4, the Task moved to `draft`), the runner renders and starts once more, and this Run is the Preflight. The runner calls `at-task` and `at-template` in-process, through ports. A Command Task is refused until T-0127.
- **The outcome follows the Agent Commands**: the first line after the start that ends the Run in the Task's History (each names its Run) decides: `finish` is `finished`, `blocker add` is `blocked`, `consult` is `consult`; a `finish` whose output checks failed is `failed`, `at-task` having released the Task already; a Run someone else ended (`cancel`, `redo`, an expired Lease) is `aborted` and nothing is released. When the Agent ended its Run and the process then ran into the timeout or ended with an error, the outcome stands and the record gets a warning.
- **Abnormal ends**: an end without any of them, an adapter error or the wall-clock timeout (the process tree killed) releases the Task with `at-task release`, as `aborted` or `failed` by item 3 of input `runs`; so does Ctrl-C, as `aborted`, killing the process tree.
- **In the other Tools**: `at-task start --lease-minutes`, and the fallback of `--run` to `common.run` in `at-doc`, `at-roadmap` and `at-task consult`, so [A Task's own writes and its Preflight Pin](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (input `own-writes`) applies.
- **Out of scope**: the Prompt Templates stay as they are; what they say in a headless Run is [The Task Prompts in a headless Run](roadmap/ticket/TICKET-0166-the-task-prompts-in-a-headless-run.md), for P9.
- **Tests**: unit tests in `prompt-runner` with fake ports; end to end in `assembly` with the `stub` adapter in scratch Workspaces on a scratch installation: each Stage, each outcome, the timeout, the Run record, and a write by the Agent naming its Run without `--run`. The new options and the fallback are tested in their own Tools. `--format md` checked; `tools/CLAUDE.md` updated.

## History

- 2026-12-14T13:07:28.133367900Z r1 agent:meta create content — created
- 2026-12-25T19:24:24.904087721Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-25T19:32:49.604603252Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-25T19:32:52.165675912Z agent:coder log lifecycle — Preflight Q1: --run falls back to common.run, set by the runner as AGENT_TOOLS_COMMON_RUN (TICKET-0164)
- 2026-12-25T19:32:55.412745421Z agent:coder log lifecycle — Preflight Q2: the Prompt Templates stay as they are; headless wording is TICKET-0166, open, for P9
- 2026-12-25T19:32:58.575489918Z agent:coder log lifecycle — Preflight Q3, Q4, Q5, Q7, Q9, Q10: Lease, run-timeout, aborted vs failed, output and exit codes, the Agent's environment and tests in assembly are settled in TICKET-0165
- 2026-12-25T19:33:01.846565401Z agent:coder log lifecycle — Preflight Q6: the Agent Command that ended the Run decides the outcome; a later timeout or error is a warning; a Run ended by someone else is aborted without a release
- 2026-12-25T19:33:05.044162528Z agent:coder log lifecycle — Preflight Q8: render before start; a stale Pin makes the runner render and start once more, as the Preflight
- 2026-12-25T19:33:10.418472768Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled ten open points with the human (the Run in the environment, Lease and timeout, outcomes, exit codes, order of render and start, where the tests live) in TICKET-0164, TICKET-0165 and the description; the headless Prompts wait in TICKET-0166 for P9.; waiting for approval
- 2026-12-25T19:34:00.962268081Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-25T19:34:18.405254135Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-25T19:45:30.327436291Z agent:coder log lifecycle — --run falls back to common.run in at-doc, at-roadmap and at-task consult; at-task start --lease-minutes; tests green
- 2026-12-25T19:51:40.578690374Z agent:coder log lifecycle — run --task built with unit tests and the end-to-end RunTaskTest in assembly; docs updated
- 2026-12-25T19:58:30.027630678Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-prompt-runner run --task holds one Run of a Task per Stage, judged by the Task's History, released on abnormal ends, with a Run record; --run falls back to common.run and start takes --lease-minutes. Look at: RunEnding (aborted vs failed; 402 and 429 as the limit are assumed, only 404 is recorded); the kill of the process tree and the shutdown hook in JdkProcessLauncher and ShutdownInterruption, the signal tested on Linux only; beyond the tickets, the Agent also gets AGENT_TOOLS_WORKSPACE and the record its template; ScratchDist taken out of LauncherArgumentsTest.; waiting for review
- 2026-12-25T20:05:44.151462977Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0124
