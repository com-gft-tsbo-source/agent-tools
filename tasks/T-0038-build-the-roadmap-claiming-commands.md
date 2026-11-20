---
id: T-01M7WX4M86NPMJQ6DATFP84P60
handle: T-0038
type: task
title: Build the roadmap claiming commands
status: open
revision: 1
created: 2026-11-20T16:37:52.537271500Z
updated: 2026-11-20T16:37:52.537271500Z
author: agent:meta
refs:
  - id: T-01M7WX4JB2QN9ZQEYFW6327GBE
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: detail
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Add the commands that work through a Map to `at-roadmap`, as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) decides (input `decision`, items 3 and 6-9, and the shape of `frontier` proposed in its Question): `frontier` (the takeable tickets in creation order, each with the resolved tickets that blocked it, Handle and `gist`), `next --claim`, `claim --run`, `resolve` (Resolution, `gist`, refs; the Resolution frozen afterwards), `log` (on tickets and Maps, renewing the Lease), `release`, `recover`. The stops 14, 10 and 11; one claimed ticket per Run, `research` excepted (exit 4); Lease lengths per kind from the config (`roadmap.lease-minutes`: 240 for grilling and prototype, 120 for research and errand). Build on Run and Lease and on Readiness in `common`.

This Task gets its own Detail pass before it starts ([Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 15).

## History

- 2026-11-20T16:37:52.518452400Z agent:meta — created
