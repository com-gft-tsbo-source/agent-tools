---
id: TICKET-01MAQB18DDZ6DF9GWZDH894882
handle: TICKET-0165
type: ticket
title: Detailing the Runs of at-prompt-runner
status: resolved
revision: 3
created: 2026-12-25T19:32:21.040919898Z
updated: 2026-12-25T19:32:23.336328559Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: details
    handle: TICKET-0155
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: details
    handle: TICKET-0013
kind: detail
tasks:
  - T-0126
  - T-0127
  - T-0128
gist: 'Detailing the Runs of at-prompt-runner: start --lease-minutes, the var run-timeout,
  aborted vs failed for CLI errors, output and exit codes of run, the Agent''s environment,
  end-to-end tests in assembly.'
resolved: 2026-12-25T19:32:23.328033288Z
---
# Detailing the Runs of at-prompt-runner

## Question

What the decisions on the prompt-runner leave open for run --task, the exec adapter and run --ticket: the Lease, the name of the timeout override, which CLI errors count as an attempt, the output and exit codes, the Agent's environment and where the end-to-end tests live.

## Resolution

Settled with the human on 2026-12-25 in the Preflight of T-0126. Pins down [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) items 1 to 7 and [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md) items 2 and 4 for the Tasks that run something, without amending them.

1. **The Lease follows the timeout** (T-0126, T-0127): `at-task start` takes an optional `--lease-minutes`, default `task.lease-minutes`; the runner passes its timeout, rounded up to minutes, plus 10.
2. **The timeout in `vars`** (T-0126, T-0127): the key is `run-timeout`, in the format of `prompt-runner.timeout` (seconds, or like `30s`, `45m`, `1h`), read from the Task's merged `vars`, so a Group's works too. A wrong value is exit 2 before the Run starts.
3. **`aborted` or `failed` when the AI CLI fails** (T-0126, T-0128): `aborted` when the CLI cannot be started, on Ctrl-C, and on an API error (`api_error_status` set) other than 400 and 413; of these, 429 and 402 are the usage or credit limit and end the command with exit 13. `failed` for the timeout (reason `timeout`), any other error, and an end without an Agent Command that ends the Run. Only a 404 is recorded so far; 429 and 402 are assumed until a human records one.
4. **Output and exit codes of `run`** (all three): `{run, task, stage, outcome, reason, task-status, record, warnings}` (`ticket` in place of `task`, `stage` and `task-status` for a ticket). Exit 0 for `finished`, `blocked` and `consult`; 5 for `failed` and `aborted`, still with that output; 13 for the usage limit; 130 for Ctrl-C. When the claim is refused, its own exit code comes through, no record is written and the reserved Run directory is removed.
5. **The Agent's environment** (T-0126, T-0128): `AGENT_TOOLS_COMMON_RUN` with the Run's Handle, `AGENT_TOOLS_COMMON_AUTHOR=agent:<role>` with the role of the Stage, and the installation's `bin/` first on the `PATH`. The runner's own `start` and `release` keep the author of who called it.
6. **End-to-end tests** (all three) live in `assembly`, since `task`'s tests depend on `prompt-runner`: they run on a scratch installation, its setup shared with `LauncherArgumentsTest`. `prompt-runner` keeps unit tests with fake ports.

## History

- 2026-12-25T19:32:20.984395123Z r1 agent:coder ticket create content — created
- 2026-12-25T19:32:22.189866495Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-25T19:32:23.330563933Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
