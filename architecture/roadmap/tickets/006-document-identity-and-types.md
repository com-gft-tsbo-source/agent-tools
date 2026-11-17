---
id: 6
title: Document identity and types
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: []
---

## Question

How is a document identified and typed inside a Workspace: id scheme, path conventions, mandatory frontmatter fields, the initial catalogue of document types (analysis, spec, ADR, Transformation Plan, Task, Run record, review report …), and how documents reference each other? The task tool depends on this to check whether a Task's input documents exist and its output documents were produced.

## Resolution

> Amended by [Outputs as a contract](041-outputs-as-a-contract.md): Task outputs name files by `path`, not by glob; inputs keep their globs.

> Amended by [Refreshing every index](037-refreshing-every-index.md): every index, `tasks.json` included, is refreshed incrementally (size and mtime) on the first access of each invocation, before it is read or a Handle is allocated (item 3).

> Amended by [Document lifecycle details](031-document-lifecycle-details.md): `approve` also from `draft`; a `draft` or `review` can be superseded too (one open successor, the predecessor frozen until it flips); transition fields `submitted`, `reworked`, `approved`, `superseded`; `author` stays the creator.

> Amended by [Document and Task List details settled while building P1a](022-document-details-from-p1a.md): Handle prefixes per type (`x-prefix`), and `handle` is a mandatory frontmatter field.

> Amended by [Extensible frontmatter and references](016-extensible-frontmatter-and-references.md): type schemas are closed but built-ins may be extended (never altered) by Type Extensions; `rel` becomes a registry (built-ins plus `x-rels` declared per type); a generic optional `evidence` field anchors Documents to source locations.

Terms added to `CONTEXT.md`: Document, Legacy Source, Target Source, Document Type, Document ID, Handle, Reference. ADR: [0001 Two identities per Document](../../adr/0001-document-id-and-handle.md).

1. **Scope**: Documents are Markdown + frontmatter files in a Workspace, managed by Tools. Legacy Source (read-only) and Target Source are not Documents. Task inputs/outputs are Documents (by Handle/ID) or source paths (by glob).
2. **Identity**:
   - **Document ID** `<TYPE>-<ULID>` (e.g. `SPEC-01JDXK3R5Q8MZ7T2V9W4C6B0NA`) — internal, permanent; the only identity in the core. ULID: 26 chars, time-sortable, generated in plain Java.
   - **Handle** `<TYPE>-<NNNN>` (e.g. `SPEC-0007`) — what humans **and Agents** see and type; unique per Workspace, never changed or reused; a superseding Document gets a new Handle; may be renumbered only when Workspaces are merged.
   - Translation Handle → Document ID happens at the adapter boundary (CLI input, Prompts rendered by the template Tool). JSON output carries both.
3. **Index ownership**: one index per owning Tool — `.agent-tools/index/tasks.json` (`at-task`), `.agent-tools/index/documents.json` (`at-doc`; `at-spec` writes through `at-doc`). Indexes are caches, rebuildable from the files (`reindex`); files are the source of truth. Cross-tool lookups go through the owning Tool.
4. **Mandatory frontmatter**: `id`, `type`, `title`, `status`, `revision`, `created`, `updated`, `author`, `refs`; per-type fields defined by a schema per type.
5. **Type catalogue**: `brief` (added by [Prompt inventory](009-prompt-inventory.md)), `analysis`, `spec`, `adr`, `transformation-plan`, `group` (added by [Group definitions and variables](014-group-definitions-and-variables.md), stored in `<ws>/tasks/`), `task`, `set`, `loop` (both in `<ws>/tasks/`), `finding` (lightweight, auto-approved — the last three added by [Sets and iteration](012-sets-and-iteration.md)), `review-report` (renamed from `review` in [Task model](007-task-model.md)), `run`. Frontmatter schemas (JSON Schema) shipped in `dist/types/`; Workspaces may add types, not alter built-ins. A Blocker is part of its Task, not a type.
6. **References**: frontmatter `refs: [{id, rel, name?}]`, `rel` ∈ `derives-from | implements | supersedes | reviews | depends-on`. Optional `name` is unique within the Document and used in the body as a standard Markdown reference link `[text][name]`; Tools maintain the link definitions at the end of the file from `refs` (never hand-edited). Lint checks every used name is declared.
7. **Lifecycle** (all types except `task` and `run`): `draft → review → approved → superseded`. Edit in place only while `draft` (revision++); approved Documents are never edited, only superseded by a new Document with a `supersedes` ref. Task states: see [Task model](007-task-model.md). Run records are write-once.
8. **author**: `human:<name>` or `agent:<role>` plus `run: <Run Handle/ID>`.
9. **Paths**: `<ws>/docs/<type>/<HANDLE>-<slug>.md`; Tasks in `<ws>/tasks/`, Run records in `<ws>/runs/`. Renames are harmless (ID in frontmatter is the truth).
10. **Hand edits**: Handles written into frontmatter are normalised to Document IDs by the next Tool write; until then lint warns.
