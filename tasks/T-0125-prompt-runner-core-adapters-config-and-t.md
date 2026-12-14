---
id: T-01M9TAMDF97WVEVWWW9ZBHNQX5
handle: T-0125
type: task
title: 'prompt-runner core: adapters, config and the Run record'
status: draft
revision: 1
created: 2026-12-14T13:07:21.723997400Z
updated: 2026-12-14T13:07:21.723997400Z
author: agent:meta
refs:
  - id: T-01M9TAM7PKZAP5463WR28S414X
    rel: depends-on
    handle: T-0124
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
---
Deliverable 5 of the phase file (input `phase`): the base of the prompt-runner, as [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) items 1, 4, 5 and 7 decide, on the findings of [Headless AI CLI invocation](roadmap/ticket/TICKET-0003-headless-ai-cli-invocation.md) (input `cli`) and the Run outcomes of [Recovering from aborted Runs](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) (input `recovery`).

- The port `AiCliAdapter` (build the command, parse the output; no process handling), `RunRequest`, `RunResult` and the capability set of 0003; the runner owns the process, stdin and the raw streams.
- The adapters `claude` (the documented argv, `--output-format json`, failure from exit code and `is_error`) and `stub` (replays a scripted answer and the Agent Commands it calls); the `claude` adapter tested against recorded output only.
- The section `prompt-runner` of `.agent-tools/config.yaml`: `adapter`, `adapters.<name>` (`command`, `args`, `model`, access level per role), `timeout`.
- `types/run.schema.json` extended with `stage`, `adapter`, `model`, `session-id`, `started`, `ended`, `duration-ms`, `tokens`, `cost-usd`, `ticket` and the status `consult`; exactly one of `task` and `ticket`. Writing a Run record with the raw streams beside it, the cost of a resumed session as the difference.
- No command runs a Task yet; the next Task builds `run --task` on this.

## History

- 2026-12-14T13:07:21.677298200Z r1 agent:meta create content — created
