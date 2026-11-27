---
id: T-01M8BTSZBA4B20GVCWD9K9EVEX
handle: T-0059
type: task
title: Import wayfinder's upstream format
status: open
revision: 4
created: 2026-11-26T11:45:42.782066000Z
updated: 2026-11-27T13:18:41.469969800Z
author: agent:meta
refs:
  - id: T-01M841Q2C1GSY8DBAX38RE6VY9
    rel: depends-on
    handle: T-0047
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: roadmap/ticket/TICKET-0099-*.md
  - name: p2b
    glob: roadmap/ticket/TICKET-0076-*.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/wayfinder/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
order: 47.5
---
Add `--dialect scratch` to `at-wayfinder import`: upstream wayfinder's local tracker (`.scratch/<effort>/map.md`, `issues/NN-slug.md` with `Type:`, `Status:` and `Blocked by:` lines, the answer under `## Answer`), written through `at-roadmap import-batch` as `--dialect frontmatter` is ([Detailing the roadmap import](roadmap/ticket/TICKET-0099-detailing-the-roadmap-import.md) items 1 and 13, input `decision`). Its mapping is settled in its own Detail pass, which the human runs before 'Work on' it (076 item 15).

Generic and codebase-agnostic; test it on a small fixture in the upstream format in a scratch Workspace.

## History

- 2026-11-26T11:45:42.756658800Z r1 agent:meta — created
- 2026-11-26T11:46:08.080436200Z r2 agent:meta — moved after T-0047
- 2026-11-26T13:01:01.170405400Z r3 agent:meta — updated description
- 2026-11-27T13:18:41.467963500Z r4 agent:author — updated description, inputs
