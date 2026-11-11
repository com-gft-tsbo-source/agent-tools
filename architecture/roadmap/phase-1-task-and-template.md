# P1 — task Tool + template Tool

**Goal**: the two Tools needed to build everything after them (self-hosting). From the end of P1 on, Build Roadmap work is tracked as Tasks and Prompts are rendered from templates.

**Status**: ready to build (P0 reviewed on 2026-11-11). [Extensible frontmatter and references](tickets/016-extensible-frontmatter-and-references.md) and [Structured Findings](tickets/019-structured-findings.md) are resolved and folded into deliverables 2, 3 and 5. P1 is now the largest phase; it may be split into P1a (template engine + Document handling + `at-task` core) and P1b (Sets, Loops, recovery) at P0 review.

## Prerequisites

- P0 done and reviewed.
- No new Whitelist entries: the template engine is built in-house ([ADR 0004](../adr/0004-go-templates.md)).

## Decisions this phase builds on

- [Document identity and types](tickets/006-document-identity-and-types.md) · [ADR 0001](../adr/0001-document-id-and-handle.md)
- [Task model](tickets/007-task-model.md) · [ADR 0003](../adr/0003-stop-the-line.md)
- [Template tool syntax and features](tickets/008-template-tool.md) · [ADR 0004](../adr/0004-go-templates.md)
- [Templated Task definitions](tickets/011-templated-task-definitions.md)
- [Sets and iteration](tickets/012-sets-and-iteration.md)
- [Recovering from aborted Runs](tickets/013-recovering-from-aborted-runs.md)
- [Group definitions and variables](tickets/014-group-definitions-and-variables.md)
- [CLI conventions](tickets/005-cli-conventions.md), [OpenAPI to CLI mapping](tickets/004-openapi-cli-mapping.md)

## Deliverables

1. **Template engine `common/template`**: a complete Go `text/template` implementation (actions, pipelines, variables, `if`/`else`/`range`/`with`/`define`/`template`/`block`, comments, trim markers `{{-`/`-}}`, custom `delims`) with `missingkey=error`, no escaping, a registered-functions-only library (`eq`, `ne`, `lt`, `le`, `gt`, `ge`, `and`, `or`, `not`, `index`, `len`, `slice`, `printf`, `hasPrefix`, `hasSuffix`, `contains`, `lower`, `upper`, `trim`, `join`, `split`, `default`, …), rendering over plain `Map`/`List` data, and a loader hook for the Template Search Path. Covered by a conformance suite derived from Go's documented `text/template` behaviour.
2. **Document handling in `common`**: Document ID (`<TYPE>-<ULID>`) generation, Handle allocation and Handle ↔ ID translation at the adapter boundary, mandatory frontmatter, typed named `refs` with generated link definitions, `revision` checks, per-type frontmatter schemas (`dist/types/`), rebuildable per-Tool index. Extension points from [Extensible frontmatter and references](tickets/016-extensible-frontmatter-and-references.md): closed schemas merged with Type Extensions (`*.ext-<name>.schema.json` in `dist/types/` and `<ws>/.agent-tools/types/`, load error on conflicts); `rel` registry (built-ins plus `x-rels` per type, optional `targets`); optional `evidence` entries (`name?`, `path`, `lines?`, Tool-computed `hash`) with generated link definitions and stale-anchor checks.
3. **`at-task`** (`tools/task`, contract `openapi.yaml`):
   - **Task List** = all entries in `<ws>/tasks/`: Groups (`G-`, incl. Default Group `G-0000`), Tasks (`T-`), Sets (`S-`), Loops (`L-`).
   - Stored states `open | in-progress | in-review | done | cancelled`; derived `ready` / `blocked`; Loop state derived from its instances.
   - Planned Order = Group order → dependencies → Handle order; `reorder`; dependencies only to the same or earlier Group; stop the line (exit 10), nothing left (exit 11), busy (exit 14).
   - Rendered Task definitions (read-time rendering in fixed order, ordered `vars`, `display`, `render: false`, `delims`), merged `vars.*` namespace.
   - Input checks (`min-status`, globs), output checks on `finish` incl. `enrich` outputs with snapshots, output-overlap rule (also in `ready` and `next --claim`), auto-Blockers. A `finding` output that violates its Finding Kind is a Failed Run, with the violations passed to the next attempt.
   - Reviews with Review Reports, `rework` limit; Blockers in frontmatter; append-only `## History`.
   - Recovery: `release`, `attempts` limit, Lease with lazy cleanup, `recover`; `redo` (incl. `--group`, Sets) with transitive `reopen`, `--dry-run`.
   - **Sets**: generators `command` (shell, `task.shell`, default `bash`), `task` (inline or `callable` Command Task, in-process with full variable context), `template`, `list`, `outputs-of`; `format` `lines` (newline/`\0`) / `jsonl`, CRLF→LF; modes `static` / `positional` / `dynamic`; snapshots; produced inside `next`.
   - **Loops**: inline nestable `do:` steps; `for-each` with `as`, `batch`, `batch-as`, `index-as`, `.loop.count`, `filter` (template or command); all rounds expanded inside `next` into Instance Tasks.
   - **Command Tasks** (`command:`; dispatched via the Orchestrator, run by prompt-runner's exec adapter — until P3, run by hand or by a stub), **Update Tasks** (`update: S-…`, inside `next`), callable Tasks.
   - Operations: `create`, `show`, `update`, `cancel`, `list`, `reorder`, `progress`, `reindex`, `lint`, `redo`, `recover`, `release`, `blocker.resolve`; Agent Commands `next` (`--claim`), `ready`, `start`, `log`, `finish`, `blocker.add`, `review.submit`, `group.add`, `group.update`.
4. **`at-template`** (`tools/template`):
   - Uses `common/template`; variables from `--var`, `--vars`, `--task` (already-rendered Task fields), Workspace config, merged into `vars.*`.
   - Template Search Path with `{group}` / `{role}` placeholders, `--template-path`, `path:` direct templates, partials (`{{ template "_partials/…" . }}`) along the same path.
   - Template frontmatter (`role`, `kinds`, `requires`, `outputs`, `agent-commands`) checked by `lint` and by `at-task create`.
   - Operations: Agent Command `render`; `which`, `lint`.
5. **Built-in types and a first Prompt Template**: frontmatter schemas for the twelve Document Types (`brief`, `analysis`, `spec`, `adr`, `transformation-plan`, `group`, `task`, `set`, `loop`, `finding`, `review-report`, `run`), plus the shared `$defs/confidence` (`observed | inferred | hypothesis`). Finding Kinds per [Structured Findings](tickets/019-structured-findings.md): required `kind` and frontmatter `items` (`key`, `confidence`, evidence names, flat kind fields) on `finding`; kind registry `finding.kind-<name>.schema.json` in `dist/types/` and `<ws>/.agent-tools/types/` (load error on duplicates) with `x-key` patterns and reserved `x-merge`; built-in kind `note`; `kind-mismatch` lint (warning when approved, error when draft); outputs `{type: finding, kind: …}` checked by `at-template lint` and `at-task create`. One minimal template + partial listing the `at-task` Agent Commands, to exercise `render` end to end.

## Done when

- `mvn verify` green; contract checks pass for both Tools; the template conformance suite passes.
- Scripted end-to-end in a scratch Workspace:
  - Group + three Tasks with a dependency → `next` returns the first in Planned Order → `start` / `log` / `finish` → Review with `changes-requested` then `approved` → `done`; a Blocker anywhere makes `next` and `ready` exit 10; nothing left → exit 11; a stale-revision `start` → exit 4; a running Task → exit 14.
  - A `positional` Set from `find … -print0` and a Loop with `batch: 2`, a `filter` and a nested Loop over a `dynamic` Set expand into the expected Instance Tasks; an Update Task changes only Loops expanded afterwards; a reduce Task over `outputs-of` waits for all instances.
  - An aborted Run (Lease expiry) releases without counting an attempt; three failed Runs raise a Blocker.
  - A Finding with a duplicate `key` or a field its kind does not declare makes `finish` a Failed Run; a conforming one is approved automatically.
- `at-template render --task <Handle> --format text` produces a Prompt from a template found via a group-specific search-path entry; `which` explains the lookup; a missing variable → exit 2.
- `reindex` rebuilds `tasks.json` identical to the incrementally maintained one.
- Human review of P1 passed before the framework's own work moves into `at-task`.

## Handover to self-hosting (per [Self-hosting Workspace](tickets/010-self-hosting-workspace.md))

- Initialise `.agent-tools/` at the repo root (by hand; `at-workspace` arrives in P3) and add the gitignore entries for `index/`, `logs/`, `runs/`.
- Turn the P2 deliverables into Tasks in `at-task`; P2 is the first phase tracked there.
