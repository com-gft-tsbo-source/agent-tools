---
id: T-01M96HAGRTJH4KYG3TPCNZAY94
handle: T-0103
type: task
title: Add Consult Levels
status: draft
revision: 1
created: 2026-12-06T20:39:28.797842818Z
updated: 2026-12-06T20:39:28.797842818Z
author: agent:meta
refs:
  - id: T-01M96HADV336YMR3CB0XZDKDS0
    rel: depends-on
    handle: T-0102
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
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: dialogues
    glob: roadmap/ticket/TICKET-0057-*.md
  - name: one-value
    glob: roadmap/ticket/TICKET-0132-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
---
Deliverable 4 of the phase file (input `phase`): the Task field `consult: {preflight: {level, when}, execute: {level, when}}` of [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) item 7 (input `drafts`), levels `forbidden | tentative | allowed | required`, defaults `tentative` for the Preflight and `forbidden` for Execute; `when` a list of sentences, rendered like other Task fields. A Group sets it through `defaults`; Command, Update, callable Tasks and Sets refuse it on create (exit 5), Instance Tasks take their Loop's; `refine` cannot change it (exit 5). `show` and JSON carry it, and the Prompt data carries `task.consult` with the levels in effect, for P9's templates; `preflight-task` and `work-on-task` stay unchanged ([Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detailing`)). No `consult` command yet.

Tests: defaults, Group defaults and overrides, `when` rendered, the refusals, `refine` refused, `task.consult` in `render --task --format json` or the Prompt data. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:28.762300860Z r1 agent:meta create content — created
