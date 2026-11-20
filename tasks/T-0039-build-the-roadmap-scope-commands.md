---
id: T-01M7WX4PC7630K5FM1DAJX0PTT
handle: T-0039
type: task
title: Build the roadmap scope commands
status: open
revision: 1
created: 2026-11-20T16:37:54.706068500Z
updated: 2026-11-20T16:37:54.706068500Z
author: agent:meta
refs:
  - id: T-01M7WX4M86NPMJQ6DATFP84P60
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
  - name: task-graph
    glob: architecture/roadmap/tickets/051-the-task-graph.md
  - name: doc-graph
    glob: architecture/roadmap/tickets/052-the-document-graph.md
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
Add the scoping commands to `at-roadmap`, as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 4, 6 and 9 decide (input `decision`): `rule-out` (to `out-of-scope` with a `reason`; `show` appends the generated Out of scope line), `ticket withdraw` (from `open` only, with a `reason`; in neither generated section), `reach` (human only, refused for an Agent as `approve` is; a reached Map counts as closed for the tickets it blocks), `graph` (Mermaid on `common.domain.graph`, styled like the Task and Document graphs).

This Task gets its own Detail pass before it starts ([Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 15).

## History

- 2026-11-20T16:37:54.691869100Z agent:meta — created
