---
id: T-01M7WX51JD2VTXJV78RSYEBGMF
handle: T-0045
type: task
title: Migrate this repository's Roadmap into the roadmap store
status: open
revision: 1
created: 2026-11-20T16:38:06.177720300Z
updated: 2026-11-20T16:38:06.177720300Z
author: agent:meta
refs:
  - id: T-01M7WX4RE3N2BSJP06DBYJ173N
    rel: depends-on
  - id: T-01M7WX4ZV8N21FMHXHKBP5M77W
    rel: depends-on
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: adr-move
    glob: architecture/roadmap/tickets/045-moving-the-adrs-into-docs.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: architecture/CLAUDE.md
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Import `architecture/roadmap/map.md` and `architecture/roadmap/tickets/` with `at-roadmap import` into `roadmap/`, as [Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) items 8-13 decide (input `decision`), with `driver: human` for the errands. Then:

- Check that `NNN` became `TICKET-0NNN`, that `at-roadmap lint` is clean and that `show` of the Map reads well with `--format md`.
- Propose a new Destination from [The Build Roadmap as Documents](architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md) item 13 and write it with `update --revision`; the human edits or accepts it at review.
- Delete `architecture/roadmap/map.md` and `architecture/roadmap/tickets/`; update the links in every active file (CLAUDE.md, `architecture/*`, the phase files, `tools/CLAUDE.md`, `WHITELIST.md`, and the descriptions and inputs of open Tasks, the P2b review and close Tasks among them); frozen ADRs, Review Reports and done Tasks keep theirs.
- Switch the tracker section of `architecture/CLAUDE.md`, and the "Changing a decision" section and step 3 of "Detail T-NNNN" in CLAUDE.md, to `at-roadmap` and the adapted wayfinder skill.

No code changes; if the import falls short, raise a Blocker rather than editing the store by hand.

## History

- 2026-11-20T16:38:06.157587000Z agent:meta — created
