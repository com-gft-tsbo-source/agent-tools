# P1a — template engine, Document handling, `at-task` core, `at-template`

**Goal**: everything a single, linear Task needs: the template engine, Document handling in `common`, `at-task` with Groups and Tasks, and `at-template`. Sets, Loops and recovery follow in [P1b](phase-1b-sets-loops-recovery.md). Part of [P1](phase-1-task-and-template.md).

**Status**: done. Approved by the human on 2026-11-11, including the interim choices below. P1 was split into P1a and P1b by the human on 2026-11-11. Details settled while building: [Document and Task List details settled while building P1a](../../roadmap/ticket/TICKET-0022-document-and-task-list-details-settled-w.md), [Raw text output of one response field](../../roadmap/ticket/TICKET-0021-raw-text-output-of-one-response-field.md). Until `at-doc` exists (P2), `at-task` reads other Documents (inputs, Review Reports, Findings) from `<ws>/docs/<type>/` without indexing them, and approves conforming Findings itself.

## Prerequisites

- P0 done and reviewed.

## Deliverables

1. **Template engine `common/template`**: a complete Go `text/template` implementation (actions, pipelines, variables, `if`/`else`/`range`/`with`/`define`/`template`/`block`, comments, trim markers `{{-`/`-}}`, custom `delims`) with `missingkey=error`, no escaping, a registered-functions-only library (`eq`, `ne`, `lt`, `le`, `gt`, `ge`, `and`, `or`, `not`, `index`, `len`, `slice`, `printf`, `hasPrefix`, `hasSuffix`, `contains`, `lower`, `upper`, `trim`, `join`, `split`, `default`, …), rendering over plain `Map`/`List` data, and a loader hook for the Template Search Path. Covered by a conformance suite derived from Go's documented `text/template` behaviour.
2. **Document handling in `common`**: Document ID (`<TYPE>-<ULID>`) generation, Handle allocation and Handle ↔ ID translation at the adapter boundary, mandatory frontmatter, typed named `refs` with generated link definitions, `revision` checks, per-type frontmatter schemas (`dist/types/`), rebuildable per-Tool index. Extension points from [Extensible frontmatter and references](../../roadmap/ticket/TICKET-0016-extensible-frontmatter-and-references.md): closed schemas merged with Type Extensions (`*.ext-<name>.schema.json` in `dist/types/` and `<ws>/.agent-tools/types/`, load error on conflicts); `rel` registry (built-ins plus `x-rels` per type, optional `targets`); optional `evidence` entries (`name?`, `path`, `lines?`, Tool-computed `hash`) with generated link definitions and stale-anchor checks.
3. **`at-task` core** (`tools/task`, contract `openapi.yaml`):
   - **Task List** = all entries in `<ws>/tasks/`; in P1a Groups (`G-`, incl. Default Group `G-0000`) and Tasks (`T-`).
   - Stored states `open | in-progress | in-review | done | cancelled`; derived `ready` / `blocked`.
   - Planned Order = Group order → dependencies → Handle order; `reorder`; dependencies only to the same or earlier Group; stop the line (exit 10), nothing left (exit 11), busy (exit 14: a Task is `in-progress`; the Lease check follows in P1b).
   - Rendered Task definitions (read-time rendering in fixed order, ordered `vars`, `display`, `render: false`, `delims`), merged `vars.*` namespace.
   - Input checks (`min-status`, globs) and output checks on `finish` for outputs that create Documents. A failing output check, or a `finding` output that violates its Finding Kind, is a Failed Run: `attempts` is counted, the Task returns to `open` with the violations in History for the next attempt, and above the limit (default 2) a Blocker is raised.
   - Reviews with Review Reports, `rework` limit; Blockers in frontmatter; append-only `## History`.
   - Operations: `create`, `show`, `update`, `cancel`, `list`, `reorder`, `progress`, `reindex`, `lint`, `blocker.resolve`; Agent Commands `next` (`--claim`), `ready`, `start`, `log`, `finish`, `blocker.add`, `review.submit`, `group.add`, `group.update`.
4. **`at-template`** (`tools/template`):
   - Uses `common/template`; variables from `--var`, `--vars`, `--task` (already-rendered Task fields), Workspace config, merged into `vars.*`.
   - Template Search Path with `{group}` / `{role}` placeholders, `--template-path`, `path:` direct templates, partials (`{{ template "_partials/…" . }}`) along the same path.
   - Template frontmatter (`role`, `kinds`, `requires`, `outputs`, `agent-commands`) checked by `lint` and by `at-task create`.
   - Operations: Agent Command `render`; `which`, `lint`.
5. **Built-in types and a first Prompt Template**: frontmatter schemas for the twelve Document Types (`brief`, `analysis`, `spec`, `adr`, `transformation-plan`, `group`, `task`, `set`, `loop`, `finding`, `review-report`, `run`), plus the shared `$defs/confidence` (`observed | inferred | hypothesis`). Finding Kinds per [Structured Findings](../../roadmap/ticket/TICKET-0019-structured-findings.md): required `kind` and frontmatter `items` (`key`, `confidence`, evidence names, flat kind fields) on `finding`; kind registry `finding.kind-<name>.schema.json` in `dist/types/` and `<ws>/.agent-tools/types/` (load error on duplicates) with `x-key` patterns and reserved `x-merge`; built-in kind `note`; `kind-mismatch` lint (warning when approved, error when draft); outputs `{type: finding, kind: …}` checked by `at-template lint` and `at-task create`. One minimal template + partial listing the `at-task` Agent Commands, to exercise `render` end to end.

## Done when

- `mvn verify` green; contract checks pass for both Tools; the template conformance suite passes.
- Scripted end-to-end in a scratch Workspace: Group + three Tasks with a dependency → `next` returns the first in Planned Order → `start` / `log` / `finish` → Review with `changes-requested` then `approved` → `done`; a Blocker anywhere makes `next` and `ready` exit 10; nothing left → exit 11; a stale-revision `start` → exit 4; a running Task → exit 14.
- A Finding with a duplicate `key` or a field its kind does not declare makes `finish` a Failed Run; a conforming one is approved automatically; three Failed Runs raise a Blocker.
- `at-template render --task <Handle> --format text` produces a Prompt from a template found via a group-specific search-path entry; `which` explains the lookup; a missing variable → exit 2.
- `reindex` rebuilds `tasks.json` identical to the incrementally maintained one.
- Human review of P1a passed before P1b starts.
