---
id: TICKET-01MAKQYMBFARZTQG5Y63M3FSK5
handle: TICKET-0160
type: ticket
title: A History for at-doc's Documents
status: resolved
revision: 3
created: 2026-12-24T10:01:08.723644365Z
updated: 2026-12-24T10:01:22.142665384Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: amends
    handle: TICKET-0149
  - id: TICKET-01M90K8ZRRQ2W5H2KCAWPWX59Q
    rel: amends
    handle: TICKET-0141
kind: grilling
gist: 'A History for at-doc''s Documents: every at-doc write appends a History line
  (content when it raises content-revision, else lifecycle), last section, no backfill;
  a revision after the Pin without a line counts as a change; Preflights write policy
  v2, v1 records keep v1.'
resolved: 2026-12-24T10:01:22.131190218Z
---
# A History for at-doc's Documents

## Question

TICKET-0141 has at-doc's writes take --run into their History line and the Preflight Pin check a Document's History as a ticket's, but at-doc writes no History section at all, and TICKET-0149 item 10 fixes policy v1 to the content revision for at-doc targets. Should at-doc's Documents get a History, which class do its lines take, what about revisions without a line, and how is the changed comparison versioned? Raised in the Preflight of T-0124.

## Resolution

Decided with the human on 2026-12-24 in the Preflight of T-0124 (its History holds the decisions); built in T-0124. Fills a gap in [A Run on at-doc writes](TICKET-0141-a-run-on-at-doc-writes.md), which takes a History of at-doc's Documents for granted, and amends [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md) item 10 (the policy).

1. **A History for at-doc's Documents**: every write of `at-doc`'s store (create, revise, item add and item replace, reanchor, import, submit, approve, rework, supersede, and the `at-spec` and `at-review` writes through the same use cases) appends one line to a `## History` section of the Document's body through `common`'s `History`, in the format tickets and Tasks use: `r<n>`, author, an optional `run`, the status change, the operation and its class.
2. **The class follows `content-revision`**: a write that raises the content revision (create, revise, item add, item replace, reanchor, import, the successor `supersede` creates) writes a `content` line; a write that changes only Tool fields (submit, approve, rework, the superseded predecessor) a `lifecycle` line. `at-doc` declares its operations in a `domain.Operations` of its own.
3. **Placement, no backfill**: `## History` is the last section of the body, after a generated `## Sources`. Existing Documents are not migrated; one gets its first line on its next write.
4. **A revision without a line counts**: for a Document, every revision after the Pin that no History line accounts for is a content change, so only revisions whose lines all come from the Task's own Runs or are `lifecycle` lines leave the Pin valid.
5. **Policy `v2`**: a Preflight writes `policy: v2` in its Preflight Validation Record: the History rule for `at-doc` and `at-roadmap` targets alike (items 2 and 4 for Documents). A `v1` record keeps being checked by the `v1` rules (content revision for Documents) until the Task's next Preflight; nothing is invalidated.

## History

- 2026-12-24T10:01:08.680402589Z r1 agent:coder ticket create content — created
- 2026-12-24T10:01:20.997840447Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-24T10:01:22.133843720Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
