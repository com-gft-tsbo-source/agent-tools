---
id: T-01MB6B3HDAVBDEQY9VB615V8EW
handle: T-0182
type: task
title: 'at-reflexion: convergence, differences and diagram'
status: draft
revision: 1
created: 2026-12-31T15:22:12.270009862Z
updated: 2026-12-31T15:22:12.270009862Z
author: agent:meta
refs:
  - id: T-01MB6B3EKQABDJ1JNY27GZMWP0
    rel: depends-on
    handle: T-0181
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0211
    glob: roadmap/ticket/TICKET-0211-*.md
  - name: t0213
    glob: roadmap/ticket/TICKET-0213-*.md
outputs:
  - path: tools/reflexion/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Complete `at-reflexion` with items 10 and 11 of [Models, mappings and reflexion](roadmap/ticket/TICKET-0211-models-mappings-and-reflexion.md) (input `t0211`): the check for convergence by exit code, usable as the `until` of a Loop; the difference between a report and the one before it for the same model and mapping; `diagram <model>` as Mermaid, optionally with the verdicts of a report, on the graph code of `common`.

Tests: the exit code before and after an explanation is added to the model; the difference names new, gone and changed verdicts, a first report included; the diagram of a model with and without a report.

## History

- 2026-12-31T15:22:12.222104826Z r1 agent:meta create content — created
