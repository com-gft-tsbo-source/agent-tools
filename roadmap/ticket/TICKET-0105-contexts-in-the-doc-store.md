---
id: TICKET-01M8EGSPYNK7Z4Q9741ND05K4N
handle: TICKET-0105
type: ticket
title: Contexts in the doc store
status: open
revision: 2
created: 2026-11-27T12:48:31.701850900Z
updated: 2027-01-01T22:41:18.175953542Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYG2BPKX44AJPXES68T
    rel: amends
    handle: TICKET-0104
kind: grilling
---
# Contexts in the doc store

## Question

Raised by the human while detailing T-0043 ([Detailing the domain-modeling adaptation](TICKET-0104-detailing-the-domain-modeling-adaptation.md)): upstream's domain-modeling keeps per-context ADRs in `src/<context>/docs/adr/`, while a Workspace has one doc store, so the adapted skill names a context in the ADR's title or Context paragraph. Should the doc store know contexts? The human's first idea: every Document has a context, `default` unless given, and a call with a context sees only that context's Documents. Hiding Documents cuts across [ADR 0007](../../docs/adr/ADR-0007-one-handle-namespace-refs-resolved-acros.md) (one Handle namespace, refs resolved across stores): refs between contexts, `lint`, `resolve`, `graph` and the index. Preferred direction from that session: an optional `context` field on ADRs and specs that filters `find` and `list` and hides nothing. To be charted once a Workspace has several contexts.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/105-contexts-in-the-doc-store.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.629924600Z r1 agent:author — imported
- 2027-01-01T22:41:18.171535218Z r2 agent:coder ticket update content {ref} — updated
