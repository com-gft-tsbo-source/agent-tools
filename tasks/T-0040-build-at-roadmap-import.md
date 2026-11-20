---
id: T-01M7WX4RE3N2BSJP06DBYJ173N
handle: T-0040
type: task
title: Build at-roadmap import
status: open
revision: 1
created: 2026-11-20T16:37:56.823658400Z
updated: 2026-11-20T16:37:56.823658400Z
author: agent:meta
refs:
  - id: T-01M7WX4PC7630K5FM1DAJX0PTT
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Add `at-roadmap import`, as [Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) items 9-11 decide (input `decision`): it reads wayfinder's local-markdown format (a map file and a `tickets/` directory) and is atomic in validation like `at-doc import`. Generic and codebase-agnostic: test it on a small fixture in a scratch Workspace, never on this repository's Roadmap (a later Task migrates that). Mapping: status, label to `kind` (`task` to `errand`, `driver` from the command line), gist from the map's Decisions so far, `blocked_by` to `depends-on`, the map's dated notes to History entries, tickets in id order; links rewritten, "Amended by" notes kept and turned into `amends` refs.

This Task gets its own Detail pass before it starts (075 item 15).

## History

- 2026-11-20T16:37:56.789768500Z agent:meta — created
