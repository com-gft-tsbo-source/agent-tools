---
id: TICKET-01MAZBNH2FN6M2K2343HW1RR2S
handle: TICKET-0173
type: ticket
title: Detailing Extractor declarations and ingest
status: resolved
revision: 3
created: 2026-12-28T22:17:20.723639591Z
updated: 2026-12-28T22:17:23.240604792Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: details
    handle: TICKET-0155
  - id: TICKET-01MAZBND11MVRMCXK08FZ0WGM6
    rel: details
    handle: TICKET-0172
kind: detail
tasks:
  - T-0131
  - T-0132
gist: Extractor declarations in `.agent-tools/extractors/<name>.json`, all checked
  on every call; `scan` in T-0131, `ingest` as a new Scan in T-0132.
resolved: 2026-12-28T22:17:23.232098916Z
---
# Detailing Extractor declarations and ingest

## Question

Where does the `facts` Tool find the JSON declarations of the Extractors, whose format [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) item 8 fixes, and when does it check them? And which Task builds which part of [Scans and build units](TICKET-0172-scans-and-build-units.md)?

## Resolution

Settled with the human on 2026-12-28 in the Preflight of T-0131. Pins down [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) item 8 and [Scans and build units](TICKET-0172-scans-and-build-units.md).

1. **The place**: `<ws>/.agent-tools/extractors/<name>.json`, committed, the file name equal to the declaration's `name`. The built-in kinds come from a declaration of the same format inside the Tool's jar.
2. **The check** (T-0131): every call loads and checks all of them. A malformed declaration, or a kind declared twice, a built-in one included, is a usage error (exit 2) naming the file.
3. **The cut**: T-0131 builds the registry, the storage and `scan`; T-0132 builds `ingest` as item 7 of Scans and build units decides, on that storage.

## History

- 2026-12-28T22:17:20.655865435Z r1 agent:coder ticket create content — created
- 2026-12-28T22:17:21.984166461Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-28T22:17:23.234663708Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
