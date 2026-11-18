---
id: T-01M7MWR0BWYXGEFSW6KXAKXCJA
handle: T-0022
type: task
title: Select output fields and print templates with --format
status: done
revision: 5
created: 2026-11-17T13:57:03.503794400Z
updated: 2026-11-18T08:29:46.170199700Z
author: agent:meta
refs:
  - id: T-01M7MWQPEEKFPXQWQF9ABTQ3SR
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/050-output-fields-and-print-templates.md
  - name: fields
    glob: architecture/roadmap/tickets/049-filter-expressions.md
  - name: enhancements
    glob: architecture/roadmap/tickets/048-query-output-and-graph-enhancements.md
  - name: cli-conventions
    glob: architecture/roadmap/tickets/005-cli-conventions.md
  - name: cli-mapping
    glob: architecture/roadmap/tickets/004-openapi-cli-mapping.md
  - name: queries
    glob: architecture/roadmap/tickets/017-document-queries.md
  - name: markdown
    glob: architecture/roadmap/tickets/025-readable-markdown-output.md
  - name: raw-text
    glob: architecture/roadmap/tickets/021-raw-text-output.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: task-contract
    glob: tools/task/src/main/resources/openapi.yaml
  - name: doc-contract
    glob: tools/doc/src/main/resources/openapi.yaml
  - name: adr-cli
    id: ADR-0002
    min-status: approved
  - name: adr-templates
    id: ADR-0004
    min-status: approved
  - name: adr-calls
    id: ADR-0006
    min-status: approved
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/OutputFormat.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/operation/Result.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Renderer.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/ContractChecks.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/HelpWriter.java
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/CLAUDE.md
---
Give every command that returns Tasks, Groups or Documents two more `--format` values: `fields:<f1>,<f2>,...` (a Markdown table of the chosen fields) and `print:<template>` (a Print Template rendered per object). Every rule is in 'Output fields and Print Templates' (input decision); where an older ticket differs, it wins. Read it first, together with 'Filter Expressions' (input fields), whose field model and `common.domain.filter` (FieldData, FilterType, FieldPath) this Task builds on, and phase-2 deliverable 10 (input phase).

## Scope

1. **Formats in common**: `OutputFormat` gets `fields:` with its field list and `print:` with its template; the template is inline, `@<file>` (relative to the working directory) or `-` (stdin, as `--body -`). Both are accepted only from `--format` on the command line; from the user or Workspace config or `AGENT_TOOLS_COMMON_FORMAT` they are exit 2 (decision item 6). An empty field list is exit 2.
2. **Objects next to the body** (decision item 7): a handler hands the dispatcher its objects as `FieldData` next to the unchanged JSON body (extend `Result`). JSON, jsonl, text and md output stay exactly as today.
3. **Rendering**: for `fields:`, a Markdown table as `Renderer` writes tables: one row per object in the command's order, headers as given, a list of scalars comma-separated, multi-line text joined into one line, an absent field an empty cell, an object-valued field exit 2 (name it by dot path). For `print:`, the template engine of ADR-0004 (`common.domain.template.Templates`) with its built-in functions only; one rendering per object, followed by a newline unless it ends with one, nothing for an empty rendering. Compute only the named fields for `fields:`; for `print:`, pass a map whose Virtual Fields (`description` reads the body, `ftime`) are computed only when the template reads them. The map holds every field declared for the object's type, nil when absent, plus the Virtual Fields; any other name fails under the engine's `missingkey=error`.
4. **Checks** (decision items 4, 5): in `fields:` every name is checked like a filter field against the effective schemas of the types in scope (for a single-object read, the object's own type) or is a Virtual Field; free below `vars`, `defaults`, `iteration`, `enriched`; else exit 2. A template parse error is exit 2 naming the position; an execution error is exit 2 naming the object's Handle and the engine's message, after the renderings already printed.
5. **Contract extension**: a new generic operation extension `x-cli-objects: true` marks an operation that supports the two formats; the startup contract checks know it. Any other command refuses `fields:` and `print:` with exit 2. `--help` (`HelpWriter`) names the two formats only for marked commands. Document the extension in tools/CLAUDE.md next to `x-cli-text` and `x-cli-values`.
6. **Commands** (decision item 8): mark and wire `at-task list`, `ready`, `group list`, `show`, `next`, `group show`; `at-doc find`, `list`, `show`; `at-spec list`, `show`. No write command, no new `find`. `at-task list` gives one row per entry (Tasks, Sets, Loops) without Group headings, the `group` field holding the Group's Handle. `next` without a Task stops as today and prints nothing. `--limit` and `--offset` apply before formatting.
7. **`--fields`** (decision item 9): stays the JSON parameter of `at-doc find` and `list` and comes to `at-spec list`; it now also takes Virtual Fields and dot paths, checked as in item 4. `AtDocDocuments` keeps working unchanged.

## Tests

Test-first. Unit tests in common: parsing the two format values (inline, `@file`, `-`, empty field list), refusal from config and env, the table (lists, multi-line text, absent field, object-valued field), the print data map (declared but absent field is nil, unknown name fails, lazy Virtual Fields), the trailing-newline and empty-rendering rules, the `x-cli-objects` contract check. End to end through CliHarness in a scratch Workspace for each marked command of at-task, at-doc and at-spec: `fields:` with stored fields, a dot path and Virtual Fields (`state`, `mtime`, `description`); `print:` inline, from a file and from stdin, with a hyphenated field through `index`; an unknown field (exit 2); a parse error and an execution error (exit 2, the Handle named); `fields:` on an unmarked command (exit 2); `at-task list` across two Groups; `next` without a Task; `--fields` with a Virtual Field on `at-spec list`; `--help` of a marked and an unmarked command. Check the `--format md` output of the changed commands (it must not change).

## History

- 2026-11-17T13:57:03.481456400Z agent:meta — created
- 2026-11-17T16:17:02.676030100Z agent:meta — updated description, inputs, outputs
- 2026-11-18T07:55:38.336852900Z agent:coder [open → in-progress] — started
- 2026-11-18T08:02:11.849593600Z agent:coder — common: --format fields:/print: (ObjectFormat), FieldObjects next to the body in Result.Ok, FieldSelection checks, lazy Print Template data map (FieldData.data(type)), x-cli-objects in the contract model, checks and help; refused from config; common tests green.
- 2026-11-18T08:08:30.883507200Z agent:coder — at-doc/at-spec (find, list, show; --fields with Virtual Fields and dot paths, also on at-spec list) and at-task (list, ready, next, show, group list, group show) marked x-cli-objects and return their FieldObjects; tools/CLAUDE.md documents x-cli-objects; mvn verify green; md output unchanged.
- 2026-11-18T08:08:33.811899700Z agent:coder [in-progress → in-review] — finished: --format fields: and print: on the reading commands of at-task, at-doc and at-spec via x-cli-objects and FieldObjects; reviewer: Result.Ok's new objects component, the lazy FieldData.data(type) map, Transitions.next now re-reading the Task after --claim, and that a Task's group field holds the Group key, not its Handle as ticket 050 item 8 says.; waiting for review
- 2026-11-18T08:29:46.170199700Z human:tsbo [in-review → done] — approved in REVIEW-0018
