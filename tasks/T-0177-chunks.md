---
id: T-01MB6B3254ZYA2FHRQ7Z0428GN
handle: T-0177
type: task
title: Chunks
status: draft
revision: 1
created: 2026-12-31T15:21:56.648584581Z
updated: 2026-12-31T15:21:56.648584581Z
author: agent:meta
refs:
  - id: T-01MB6B2ZAQM1GMSTK5XA9BSSVZ
    rel: depends-on
    handle: T-0176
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
  - name: t0174
    glob: roadmap/ticket/TICKET-0174-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build item 6 of [Extractors and chunks](roadmap/ticket/TICKET-0210-extractors-and-chunks.md) (input `t0210`): `scan` splits text files above a configurable size into `chunk` entities, with `contains` from their file. An external Extractor still may not write the built-in kind `chunk`.

Tests: a long file is cut at symbols, one without symbols at blank lines, one without either at the limit; the chunks cover the file without overlap; a file at the limit has none; `find --kind chunk --format jsonl` feeds a Set. Test sources are small and made up for the purpose.

## History

- 2026-12-31T15:21:56.596494182Z r1 agent:meta create content — created
