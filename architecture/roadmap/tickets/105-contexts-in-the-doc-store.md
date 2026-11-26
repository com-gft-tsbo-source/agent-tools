---
id: 105
title: Contexts in the doc store
labels: [wayfinder:grilling]
status: open
assignee: Thomas Brunko
blocked_by: []
---

## Question

Raised by the human while detailing T-0043 ([Detailing the domain-modeling adaptation](104-detailing-the-domain-modeling-adaptation.md)): upstream's domain-modeling keeps per-context ADRs in `src/<context>/docs/adr/`, while a Workspace has one doc store, so the adapted skill names a context in the ADR's title or Context paragraph. Should the doc store know contexts? The human's first idea: every Document has a context, `default` unless given, and a call with a context sees only that context's Documents. Hiding Documents cuts across [ADR 0007](../../../docs/adr/ADR-0007-one-handle-namespace-refs-resolved-acros.md) (one Handle namespace, refs resolved across stores): refs between contexts, `lint`, `resolve`, `graph` and the index. Preferred direction from that session: an optional `context` field on ADRs and specs that filters `find` and `list` and hides nothing. To be charted once a Workspace has several contexts.
