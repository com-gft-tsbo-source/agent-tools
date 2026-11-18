---
id: 050
title: Output fields and Print Templates
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [4, 5, 17, 21, 25, 26, 40, 48, 49]
---

## Question

[Query, output and graph enhancements in P2](048-query-output-and-graph-enhancements.md) gives every command that returns Tasks, Groups or Documents two more `--format` values: `fields:<f1>,<f2>,…` (chosen fields as a table) and `print:<template>` (a Go `text/template` per object), over the field model of [Filter Expressions](049-filter-expressions.md). The responses do not carry the Virtual Fields, `at-doc show` nests the fields under `frontmatter`, and `--format` is a global flag that every command accepts and the config may set. How do the fields reach the formatter, what do the two formats print, which commands take them, where does a template come from, and what becomes of `--fields`?

## Resolution

Grilled with the human while detailing T-0022. Amends [CLI conventions](005-cli-conventions.md), [OpenAPI to CLI mapping](004-openapi-cli-mapping.md), [Document queries](017-document-queries.md) and [Filter Expressions](049-filter-expressions.md). Term added to `CONTEXT.md`: Print Template. No ADR; ADR-0002, ADR-0004 and ADR-0006 are unchanged.

1. **`--format fields:<f1>,<f2>,…`** prints a Markdown table, as `--format md` prints tables ([Readable Markdown output](025-readable-markdown-output.md)): one row per object in the command's order, the column headers are the names exactly as given. A list of scalars is one comma-separated cell; multi-line text is joined into one line, since a row stays on one line ([Commands per Executable and multi-line fields](026-commands-per-executable-and-multi-line-fields.md)); an object-valued field is exit 2 and must be named by dot path. An empty field list is exit 2. An absent field is an empty cell. A script wanting machine output uses `print:` or `json`.
2. **`--format print:<template>`** renders one Go `text/template` per object through the engine of ADR-0004 (`common.domain.template`), with the engine's built-in functions only (not `at-template`'s). Each rendering is followed by a newline unless it ends with one; an empty rendering prints nothing, so `{{if …}}` acts as a filter; no header, no footer. The shell passes `\t` literally: a tab is `{{"\t"}}`.
3. **Template source**: `print:<inline template>`, `print:@<file>` (a file, relative to the working directory), `print:-` (stdin), as `--body` does. No lookup on the Template Search Path.
4. **Fields**: the names of [Filter Expressions](049-filter-expressions.md) item 3 and 4: stored fields as stored (kebab-case), dot paths, Virtual Fields (`description`, `state`, `path`, `mtime`, `ctime`, `ftime`). In `fields:` each name is checked like a filter field: declared in the effective schema of a type in scope (for a single-object read, the object's own type) or a Virtual Field, free below `vars`, `defaults`, `iteration`, `enriched`; else exit 2. In `print:` the data map holds every field declared for the object's type (nil when absent) plus the Virtual Fields, so `{{.status}}` never fails on a declared field; with the engine's `missingkey=error`, any other name is an execution error. A hyphenated name is read with `index . "lease-until"`.
5. **Errors**: a template parse error is exit 2 naming the position. An execution error is exit 2 naming the object's Handle and the engine's message, after the renderings already printed.
6. **Command line only**: `fields:` and `print:` are accepted only from `--format` on the command line. In the user or Workspace config, or `AGENT_TOOLS_COMMON_FORMAT`, they are exit 2; there `json|jsonl|text|md` stay.
7. **Mechanism**: the JSON response stays unchanged. A handler hands its objects to the dispatcher next to the body, as `common.domain.filter.FieldData` (e.g. `Result.ok(body)` plus the objects). For `fields:` the dispatcher computes only the named fields; for `print:` it passes a map whose Virtual Fields are computed only when the template reads them (`description` reads the body). A new generic contract extension `x-cli-objects: true` marks an operation that supports the two formats; the startup contract checks know it. Any other command refuses `fields:` and `print:` with exit 2, and `--help` names the two formats only for marked commands.
8. **Commands**: the lists `at-task list`, `at-task ready`, `at-task group list`, `at-doc find`, `at-doc list`, `at-spec list`; the single-object reads `at-task show`, `at-task next`, `at-task group show`, `at-doc show`, `at-spec show` (one row, one rendering). No write command (`create`, `start`, `finish`, …), no new `find` command. `at-review` takes them when T-0025 builds it.
   - `at-task list`: one row per entry (Tasks, Sets, Loops) in list order, without Group headings, as `jsonl`; the `group` field gives the Group as stored, by its key (`p2`), not its Handle.
   - `at-task next` without a Task stops as today and prints nothing; its exit code is unchanged.
   - `--limit` and `--offset` apply before formatting.
9. **`--fields` stays** as the JSON parameter of `at-doc find` and `at-doc list`: it adds the named fields to each summary. It now also takes Virtual Fields and dot paths, is checked like a filter field (item 4), and comes to `at-spec list`. `at-task`'s in-process call in `AtDocDocuments` is unchanged. `--format fields:` is its readable form.
