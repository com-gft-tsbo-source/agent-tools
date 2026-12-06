---
id: TICKET-01M96J643WQBANTT8QCCA2E343
handle: TICKET-0144
type: ticket
title: Detailing the Quality-check block
status: resolved
revision: 3
created: 2026-12-06T20:54:33.345959409Z
updated: 2026-12-06T20:54:42.492348731Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: details
    handle: TICKET-0033
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: details
    handle: TICKET-0142
kind: detail
tasks:
  - T-0100
  - T-0101
  - T-0102
gist: 'Detailing the Quality-check block: template required in the merged block (role
  the Task''s, always false); quality-check issues carry severity error|note, issue
  and an optional location.'
resolved: 2026-12-06T20:54:42.484784421Z
---
# Detailing the Quality-check block

## Question

Which template a Quality-check block falls back to, and which fields an issue of the Finding Kind quality-check carries besides its severity.

## Resolution

Grilled with the human on 2026-12-06 in the Preflight of T-0100. Pins down the implementation of [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) items 2 and 5 and [Stages and Dialogues in the one value](TICKET-0142-stages-and-dialogues-in-the-one-value.md), as [Detailing P5](TICKET-0143-detailing-p5.md) cut them into T-0100 to T-0102, without amending them.

1. **The `template` of a Quality-check block has no default**: the block as merged on create (the Task's own fields over its Group's or its Loop's) and after `update` must have a `template`, else the write is refused (exit 5). `role` defaults to the Task's own, `always` to `false`; `show` and JSON print the resolved block. `render --task` renders that `template` for the Stage.
2. **An issue of the Finding Kind `quality-check`** (`types/finding.kind-quality-check.schema.json`) carries, besides the common `key`, `confidence` and optional `evidence`: `severity` (required, `error | note`), `issue` (required, a string: what is wrong and what to change) and `location` (optional, a file path with an optional `:line`, or a Document Handle). No `x-key` pattern; a key is free, e.g. `QC-1`.

## History

- 2026-12-06T20:54:33.287211043Z r1 agent:coder ticket create content — created
- 2026-12-06T20:54:41.317171551Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-06T20:54:42.486935555Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
