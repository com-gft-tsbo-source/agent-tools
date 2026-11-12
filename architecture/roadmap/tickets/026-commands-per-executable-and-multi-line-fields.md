---
id: 026
title: Commands per Executable and multi-line fields
labels: [wayfinder:grilling]
status: closed
assignee: agent:coder
blocked_by: []
---

## Question

Two gaps found while building the doc Tool (P2 Task T-0002):

- [Spec/ADR tool and document store](023-spec-adr-tool-and-document-store.md) gives `at-spec` operations of its own (e.g. `/specs/...`) beside `at-doc`'s, with the same commands (`at-spec list`, `at-doc list`). The dispatcher derives the command words from the `operationId`, which is unique per contract ([OpenAPI to CLI mapping](004-openapi-cli-mapping.md)), so the second operation could only be `at-spec spec list`. How do two Executables of one Tool get the same command for different operations?
- [Readable Markdown output](025-readable-markdown-output.md) puts every scalar field of an object into its `field | value` table, so a Document body or a Task description becomes one cell full of `<br>`. How does a multi-line field read well?

## Resolution

Proposed by the agent, decided by the human. Amends [OpenAPI to CLI mapping](004-openapi-cli-mapping.md) and [Readable Markdown output](025-readable-markdown-output.md). No new term, no ADR.

1. **The Executable is context**: an `operationId` whose first word is the Executable's name without `at-` drops that word in that Executable. `spec.list` (path `/specs`), tagged `at-spec`, is `at-spec list`. No alias list and no new extension; later adapters (one MCP server per Executable) apply the same rule.
2. **Contract checks per Executable**: command words are unique within each Executable, and no command is also a group prefix there. The `operationId` stays unique per contract.
3. **Multi-line fields**: a field of an object whose value is text with line breaks leaves the `field | value` table and gets a heading of its own, followed by the text raw, with its real line breaks. In tables built from lists of objects, cells keep `<br>`.
4. **No wrapping by terminal width**: a Markdown table row must stay on one line, and output must not depend on `COLUMNS`. Wrapping `--format text` by `COLUMNS` is left until someone needs it.
