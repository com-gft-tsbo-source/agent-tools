---
id: TICKET-01MB0FHBKPA7VSANCEF2NQ2GK8
handle: TICKET-0178
type: ticket
title: Recording what a change changed
status: open
revision: 2
created: 2026-12-29T08:44:12.795116082Z
updated: 2027-01-01T22:41:24.710347343Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB0FHAC83Q5ZGC07F9Q9PW45
    rel: depends-on
    handle: TICKET-0177
kind: grilling
amends-none: true
---
# Recording what a change changed

## Question

Charted from I2 of the Impact handling proposal in T-0133, for [P8b](../../architecture/roadmap/phase-8b-impact-tools.md). Input, not truth: the proposal's [I2](../../architecture/impact-handling/I2-relationship-graph.md).

A History line says that content changed, by whom, at which revision and in which Run, but not what it was before; the product does not use git. Without the earlier state, a removed ref or a superseded Document no longer leads to those who relied on it. It builds on the edges of [The relationship graph across the stores](TICKET-0177-the-relationship-graph-across-the-stores.md). Decide:

1. What counts as one change: a write, a Run or a batch, and what identifies it so that a retry is not a second one? Lifecycle writes, Leases and Pin renewals are none, except where they matter to someone relying on the Document.
2. What of the state before is kept (whole body, fields, edges only, a hash), where, by whom, and for how long?
3. How are removed and changed edges, deleted Documents, supersession (a successor has another Document ID), renamed paths and vanished glob matches recorded?
4. Which writes are covered: every owner's writes, imports, hand edits taken in by a later write?
5. How does a change name its cause (Run, Task and later an Impact)?
6. What survives a crash between the write of the Document and its record?

## History

- 2026-12-29T08:44:12.741043234Z r1 agent:meta ticket create content — created
- 2027-01-01T22:41:24.706419187Z r2 agent:coder ticket update content {amends-none} — updated
