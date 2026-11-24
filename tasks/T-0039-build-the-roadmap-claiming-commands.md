---
id: T-01M841PJCEJ3XCDXRZE9V0H7DG
handle: T-0039
type: task
title: Build the roadmap claiming commands
status: open
revision: 3
created: 2026-11-23T11:12:15.774382300Z
updated: 2026-11-24T14:52:26.492111100Z
author: agent:meta
refs:
  - id: T-01M841PGGT8Z59MJFQ5BKDBQ2G
    rel: depends-on
    handle: T-0038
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
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Add the commands that work through a Map to `at-roadmap`, as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 7, 10, 11, 13 and 14 decide (input `decision`); the Resolution is written by `ticket resolve`, since `resolve` is the batch leaf operation ([Detailing the roadmap store](architecture/roadmap/tickets/084-detailing-the-roadmap-store.md) item 1):

- `frontier`: the takeable tickets in creation order as JSON, each with `handle`, `title`, `kind`, `driver` and the resolved tickets that blocked it (`handle`, `gist`); `--format md` for the human.
- `next --claim`, `claim --run`, `ticket resolve` (the ticket's Resolution, `gist`, refs; the Resolution frozen afterwards), `log` (on tickets and Maps, renewing the Lease), `release`, `recover`.
- The stops 14, 10 and 11; one claimed ticket per Run, `research` excepted (exit 4); Lease lengths per kind from the config (`roadmap.lease-minutes`: 240 for grilling and prototype, 120 for research and errand).

Build on Run and Lease (with its renewal option) and on Readiness in `common`.

The human runs 'Detail T-0039' before 'Work on T-0039' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15).

## History

- 2026-11-23T11:12:15.752056600Z agent:meta — created
- 2026-11-24T14:47:28.340695300Z agent:meta — updated description
- 2026-11-24T14:52:26.478852000Z agent:meta — updated description, inputs
