---
id: T-01M7MWR48G04BABJF8XPP8TQKY
handle: T-0026
type: task
title: Read templates from stdin and override template variables in at-template
status: done
revision: 5
created: 2026-11-17T13:57:07.490774300Z
updated: 2026-11-19T15:24:46.456736000Z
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
    glob: architecture/roadmap/tickets/064-template-stdin-and-overrides.md
  - name: template-tool
    glob: architecture/roadmap/tickets/008-template-tool.md
  - name: variables
    glob: architecture/roadmap/tickets/014-group-definitions-and-variables.md
  - name: cli-conventions
    glob: architecture/roadmap/tickets/005-cli-conventions.md
  - name: enhancements
    glob: architecture/roadmap/tickets/048-query-output-and-graph-enhancements.md
  - name: doc-handover
    glob: architecture/roadmap/tickets/035-handing-document-reads-to-at-doc.md
  - name: doc-handover-refinements
    glob: architecture/roadmap/tickets/039-at-doc-handover-refinements.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: template-contract
    glob: tools/template/src/main/resources/openapi.yaml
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
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/operation/InvocationContext.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/operation/TaskPrompts.java
  - path: tools/template/src/main/java/com/gft/tsbo/agenttools/template/adapter/cli/TemplateModule.java
  - path: tools/template/src/main/java/com/gft/tsbo/agenttools/template/usecase/PromptTemplates.java
  - path: tools/template/src/main/resources/openapi.yaml
  - path: tools/template/src/test/java/com/gft/tsbo/agenttools/template/TemplateCliTest.java
  - path: tools/CLAUDE.md
---
Let `at-template render` take its template from stdin (`--template -`) and override any path of the template data with a repeatable `--set <path>=<value>`, and give the vars without `--task` the Brief. It serves testing Prompt Templates by hand and the user's shell scripts. Every rule is in 'Templates from stdin and overrides in at-template render' (input decision); where an older ticket differs, it wins. Read it first, together with 'Template tool syntax and features' (input template-tool) and phase-2 deliverable 10 (input phase). Build on `TemplateModule.call` and `PromptTemplates.render` in tools/template, the dispatcher's two `InvocationContext` implementations (`Cli.Context`, `LocalCalls.Context`) and the `TaskPrompts` port that at-task implements in `ReadModel`.

## Scope

1. **stdin in the context** (decision item 2): `InvocationContext` gets `stdin()`, returning the whole of stdin as text. `Cli.Context` reads it from the dispatcher's stdin, once, and only when called; `LocalCalls.Context` (an in-process call, ADR-0006) has none and throws a usage error (exit 2). No other handler calls it.
2. **`--template -`** (decision items 2, 6): when the value is exactly `-`, `render` reads the template text from `stdin()` instead of the search path; `-` is never looked up as a name. The text is parsed like a template file (frontmatter `requires`, `kinds`), partials resolve along the search path with `{group}` and `{role}` as before, and the result's `template` is `-`. `which --template -` is exit 2. Without `--template`, the Task's own template is used as today. Change `PromptTemplates.render` so that it takes the template text or the file, not only a name.
3. **`--set`** (decision items 3, 4): a repeatable string parameter of `render` only (not `which`), `<path>=<value>`, split at the first `=`; no `=`, an empty path or an empty segment is exit 2. Applied after `--task`, `--vars` and `--var`, in the order given. Each dot-separated segment is a map key; missing maps are created, also without `--task`; the last segment replaces whatever is there (a list too); a path passing through a list or a scalar is exit 2 naming the path. Values are strings. Copy what is changed: the data from at-task holds immutable maps (`group` is a `Map.of`) and the lazy layered `vars`.
4. **Order and sources** (decision item 5): apply `--set` before the `requires` check. `variables-used` reports a path that `--set` set, or one below it, with source `--set`; `vars.*` keeps its per-key sources otherwise. `--set` on `task.template`, `task.group` or `task.role` changes only the data, never the template found nor the placeholders.
5. **Vars without `--task`** (decision item 8): extend the `TaskPrompts` port with the vars for no Task (Workspace config, then the approved Brief with the newest `created`, with their sources), implemented in at-task by the code that layers them for a Task. at-template uses it whenever a Workspace and at-task are there; without a Workspace, the config only, as today.
6. **Contract and docs**: in tools/template's openapi.yaml, add `set` (description: a full path such as task.title=..., repeatable, applied last) and describe `-` in the shared `template` parameter (stdin, render only); update `info.description` with the new precedence. Update the at-template notes in tools/CLAUDE.md.

## Tests

Test-first, end to end through CliHarness in TemplateCliTest (it has `.stdin(text)`), plus unit tests of the path setting. Cover: a template from stdin with and without `--task`, with frontmatter `requires` (met and unmet) and with a partial from the search path; `template` reports `-`; `which --template -` exits 2; `--set task.title=x` with `--task` replaces the title; `--set` without `--task` building `task.title` and `inputs.spec.body` from nothing; `--set` satisfying `requires`; `--set vars.k=v` beating `--var k=w`; the later of two `--set` on one path winning; `--set task.labels=x` replacing a list; `--set task.labels.a=x` (through a list) and `--set task.title.x=y` (through a scalar) exiting 2; `--set x` (no `=`), `--set =v` and `--set a..b=v` exiting 2; a value containing `=`; `variables-used` naming `--set`; `--set task.template=other` and `--set task.group=g` not changing the template found; vars without `--task` including a Brief `vars` key, with source the Brief; and an in-process `context.call` of render with `template: -` exiting 2. `mvn verify` green.

## History

- 2026-11-17T13:57:07.468798700Z agent:meta — created
- 2026-11-19T15:08:49.651235200Z agent:meta — updated description, inputs, outputs
- 2026-11-19T15:12:29.011008300Z agent:coder [open → in-progress] — started
- 2026-11-19T15:20:05.007837700Z agent:coder — InvocationContext.stdin() (Cli reads once on demand, LocalCalls exit 2); render --template - via PromptTemplates.renderText, template reports -; which --template - exit 2; --set via template.domain.Overrides (copy-on-path, strings, maps only) after --var, before requires, source --set in variables-used; TaskPrompts.workspaceVars gives config+Brief without --task; contract and tools/CLAUDE.md updated; tests in TemplateCliTest, OverridesTest, LocalCallsTest; mvn verify green.
- 2026-11-19T15:20:07.692342200Z agent:coder [in-progress → in-review] — finished: at-template render reads a template from stdin with --template -, overrides any data path with --set after --var, and gives vars without --task the Brief; reviewer: the new abstract InvocationContext.stdin(), the new TaskPrompts.workspaceVars port method (fetches the Brief via at-doc on every render without --task), and that the in-process exit-2 case is tested in common's LocalCallsTest with a stand-in operation rather than through a real caller of render.; waiting for review
- 2026-11-19T15:24:46.456736000Z human:tsbo [in-review → done] — approved in REVIEW-0024
