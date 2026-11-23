---
id: T-01M841PWFMZPHKVGV1CSDJAKH0
handle: T-0044
type: task
title: Adapt the grilling skill
status: open
revision: 1
created: 2026-11-23T11:12:26.116287100Z
updated: 2026-11-23T11:12:26.116287100Z
author: agent:meta
refs:
  - id: T-01M841PJCEJ3XCDXRZE9V0H7DG
    rel: depends-on
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: skills
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: plugins/core/skills/grilling/ADAPTATIONS.md
  - path: patches/grilling.patch
rework: 0
attempts: 0
blockers: []
---
Adapt `plugins/core/skills/grilling/` in its P2b part, as [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 4 decides (input `decision`), within [Adapted upstream skills](architecture/roadmap/tickets/062-adapted-upstream-skills.md) (input `skills`): Workspace-only wording, `CONTEXT.md` as the glossary, calls fully qualified, and, when the session works a roadmap ticket, each round recorded at once with `at-roadmap log` (which renews the Lease, [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) item 13, input `contract`), so a broken-off session resumes from the ticket's History. Recording through `at-task dialogue` is not part of this Task (P3). `ADAPTATIONS.md`, `scripts/skills/refresh.sh` and `check.sh` as for every adaptation. Codebase-agnostic.

## History

- 2026-11-23T11:12:26.097858900Z agent:meta — created
