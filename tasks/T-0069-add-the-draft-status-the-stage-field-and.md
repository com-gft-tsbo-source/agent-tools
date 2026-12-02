---
id: T-01M8S4BCAE4BWZCGY1B28AGWSG
handle: T-0069
type: task
title: Add the draft status, the stage field and approve to at-task
status: done
revision: 5
created: 2026-12-01T15:42:37.933120200Z
updated: 2026-12-02T13:59:54.920347300Z
author: agent:meta
refs:
  - id: T-01M8S4B7C7562EG9WSFV48GY6Z
    rel: depends-on
    handle: T-0067
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: detailing-task
    glob: roadmap/ticket/TICKET-0127-*.md
  - name: preflight-in-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
outputs:
  - path: types/task.schema.json
  - path: types/review-report.schema.json
  - path: tools/task/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Build the state model of the Preflight, without the Preflight itself (T-0070), as [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) items 2, 4, 5, 6, 14 and 17 and [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 3 decide, as amended by [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) and the decision ticket on the Preflight in P3 (input `preflight-in-p3`), and as [Detailing T-0069](roadmap/ticket/TICKET-0127-detailing-t-0069-the-draft-model.md) (input `detailing-task`) pins it down. The human command `preflight` is T-0070's (0127 item 3). Until T-0070 no Task has a Preflight.

- **Status `draft`** before `open` (`types/task.schema.json`, `TaskState`): not done, so its dependants wait; it never stops the line. `create --draft` makes one, only for a plain Task: a Set, a Loop, a Command, Update or callable Task refuses it like other invalid create bodies; Loop instances are always created `open`. `start` and `next` never take a draft without a Preflight; `cancel` works on it as on `open`.
- **Derived `state`** of a draft is `draft` (0127 item 1); an open Blocker still derives `blocked`. In Filter Expressions `draft` ranks first, before `waiting`, `ready`, `blocked` and `open`; `awaiting-approval` shares the rank of `in-progress`.
- **Field `stage`** `preflight | execute` (0127 item 2): optional, absent reads as `execute`, no migration. Every move into `draft` writes `stage: preflight`; `approve` writes `stage: execute`. `show` and JSON print it.
- **Status `awaiting-approval`**: entered at the end of a Preflight (T-0070).
- **Human command `approve <task> --revision n`** (no `--reason`, no `x-agent`, History operation `approve`, class `lifecycle`): moves an `awaiting-approval` Task, or a draft without a Preflight, to `open` with `stage: execute`; anything else exit 5.
- **`update` on a draft**: the fields that today change only while `open` (`depends-on`, `inputs`, `outputs`, `group`, `role`, `template`, `review`) change while `open` or `draft`, so a human can detail a draft; not while `awaiting-approval`.
- **`redo --to draft|open`**, default `open` (0080 item 5 calls it `reopen --to`; at-task gets no `reopen` command). `--to draft` applies only with `--entry` and only to an entry of type `task`: that entry goes to `draft` with `stage: preflight`, its reopened dependants to `open` as today. `--to draft` with `--group`, or on a Set or Loop, is refused. History stays the operation `redo`.
- **`reopen-to: draft|open`** on a Review Report: an optional field of `types/review-report.schema.json`, allowed only with verdict `changes-requested` (an `if`/`then` rule; at-doc validates it). at-task reads it with the other `at-doc find` fields. With `draft`, `review submit` does what it does for `open` (rework + 1, the `review` input replaced, a Blocker above the rework limit), except that the Task goes to `draft` with `stage: preflight`.
- **`next` when nothing is Ready** (0127 item 4): exit 10 with `waiting-for-human: [{task, kind, reason}]`, kinds `draft` (without a Preflight), `awaiting-approval`, `in-review` and `blocked`; it replaces the lists `in-review` and `waiting` of today's event, `disabled-groups` stays. Drafts whose predecessors are not done are not listed. The stop on an open Blocker keeps its shape until T-0073. Exit 11 only once no draft, no `in-review` and no `open` Task is left. `ready` behaves the same.
- **Docs**: the at-task row of `architecture/README.md` names drafts and `approve`; CONTEXT.md needs no new term (Draft, Stage and Ready Task cover it).

Tests: CLI tests in a scratch Workspace of `create --draft` and its refusals, of `approve` on a draft and on `awaiting-approval` (the test sets `status: awaiting-approval` and `stage: preflight` in the Task file directly) and its refusals (wrong revision, `open`, `done`, a second `approve`), of `update` on a draft, of `redo --to draft` and its refusals, of a Review Report with `reopen-to: draft` (and one refused by at-doc with verdict `approved`), of `next`'s and `ready`'s `waiting-for-human` list and exit 11, and of the order of `state` in a Filter Expression. Check the `--format md` output of `next`, `show` and `list` for a draft.

## History

- 2026-12-01T15:42:37.884080300Z r1 agent:meta — created
- 2026-12-02T13:36:40.626785100Z r2 agent:meta update content {description, inputs, outputs} — updated
- 2026-12-02T13:40:24.336961700Z r3 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-02T13:51:06.124855500Z agent:coder log lifecycle — Built status draft and awaiting-approval, field stage, approve, create --draft, update on drafts, redo --to, reopen-to (if/then in common's schema validation) and the waiting-for-human list; a type with statuses of its own no longer gets a content revision for status draft. DraftsCliTest and the new ReviewSubmit cases pass.
- 2026-12-02T13:57:11.007083700Z r4 agent:coder [in-progress → in-review] finish lifecycle — finished: Built the draft model in at-task (draft, stage, awaiting-approval, approve, create --draft, redo --to, reopen-to, waiting-for-human, state order); reviewer, beyond the outputs: two changes in common (if/then in SchemaValidation and type schemas; DocumentType.hasLifecycle so a Task in draft gets no content revision or Pin), redo --to draft leaving an open entry untouched and accepting a Command Task, and the changed exit-10 data in TaskCliTest and GroupsCliTest.; waiting for review
- 2026-12-02T13:59:54.920347300Z r5 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0069
