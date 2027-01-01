---
id: TICKET-01MB0FHAC83Q5ZGC07F9Q9PW45
handle: TICKET-0177
type: ticket
title: The relationship graph across the stores
status: open
revision: 2
created: 2026-12-29T08:44:11.533259417Z
updated: 2027-01-01T22:41:23.401654627Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
amends-none: true
---
# The relationship graph across the stores

## Question

Charted from I2 of the Impact handling proposal in T-0133, for [P8b](../../architecture/roadmap/phase-8b-impact-tools.md). Input, not truth: the proposal's [I2](../../architecture/impact-handling/I2-relationship-graph.md).

Calculating what a change may reach needs the relations of all stores in one read-only model, also in reverse. Today each Tool draws its own `graph`, and `resolve` answers only forwards. Decide:

1. Which `refs` and which fields become edges (a Task's `inputs`, `outputs` and `group`, a Detail ticket's `tasks`, Sets and Loops, evidence, sources, templates), each with its kind, direction and origin?
2. Are Facts, plain files and glob patterns nodes, and does the graph share anything with the relation traversal of `at-facts` ([P8](../../architecture/roadmap/phase-8-analysis-at-scale-tools.md))?
3. How do the owners supply nodes and edges through their contracts, and where is the graph exposed? The existing `graph` commands stay.
4. How are gaps reported (missing target, unknown relation, unavailable owner), so that an incomplete graph never passes as complete?
5. How is a consistent snapshot over several stores taken and named while others write?
6. Does the Preflight's selection of inputs and comparison of revisions move into a shared view on this graph, without a change of behaviour?
7. Does any relation field still have to move into `refs` once the graph reads it as an edge? This is the first half of the point [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md) parked; `blocked-by` is stored as `depends-on` already, and the second half, a uniform Pin Context, is out of scope.

## History

- 2026-12-29T08:44:11.474823497Z r1 agent:meta ticket create content — created
- 2027-01-01T22:41:23.397657285Z r2 agent:coder ticket update content {amends-none} — updated
