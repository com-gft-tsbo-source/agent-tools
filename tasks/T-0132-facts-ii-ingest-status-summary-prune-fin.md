---
id: T-01M9TANRHF1T1TFPBPGC3F71RQ
handle: T-0132
type: task
title: 'facts II: ingest, status, summary, prune, find, kinds'
status: draft
revision: 1
created: 2026-12-14T13:08:05.826649600Z
updated: 2026-12-14T13:08:05.826649600Z
author: agent:meta
refs:
  - id: T-01M9TANJ9W8TMFZ3YCRJZJ7AFT
    rel: depends-on
    handle: T-0131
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
  - name: sets
    glob: roadmap/ticket/TICKET-0012-*.md
  - name: queries
    glob: roadmap/ticket/TICKET-0017-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 12 of the phase file (input `phase`): the remaining operations of `at-source-inventory`, as [Source inventory facts](roadmap/ticket/TICKET-0018-source-inventory-facts.md) (input `facts`) items 1, 5, 7 and 8 and [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) items 8 and 10 decide.

- `ingest`: validate an external Extractor's JSONL against its declaration and merge it into a Scan, all or none; the Tool stays the single writer.
- `status` (drift against the current manifest), `summary` (languages, sizes, build units), `prune --keep n`.
- `find` by `--kind`, `--path` glob and `--where`, `--format json|jsonl`, and `kinds`, both Agent Commands; `find --format jsonl` feeds a Set's `command` generator as [Sets and iteration](roadmap/ticket/TICKET-0012-sets-and-iteration.md) and [Document queries](roadmap/ticket/TICKET-0017-document-queries.md) (inputs `sets`, `queries`) do for Documents.
- README's `facts` row lists the operations. Tested end to end, including a Set generated from `find`.

## History

- 2026-12-14T13:08:05.777498200Z r1 agent:meta create content — created
