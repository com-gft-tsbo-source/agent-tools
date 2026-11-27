---
id: TICKET-01M8EGSPY7V73NBXWTZ8VE6W86
handle: TICKET-0026
type: ticket
title: Commands per Executable and multi-line fields
status: resolved
revision: 1
created: 2026-11-27T12:48:31.687099000Z
updated: 2026-11-27T12:48:31.687099000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: amends
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY7W7T7PZ83ZPDQT3N6
    rel: amends
    handle: TICKET-0025
kind: grilling
gist: an `operationId` led by the Executable's name drops that word there (`spec.list`
  → `at-spec list`), command words unique per Executable; multi-line fields in `--format
  md` get their own heading, printed raw.
resolved: 2026-11-27T12:48:31.605967000Z
---
# Commands per Executable and multi-line fields

## Question

Two gaps found while building the doc Tool (P2 Task T-0002):

- [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) gives `at-spec` operations of its own (e.g. `/specs/...`) beside `at-doc`'s, with the same commands (`at-spec list`, `at-doc list`). The dispatcher derives the command words from the `operationId`, which is unique per contract ([OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md)), so the second operation could only be `at-spec spec list`. How do two Executables of one Tool get the same command for different operations?
- [Readable Markdown output](TICKET-0025-readable-markdown-output.md) puts every scalar field of an object into its `field | value` table, so a Document body or a Task description becomes one cell full of `<br>`. How does a multi-line field read well?

## Resolution

Proposed by the agent, decided by the human. Amends [OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md) and [Readable Markdown output](TICKET-0025-readable-markdown-output.md). No new term, no ADR.

1. **The Executable is context**: an `operationId` whose first word is the Executable's name without `at-` drops that word in that Executable. `spec.list` (path `/specs`), tagged `at-spec`, is `at-spec list`. No alias list and no new extension; later adapters (one MCP server per Executable) apply the same rule.
2. **Contract checks per Executable**: command words are unique within each Executable, and no command is also a group prefix there. The `operationId` stays unique per contract.
3. **Multi-line fields**: a field of an object whose value is text with line breaks leaves the `field | value` table and gets a heading of its own, followed by the text raw, with its real line breaks. In tables built from lists of objects, cells keep `<br>`.
4. **No wrapping by terminal width**: a Markdown table row must stay on one line, and output must not depend on `COLUMNS`. Wrapping `--format text` by `COLUMNS` is left until someone needs it.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/026-commands-per-executable-and-multi-line-fields.md, assignee: agent:coder
- 2026-11-27T12:48:31.605967000Z r1 agent:author — imported
