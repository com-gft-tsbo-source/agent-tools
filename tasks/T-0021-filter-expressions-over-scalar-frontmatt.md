---
id: T-01M7MWQPEEKFPXQWQF9ABTQ3SR
handle: T-0021
type: task
title: Filter expressions over scalar frontmatter fields
status: done
revision: 5
created: 2026-11-17T13:56:53.344840900Z
updated: 2026-11-17T15:50:34.626422200Z
author: agent:meta
refs: []
group: p2
role: coder
template: work-on-task
review: human
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/049-filter-expressions.md
  - name: enhancements
    glob: architecture/roadmap/tickets/048-query-output-and-graph-enhancements.md
  - name: queries
    glob: architecture/roadmap/tickets/017-document-queries.md
  - name: extensions
    glob: architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md
  - name: findings
    glob: architecture/roadmap/tickets/019-structured-findings.md
  - name: limits
    glob: architecture/roadmap/tickets/027-limiting-list-output.md
  - name: groups
    glob: architecture/roadmap/tickets/024-managing-groups.md
  - name: cli-mapping
    glob: architecture/roadmap/tickets/004-openapi-cli-mapping.md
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
  - name: adr-calls
    id: ADR-0006
    min-status: approved
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/filter/FilterExpression.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/HelpWriter.java
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/CLAUDE.md
  - path: CLAUDE.md
---
Replace the filter flags of at-task, at-doc and at-spec with one Filter Expression in `--filter '<expr>'`, and settle the field model that T-0022 to T-0025 build on. Every rule is in 'Filter Expressions' (input decision); where an older ticket differs, it wins. Read it first, together with phase-2 deliverable 10 (input phase) and the tickets it amends.

## Scope

1. **Parser and evaluator in common** (`domain/filter`, output `filter`): the syntax of decision items 1-2 (and, or, not, parentheses, implicit and; `= != ~ < <= > >=`, `exists(field)`; bare and quoted values; a syntax error is exit 2 naming the position). It evaluates against one data map per object (stored frontmatter plus Virtual Fields) and the effective schemas of the types in scope, which the calling Tool supplies through a port. Reuse the glob of `--where` (doc's `Glob`) and the dot-path flattening of `FieldPath`; move them to common where both Tools need them.
2. **Field model** (items 3-6): scalar fields, lists of scalars, dot paths through objects and lists of objects (any element matches); names as stored, kebab-case, no aliases; field names checked against the effective schema (Type Extensions included), free names below `vars`, `defaults`, `iteration`, `enriched`. Virtual Fields `description` (Tasks and Groups: body without `## History`), `state` (Tasks, derived as `ReadModel` does today), `path`, `mtime` (= `updated`), `ctime` (= `created`), `ftime` (file mtime from the index). Comparisons by schema type: numbers, timestamps (chronological against a timestamp, age against a duration `30m`/`1d`/`2w`), enums by schema order (the three open sub-states of `state` share open's rank); ordering an unordered field, or a value no type in scope knows, is exit 2. Absent fields match only `!=`. Expose the data map so T-0022's `print:` can use the same map.
3. **at-task** (input task-contract): `list` takes `--filter` instead of `--status`, `--group`, `--label`; `group list` instead of `--status`. A Group heading is shown only if one of its entries (Tasks, Sets, Loops) matches. `show`, `next`, `ready` and `redo` (its `--group`/`--status` stay) are unchanged.
4. **at-doc and at-spec** (input doc-contract): `find`, `list` and `at-spec list` take `--filter` instead of `--status` and `--where`. `--type` becomes repeatable and stays the scope selector. `superseded` Documents are hidden unless `--all` is given. `--ref-to`, `--ref-from`, `--rel`, `--covers`, `--grep`, `--fields`, `--limit`, `--offset` stay unchanged. at-task's in-process call in `AtDocDocuments` passes a filter (it wants every status: use `--all`).
5. **Help** (item 10, output `help`): every enum parameter, repeatable and query parameters included, lists its values. A new generic contract extension `x-cli-values: <name>` on a parameter lets the Tool supply values at runtime; the startup contract checks know it. `--type` lists the built-in types and, with a Workspace, its own types; `--filter` lists the syntax, operators, Virtual Fields and the fields of each type in scope with their values. Without a Workspace only built-in values. Document the extension next to `x-cli-name` and the others in tools/CLAUDE.md (input tools-guide).
6. **Migration** (item 11): the old flags are removed, no aliases. Update the live docs that use them (`CLAUDE.md`: `at-task list --group p2`), the error messages and javadoc naming them (Documents, Condition, DocumentQuery, Redo where it refers to list flags), and the tests. Closed tickets and done Tasks keep their text.

## Tests

Test-first. Unit tests in common for the parser (precedence, implicit and, quoting, keywords as quoted values, error positions) and the evaluator (any-match on lists, dot paths through lists of objects, absent fields and `!=`, enum order, `state` ranks, timestamp vs duration, unknown field and unknown value exit 2). End to end through CliHarness in a scratch Workspace: rewrite the filter cases of DocCliTest and GroupsCliTest to `--filter`; cover `--type` repeated, `--all`, a Group heading dropped when nothing in it matches, the old flags refused (exit 2), a Workspace Type Extension field accepted in a filter, and `--help` of `at-doc find` and `at-task list` showing types, fields and enum values. Check the `--format md` output of the changed commands.

## History

- 2026-11-17T13:56:53.324133300Z agent:meta — created
- 2026-11-17T14:27:00.259499200Z agent:meta — updated description, inputs, outputs
- 2026-11-17T14:41:13.281868900Z agent:coder [open → in-progress] — started
- 2026-11-17T14:55:31.322879300Z agent:coder — Filter Expression in common (parser, typed evaluator, help), x-cli-values hook, timestamp formats in schemas; at-doc/at-spec switched to --filter/--all with repeatable --type; common and doc tests green.
- 2026-11-17T15:00:53.616528800Z agent:coder — at-task list and group list switched to --filter (Virtual Fields description and state; Group heading only with matches); x-cli-values tests in common; CLAUDE.md and tools/CLAUDE.md updated; mvn verify green.
- 2026-11-17T15:00:57.012492100Z agent:coder [in-progress → in-review] — finished: Filter Expressions (--filter, Virtual Fields, typed comparisons, x-cli-values help) replace --status, --group, --label and --where in at-task, at-doc and at-spec.; waiting for review
- 2026-11-17T15:50:34.626422200Z human:tsbo [in-review → done] — approved in REVIEW-0017
