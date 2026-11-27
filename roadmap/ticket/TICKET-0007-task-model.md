---
id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
handle: TICKET-0007
type: ticket
title: Task model
status: resolved
revision: 1
created: 2026-11-27T12:48:31.681791700Z
updated: 2026-11-27T12:48:31.681791700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY11F5JTGK7WBHRKN66
    rel: depends-on
    handle: TICKET-0006
kind: grilling
gist: five stored states, ready/blocked derived; Planned Order; one open Blocker stops
  the line (exit 10); transitions only via dedicated commands; Agent Command pattern
  (`next`, `ready`, `start`, `log`, `finish`, …).
resolved: 2026-11-27T12:48:31.601935800Z
---
# Task model

## Question

What is the task tool's model: Task states and allowed transitions (including Blocker and Review), dependency semantics, how input/output document checks work, what the Markdown task file contains, the `index.json` schema and revision/optimistic-concurrency rules, progress tracking, and the operations (OpenAPI operationIds) the task tool offers?

Given by [Document identity and types](TICKET-0006-document-identity-and-types.md): a Task is a Document of type `task` (Document ID + Handle `T-NNNN`, mandatory frontmatter, file in `<ws>/tasks/`); its index is `.agent-tools/index/tasks.json`, a rebuildable cache; inputs/outputs are Documents or source-path globs; a Blocker lives inside its Task.

## Resolution

> Amended by [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md): new status `draft` before `open` (dependants wait, no stop); `awaiting-human` never stops the line; a Review Report with `changes-requested` may carry `reopen-to: draft|open`; the answer of `blocker resolve` is optional, and without one nothing of the Blocker enters the next Prompt.

> Amended by [Filter Expressions](TICKET-0049-filter-expressions.md): `list` filters with `--filter '<expr>'` instead of `--status`, `--group`, `--label`; `state` is a Virtual Field of the expression.

> Amended by [Refusing an unsubmitted Review Report](TICKET-0042-refusing-an-unsubmitted-review-report.md): `review submit` accepts only a Review Report in `review` or `approved`; `draft` and `superseded` are refused (exit 5).

> Amended by [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md): outputs are a contract of named files (`path`), Documents and `enrich` targets, no globs. Until the first successful `finish` each must be produced since the Task's first `start`; afterwards each only has to exist. Transitions mark their state change in the History.

> Amended by [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md): a Task is worked on in up to three Stages (Preflight, Execute, Quality check), each its own Run, tracked in a field `stage`; new status `awaiting-approval` with the human command `approve`; Quality-check errors raise `rework`; a successful Stage resets `attempts`; human commands `preflight` and `quality-check`, Agent Command `refine`.

> Amended by [Submitting a Review Report](TICKET-0030-submitting-a-review-report.md): `review submit` refuses a Review Report in `draft` (exit 5); `at-task` reads its status through `at-doc` and never changes it.

> Amended by [Reviewing a done Task](TICKET-0028-reviewing-a-done-task.md): human command `review request` puts a `done` Task (or an `open` one whose last Run failed only its output checks) `in-review` without a Run, recording the kind of review.

> Amended by [Document and Task List details settled while building P1a](TICKET-0022-document-and-task-list-details-settled-w.md): `order` stores `reorder`; input/output field names; `group` defaults to `default`; `role` values.
>
> Amended by [Structured Findings](TICKET-0019-structured-findings.md): `finish` validates each `finding` output against its Finding Kind; a violation is a Failed Run (attempt counted, Blocker only above the limit), not an automatic Blocker.
>
> Amended by [Sets and iteration](TICKET-0012-sets-and-iteration.md): the Task List also holds Sets (`S-`) and Loops (`L-`); Command Tasks (`command:`, run by prompt-runner's exec adapter), callable Tasks (`callable: true`, never returned by `next`/`ready`), Update Tasks (`update: S-…`), Loop expansion into Instance Tasks and Set production both happen inside `next`.
>
> Amended by [Templated Task definitions](TICKET-0011-templated-task-definitions.md): Task fields are templates rendered on read (`vars`, `display`, `review`, `template`, `labels`, `inputs`, `outputs`, body; `title` fixed); new field `display`; `render: false`; human command `redo --group` with new transition `reopen` (done/in-review → open, transitive for dependants).
>
> Amended by [Group definitions and variables](TICKET-0014-group-definitions-and-variables.md): Groups are entries in the Task List (`group.add`, `group.update`, Default Group); Planned Order = Group order → dependencies → Handle order; dependencies may only point to the same or an earlier Group (exit 5 on `create`, `update`, `reorder`).
>
> Amended by [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md): new transition `release` (prompt-runner/human), Task fields `attempts` and `lease-until`, human command `recover`, exit 14 "busy" for `next`, `enrich` outputs, and the output-overlap rule that keeps conflicting Tasks from running at the same time (also applied by `ready` and `next --claim`).

Terms added/changed in `CONTEXT.md`: In Review (was "Review"), Review Report (Document Type key `review-report`, was `review`), Ready Task, Planned Order, Agent Command.

**States**
- Stored: `open`, `in-progress`, `in-review`, `done`, `cancelled`.
- Derived, never stored: **ready** = `open` ∧ all `depends-on` Tasks `done` ∧ all inputs satisfied ∧ no open Blocker; **blocked** = has an open Blocker.
- State changes happen **only** through transition commands (`start`, `finish`, `review submit`, `blocker add`, `cancel`); `update --status` is rejected (exit 2).

**Planned Order**: dependencies first, then Handle (= planning) order. No priority field; `reorder T-a --before T-b` adjusts it and is recorded in the history.

**Stop the line**: a single open Blocker anywhere in the Workspace makes `next` and `ready` return nothing with exit 10 (the stop event names the Blocker(s)). Tasks In Review do **not** stop the line — their dependants wait anyway; if nothing is ready because everything waits on human review, exit 10 as well. Nothing left → exit 11.

**Dependencies**: explicit `depends-on` refs only; lint warns when an input is another Task's declared output without a declared dependency. Cycles rejected on create (exit 5).

**Inputs / outputs**
- Inputs: Document refs must exist with status `approved` unless lowered per input (`min-status`); source globs must match ≥ 1 file.
- Outputs, checked by `finish`: each declared Document exists with the expected type and a `derives-from` ref to the Task; each source glob matches ≥ 1 file changed after `start`. A failed check raises a Blocker automatically.

**Execution fields**: `role` (analyst|author|coder|reviewer|meta), `template` (Prompt Template), `review` (none|agent|human|agent+human), `rework` counter, `run` (set by `start`). Flat Tasks; grouping via `labels`, plus exactly one `group` per Task (added by [Template tool syntax and features](TICKET-0008-template-tool-syntax-and-features.md), used for template lookup and `progress`). `template` is a template name or `path:<file>`.

**Review**: on `finish` with `review ≠ none` → `in-review`. A Review Report (`reviews` ref to the Task, verdict `approved` | `changes-requested`) is linked by `review submit`. Approved → `done` (with `agent+human`, the human approves last). Changes requested → `open`, `rework`+1, the Review Report becomes an extra input of the next Run. `rework` above the configurable limit (default 2) raises a Blocker for the human.

**Blockers**: in frontmatter `blockers: [{id: B1, question, raised-by, raised, answer?, resolved-by?, resolved?}]` (ids local to the Task). Raising one during a Run ends the Run and puts the Task back to `open`; the answer is part of the next Prompt.

**History**: append-only `## History` section at the end of the body, maintained by `at-task` (transitions, reorders, log entries — timestamp, author, Run).

**Task file**: frontmatter = mandatory Document fields + `role`, `template`, `review`, `rework`, `run`, `labels`, `inputs`, `outputs`, `blockers`; body = description by the Meta-Agent + `## History`. Path `<ws>/tasks/<HANDLE>-<slug>.md`.

**Agent Command pattern**: dedicated operations answering exactly one Agent question, marked `x-agent: true` in the contract. Prompt Templates may use only Agent Commands; general commands are for humans. The MCP adapter (P6) may expose only Agent Commands.

**Operations** (✱ = Agent Command)

| operationId | Job |
|---|---|
| `create`, `show`, `cancel` | basics |
| `update` | descriptive fields only (title, description, labels; inputs/outputs while `open`); needs `--revision` |
| `list` | for humans; `--status` accepts stored and derived states |
| ✱ `next` | first Ready Task in Planned Order; `--claim` claims it atomically; exit 10 / 11 as above |
| ✱ `ready` | all Ready Tasks (Parallel Mode); same exit codes |
| ✱ `start` | claim with `--revision` → `in-progress`, records the Run; conflict → exit 4 |
| ✱ `log` | append a progress entry to History; no state change, no revision bump, no `--revision` needed |
| ✱ `finish` | end the Run: output checks → `in-review` / `done`, or auto-Blocker |
| ✱ `blocker.add` | raise a Blocker; ends the Run, Task → `open` |
| `blocker.resolve` | human answers a Blocker |
| ✱ `review.submit` | link a Review Report with its verdict |
| `reorder` | adjust Planned Order |
| `progress` | counts per stored/derived state and label, oldest open Blockers, Tasks waiting in Review, latest log entries |
| `reindex` | rebuild `tasks.json` from the files |

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/007-task-model.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.601935800Z r1 agent:author — imported
