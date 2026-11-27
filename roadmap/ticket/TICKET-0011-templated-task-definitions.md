---
id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
handle: TICKET-0011
type: ticket
title: Templated Task definitions
status: resolved
revision: 1
created: 2026-11-27T12:48:31.681791700Z
updated: 2026-11-27T12:48:31.681791700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY4YSJGA2K3X5VXA5BH
    rel: depends-on
    handle: TICKET-0014
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
kind: grilling
gist: Task fields rendered on read (Run record keeps what the Agent saw); `title`
  fixed, new rendered `display`; ordered `vars` without loops; nested namespaces only;
  `redo --group` with transitive `reopen`.
resolved: 2026-11-27T12:48:31.601935800Z
---
# Templated Task definitions

## Question

Change request from the human: Task definitions themselves may use JMustache templates (e.g. `{{title}}` in the Task body). Which Task fields are rendered (body only, or also `title`, `inputs`/`outputs` globs, `labels`)? When does rendering happen: once at `create` (the file holds the result), or on read with the raw template stored? Which variables are available (the Task's own fields, named inputs, Transformation Brief values, Group variables — see [Group definitions and variables](TICKET-0014-group-definitions-and-variables.md) —, per-item data from iteration — see [Sets and iteration](TICKET-0012-sets-and-iteration.md))? How are self-references (`{{title}}` inside `title`) and missing variables handled, and how does this relate to Prompt Templates rendered by `at-template` ([Template tool syntax and features](TICKET-0008-template-tool-syntax-and-features.md))?

## Resolution

> Amended by [Detailing group update revisions](TICKET-0089-detailing-group-update-revisions.md): `group update` refuses (exit 2) to make a member unrenderable that renders today, instead of leaving it to a Blocker at the next `next`/`start` (item 5).

> Amended by [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md): `group update` raises the revision of every member Task whose rendered definition changes, with a History entry.

> Amended by [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md): `redo` and `reopen` take `--to draft|open`, default `open`.

> Amended by [Group descriptions as templates](TICKET-0074-group-descriptions-as-templates.md): a Group's description is rendered too, when `at-template render --task` builds the Prompt, against the Prompt's data incl. `task.labels`.

> **Amended by [Sets and iteration](TICKET-0012-sets-and-iteration.md) / [ADR 0004](../../docs/adr/ADR-0004-go-text-template-as-the-single-template.md):** templates use Go `text/template` syntax — namespaces are written with a leading dot (`{{ .task.title }}`, `{{ .vars.table }}`); literal braces via `{{"{{"}}` or per-entry `delims: ["[[", "]]"]` instead of the Mustache delimiter switch; `render: false` stays. Iteration values come from the Loop's configurable names (`as`, `batch-as`, `index-as`, `.loop.count`). Item 9 (Jinja2 outlook) is superseded.

1. **When**: the Task file keeps the raw template; it is rendered whenever the Task is read (`show`, `next`, `ready`, readiness checks, `render --task`). The **Run record keeps the rendered version** the Agent saw. Changed Group variables therefore affect every Task not yet started; running/finished Tasks stay documented exactly by their Run records.
2. **Fields**
   - `title` is **fixed** (never rendered) and available everywhere as `task.title`.
   - New field **`display`** (rendered). Log output, `progress` and Stop Summaries show `display` if set, otherwise `title`.
   - Rendered: `vars`, `display`, `review`, `template`, `labels`, `inputs`, `outputs`, body.
   - Never rendered (structural): `type`, `status`, `group`, `role`, `refs`, `title`, and everything the Tool maintains (`revision`, `attempts`, `lease-until`, History). `group` must stay unrendered because it selects which Group `vars` apply.
3. **Rendering order** (each step sees only what came before; no cycles by construction):
   1. `vars` — a variable may reference lower layers (Workspace config, Brief, Group) and variables declared **above it in the same layer** (evaluate top to bottom, like sequential `set` statements; no recursion — JMustache never re-renders inserted values). Group `vars` are rendered the same way against Brief and Workspace config. Iteration items and `--var`/`--vars` are data, never rendered. A forward or self reference shows up as a missing variable.
   2. `display`, `review`, `template`, `labels`, `inputs`, `outputs` — may use `vars.*`, `group.*`, structural `task.*` incl. `task.title`, iteration values.
   3. body — may use everything, incl. `task.display` and `inputs.*` (resolved input Documents).
   After rendering, `review` must be `none | agent | human | agent+human` and `template` must resolve along the Template Search Path.
4. **Namespaces only**: the render context contains only the nested namespaces (`task.*`, `group.*`, `vars.*`, `inputs.*`, iteration values) — `{{task.title}}`, never `{{title}}`; same rule in Task definitions and Prompt Templates. (JMustache supports either; the data shape is our choice.)
5. **Missing variables / invalid results**: `create` and `update` test-render strictly (exit 2). If rendering fails later (e.g. a Group variable was removed), the next `next`/`ready`/`start` raises a Blocker automatically ("variable `vars.table` missing" / "invalid `review`"). `at-task lint` checks all not-yet-started Tasks.
6. **Literal `{{…}}`**: `render: false` in a Task's frontmatter switches rendering off; the standard Mustache delimiter switch (`{{=<% %>=}}`) covers Tasks that need both variables and literal braces.
7. **Engine**: `at-task` renders with the shared `TemplateEngine` from `common` (JMustache, strict, no escaping); it does not call `at-template`. `at-template render --task` receives the Task fields already rendered.
8. **Redo after Group changes**: human command `at-task redo --group <key> [--status done,in-review] [--dry-run]`.
   - Running Tasks are released first (`aborted`).
   - Done / In Review Tasks return to `open` via a new transition **`reopen`** (History reason "group vars changed"); `attempts` and `rework` reset to 0.
   - Their approved outputs stay frozen; the next `finish` produces **superseding** Documents (`supersedes` ref). Draft outputs are extended.
   - Dependent Tasks (consuming a reopened Task's outputs) are reopened **transitively**; `--dry-run` lists the whole chain before anything changes.
9. **Outlook (human)**: a Jinja2-compatible engine (expressions, filters) is likely needed later. The `TemplateEngine` interface keeps that switch cheap; recorded as an open area on the map.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/011-templated-task-definitions.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.603961400Z r1 agent:author — imported
