---
id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
handle: TICKET-0155
type: ticket
title: prompt-runner and source-inventory in P6
status: resolved
revision: 3
created: 2026-12-14T13:04:09.914916200Z
updated: 2026-12-14T13:04:12.160694100Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPXZ98JQT143B6GH3JCA
    rel: amends
    handle: TICKET-0003
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: amends
    handle: TICKET-0018
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: amends
    handle: TICKET-0012
kind: grilling
gist: 'prompt-runner and source-inventory in P6: Run record fields incl. stage, tokens,
  cost and status consult; no staging, Prompt on stdin, access per role; 30-minute
  timeout as failed; adapters claude and stub in config; exec adapter for top-level
  Command Tasks; ticket Runs recorded; built-in kinds, JSON Extractor declaration,
  manifest catalogue; narrowing waits for P8.'
resolved: 2026-12-14T13:04:12.147078500Z
---
# prompt-runner and source-inventory in P6

## Question

The Map's fog on the two Tools of P6: for the prompt-runner, the Run record format, how inputs are staged, timeouts, cost and token capture, and how the AI-CLI adapter and the exec adapter for Command Tasks are configured; for source-inventory, the built-in kind list and the Extractor declaration format, the manifest-file catalogue for build units, and deterministic narrowing as Set generators. How does P6 build them, on the findings of [Headless AI CLI invocation](TICKET-0003-headless-ai-cli-invocation.md) and the format of [Source inventory facts](TICKET-0018-source-inventory-facts.md)?

## Resolution

Grilled with the human on 2026-12-14 in the Detailing of P6 (T-0110, its History holds the rounds). Amends [Headless AI CLI invocation](TICKET-0003-headless-ai-cli-invocation.md) (items 1 to 6 and 10), [Source inventory facts](TICKET-0018-source-inventory-facts.md) (items 7 to 9) and [Sets and iteration](TICKET-0012-sets-and-iteration.md) (item 6). Built in P6, tested with the `stub` adapter and scratch Workspaces.

**prompt-runner**

1. **The Run record** extends `types/run.schema.json`: a `RUN-NNNN` Document in `<ws>/runs/`, written once, the rendered Prompt in its body. New fields: `stage` (`preflight`, `execute`, `quality-check`), `adapter`, `model`, `session-id`, `started`, `ended`, `duration-ms`, `tokens` (`input`, `output`, `cache-read`, `cache-write`), `cost-usd` (optional) and `ticket`. The `status` enum gains `consult`, the Run outcome [Detailing P5](TICKET-0143-detailing-p5.md) item 6 left to P6. The adapter's raw stdout and stderr are kept in files beside the record.
2. **No staging**: nothing is copied. The working directory is the Workspace root, the rendered Prompt goes to the AI CLI on stdin, and the inputs stay where they are, named by the Prompt. The access level (`READ_ONLY`, `EDIT_FILES`, `FULL_AUTO` of 0003) comes from the Task's role through the config: every role gets `EDIT_FILES` by default, since Agents write Documents; `FULL_AUTO` only by explicit config.
3. **Timeout**: the runner enforces a wall-clock timeout, `prompt-runner.timeout` in `.agent-tools/config.yaml` (default 30 minutes), which a Task's `vars` may override. A timeout kills the process tree and ends the Run as `failed` with the reason `timeout`: the attempt counts, and the Task is released through `release`.
4. **Cost and tokens**: the runner records what the adapter reports; the cost is optional (only claude reports it), and for a resumed session it is the difference to the cumulative value reported before. No budget is enforced in P6; budgets wait for the Orchestrator (P7).
5. **Configuring the adapters**: a section `prompt-runner` in `.agent-tools/config.yaml` with `adapter` (default `claude`), `adapters.<name>` (`command`, extra `args`, `model`, the access level per role) and `timeout`. The adapters `claude` and `stub` are built in as Java classes; `stub` replays a scripted answer and the Agent Commands it calls, for tests. codex and gemini can follow without a format change.
6. **The exec adapter**: `at-prompt-runner run` on a top-level Command Task runs its command through the exec adapter and writes a Run record. `at-task`'s `Shell` port stays for what it runs today: Set generators, Loop filters and the Command Tasks a Set calls.
7. **Ticket Runs**: `run --ticket` writes a Run record too, with `ticket` set and no `task` or `stage`; the schema requires exactly one of `task` and `ticket`. An interactive Run (`--interactive`) starts the AI CLI in the terminal and writes a record as well, without tokens when the CLI reports none.

**source-inventory**

8. **Built-in kinds and the Extractor declaration**: the built-in kinds are the entities `file`, `directory`, `build-unit` and `chunk` (reserved) and the relations `contains` and `depends-on`. An Extractor declares its kinds in a JSON file: `name`, `version`, and `kinds[]` with `name`, `type` (`entity` or `relation`), `description`, the `attrs` JSON Schema and, for a relation, its `from` and `to` kinds. A built-in regex Extractor uses the same file with `rules[]` added. P6 builds the mechanism and ships no regex Extractor beyond the built-in Facts.
9. **The manifest catalogue**: a built-in data file maps manifest file names to a build system (`pom.xml`, `build.gradle` and `build.gradle.kts`, `package.json`, `Cargo.toml`, `go.mod`, `*.csproj` and `*.sln`, `pyproject.toml` and `setup.py`, `Makefile`, `CMakeLists.txt`); a Workspace extends it in its config. `depends-on` is read only where a manifest names another unit of the same Scan (Maven modules and dependencies, npm and Cargo workspaces, a `replace` in `go.mod`, a csproj `ProjectReference`); other units get no edges.
10. **Deterministic narrowing** (`search` for terms, ORM mappings, SQL) as Set generators waits for P8; in P6 the one Set generator over Facts is `find --format jsonl`.

## History

- 2026-12-14T13:04:09.832550700Z r1 agent:meta ticket create content — created
- 2026-12-14T13:04:11.036714800Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-14T13:04:12.152091800Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
