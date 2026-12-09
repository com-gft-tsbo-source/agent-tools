---
id: T-01M8Y59K5YNW5TAMMX60NZZVH8
handle: T-0084
type: task
title: Check the Detail rules on import-batch and fix the stage lint message
status: done
revision: 9
created: 2026-12-03T14:35:20.126428200Z
updated: 2026-12-09T13:30:20.245191600Z
author: agent:meta
refs:
  - id: T-01M8S4EP5B25EPNHTNS1NMJ1H9
    rel: depends-on
    handle: T-0077
  - id: REVIEW-01M8Y4FG4TQA1JQPPSH35ADS0H
    rel: input
    handle: REVIEW-0079
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VDB1WR1DS06G7W62E55S3J
    rel: input
    handle: TICKET-0126
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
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
  - path: tools/roadmap/src/main/java/com/gft/tsbo/agenttools/roadmap/usecase/RoadmapPolicy.java
  - path: tools/roadmap/src/main/java/com/gft/tsbo/agenttools/roadmap/usecase/Tickets.java
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: tools/roadmap/src/test/java/com/gft/tsbo/agenttools/roadmap/ImportCliTest.java
  - path: tools/roadmap/src/test/java/com/gft/tsbo/agenttools/roadmap/DetailCliTest.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/TaskStatus.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/TaskStatusCliTest.java
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Fix findings 3 and 9 of the P3 review (input `review`), decided as proposed in REVIEW-0079 (input `decisions`). Read `tools/CLAUDE.md` before you start; work test-first.

## Scope

1. **`import-batch` checks a Detail ticket's `tasks`** (finding 3, Drift rows 15 and 18): [Detailing T-0068](roadmap/ticket/TICKET-0126-detailing-t-0068-the-kind-detail.md) item 3 (input `detailing-kind`) holds the Detail rules on create, update and import-batch alike, but `Imports` never calls `Writes.tasks()`, so `"tasks":["T-0099"]` is written (exit 0, also under `--dry-run`) and `at-roadmap lint` reports the error only afterwards. Resolve the `tasks` of every ticket of the batch that gives them, whatever its kind, through `Writes.tasks()` before anything is written, as `Tickets` does on create and update. `import-batch` keeps its own refusal shape: `Imports` catches the refusal of `Writes.tasks()` and adds each of its violations (the text `ticket create` gives, e.g. "T-0099 is no Task in at-task's store") to that Document's violations under its key, so the whole batch is refused (exit 5) with `documents: [{key, violations}]` beside the other Documents' violations, and nothing is written, under `--dry-run` too. A Task given by Document ID is stored by its Handle. Name `tasks` in the description of `ImportedDocument.fields` in `tools/roadmap/src/main/resources/openapi.yaml`. Along with it: `RoadmapPolicy.detailProblems` names the `amends` target by its `handle` when the ref has one, as it already does for `details`, so the violation of `ticket update` (and of `lint` and `import-batch`) names the Handle as `create` does, not a Document ID; and in `Tickets.requireMigration` "is a open grilling ticket" reads "is an open grilling ticket" (the article fitting the status).
2. **The leftover-`stage` lint message** (finding 9, Drift row 16): `TaskStatus.offRule` reports "stores stage execute, which its status done implies; the next write removes it.", but [Task status and Stage as one value](roadmap/ticket/TICKET-0132-task-status-and-stage-as-one-value.md) item 2 (input `status-stage`) gives `done`, `cancelled`, `awaiting-approval`, `in-review` and a draft without a Preflight no Stage. Word the message by case: where the status implies the stored Stage (`open` with `execute`, a draft with a Preflight and `preflight`) keep "stores stage <s>, which its status <status> implies; the next write removes it."; where the status carries no Stage, "stores stage execute, which its status done does not carry; the next write removes it."; where the status implies another Stage than the stored one (`open` with `preflight`, a draft with a Preflight and `execute`), "stores stage preflight, but its status open implies execute; the next write removes it." The warning stays a warning, `at-task lint` exits 0.

## Tests

- roadmap `ImportCliTest`: a batch with a Detail ticket naming an unknown Task is refused with exit 5, the violation under the ticket's key, and writes nothing, under `--dry-run` too; a Task given by Document ID is stored by Handle.
- roadmap `DetailCliTest$Migration`: the update violation of an `amends` ref names the Handle, not the Document ID; the refusal of migrating an open grilling ticket reads "is an open grilling ticket".
- `TaskStatusCliTest`: one message of each of the three kinds: a `done` Task with `stage: execute` (does not carry), a draft without a Preflight with `stage: preflight` (does not carry), an `open` Task with `stage: preflight` (implies another), and the implied case; the existing assertion at lines 111-112 follows.
- `mvn verify` is green.

## History

- 2026-12-03T14:35:20.093090000Z r1 agent:meta create content — created
- 2026-12-03T14:39:13.912359400Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-03T14:41:26.640330800Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-03T14:41:29.594497700Z agent:coder log lifecycle — Preflight Q1: import-batch adds the violations of Writes.tasks() to the Document's own violations under its key, for every ticket giving tasks, keeping its refusal shape
- 2026-12-03T14:41:32.703529000Z agent:coder log lifecycle — Preflight Q2: offRule words three cases: implies, does not carry, and implies another Stage (open with preflight: 'stores stage preflight, but its status open implies execute'), each tested
- 2026-12-03T14:41:36.005964200Z agent:coder log lifecycle — Preflight Q3: the amends Handle is fixed in RoadmapPolicy.detailProblems; outputs add RoadmapPolicy.java, Tickets.java and DetailCliTest.java
- 2026-12-03T14:41:45.960044400Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled three gaps: import-batch keeps its per-key refusal shape, the stage lint message gets a third case (implies another Stage), and the amends Handle fix lives in RoadmapPolicy with three more outputs; waiting for approval
- 2026-12-03T14:42:22.520341200Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-03T14:42:37.750317400Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-03T14:48:37.451021400Z agent:coder log lifecycle — Tests first (ImportCliTest, DetailCliTest Migration, TaskStatusCliTest), red for the intended reasons; then Imports.tasks, RoadmapPolicy.name, the article in Tickets, ImportedDocument.fields, TaskStatus.offRule by case; mvn verify green; md output of lint and the import-batch refusal checked
- 2026-12-03T14:48:41.211059600Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: import-batch resolves a ticket's tasks through Writes.tasks (unknown Task a per-key violation, Document ID stored by Handle), Detail violations name refs by Handle, the migration refusal says 'an open', and the leftover-stage lint message is worded by implies / does not carry / implies another; beyond the outputs, a reviewer should look at the one-line change of tools/CLAUDE.md and at how RoadmapPolicy.name now also words the details violation; waiting for review
- 2026-12-03T14:51:47.671332900Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0080
- 2026-12-09T13:30:20.245191600Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
