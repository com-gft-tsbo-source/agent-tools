---
id: TICKET-01MB0FHCWGAZDSF2RXSC9TGRHT
handle: TICKET-0179
type: ticket
title: Calculating what a change may reach
status: open
revision: 2
created: 2026-12-29T08:44:14.100189555Z
updated: 2027-01-01T22:41:26.021367898Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB0FHAC83Q5ZGC07F9Q9PW45
    rel: depends-on
    handle: TICKET-0177
  - id: TICKET-01MB0FHBKPA7VSANCEF2NQ2GK8
    rel: depends-on
    handle: TICKET-0178
kind: grilling
amends-none: true
---
# Calculating what a change may reach

## Question

Charted from I4 of the Impact handling proposal in T-0133, for [P8b](../../architecture/roadmap/phase-8b-impact-tools.md). Input, not truth: the proposal's [I4](../../architecture/impact-handling/I4-shockwave-calculation.md).

A read-only, deterministic calculation lists every Document a change may reach, with the shortest distance and the path that explains it. Being reached proves nothing: it blocks and reopens no work. It builds on [The relationship graph across the stores](TICKET-0177-the-relationship-graph-across-the-stores.md) and [Recording what a change changed](TICKET-0178-recording-what-a-change-changed.md). Decide:

1. Which relation passes a change on, in which direction, and does that depend on what changed? Where is this policy kept (`x-rels`, a file of its own), and how is it versioned?
2. How are Group and Map membership kept from reaching all siblings, and what do supersession and `amends` start from?
3. How is an unknown relation treated: a conservative default or a refusal? How is an incomplete or limited result marked?
4. What does a result hold (changes, starting Documents, policy, graph snapshot, distances, paths), so that the same input gives the same result?
5. Is `at-impact` a Tool of its own, and with which commands (`calculate`, `graph`, `explain`)?
6. The terms: Shockwave, Wavefront, Impact Graph, or plainer ones?

## History

- 2026-12-29T08:44:14.040640835Z r1 agent:meta ticket create content — created
- 2027-01-01T22:41:26.017266426Z r2 agent:coder ticket update content {amends-none} — updated
