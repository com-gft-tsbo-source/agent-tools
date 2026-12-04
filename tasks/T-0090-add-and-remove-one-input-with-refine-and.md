---
id: T-01M906Q3HWEZHBYWCKTNHA1QTW
handle: T-0090
type: task
title: Add and remove one input with refine and update
status: draft
revision: 1
created: 2026-12-04T09:38:40.339936900Z
updated: 2026-12-04T09:38:40.339936900Z
author: agent:meta
refs:
  - id: T-01M906PZSA1QBF80ADPMESMTN8
    rel: depends-on
    handle: T-0089
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0133-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build [Adding one input with refine](roadmap/ticket/TICKET-0133-adding-one-input-with-refine.md) (input `ticket`): a repeatable `--input <name>=<value>` on `at-task refine` and `at-task update` adds an input or replaces the one of the same name (a value with `*`, `?` or `/` is a glob, any other a Handle or Document ID); a repeatable `--remove-input <name>` removes one, an unknown name is refused (exit 5); `inputs` in `--body` still replaces the list, and the flags apply after it.

Tests: add, replace and remove on both commands; a Handle input resolved as `id`; the unknown name; body and flags together; `update` of an input still sends an `open` Task to `draft`.

## History

- 2026-12-04T09:38:40.291779700Z r1 agent:meta create content — created
