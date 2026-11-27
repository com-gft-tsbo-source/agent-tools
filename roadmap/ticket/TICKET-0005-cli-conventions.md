---
id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
handle: TICKET-0005
type: ticket
title: CLI conventions
status: resolved
revision: 1
created: 2026-11-27T12:48:31.681791700Z
updated: 2026-11-27T12:48:31.681791700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: depends-on
    handle: TICKET-0004
kind: grilling
gist: JSON stdout, RFC 9457 errors on stderr, `.agent-tools/` Workspace marker, layered
  YAML config, exit codes incl. 10–13 stop reasons, `at-` launcher prefix, stdin only
  via `--body -`.
resolved: 2026-11-27T12:48:31.599930000Z
---
# CLI conventions

## Question

What conventions do all Tools share: exit-code table, output formats (JSON default vs `--format=md`), stdin/stdout/stderr usage, how a Tool finds its Workspace (`--workspace`, env var, upward search for a marker), configuration file location and precedence, logging, `--help`/`--version`, and naming of launcher scripts?

Starting point from [OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md): exit codes 0 OK · 1 internal · 2 usage · 3 not found · 4 conflict · 5 rejected; still to add: exit codes for the stop reasons of `x-cli-stream` operations, and the NDJSON event shape.

## Resolution

> Amended by [Errors as JSON, reports in the requested format](TICKET-0087-errors-as-json-reports-in-the-requested.md): an error is a problem, JSON on stderr in every format; a requested report (`lint`, `validate`) is the response on stdout in the requested format, also with a non-zero exit.

> Amended by [Templates from stdin and overrides in at-template render](TICKET-0064-templates-from-stdin-and-overrides-in-at.md): `at-template render --template -` reads the template from stdin (item 9).

> Amended by [The Task graph](TICKET-0051-the-task-graph.md): the config key `common.graph.styles.<class>` overrides the Mermaid style of a graph class for `at-task graph` and `at-doc graph`; an unknown class is exit 2.

> Amended by [Output fields and Print Templates](TICKET-0050-output-fields-and-print-templates.md): `--format fields:<f>,…` (a Markdown table of chosen fields) and `--format print:<template>` (a Print Template per object, inline, `@file` or `-` for stdin) on commands returning Tasks, Groups or Documents; both only on the command line, never from the config.

> Amended by [Fixed-width timestamps](TICKET-0036-fixed-width-timestamps.md): every timestamp a Tool writes is UTC with exactly nine fractional digits (`2026-11-12T12:24:51.489936000Z`), formatted by one function in `common`; reading accepts any ISO-8601 instant; no migration.

> Amended by [Readable Markdown output](TICKET-0025-readable-markdown-output.md): `--format md` is the readable output of every Tool, rendered generically by tables and sections.

> Amended by [Declaring executables in the contract](TICKET-0020-declaring-executables-in-the-contract.md): launcher names (item 8) equal the contract's top-level `tags` (`at-<name>`), not `info.x-tool`, which is the Tool name.

1. **stdout**: always JSON by default; `--format text|md` for humans (a personal default may be set in the user config). No TTY detection.
2. **Errors**: one JSON object on stderr in RFC 9457 problem-details shape (`type`, `title`, `status`, `detail`, `exit`, …). The same schema is the `default` error response in every contract.
3. **Workspace discovery**: `--workspace <dir>` → env `AGENT_TOOLS_WORKSPACE` → upward search for the marker directory `.agent-tools/` (holds Workspace config and `index.json`). Not found → exit 2. Tools that need no Workspace (`at-template`, `at-workspace init`) skip discovery.
4. **Configuration** (low → high): built-in defaults → `~/.agent-tools/config.yaml` → `<ws>/.agent-tools/config.yaml` → env `AGENT_TOOLS_<KEY>` → `--config <file>` → flags. YAML, one section per Tool plus `common`.
5. **Streaming (`x-cli-stream: ndjson`)**: one event per stdout line `{"ts","event","data"}`; the last line is always `{"event":"stopped","reason":…}`. Exit codes 10–19 = stopped normally: 10 waiting for the human (Blocker/Review), 11 done (nothing ready, nothing waiting), 12 iteration limit, 13 budget/time limit. Ctrl-C → 130.
6. **Logging**: `java.util.logging` to `<ws>/.agent-tools/logs/<tool>.log`; `-v/--verbose` also echoes to stderr, `-q/--quiet` leaves only the error object. Without a Workspace: stderr only, only with `-v`.
7. **Reserved global flags**: `--help`, `--version`, `--workspace`, `--config`, `--format`, `--verbose`/`-v`, `--quiet`/`-q`. The contract check rejects operation parameters mapping to these. `--version` prints jar version and contract `info.version`.
8. **Launcher names**: prefix `at-` (`at-task`, `at-template`, `at-spec`, `at-doc`, `at-prompt-runner`, `at-workspace`, `at-source-inventory`); equals `info.x-tool`.
9. **stdin**: read only with `--body -`; never implicitly.

Complete exit-code table: 0 OK · 1 internal · 2 usage · 3 not found · 4 conflict · 5 rejected · 10 waiting for human · 11 done · 12 iteration limit · 13 budget/time limit · 14 busy (added by [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md)) · 130 interrupted.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/005-cli-conventions.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.599930000Z r1 agent:author — imported
