---
id: TICKET-01MB6VN3QSN2VBFYK8PRGAT3TE
handle: TICKET-0215
type: ticket
title: Kinds shared between Extractors
status: resolved
revision: 3
created: 2026-12-31T20:11:25.309100322Z
updated: 2026-12-31T20:11:32.885485250Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MAZEGEF2PCZXJBRE2G3PY6X6
    rel: amends
    handle: TICKET-0174
kind: grilling
gist: An Extractor writes its own kinds and those the shipped Extractors declare (`symbol`,
  `calls`, …), never those `scan` produces itself
resolved: 2026-12-31T20:11:32.881231823Z
---
# Kinds shared between Extractors

## Question

An Extractor writes only the kinds it declares, none of the built-in ones, and no kind is declared twice. A Workspace's rule file for another language could then emit no `symbol`, and an external Extractor could not fill `calls`, which the shipped Extractors declare. Which kinds may an Extractor write?

## Resolution

Grilled with the human on 2026-12-31 in the Preflight of T-0174 (its Clarification C1). Amends [Finding and ingesting Facts](TICKET-0174-finding-and-ingesting-facts.md) (item 6) and fills a gap in [Extractors and chunks](TICKET-0210-extractors-and-chunks.md) (items 1 and 2). Built in P8.

1. **What an Extractor writes**: the kinds it declares and those the shipped Extractors declare (`symbol`, `table`, `imports`, `calls` and so on), through its rules and through `ingest` alike. A shared kind keeps its one declaration: its attributes and the allowed ends of a relation are checked by it.
2. **What stays closed**: the kinds `scan` produces itself, `file`, `directory`, `build-unit`, `chunk`, `contains` and `depends-on`.
3. A kind another Extractor of the Workspace declares stays that Extractor's own; no kind is declared twice.

## History

- 2026-12-31T20:11:25.242800665Z r1 agent:coder ticket create content — created
- 2026-12-31T20:11:31.756793781Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T20:11:32.881545621Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
