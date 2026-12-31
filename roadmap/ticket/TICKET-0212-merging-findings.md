---
id: TICKET-01MB6B0MPJQJWAXDDT96M5C2G4
handle: TICKET-0212
type: ticket
title: Merging Findings
status: resolved
revision: 3
created: 2026-12-31T15:20:37.334367841Z
updated: 2026-12-31T15:20:39.622344299Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: amends
    handle: TICKET-0019
kind: grilling
gist: '`at-doc merge` merges Findings of one kind by key into a Finding of the same
  kind; differing values under `x-merge: same` are listed as conflicts with their
  sources, which is no failure'
resolved: 2026-12-31T15:20:39.617781694Z
---
# Merging Findings

## Question

Which operation merges structured Findings, what Document Type is its result, and how are conflicts reported?

## Resolution

Grilled with the human on 2026-12-31 in the Detailing of P8 (T-0171, its Clarifications hold the questions). Amends [Structured Findings](TICKET-0019-structured-findings.md) (item 9). Built in P8. [A Finding Executable](TICKET-0055-a-finding-executable.md) is decided with it.

1. **`at-doc merge`** merges Findings of one kind, grouped by key, with the `x-merge` rules of the kind's schema.
2. **The result is a Finding of the same kind**, so merged Findings can be merged again, as reduce trees need.
3. **Conflicts**: under `x-merge: same`, differing values are left out of the merged item and listed as conflicts with their sources, for a reduce Agent or the human. A conflict is a result, not a failure.

## History

- 2026-12-31T15:20:37.287837086Z r1 agent:meta ticket create content — created
- 2026-12-31T15:20:38.446251483Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-31T15:20:39.618047102Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
