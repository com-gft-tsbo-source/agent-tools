# P1 — task Tool + template Tool

**Goal**: the two Tools needed to build everything after them (self-hosting). From the end of P1 on, Build Roadmap work is tracked as Tasks and Prompts are rendered from templates.

**Status**: not ready to build — waiting for [Sets and iteration](tickets/012-sets-and-iteration.md), which changes `at-task`. Also decided and to be built in P1: rendered Task definitions, `display`, `render: false`, `redo`/`reopen` per [Templated Task definitions](tickets/011-templated-task-definitions.md). Additionally decided and to be built in P1: `release`, `recover`, `attempts`, Lease, exit 14, `enrich` outputs and the output-overlap rule per [Recovering from aborted Runs](tickets/013-recovering-from-aborted-runs.md); Groups as Task List entries (`group.add`, `group.update`, Default Group), Group order in the Planned Order, dependency-direction check and merged `vars.*` per [Group definitions and variables](tickets/014-group-definitions-and-variables.md). Everything below stays valid and will be extended. The switch to self-hosting at the end of P1 follows [Self-hosting Workspace](tickets/010-self-hosting-workspace.md) (resolved).

## Prerequisites

- P0 done and reviewed.
- `com.samskivert:jmustache:1.16` added to `WHITELIST.md`.

## Decisions this phase builds on

- [Document identity and types](tickets/006-document-identity-and-types.md) · [ADR 0001](../adr/0001-document-id-and-handle.md)
- [Task model](tickets/007-task-model.md)
- [Template tool syntax and features](tickets/008-template-tool.md)
- [CLI conventions](tickets/005-cli-conventions.md), [OpenAPI to CLI mapping](tickets/004-openapi-cli-mapping.md)

## Deliverables

1. **Document handling in `common`** (needed by every later Tool): Document ID (`<TYPE>-<ULID>`) generation, Handle allocation and Handle ↔ ID translation at the adapter boundary, mandatory frontmatter, typed named `refs` with generated link definitions, `revision` checks, per-type frontmatter schemas (`dist/types/`), rebuildable per-Tool index.
2. **`at-task`** (`tools/task`, contract `openapi.yaml`):
   - Stored states `open | in-progress | in-review | done | cancelled`; derived `ready` / `blocked`.
   - Planned Order, `reorder`; stop-the-line (exit 10), nothing left (exit 11).
   - Input checks (`min-status`, globs), output checks on `finish`, auto-Blockers.
   - Reviews with Review Reports, `rework` limit; Blockers in frontmatter; append-only `## History`.
   - Fields incl. `role`, `group`, `template` (name or `path:`), `review`, `labels`, `inputs`, `outputs`.
   - Operations: `create`, `show`, `update`, `cancel`, `list`, `reorder`, `progress`, `reindex`, `blocker.resolve`; Agent Commands `next` (`--claim`), `ready`, `start`, `log`, `finish`, `blocker.add`, `review.submit`.
3. **`at-template`** (`tools/template`):
   - JMustache behind `TemplateEngine`; no escaping; strict on missing variables.
   - Variables from `--var`, `--vars`, `--task`, Workspace config.
   - Template Search Path with `{group}` / `{role}` placeholders, `--template-path`, `path:` direct templates, partials along the same path.
   - Template frontmatter (`role`, `requires`, `outputs`, `agent-commands`) checked by `lint` and by `at-task create`.
   - Operations: Agent Command `render`; `which`, `lint`.
4. **Built-in types and a first Prompt Template**: frontmatter schemas for the nine Document Types (`brief`, `analysis`, `spec`, `adr`, `transformation-plan`, `group`, `task`, `review-report`, `run`); one minimal template + partial listing the `at-task` Agent Commands, to exercise `render` end to end.

## Done when

- `mvn verify` green; contract checks pass for both Tools.
- Scripted end-to-end in a scratch Workspace: create three Tasks with a dependency → `next` returns the first in Planned Order → `start` / `log` / `finish` → Review with `changes-requested` then `approved` → `done`; a Blocker anywhere makes `next` and `ready` exit 10; nothing left → exit 11; a concurrent `start` with a stale revision → exit 4.
- `at-template render --task <Handle> --format text` produces a Prompt from a template found via a group-specific search-path entry; `which` explains the lookup; a missing variable → exit 2.
- `reindex` rebuilds `tasks.json` identical to the incrementally maintained one.
- Human review of P1 passed before the framework's own work moves into `at-task`.

## Handover to self-hosting (per [Self-hosting Workspace](tickets/010-self-hosting-workspace.md))

- Initialise `.agent-tools/` at the repo root (by hand; `at-workspace` arrives in P3) and add the gitignore entries for `index/`, `logs/`, `runs/`.
- Turn the P2 deliverables into Tasks in `at-task`; P2 is the first phase tracked there.
