---
id: T-01M9TAMDF97WVEVWWW9ZBHNQX5
handle: T-0125
type: task
title: 'prompt-runner core: adapters, config and the Run record'
status: done
revision: 8
created: 2026-12-14T13:07:21.723997400Z
updated: 2026-12-25T12:04:25.069633964Z
author: agent:meta
refs:
  - id: T-01M9TAM7PKZAP5463WR28S414X
    rel: depends-on
    handle: T-0124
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
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: input
    handle: TICKET-0013
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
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
  - name: recovery
    glob: roadmap/ticket/TICKET-0013-*.md
outputs:
  - path: types/run.schema.json
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Deliverable 5 of the phase file (input `phase`): the base of the prompt-runner, as [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) items 1, 4, 5 and 7 decide, on the findings of [Headless AI CLI invocation](roadmap/ticket/TICKET-0003-headless-ai-cli-invocation.md) (input `cli`) and the Run outcomes of [Recovering from aborted Runs](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) (input `recovery`). The points below were settled with the human in the Preflight.

**Scope**: the adapters, the process launch, the config section, the Run record and a real `resolve`. No command runs a Task yet and the contract gains no operation; the next Task (T-0126) builds `run --task`, the timeout and `release` on this.

**Port and process**

- The port `AiCliAdapter` (build the command, parse the output; no process handling), `RunRequest`, `RunResult` and the capability set of 0003. `RunRequest` carries an optional resume id.
- The runner owns the process: a port for launching one, with a JDK adapter that starts the argv in the Workspace root, writes the Prompt to stdin as UTF-8 and closes it, captures stdout and stderr and measures the duration. The timeout and killing the process tree are T-0126's.
- A use case runs one `RunRequest` through an adapter and writes the Run record.

**Adapter `claude`**

- The argv: `<command> -p --output-format json --permission-prompts none --permission-mode <mode> --allowedTools <patterns> [--model <m>] [--resume <id>]`, then the config's `args`. No `--bare` (it needs an API key; who wants it adds it through `args`) and no `--no-session-persistence` (a session must stay resumable).
- Access levels: `READ_ONLY` is `dontAsk`, `EDIT_FILES` is `acceptEdits`, `FULL_AUTO` is `bypassPermissions`. Every level lets the Agent Commands through with `--allowedTools` patterns for the `at-*` executables, called from the `PATH` or as `dist/bin/at-*`; without them a headless Agent could not end its Run.
- Failure comes from the exit code and `is_error`, never from `subtype`.
- Tested against recorded output in `tools/prompt-runner/src/test/resources/claude/`: `success.json` and `invalid-model.json`, which the human records; replace their session ids with neutral values. While they are missing, build against fixtures reconstructed from the fields 0003 names, mark them as reconstructed, and name it in the finish summary. Never record them yourself.

**Adapter `stub`**

- Its command is a real process, a small Java entry point built into the Tool. It replays a JSON script whose path comes from `adapters.stub.args`: the answer, the Agent Commands as argv lists (run through the launchers), the exit code, `is-error`, tokens, cost, session id and an optional delay in ms (for the timeout tests of T-0126). It prints JSON shaped like claude's.

**Config**: the section `prompt-runner` of `.agent-tools/config.yaml`:

- `adapter` (default `claude`) and `timeout` (default `30m`, the format of a Set's `timeout`; read and checked here, enforced in T-0126);
- `adapters.<name>` with `command`, `args`, `model` (optional; without it the CLI's own default) and `access`, a map from role to `read-only`, `edit-files` or `full-auto`, whose key `default` covers every other role and is `edit-files` when not set.
- An unknown adapter or level or a malformed timeout is a usage error (exit 2) naming the key.

**Run record**

- `types/run.schema.json` extended with `stage`, `adapter`, `model`, `session-id`, `started`, `ended`, `duration-ms`, `tokens`, `cost-usd`, `ticket` and the status `consult`; exactly one of `task` and `ticket`.
- The record is a Document `runs/RUN-NNNN-<slug>.md`, written once through the `DocumentStore` when the Run has ended, the rendered Prompt in its body. The raw streams are `runs/RUN-NNNN/stdout.txt` and `runs/RUN-NNNN/stderr.txt`, in the directory that also holds `at-task`'s snapshot `before/`.
- The Handle is needed before the Run (`at-task start --run`): creating `runs/RUN-NNNN/` atomically reserves it. The next number is above every record and every such directory; a crashed Run leaves its directory, its number is never reused.
- The cost of a resumed session is the reported cumulative value less the sum of `cost-usd` over all records of that `session-id`; if one of them has no cost, `cost-usd` is left out and a warning recorded. Tokens are recorded as reported.

**`resolve`**: a Run with a record resolves to its id, status and revision; a well-formed ref to a Run without a record is still echoed with `stub: true`, since `runs/` is gitignored and a running Run has no record yet; anything else is `missing`. Update the contract's descriptions, the POM's, the `Stub Owner` entry of `CONTEXT.md` and `tools/CLAUDE.md` accordingly.

**Tests**: each adapter's argv and parsing; the config with its defaults and errors; the schema (both and neither of `task` and `ticket` refused); the use case end to end with the `stub` process in a scratch Workspace, including the streams, two reservations at once, a leftover directory and a session resumed twice; `resolve` through CliHarness.

## History

- 2026-12-14T13:07:21.677298200Z r1 agent:meta create content — created
- 2026-12-24T10:53:39.450931786Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-24T13:52:10.162680759Z r3 agent:meta refine content {description} — refined
- 2026-12-24T13:52:12.215241426Z agent:meta log lifecycle — Preflight Q1: the stub adapter starts a real process, a built-in Java entry point replaying a JSON script named by adapters.stub.args
- 2026-12-24T13:52:14.805619783Z agent:meta log lifecycle — Preflight Q2, Q11: claude argv without --bare and with sessions persisted, --resume from RunRequest, extra flags through args; flags checked against claude 2.1.358 --help
- 2026-12-24T13:52:17.303299299Z agent:meta log lifecycle — Preflight Q3: READ_ONLY dontAsk, EDIT_FILES acceptEdits, FULL_AUTO bypassPermissions; every level allows the at-* Agent Commands
- 2026-12-24T13:52:19.846878160Z agent:meta log lifecycle — Preflight Q4, Q11: the human records success.json and invalid-model.json; reconstructed fixtures until then
- 2026-12-24T13:52:22.447316867Z agent:meta log lifecycle — Preflight Q5: process launch and the record-writing use case are built here, timeout and kill in T-0126; no new operation
- 2026-12-24T13:52:24.999637333Z agent:meta log lifecycle — Preflight Q6, Q9: record runs/RUN-NNNN-<slug>.md, raw streams in runs/RUN-NNNN/, whose atomic creation reserves the Handle
- 2026-12-24T13:52:27.503182646Z agent:meta log lifecycle — Preflight Q7: the cost of a resumed session is the cumulative value less the sum over the session's records; left out with a warning when one has no cost
- 2026-12-24T13:52:29.980125014Z agent:meta log lifecycle — Preflight Q8: resolve answers recorded Runs for real and echoes a well-formed ref without a record as stub
- 2026-12-24T13:52:32.559455824Z agent:meta log lifecycle — Preflight Q10: config keys adapter, timeout and adapters.<name>.{command,args,model,access} with access.default; errors exit 2
- 2026-12-24T13:52:36.558928703Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled eleven open points with the human (stub process, claude argv and access levels, recordings, scope, record layout and Handle reservation, resumed cost, resolve, config keys) and wrote them into the description.; waiting for approval
- 2026-12-25T09:44:46.358834183Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-25T09:45:00.292659691Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-25T09:53:46.586679762Z agent:coder log lifecycle — Adapters claude and stub, process launcher, config section, Run record and resolve written with their tests; common: Durations, a type's anyOf, StorePolicy.keepBodies
- 2026-12-25T10:00:40.039821430Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: prompt-runner core built: adapters claude and stub, process launcher, config section, Run record with Handle reservation and resumed cost, real resolve. Look at: the claude fixtures are reconstructed, not recorded; in common, a type's root anyOf now counts, StorePolicy.keepBodies stores a Prompt as it is and Durations moved out of at-task's Iteration; a resumed session without any record, or reported below its earlier Runs, also leaves the cost out with a warning; unknown keys of an adapter are a usage error.; waiting for review
- 2026-12-25T11:57:44.614891552Z agent:coder log lifecycle — The claude fixtures are now the human's recordings, ids neutralised; the adapter's tests pass against them
- 2026-12-25T12:01:02.635631341Z agent:coder log lifecycle — A failed call's error also names the last line of stderr, which tells an unknown model from one without access; recorded as invalid-model.stderr.txt
- 2026-12-25T12:04:25.068791125Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0123
