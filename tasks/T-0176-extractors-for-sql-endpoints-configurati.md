---
id: T-01MB6B2ZAQM1GMSTK5XA9BSSVZ
handle: T-0176
type: task
title: Extractors for SQL, endpoints, configuration and entry points
status: draft
revision: 3
created: 2026-12-31T15:21:53.755125565Z
updated: 2027-01-01T21:01:13.327939051Z
author: agent:meta
refs:
  - id: T-01MB9GWXT0K22KZG31ZWMK74Z6
    rel: depends-on
    handle: T-0191
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0210
    glob: roadmap/ticket/TICKET-0210-*.md
  - name: t0018
    glob: roadmap/ticket/TICKET-0018-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Ship the rest of the Extractors of [Extractors and chunks](roadmap/ticket/TICKET-0210-extractors-and-chunks.md) item 1 (input `t0210`): SQL (`table`, `reads` and `writes`, in SQL files and in SQL texts inside source code), `endpoint`, `config-key` with `wires`, and `entry-point`, ORM mappings included (item 5). Settle in the Preflight which frameworks and configuration formats are covered.

Tests: a fixture per kind; a Set generated from `find --kind table --format jsonl`; a table read and written from two languages is one entity. Test sources are small and made up for the purpose.

## History

- 2026-12-31T15:21:53.701530977Z r1 agent:meta create content — created
- 2026-12-31T20:42:24.795418496Z r2 agent:coder update content {depends-on} — updated
- 2027-01-01T21:01:13.327327344Z r3 agent:wayfinder update content {depends-on} — updated
