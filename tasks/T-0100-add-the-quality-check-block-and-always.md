---
id: T-01M96HA7XT4DY0HDR7G78K0A9F
handle: T-0100
type: task
title: Add the Quality-check block and always
status: done
revision: 9
created: 2026-12-06T20:39:19.741842224Z
updated: 2026-12-09T13:30:20.612400600Z
author: agent:meta
refs:
  - id: T-01M906RVNNB1G2QM67SB03HD0V
    rel: depends-on
    handle: T-0099
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: input
    handle: TICKET-0142
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: input
    handle: TICKET-0033
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S45QKDXVXCCJXP4VT5YXMB
    rel: input
    handle: TICKET-0121
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96J643WQBANTT8QCCA2E343
    rel: input
    handle: TICKET-0144
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: detailed-by
    handle: TICKET-0143
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96J643WQBANTT8QCCA2E343
    rel: detailed-by
    handle: TICKET-0144
    pins:
      preflight:
        revision: 3
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: one-value
    glob: roadmap/ticket/TICKET-0132-*.md
  - name: preflight-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: qc-block
    glob: roadmap/ticket/TICKET-0144-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/task.schema.json
  - path: types/finding.kind-quality-check.schema.json
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 1 of the phase file (input `phase`), as [Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detailing`) pins down [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 2 (input `stages`): a Task gets an optional block `quality-check: {template, role, always}`; a Group sets it for its Tasks through `defaults`, a Task's own fields over its Group's; Command, Update, callable Tasks and Sets refuse it on create (exit 5), Instance Tasks take their Loop's. Both blocks get `always`, default `false` ([The Preflight in P3](roadmap/ticket/TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) item 2, input `preflight-p3`); this Task only stores and shows it, the next one acts on it. `list` and `find --format md` show `Q` and `PQ` in the column `stages`. The Finding Kind `quality-check` gets its schema `types/finding.kind-quality-check.schema.json`: one item per issue with `severity: error | note`. No Stage logic yet.

As [Detailing the Quality-check block](roadmap/ticket/TICKET-0144-detailing-the-quality-check-block.md) (input `qc-block`) pins down: the merged block needs a `template` (no default, exit 5 without one), `role` defaults to the Task's own, `always` to `false`, and `show` and JSON print the resolved block; an issue of the Finding Kind carries `severity`, `issue` and an optional `location`.

Settled in the Preflight:

- **The block on create**: the Task's own fields over its Group's `defaults` (or its Loop's, for an Instance Task), merged field by field as for `preflight`. A Command, Update or callable Task, a Set and a Loop step with a block of their own are refused (exit 5); a Command, Update or callable Task takes none from its Group's `defaults`, as for the Preflight. A Loop takes a block for its Instance Tasks with a prompt. A Group's default `quality-check` is a block (exit 5 otherwise).
- **`update`**: the block changes only while the Task is `open` or `draft`, merged field by field over the Task's own; `"quality-check": null` removes it. There is no `none` and no flag for leaving out a Group's default. It is no precondition: it never sends an `open` Task to `draft`. `refine` does not change it. The Preflight block's `always` goes through the existing `preflight` path unchanged.
- **The `stage` enum** of `types/task.schema.json` stays `preflight | execute`; `quality-check` joins it with the Stage itself (the next Task).

Tests (through CliHarness): create and update with the block, from a Group's defaults and overridden, removal with null, a block without `template` refused, the refusals, Instance Tasks inheriting it, `always` on both blocks shown with its default, the `stages` column (`P`, `Q`, `PQ`), a Finding of the new Kind accepted and one with an unknown severity refused (in `doc`'s tests, which own Findings). Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:19.709533859Z r1 agent:meta create content — created
- 2026-12-06T20:51:33.647555074Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-06T20:54:56.399003695Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-06T20:55:03.673529729Z agent:coder log lifecycle — Preflight Q1 [detail, TICKET-0144]: the merged quality-check block needs a template (exit 5 without), role defaults to the Task's, always to false; show and JSON print the resolved block
- 2026-12-06T20:55:06.330215525Z agent:coder log lifecycle — Preflight Q2 [Task]: no none and no flag to leave out a Group default; update with quality-check null removes the block
- 2026-12-06T20:55:08.871481679Z agent:coder log lifecycle — Preflight Q3 [Task]: the block changes only while open or draft, merged field by field; no precondition, never sends to draft; refine does not change it; the Preflight's always goes through the existing preflight path
- 2026-12-06T20:55:11.489726867Z agent:coder log lifecycle — Preflight Q4 [detail, TICKET-0144]: a quality-check issue carries severity (error|note), issue (required) and optional location; no x-key pattern
- 2026-12-06T20:55:14.101324107Z agent:coder log lifecycle — Preflight Q5 [Task]: stage enum unchanged until T-0101; own blocks refused on Command, Update, callable Tasks, Sets and Loop steps, which take none from Group defaults; a Group default must be a block
- 2026-12-06T20:55:18.319669666Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: settled the template default, removal, update rules, the issue shape and the refusals with the human; refined the description and added TICKET-0144 (Detailing the Quality-check block, also detailing T-0101 and T-0102) as input.; waiting for approval
- 2026-12-06T20:56:00.789780263Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-06T20:56:09.329908234Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-06T21:14:40.448572703Z agent:coder log lifecycle — Schemas: quality-check block in defs, task and loop; always on the Preflight block; Finding Kind quality-check (severity, issue, location)
- 2026-12-06T21:14:43.046404587Z agent:coder log lifecycle — domain.QualityCheck; Planning create/update/Group defaults, Iteration inheritance, ReadModel show/JSON/Prompt data and the stages column P/Q/PQ; contract, CONTEXT.md and the Tools table updated
- 2026-12-06T21:14:45.723142843Z agent:coder log lifecycle — Tests: QualityCheckBlockCliTest (task), QualityCheckFindingCliTest (doc); Preflight tests now expect always false; mvn verify green
- 2026-12-06T21:14:49.356754125Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Built the quality-check block (Group defaults, Loop inheritance, refusals, template required, null removes it on update), always on both blocks, Q/PQ in list's stages column and the Finding Kind quality-check; reviewers should look at: update takes the block only through --body since its anyOf with null derives no nested flags, an unknown severity is refused by lint/approve (item add does not check Finding Kinds), and the resolved Preflight block now always shows always: false.; waiting for review
- 2026-12-06T21:18:09.402824715Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0098
- 2026-12-09T13:30:20.612400600Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
