---
id: T-01M96HA7XT4DY0HDR7G78K0A9F
handle: T-0100
type: task
title: Add the Quality-check block and always
status: draft
revision: 1
created: 2026-12-06T20:39:19.741842224Z
updated: 2026-12-06T20:39:19.741842224Z
author: agent:meta
refs:
  - id: T-01M906RVNNB1G2QM67SB03HD0V
    rel: depends-on
    handle: T-0099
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
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/task.schema.json
  - path: types/finding.kind-quality-check.schema.json
rework: 0
attempts: 0
blockers: []
---
Deliverable 1 of the phase file (input `phase`), as [Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detailing`) pins down [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 2 (input `stages`): a Task gets an optional block `quality-check: {template, role, always}`; a Group sets it for its Tasks through `defaults`, a Task's own fields over its Group's; Command, Update, callable Tasks and Sets refuse it on create (exit 5), Instance Tasks take their Loop's. Both blocks get `always`, default `false` ([The Preflight in P3](roadmap/ticket/TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) item 2, input `preflight-p3`); this Task only stores and shows it, the next one acts on it. `list` and `find --format md` show `Q` and `PQ` in the column `stages`. The Finding Kind `quality-check` gets its schema `types/finding.kind-quality-check.schema.json`: one item per issue with `severity: error | note`. No Stage logic yet.

Tests (through CliHarness): create and update with the block, from a Group's defaults and overridden, the refusals, Instance Tasks inheriting it, the `stages` column, a Finding of the new Kind accepted and one with an unknown severity refused. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:19.709533859Z r1 agent:meta create content — created
