---
id: T-01M9TANJ9W8TMFZ3YCRJZJ7AFT
handle: T-0131
type: task
title: 'facts I: format, kind registry and scan'
status: draft
revision: 1
created: 2026-12-14T13:07:59.442860200Z
updated: 2026-12-14T13:07:59.442860200Z
author: agent:meta
refs:
  - id: T-01M9TANCZ24ZMF5K59DTE4ZWSQ
    rel: depends-on
    handle: T-0130
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: facts
    glob: roadmap/ticket/TICKET-0018-*.md
  - name: adr
    glob: docs/adr/ADR-0005-*.md
  - name: cli-mapping
    glob: roadmap/ticket/TICKET-0004-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 11 of the phase file (input `phase`): the Tool `facts` (`tools/facts/`), exposed as `at-source-inventory`, with its format, storage and `scan`, as [Source inventory facts](roadmap/ticket/TICKET-0018-source-inventory-facts.md) (input `facts`) items 1 to 6 and [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) items 8 and 9 decide, with [ADR 0005](docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md) (input `adr`) and the tag-selected executables of [OpenAPI to CLI mapping](roadmap/ticket/TICKET-0004-openapi-to-cli-mapping.md) (input `cli-mapping`).

- Executable-tag selection in the dispatcher: the launcher passes its name, only operations with that tag are offered, the startup contract check refuses an operation without one.
- The fact format (entities and relations, `<kind>:<key>` ids, Evidence Anchor locations through `common`), the kind registry with the built-in kinds and the JSON Extractor declarations, validation on every write; the Scan storage in `<ws>/facts/` (`current`, `scans/<ULID>/` with `manifest.json`, `entities.jsonl`, `relations.jsonl`).
- `scan` with the built-in Facts `file`, `directory`, `contains`, `build-unit` from the built-in manifest catalogue (extendable in the config) and `depends-on` between units of the same Scan.
- Tested on fixtures with Maven and npm units.

## History

- 2026-12-14T13:07:59.390532200Z r1 agent:meta create content — created
