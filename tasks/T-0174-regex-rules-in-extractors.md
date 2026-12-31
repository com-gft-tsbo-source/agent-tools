---
id: T-01MB6B2S7AWVNYVH0GMMQN4A49
handle: T-0174
type: task
title: Regex rules in Extractors
status: draft
revision: 1
created: 2026-12-31T15:21:47.502499243Z
updated: 2026-12-31T15:21:47.502499243Z
author: agent:meta
refs:
  - id: T-01MB6B2P468AD38AHPR1SF819P
    rel: depends-on
    handle: T-0173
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
  - name: t0172
    glob: roadmap/ticket/TICKET-0172-*.md
  - name: t0174
    glob: roadmap/ticket/TICKET-0174-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
  - path: tools/facts/src/main/resources/facts/extractor.schema.json
rework: 0
attempts: 0
blockers: []
---
Build items 3 and 4 of [Extractors and chunks](roadmap/ticket/TICKET-0210-extractors-and-chunks.md) (input `t0210`): `rules[]` in the declaration of an Extractor, run by `scan` over the files of the scan roots, for declarations in `.agent-tools/extractors/` and built-in ones alike; the target of a relation found by kind and name, written only when exactly one entity matches; the numbers of unresolved and ambiguous relations in the result of `scan` and in the Scan's manifest. A bad rule (an invalid regex, a group that does not exist, an undeclared kind) is refused when the declaration is read. A slow regex must not hang a Scan: settle in the Preflight how that is bounded.

Tests: a Workspace's own rule file yields entities and relations with correct locations and hashes; unresolved and ambiguous targets are counted and not written; the same sources give the same Facts twice. Test sources are small and made up for the purpose.

## History

- 2026-12-31T15:21:47.452961573Z r1 agent:meta create content — created
