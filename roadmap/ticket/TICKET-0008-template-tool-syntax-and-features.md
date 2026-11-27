---
id: TICKET-01M8EGSPY16XJ103FQMB73YMTH
handle: TICKET-0008
type: ticket
title: Template tool syntax and features
status: resolved
revision: 1
created: 2026-11-27T12:48:31.681791700Z
updated: 2026-11-27T12:48:31.681791700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: engine now Go templates (originally JMustache, superseded by ADR 0004); Workspace-specific
  Template Search Path keyed by Task `group`/`role`, or `path:` direct; `render` is
  an Agent Command.
resolved: 2026-11-27T12:48:31.601935800Z
---
# Template tool syntax and features

## Question

What does the template Tool render and how: placeholder syntax, variable sources (CLI flags, JSON file, document frontmatter, Task fields), includes/partials, conditionals and loops (or deliberately none), embedding referenced documents into a Prompt, escaping, error behaviour on missing variables, and where Prompt Templates are looked up?

## Resolution

> Amended by [Listing and linting by name](TICKET-0078-listing-and-linting-by-name.md): `lint [<templates>...]` takes templates in the forms of `render --template` (name, `path:<file>`, `-`), exclusive with `--dir`; an unknown one is exit 3.

> Amended by [Templates from stdin and overrides in at-template render](TICKET-0064-templates-from-stdin-and-overrides-in-at.md): `render --template -` reads the template from stdin, `-` is never looked up as a name, and `template` in the output is then `-` (items 4, 6); `--set <path>=<value>` overrides any path of the data after `--var`.

> Amended by [Raw text output of one response field](TICKET-0021-raw-text-output-of-one-response-field.md): `render` marks `prompt` with `x-cli-text`, which is how `--format text` emits the raw Prompt.

> **Amended by [Sets and iteration](TICKET-0012-sets-and-iteration.md) / [ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md):** the engine is **Go `text/template`, implemented in-house** in `common/template`, not JMustache (JMustache leaves the Whitelist). Syntax: `{{ .task.title }}`, `{{ if }}`, `{{ range }}`, partials via `{{ template "_partials/…" . }}` (looked up along the same Template Search Path); strict on missing keys; no escaping. Lookup, search path, frontmatter, `render`/`which`/`lint` below stay valid.

Test Project isolation noted: the Test Project is itself a template engine; it did not inform this design, and Jinja-style engines were deliberately not considered.

1. **Engine**: logic-less Mustache semantics (placeholders, sections, inverted sections, partials; no expressions or filters), implemented with **JMustache** `com.samskivert:jmustache:1.16` (BSD, zero runtime deps, 81 KB) — added to the Whitelist. Configured with `escapeHTML(false)` and `strictSections(true)`; missing variables fail (JMustache default) → exit 2. Hidden behind a small `TemplateEngine` interface (fallback: mustache.java or an own subset), because the last JMustache release is from 2023 — and because a Jinja2-compatible engine is likely needed later (see [Templated Task definitions](TICKET-0011-templated-task-definitions.md)). Comparison: verified against Maven Central / GitHub on 2026-11-05 (zero-dep, strict default, `withLoader`, `Map.get` resolution).
2. **Variables** — superseded by the merged `vars.*` namespace and precedence in [Group definitions and variables](TICKET-0014-group-definitions-and-variables.md); original decision (high → low): `--var k=v` → `--vars <file.json|yaml>` → `--task <Handle>` (`task.*`, named inputs as `inputs.<name>.*` incl. `body`) → Workspace config `common`.
3. **Escaping**: none; Prompts are plain text.
4. **Lookup**:
   - New Task field **`group`** (exactly one value, set by the Meta-Agent from the Transformation Plan; also reported by `at-task progress`) — amends [Task model](TICKET-0007-task-model.md).
   - Ordered **template search path** in the Workspace config, entries may use Task-field placeholders, first match wins; partials (`_partials/`) resolved along the same path:
     ```yaml
     template:
       search-path: [prompts/{group}/{role}/, prompts/{group}/, prompts/{role}/, prompts/, "builtin:"]
     ```
     Default when unset: `prompts/{role}/`, `prompts/`, `builtin:` (= `dist/prompts/`). `--template-path <dir>` is searched first.
   - **Direct specification**: a template given as `path:<file>` (Task field `template` or `render --template`) bypasses the search path; relative paths resolve against the Workspace root.
   - `at-template which --task <Handle>` (human command) shows the expanded search path, every location tried and the winner; `render` reports the resolved file in its JSON output for the Run record.
   - The search path is owned by the human in the Workspace config; the Meta-Agent may only propose changes (via Blocker/Review).
5. **Template frontmatter** (Prompt Templates are not Documents — no ID, no lifecycle, versioned in git): `role`, `kinds` (Transformation kinds the template supports — added by [Self-hosting Workspace](TICKET-0010-self-hosting-workspace.md)), `requires` (inputs named by role, e.g. `inputs.plan`; checked before rendering), `outputs` (Document Types), `agent-commands` (Agent Commands the template uses). Lint and `at-task create` check Task `role`/`outputs` against the template and that only Agent Commands are used.
6. **Output**: `render` returns JSON `{prompt, template, variables-used, warnings}` by default; `--format text` emits the raw Prompt for piping. Handles stay Handles. **`render` is an Agent Command** (`x-agent: true`); `which` is not.

**Operations**: ✱ `render`, `which`, `lint` (check templates: frontmatter, partials resolvable, Agent-Command-only usage).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/008-template-tool.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.601935800Z r1 agent:author — imported
