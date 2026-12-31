---
id: T-01MB6B2P468AD38AHPR1SF819P
handle: T-0173
type: task
title: Group defaults for a Loop's Instance Tasks
status: draft
revision: 1
created: 2026-12-31T15:21:44.330464940Z
updated: 2026-12-31T15:21:44.330464940Z
author: agent:meta
refs:
  - id: T-01MB6B2K8QYNYRGWPFXFS8PNNG
    rel: depends-on
    handle: T-0172
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0159
    glob: roadmap/ticket/TICKET-0159-*.md
  - name: t0147
    glob: roadmap/ticket/TICKET-0147-*.md
  - name: t0012
    glob: roadmap/ticket/TICKET-0012-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build [Instance Tasks and their Group's other defaults](roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md) (input `t0159`): the steps of a Loop take their Group's other defaults (role, template, review, inputs, labels and the rest) as a Task created in the Group does, the step's own fields winning, merged when the Loop is created. Existing Loops stay as they are.

Tests: an Instance Task has the Group's defaults for every field a Task takes them for, its step's own fields win, nested Loops included; a default a step type cannot have (a Command step has no role or template) is handled as for a Task of that type; a later `group update` changes no existing Loop.

## History

- 2026-12-31T15:21:44.276666869Z r1 agent:meta create content — created
