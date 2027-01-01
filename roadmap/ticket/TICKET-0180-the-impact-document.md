---
id: TICKET-01MB0FHE5200CDP6YD87XFXG3J
handle: TICKET-0180
type: ticket
title: The Impact Document
status: open
revision: 2
created: 2026-12-29T08:44:15.398524836Z
updated: 2027-01-01T22:41:27.332910564Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB0FHCWGAZDSF2RXSC9TGRHT
    rel: depends-on
    handle: TICKET-0179
kind: grilling
amends-none: true
---
# The Impact Document

## Question

Charted from I5 of the Impact handling proposal in T-0133, for [P8b](../../architecture/roadmap/phase-8b-impact-tools.md). Input, not truth: the proposal's [I5](../../architecture/impact-handling/I5-impact-management.md).

One Document follows one correction process from the first change to its end, including the changes the corrections cause, and can be worked by hand without the Orchestrator. It builds on [Calculating what a change may reach](TICKET-0179-calculating-what-a-change-may-reach.md). Decide:

1. The Document Type, its store and its owner; what is nested in it (calculations, affected Documents, assessments, corrections, verifications); one entry per affected Document however often it is reached.
2. When a later change belongs to the same Impact and when it starts a new one.
3. The states of the Impact and of an entry, and the verdicts of an assessment (unaffected, affected, invalidated, obsolete, uncertain).
4. When an assessment goes stale, and when an earlier one may be used again.
5. What the human decides: approving corrections, accepting a risk, cancelling. Corrections go through the owning Tools and existing Tasks and tickets; a finished Task alone settles no entry.
6. What closing requires, and how corrections that undo each other end in a stop for the human.
7. Claims and concurrent writes on one Impact, and that its own writes never count as changes.

## History

- 2026-12-29T08:44:15.343650652Z r1 agent:meta ticket create content — created
- 2027-01-01T22:41:27.328873574Z r2 agent:coder ticket update content {amends-none} — updated
