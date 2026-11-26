---
id: T-01M8BTSX7V6PJ193GTDTFCJTTJ
handle: T-0058
type: task
title: Build at-wayfinder import
status: open
revision: 2
created: 2026-11-26T11:45:40.620615600Z
updated: 2026-11-26T11:46:06.995835200Z
author: agent:meta
refs:
  - id: T-01M841PPWJ11QN251T5SB7V6ME
    rel: depends-on
    handle: T-0041
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/099-detailing-the-roadmap-import.md
  - name: p2b
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: tools/wayfinder/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
order: 41.5
---
Add the Tool `wayfinder` (module `tools/wayfinder`, Executable `at-wayfinder`) with one operation `import`, reading the `frontmatter` format of wayfinder Markdown, as [Detailing the roadmap import](architecture/roadmap/tickets/099-detailing-the-roadmap-import.md) items 1 and 5 to 12 decide (input `decision`): `at-wayfinder import <map-file> --format frontmatter --driver agent|human [--title <text>] [--dry-run]`, `--format` required, only `frontmatter` accepted for now. It parses the map file and the `tickets/` directory beside it, maps them, rewrites their links and writes through `at-roadmap import-batch` (built by T-0041) via `context.call`.

Generic and codebase-agnostic: the contract describes the format, not this repository. Test it on a small invented fixture in a scratch Workspace, never on this repository's Roadmap (T-0047 migrates that). Add the Tool as tools/CLAUDE.md describes (module, root POM, assembly, ServiceLoader, the launcher generated from the contract) and a row in README's Tools table (`architecture/README.md`).

The human runs 'Detail' on this Task before 'Work on' it (076 item 15): it settles the fixture, the test list, the outputs and anything `import-batch` turned out to need.

## History

- 2026-11-26T11:45:40.601476700Z r1 agent:meta — created
- 2026-11-26T11:46:06.991805200Z r2 agent:meta — moved after T-0041
