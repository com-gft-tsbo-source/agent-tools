---
id: TICKET-01MB6B0E0SBSA9S3X6GXPQJHK7
handle: TICKET-0210
type: ticket
title: Extractors and chunks
status: resolved
revision: 3
created: 2026-12-31T15:20:30.493311786Z
updated: 2026-12-31T15:20:32.759850373Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY4EBBYKDJ75WG53DEG
    rel: amends
    handle: TICKET-0018
  - id: TICKET-01MAZBND11MVRMCXK08FZ0WGM6
    rel: amends
    handle: TICKET-0172
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: amends
    handle: TICKET-0155
  - id: TICKET-01MAZEGEF2PCZXJBRE2G3PY6X6
    rel: amends
    handle: TICKET-0174
kind: grilling
gist: Regex Extractors for Java, Python, JS/TS, C/C++ and SQL as rules with named
  groups; a relation is written only when its target is unambiguous, `calls` only
  by external Extractors; no `search`; `scan` splits text files above 1000 lines into
  chunks
resolved: 2026-12-31T15:20:32.755206119Z
---
# Extractors and chunks

## Question

Which Extractors does the `facts` Tool ship beyond its built-in Facts, what is the format of the `rules[]` of a regex Extractor, how does a relation find its target without a parser, is there a command for deterministic narrowing, and how are large files split into chunks?

## Resolution

Grilled with the human on 2026-12-31 in the Detailing of P8 (T-0171, its Clarifications hold the questions). Amends [Source inventory facts](TICKET-0018-source-inventory-facts.md) (items 7 and 9), [Scans and build units](TICKET-0172-scans-and-build-units.md) (item 8), [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (item 10) and [Finding and ingesting Facts](TICKET-0174-finding-and-ingesting-facts.md) (item 6). New term: Chunk. Built in P8.

1. **Shipped Extractors**: Java, Python, JavaScript/TypeScript, C/C++ and SQL. They give the entities `symbol`, `table`, `endpoint`, `config-key` and `entry-point` and the relations `defines`, `imports`, `reads`, `writes` and `wires`. A Workspace adds a language as a rule file.
2. **`calls`** is declared, but only external Extractors fill it: regex rules find declarations and imports well, calls badly (overloads, dynamic dispatch).
3. **A rule** of `rules[]` has a file selection (a language or a glob), a Java regex with named groups, and the Fact it emits, whose key, name and attributes are filled from those groups.
4. **The target of a relation** is named by kind and name. The relation is written only when exactly one entity matches; otherwise it is left out, and the Scan reports how many were unresolved or ambiguous. The Fact Base never holds a guess.
5. **No `search` command**: ORM and SQL hits become Facts through the Extractors, `find --format jsonl` feeds Sets, and for plain terms a Set's `command` calls `grep`.
6. **Chunks**: `scan` splits every text file above a configurable size (default 1000 lines) into `chunk` entities, at the start of a known symbol, else at a blank line, else at the limit. Chunks do not overlap and together cover the whole file.

## History

- 2026-12-31T15:20:30.435663001Z r1 agent:meta ticket create content — created
- 2026-12-31T15:20:31.619782006Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-31T15:20:32.755630954Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
