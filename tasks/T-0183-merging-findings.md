---
id: T-01MB6B3M6N5368A0ECVTZS21AD
handle: T-0183
type: task
title: Merging Findings
status: draft
revision: 1
created: 2026-12-31T15:22:15.129581042Z
updated: 2026-12-31T15:22:15.129581042Z
author: agent:meta
refs:
  - id: T-01MB6B3HDAVBDEQY9VB615V8EW
    rel: depends-on
    handle: T-0182
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0212
    glob: roadmap/ticket/TICKET-0212-*.md
  - name: t0019
    glob: roadmap/ticket/TICKET-0019-*.md
  - name: t0055
    glob: roadmap/ticket/TICKET-0055-*.md
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build `at-doc merge` as [Merging Findings](roadmap/ticket/TICKET-0212-merging-findings.md) decides (input `t0212`), on the Finding Kinds and `x-merge` rules of [Structured Findings](roadmap/ticket/TICKET-0019-structured-findings.md) (input `t0019`: `union`, `same`, `max`, `min`, `first`). Settle in the Preflight what a field without `x-merge` does, how confidence and evidence merge, and where the conflicts are stored in the result, whose type stays `finding`.

Tests: each `x-merge` rule; Findings of different kinds are refused; conflicts are listed with their sources and exit 0; a merged Finding is merged again, conflicts included; the result does not depend on the order of the arguments, except under `first`, whose order is defined.

## History

- 2026-12-31T15:22:15.073680818Z r1 agent:meta create content — created
