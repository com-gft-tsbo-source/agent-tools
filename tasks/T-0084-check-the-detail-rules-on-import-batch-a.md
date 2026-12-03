---
id: T-01M8Y59K5YNW5TAMMX60NZZVH8
handle: T-0084
type: task
title: Check the Detail rules on import-batch and fix the stage lint message
status: draft
revision: 1
created: 2026-12-03T14:35:20.126428200Z
updated: 2026-12-03T14:35:20.126428200Z
author: agent:meta
refs:
  - id: T-01M8S4EP5B25EPNHTNS1NMJ1H9
    rel: depends-on
    handle: T-0077
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-3-review.md
  - name: decisions
    glob: docs/review-report/REVIEW-0079-*.md
  - name: detailing-kind
    glob: roadmap/ticket/TICKET-0126-*.md
  - name: status-stage
    glob: roadmap/ticket/TICKET-0132-*.md
outputs:
  - path: tools/roadmap/src/main/java/com/gft/tsbo/agenttools/roadmap/usecase/Imports.java
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: tools/roadmap/src/test/java/com/gft/tsbo/agenttools/roadmap/ImportCliTest.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/TaskStatus.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/TaskStatusCliTest.java
rework: 0
attempts: 0
blockers: []
---
Fix findings 3 and 9 of the P3 review (input `review`), decided as proposed in REVIEW-0079 (input `decisions`). Read `tools/CLAUDE.md` before you start; work test-first.

## Scope

1. **`import-batch` checks a Detail ticket's `tasks`** (finding 3, Drift rows 15 and 18): [Detailing T-0068](roadmap/ticket/TICKET-0126-detailing-t-0068-the-kind-detail.md) item 3 (input `detailing-kind`) holds the Detail rules on create, update and import-batch alike, but `Imports` never calls `Writes.tasks()`, so `"tasks":["T-0099"]` is written (exit 0, also under `--dry-run`) and `at-roadmap lint` reports the error only afterwards. Resolve every entry of `tasks` through `Writes.tasks()` before anything is written, as `Tickets` does on create and update: an unknown Task refuses the whole batch (exit 5) with the message `ticket create` gives, and a Task given by Document ID is stored by its Handle. Name `tasks` in the description of `ImportedDocument.fields` in `tools/roadmap/src/main/resources/openapi.yaml`. Along with it in `Tickets.java`: the violation of `ticket update` names the `amends` target by its Handle, as `create` does (now a Document ID), and "is a open grilling ticket" reads "is an open grilling ticket".
2. **The leftover-`stage` lint message** (finding 9, Drift row 16): `TaskStatus` reports "stores stage execute, which its status done implies; the next write removes it.", but [Task status and Stage as one value](roadmap/ticket/TICKET-0132-task-status-and-stage-as-one-value.md) item 2 (input `status-stage`) gives `done`, `cancelled`, `awaiting-approval`, `in-review` and a draft without a Preflight no Stage. Word the message by case: where the status implies the stored Stage (`open` with `execute`, a draft with a Preflight and `preflight`) keep "which its status … implies"; where the status carries no Stage say so, e.g. "stores stage execute, which its status done does not carry; the next write removes it." The warning stays a warning, `at-task lint` exits 0.

## Tests

- roadmap `ImportCliTest`: a batch with a Detail ticket naming an unknown Task is refused with exit 5 and writes nothing, under `--dry-run` too; a Task given by Document ID is stored by Handle.
- roadmap `DetailCliTest$Migration` (or where the refusals live): the update violation names the Handle; the article.
- `TaskStatusCliTest`: the message for a `done` Task with `stage: execute` and for a draft without a Preflight with `stage: preflight`; the existing assertion at lines 111-112 follows.
- `mvn verify` is green.

## History

- 2026-12-03T14:35:20.093090000Z r1 agent:meta create content — created
