# P1b — Sets, Loops, recovery

**Goal**: large inputs in small Tasks, and Tasks that survive aborted Runs. Extends the `at-task` core from [P1a](phase-1a-task-core-and-template.md); ends with the handover to self-hosting. Part of [P1](phase-1-task-and-template.md).

**Status**: done. Approved by the human on 2026-11-11, including the choices below. Deferred from the P1a review and done first: `TaskList` split into parts; the `at-template` → `at-task` coupling replaced by the port `TaskPrompts`. Choices made while building, for the review: each step of a Loop round depends on the previous step of that round; a Loop's default names are `item`, `items` (batches) and `index`, and inner Loops shadow outer names; a Loop has `attempts` and `blockers` like a Set; a Set's `format` is given in `--body` only (a flag would clash with `--format`); enrich snapshots live in `runs/<Run or Task>/before/`.

## Prerequisites

- P1a done and reviewed.

## Deliverables

1. **Sets** (`S-` entries in the Task List): generators `command` (shell, `task.shell`, default `bash`), `task` (inline or `callable` Command Task, in-process with full variable context), `template`, `list`, `outputs-of`; `format` `lines` (newline/`\0`) / `jsonl`, CRLF→LF; modes `static` / `positional` / `dynamic`; snapshots; produced inside `next`.
2. **Loops** (`L-` entries): inline nestable `do:` steps; `for-each` with `as`, `batch`, `batch-as`, `index-as`, `.loop.count`, `filter` (template or command); all rounds expanded inside `next` into Instance Tasks; Loop state derived from its instances.
3. **Command Tasks** (`command:`; dispatched via the Orchestrator, run by prompt-runner's exec adapter — until P3, run by hand or by a stub), **Update Tasks** (`update: S-…`, inside `next`), callable Tasks.
4. **Recovery**: `release` (by prompt-runner or the human) with `aborted` / `failed` outcomes, the `attempts` limit on release, Lease (`lease-until`) with lazy cleanup in `next` / `ready` / `start` (exit 14 only while the Lease is valid), `recover`; `redo` (incl. `--group`, Sets) with transitive `reopen`, `--dry-run`.
5. **Output overlap and `enrich` outputs**: the output-overlap rule in `ready` and `next --claim` (conflict-free set in Planned Order); `{id: …, mode: enrich}` outputs with `revision` and `derives-from` checks on `finish`, snapshots at `start`.
6. New operations: `redo`, `recover`, `release`.

## Done when

- `mvn verify` green; contract checks pass.
- Scripted end-to-end in a scratch Workspace:
  - A `positional` Set from `find … -print0` and a Loop with `batch: 2`, a `filter` and a nested Loop over a `dynamic` Set expand into the expected Instance Tasks; an Update Task changes only Loops expanded afterwards; a reduce Task over `outputs-of` waits for all instances.
  - An aborted Run (Lease expiry) releases without counting an attempt; three failed Runs raise a Blocker.
  - Two Tasks with overlapping output globs are never returned together by `ready`.
- `reindex` rebuilds `tasks.json` identical to the incrementally maintained one, Sets and Loops included.
- Human review of P1b passed before the framework's own work moves into `at-task` (handover in [P1](phase-1-task-and-template.md#handover-to-self-hosting-per-self-hosting-workspace)).
