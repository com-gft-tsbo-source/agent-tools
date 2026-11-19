---
id: 064
title: Templates from stdin and overrides in at-template render
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [8, 14, 48]
---

## Question

Detailing T-0026. [Query, output and graph enhancements in P2](048-query-output-and-graph-enhancements.md) outlines it: `at-template render` reads the template from stdin and overrides `task.*`, `group.*` and `inputs.*` with `key=value` under the full path, applied after `--task` and `--vars`, as `--var` does for `vars.*`. Open: what it is for; how stdin reaches a handler, which has no access to it ([CLI conventions](005-cli-conventions.md) item 9 reads stdin only with `--body -`, parsed as JSON); the flag for overrides, since `--var a.b=c` sets the literal key `a.b` in `vars`; what an override may do to lists, missing keys and types; whether it applies without `--task`, before the `requires` check and to the template lookup; what `render` reports as `template`; whether `which` takes the additions; and that without `--task` the vars skip the Brief, unlike with it.

## Resolution

Grilled with the human on 2026-11-19. Amends [CLI conventions](005-cli-conventions.md) (item 9: stdin), [Template tool syntax and features](008-template-tool.md) (items 4 and 6: lookup, output) and [Group definitions and variables](014-group-definitions-and-variables.md) (item 6: precedence). No new term, no ADR.

1. **Purpose**: testing Prompt Templates by hand and using them in the user's own shell scripts. Nothing else relies on stdin; other callers get the overrides for free, without a stability promise beyond this ticket.
2. **Stdin**: `--template -` reads the template from stdin, e.g. `cat draft.md | at-template render --template - --task T-0012`. `InvocationContext` gets a `stdin()` accessor; the handler reads it only when the value is exactly `-` (item 9 of 005 stays: never implicitly). An in-process call has no stdin: `-` there is exit 2. `-` is reserved and is never looked up as a name. Files keep `path:<file>`; there is no `@file` and no inline text. The stdin template may carry frontmatter (`requires`, `kinds`); partials still resolve along the Template Search Path, whose `{group}` and `{role}` come from `--task`, `--group`, `--role` as before. `which --template -` is exit 2 (nothing to look up).
3. **Overrides**: a new repeatable `--set <path>=<value>` on `render`. The path is the full dot path from the top of the data: `task.*`, `group.*`, `inputs.*` and also `vars.*`. Order, low → high: `--task` → `--vars` → `--var` → `--set`. `--var` keeps its meaning (a literal key in `vars`).
4. **What `--set` does**: the value is split at the first `=` and is always a string. Each segment of the path is a map key; missing maps are created, so overrides work without `--task` and build a context from nothing. The last segment replaces whatever is there, a list included. There are no list indices: a path passing through a list or a scalar is exit 2, as is an empty path or segment. The same path twice: the later wins.
5. **When overrides apply**: before the template's `requires` check, so they can satisfy it; `variables-used` reports each overridden path with source `--set`. They change only the data: overriding `task.template`, `task.group` or `task.role` changes neither which template is found nor the search path placeholders.
6. **Output**: `template` in the result is `-` for a template from stdin, the file otherwise.
7. **`which` and `lint`** stay unchanged; `which` takes neither `--set` nor a template from stdin.
8. **Vars without `--task`**: the Brief is read too, so the vars are Workspace config → Brief, as with a Task: the approved Brief with the newest `created` ([Handing at-task's Document reads to at-doc](035-handing-document-reads-to-at-doc.md) item 7), fetched on every render as [Refinements to handing Document reads to at-doc](039-at-doc-handover-refinements.md) item 2 accepts for `--task`. at-task supplies it through the `TaskPrompts` port, so at-template does not learn to find a Brief. Without a Workspace, the config only.
9. **Building it**: T-0026, detailed with these items.
