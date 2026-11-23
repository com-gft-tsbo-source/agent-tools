---
id: T-01M841PMFE9RQQ4ZJK85CRF10F
handle: T-0040
type: task
title: Build the roadmap scope commands
status: open
revision: 1
created: 2026-11-23T11:12:17.916947600Z
updated: 2026-11-23T11:12:17.916947600Z
author: agent:meta
refs:
  - id: T-01M841PJCEJ3XCDXRZE9V0H7DG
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
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Add the scoping commands to `at-roadmap`, as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 6, 8, 12 and 14 decide (input `decision`): `rule-out` (to `out-of-scope` with a `reason`; `show` appends the generated Out of scope line), `ticket withdraw` (from `open` only, with a `reason`; in neither generated section), `reach` (human only, refused for an Agent as `approve` is; a reached Map counts as closed for the tickets it blocks, and is frozen), `graph` (Mermaid on `common.domain.graph`, with the roadmap's own classes `open`, `frontier`, `claimed`, `resolved`, `out-of-scope`, `withdrawn`, `reached`).

The human runs 'Detail T-0040' before 'Work on T-0040' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15).

## History

- 2026-11-23T11:12:17.899103000Z agent:meta — created
