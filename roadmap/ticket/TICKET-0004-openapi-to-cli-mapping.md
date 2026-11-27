---
id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
handle: TICKET-0004
type: ticket
title: OpenAPI to CLI mapping
status: resolved
revision: 1
created: 2026-11-27T12:48:31.681243100Z
updated: 2026-11-27T12:48:31.681243100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPXZ2329BX4917QY7YVT
    rel: depends-on
    handle: TICKET-0002
kind: prototype
gist: CLI derived at runtime from `openapi.yaml` by a generic dispatcher in `common`;
  dotted flags for nested bodies; only `x-cli-name` and `x-cli-stream` as extensions.
resolved: 2026-11-27T12:48:31.599930000Z
---
# OpenAPI to CLI mapping

## Question

Should a Tool's CLI be derived at runtime from its OpenAPI contract by a generic dispatcher in `common` (operationId → subcommand, parameters → flags, request body → stdin JSON / `--file`, responses → stdout JSON / exit codes), or hand-written and contract-tested against the OpenAPI file? Prototype the dispatcher against a stub task-tool contract and judge whether the mapping rules hold without per-tool exceptions.

## Resolution

> Amended by [The Task graph](TICKET-0051-the-task-graph.md): a further generic extension `x-cli-fence: <language>` wraps the `x-cli-text` output in a fenced code block of that language with `--format md`; the startup check rejects it on an operation without `x-cli-text`.

> Amended by [Output fields and Print Templates](TICKET-0050-output-fields-and-print-templates.md): a further generic extension `x-cli-objects: true` marks an operation whose objects `--format fields:` and `--format print:` can show; other operations refuse those formats.

> Amended by [Filter Expressions](TICKET-0049-filter-expressions.md): a further generic extension `x-cli-values: <name>` lets the Tool supply a parameter's values at runtime for `--help`; every enum parameter lists its values in the help.

> Amended by [Checking Documents](TICKET-0029-checking-documents.md): `x-cli-rest` on one array query parameter makes it take the positionals after the path parameters (`lint [<documents>...]`, `validate <documents>...`).

> Amended by [Commands per Executable and multi-line fields](TICKET-0026-commands-per-executable-and-multi-line-f.md): an `operationId` whose first word is the Executable's name without `at-` drops that word in that Executable (`spec.list` → `at-spec list`); command words must be unique, and no command a group prefix, within each Executable.

> Amended by [Managing Groups](TICKET-0024-managing-groups.md): `x-cli-map` makes a free-form object property a repeatable `--<name> key=value` flag.

> Amended by [Raw text output of one response field](TICKET-0021-raw-text-output-of-one-response-field.md): a third generic extension `x-cli-text: <property>` prints only that response property, raw, with `--format text|md`.

> Amended by [Source inventory facts](TICKET-0018-source-inventory-facts.md): a Tool may expose several executables ([ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md)). The launcher passes its executable name, and the dispatcher exposes only operations whose standard OpenAPI `tags` include it. Every operation carries at least one executable tag (startup contract check).

> Amended by [Declaring executables in the contract](TICKET-0020-declaring-executables-in-the-contract.md): `info.x-tool` is the Tool name. Executables are declared as top-level `tags` named `at-<name>`, which replaces the table row "`info.x-tool` → executable name".

Prototype: branch `prototype/openapi-cli-mapping`, file `tools/common/PROTOTYPE-openapi-cli-mapping.html` (single HTML file, open by double-click; stub `task` and `prompt-runner` contracts, six walkthroughs).

**Verdict: derive the CLI at runtime.** A generic dispatcher in `common` reads the Tool's `openapi.yaml` at startup; adding an operation needs no CLI code. `--help` is generated from the contract.

Mapping rules:

| OpenAPI | CLI |
|---|---|
| `info.x-tool` | executable name |
| `operationId`, dot-separated kebab words (enforced by contract check) | subcommand words: `blocker.add` → `task blocker add`; also the later MCP tool name |
| path parameters | positional arguments, in path order |
| query + header parameters | `--kebab-name value`; arrays repeat the flag; booleans `--x` / `--no-x` |
| request body, scalar / scalar-array properties | flags, like query parameters |
| request body, nested objects (any depth) | dotted flags `--a.b.c value`; `--body '{json}'` / `--body @file` / stdin for the whole body |
| request body, arrays of objects | only via `--body` / stdin |
| 2xx | JSON on stdout, exit 0 |
| errors | fixed table (starting point for [CLI conventions](TICKET-0005-cli-conventions.md)): 0 OK · 1 internal · 2 usage · 3 not found · 4 conflict · 5 rejected |

Only two CLI extensions, both generic (same meaning in every Tool):
- `x-cli-name` on a parameter: overrides the derived flag name (e.g. `If-Match` → `--revision`).
- `x-cli-stream: ndjson` on an operation: long-running operations (e.g. the Orchestrator loop) emit one JSON event per line on stdout; the exit code comes from the stop reason.

Contract checks at startup reject: non-conforming `operationId`s, flag-name collisions (query/header vs body), a command that is also a group prefix, non-JSON responses without `x-cli-stream`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/004-openapi-cli-mapping.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.599930000Z r1 agent:author — imported
