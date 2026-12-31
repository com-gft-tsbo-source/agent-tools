---
id: T-01MB6B3SWSSJH97Q3DJBRMAZG8
handle: T-0185
type: task
title: Batching by tokens
status: draft
revision: 1
created: 2026-12-31T15:22:20.957569342Z
updated: 2026-12-31T15:22:20.957569342Z
author: agent:meta
refs:
  - id: T-01MB6B3Q5D6FEB78SR6TVKRBAF
    rel: depends-on
    handle: T-0184
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0213
    glob: roadmap/ticket/TICKET-0213-*.md
  - name: t0012
    glob: roadmap/ticket/TICKET-0012-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/loop.schema.json
rework: 0
attempts: 0
blockers: []
---
Build item 4 of [Repeating Loops, scope and token batching](roadmap/ticket/TICKET-0213-repeating-loops-scope-and-token-batching.md) (input `t0213`): `batch-tokens` in a Loop's `for-each` as the alternative to `batch`, estimated as bytes / 4 from the item's size. Settle in the Preflight how a Loop finds the size in an item, so that files and chunks from `find --format jsonl` work without extra steps; a `chunk` may need a size attribute for it.

Tests: batches stay within the budget and keep the order; an item above it is alone; an item without a size fails the expansion with a message that names it; `batch` and `batch-tokens` together are refused; a Set of chunks is batched.

## History

- 2026-12-31T15:22:20.905096627Z r1 agent:meta create content — created
