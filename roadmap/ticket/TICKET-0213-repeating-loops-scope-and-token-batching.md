---
id: TICKET-01MB6B0R4N074CNXCX3BP6J6N0
handle: TICKET-0213
type: ticket
title: Repeating Loops, scope and token batching
status: resolved
revision: 3
created: 2026-12-31T15:20:40.857544551Z
updated: 2026-12-31T15:20:43.160071177Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: amends
    handle: TICKET-0012
  - id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
    rel: amends
    handle: TICKET-0017
kind: grilling
gist: A Loop takes `until` with a mandatory `max-rounds`, one round at a time; an
  optional `scope` path on Documents and Groups to filter by; `batch-tokens` estimated
  as bytes / 4; link traversal goes to P8b, ranked search to P12
resolved: 2026-12-31T15:20:43.152755601Z
---
# Repeating Loops, scope and token batching

## Question

How does a Loop repeat until a condition holds, how are Documents and Groups scoped to a sub-component, and how does a Loop batch by tokens? And do multi-step link traversal and ranked or semantic search over Documents, left open by the Document queries, belong to P8?

## Resolution

Grilled with the human on 2026-12-31 in the Detailing of P8 (T-0171, its Clarifications hold the questions). Amends [Sets and iteration](TICKET-0012-sets-and-iteration.md) (items 7 and 8) and [Document queries](TICKET-0017-document-queries.md) (items 3 and 5). New term: Scope; Loop sharpened. Built in P8.

1. **A repeating Loop** has `until` instead of `for-each`. `next` creates one round at a time and checks the condition after each. The condition is a template or a command, as `filter` is.
2. **`max-rounds`** is mandatory for it; reaching it raises a Blocker, so a Loop never runs on unnoticed.
3. **`scope`** is an optional field of Documents and Groups, a plain path such as `billing/invoicing` without a registry. Filtering on a scope includes everything below it. It hides nothing and restricts no references. [Contexts in the doc store](TICKET-0105-contexts-in-the-doc-store.md) stays open for P12.
4. **`batch-tokens: <n>`** is the alternative to `batch`: a token budget per batch, estimated as bytes / 4 from the item's size, without a tokenizer library. An item above the budget gets a batch of its own; an item without a size makes the expansion fail with a clear message.
5. **Not in P8**: multi-step link traversal goes to P8b, whose relationship graph covers all stores; ranked and semantic search goes to P12, since nothing needs it before real analysis runs.

## History

- 2026-12-31T15:20:40.784811688Z r1 agent:meta ticket create content — created
- 2026-12-31T15:20:41.997079990Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-31T15:20:43.153116954Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
