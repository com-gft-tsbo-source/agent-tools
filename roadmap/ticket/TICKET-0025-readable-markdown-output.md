---
id: TICKET-01M8EGSPY7W7T7PZ83ZPDQT3N6
handle: TICKET-0025
type: ticket
title: Readable Markdown output
status: resolved
revision: 1
created: 2026-11-27T12:48:31.687099000Z
updated: 2026-11-27T12:48:31.687099000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: amends
    handle: TICKET-0005
kind: grilling
gist: '`--format md` is every Tool''s readable output, still derived generically:
  tables for lists of objects, sections for objects carrying tables, field/value tables
  for objects.'
resolved: 2026-11-27T12:48:31.605967000Z
---
# Readable Markdown output

## Question

What should `--format md` look like, now that responses nest (e.g. `at-task list` returns Tasks under their Groups) and the generic renderer showed them only as nested bullet lists?

## Resolution

> Amended by [Commands per Executable and multi-line fields](TICKET-0026-commands-per-executable-and-multi-line-f.md): a field of an object holding text with line breaks gets a heading of its own and is printed raw, instead of a `<br>` cell in the `field | value` table; cells of tables built from lists keep `<br>`.

Decided by the human. Amends [CLI conventions](TICKET-0005-cli-conventions.md). No new term, no ADR.

1. **Principle**: `--format md` is the readable output of every Tool that supports `--format`; `json` stays the machine format, `text` the plain one.
2. **Still generic**: the dispatcher's renderer derives it from the JSON response; no Tool writes formatting code. A Tool shapes its response so that it reads well.
3. **Rules**:
   - Every table is **padded**: each column is filled with spaces to its widest cell (the rule row with `-`), so the Markdown lines up in a terminal as well as rendered.
   - A list of objects whose values fit in a cell is a **table**. Cells join lists with `, `, show small objects as `key: value, …`, escape `|` and turn newlines into `<br>`.
   - A list of objects that carry more than cells becomes **sections**: a heading from the object's scalar fields joined by ` · `, then its other fields, each rendered by the same rules.
   - An **object** shows its scalar fields as a `field | value` table, then one heading per other field: small objects as a bullet list, the rest by the same rules.
   - A list of identifiers (scalars without whitespace, e.g. Handles in `depends-on`, labels) stays on one line, comma-separated: in a cell, in an object's field table, and in `--format text` (`depends-on: T-0001, T-0002`). Other lists stay bullet lists.
   - A wrapper object with a single non-scalar field (e.g. `{groups: […]}`) shows only its value. Empty lists and objects print `_none_`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/025-readable-markdown-output.md, assignee: agent:meta
- 2026-11-27T12:48:31.605967000Z r1 agent:author — imported
