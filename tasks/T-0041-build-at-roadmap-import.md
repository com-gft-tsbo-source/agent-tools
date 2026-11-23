---
id: T-01M841PPWJ11QN251T5SB7V6ME
handle: T-0041
type: task
title: Build at-roadmap import
status: open
revision: 1
created: 2026-11-23T11:12:20.387307000Z
updated: 2026-11-23T11:12:20.387307000Z
author: agent:meta
refs:
  - id: T-01M841PMFE9RQQ4ZJK85CRF10F
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: doc-import
    glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Add `at-roadmap import`, as [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) items 10 and 11 decide (input `decision`): it reads wayfinder's local-markdown format (a map file and a `tickets/` directory) and is atomic in validation like `at-doc import`. Mapping: `closed` with a Resolution to `resolved`, `open` to `open`; the label to `kind` (`task` to `errand`, `driver` from the command line); `gist` from the ticket's line in the map's Decisions so far; the map to an `active` Map and each ticket's `part-of` ref to it, first in `refs` ([The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) item 4, input `contract`); `blocked_by` to `depends-on` refs; the map's dated notes to History entries with their date; tickets in id order. Links between tickets and to ADRs rewritten to the new files, other relative links rebased; 'Amended by' notes kept verbatim and turned into `amends` refs.

Generic and codebase-agnostic: test it on a small fixture in a scratch Workspace, never on this repository's Roadmap (T-0047 migrates that).

The human runs 'Detail T-0041' before 'Work on T-0041' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15).

## History

- 2026-11-23T11:12:20.367534100Z agent:meta — created
