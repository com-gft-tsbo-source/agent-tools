---
id: TICKET-01MAZEGEF2PCZXJBRE2G3PY6X6
handle: TICKET-0174
type: ticket
title: Finding and ingesting Facts
status: resolved
revision: 3
created: 2026-12-28T23:06:59.941562249Z
updated: 2026-12-28T23:07:02.438352449Z
author: agent:coder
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
kind: grilling
gist: '`find` takes `--kind`, `--path` and `--filter` (no `--where`) and returns whole
  entities of the current Scan; `ingest --extractor <name> --file <path>|-` takes
  only the Extractor''s declared kinds, located in files unchanged since the Scan,
  checks the whole resulting Scan and writes all or nothing.'
resolved: 2026-12-28T23:07:02.429621565Z
---
# Finding and ingesting Facts

## Question

Raised in the Preflight of T-0132 (2026-12-29). [Source inventory facts](TICKET-0018-source-inventory-facts.md) names the operations of the `facts` Tool and [Scans and build units](TICKET-0172-scans-and-build-units.md) item 7 that `ingest` writes a new Scan, but they leave open:

- whether `find` keeps `--where`, which [Filter Expressions](TICKET-0049-filter-expressions.md) replaced with `--filter` in the other Tools, and what it returns;
- how an Extractor's JSONL reaches `ingest`, what a line holds, where its Facts may be and of which kinds they may be;
- what happens when replacing an Extractor's Facts breaks those of another one.

How do `find` and `ingest` work in detail?

## Resolution

Decided with the human on 2026-12-29 in the Preflight of T-0132, which builds it. Amends [Source inventory facts](TICKET-0018-source-inventory-facts.md) (items 1, 4 and 7) and [Scans and build units](TICKET-0172-scans-and-build-units.md) (item 7).

**find**

1. **Filters**: `--filter '<expr>'` of [Filter Expressions](TICKET-0049-filter-expressions.md) replaces `--where`. Its fields are those of an entity (`id`, `kind`, `name`, `path`, `lines`, `hash`, `extractor`) and `attrs.<name>` as the kind declares them, e.g. `attrs.language = Java and attrs.size > 10000`. `--kind` (repeatable) and `--path <glob>` stay; all are combined with AND.
2. **Result**: whole entities, `{scan, total, entities: [...]}` sorted by id, with `--limit` and `--offset`; `--format jsonl` prints one entity per line, and `--format fields:` and `print:` work as for Documents. Only entities: a relation kind or an unknown kind is a usage error (exit 2). It reads the current Scan and does not check for drift.

**ingest**

3. **The call**: `ingest --extractor <name> --file <path>|-`, `-` being stdin, so a Command Task can pipe an Extractor into it. Entities and relations come in any order; a line with `from` and `to` is a relation. An Extractor without a declaration is a usage error (exit 2). An empty input is valid and removes the Extractor's earlier Facts.
4. **A line** holds the fields of a Fact. `hash` and `extractor` are optional and filled in by the Tool; when given, they must equal what the Tool computes. Any field a Fact does not have is a violation.
5. **The location**: `path` must be a file of the current Scan whose content still has the hash of the Scan's manifest, else the violation says to run `scan` first, so one Scan stays consistent with one state of the sources. `lines` must lie inside the file. An entity needs a `path`, a relation may have none.
6. **Kinds**: an Extractor writes only the kinds it declares, none of the built-in ones; `chunk` stays reserved until P8. Its relations may end at any entity of the resulting Scan, built-in or of another Extractor.
7. **Replacing**: the same Extractor is the one of the same name, whatever its version. The whole resulting Scan is checked, so a relation of another Extractor that lost its end, or a Fact whose declaration changed since, refuses the ingest too. Any violation is exit 5: nothing is written, and the violations are listed, with the line number for ingested lines. The remedy is a new `scan`, then ingesting in order.

## History

- 2026-12-28T23:06:59.897106991Z r1 agent:coder ticket create content — created
- 2026-12-28T23:07:01.213669085Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-28T23:07:02.432149204Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
