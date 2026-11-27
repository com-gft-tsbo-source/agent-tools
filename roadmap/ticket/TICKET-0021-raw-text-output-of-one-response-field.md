---
id: TICKET-01M8EGSPY4J9HT5G7TBYJ2MQM7
handle: TICKET-0021
type: ticket
title: Raw text output of one response field
status: resolved
revision: 1
created: 2026-11-27T12:48:31.684018300Z
updated: 2026-11-27T12:48:31.684018300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: depends-on
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY16XJ103FQMB73YMTH
    rel: depends-on
    handle: TICKET-0008
  - id: TICKET-01M8EGSPY19G1NDKP9Y44GX52Y
    rel: amends
    handle: TICKET-0004
  - id: TICKET-01M8EGSPY16XJ103FQMB73YMTH
    rel: amends
    handle: TICKET-0008
kind: errand
driver: human
gist: '`x-cli-text: <property>` prints one response property raw with `--format text|md`;
  used by `at-template render`.'
resolved: 2026-11-27T12:48:31.605967000Z
---
# Raw text output of one response field

## Question

[Template tool syntax and features](TICKET-0008-template-tool-syntax-and-features.md) item 6 says `at-template render` returns JSON `{prompt, template, variables-used, warnings}`, and `--format text` emits the raw Prompt for piping. The dispatcher derives text and Markdown output generically from the whole JSON response ([OpenAPI to CLI mapping](TICKET-0004-openapi-to-cli-mapping.md)), so it would print `prompt: …` with every other field. How does a contract say that one response field *is* the text form?

## Resolution

> Amended by [The Task graph](TICKET-0051-the-task-graph.md): `x-cli-fence: <language>` next to `x-cli-text` fences the raw output with `--format md` (`at-task graph` prints ```` ```mermaid ````); `--format text` stays bare.

Found while building P1a. Decided by the human.

1. **New operation extension `x-cli-text: <property>`**: with `--format text` or `--format md`, the CLI prints only that top-level property of the response body, raw, followed by a newline when it lacks one. JSON output is unchanged.
2. The contract check rejects an `x-cli-text` that is not a property of the operation's `200` JSON response schema, or that is set on a streaming operation.
3. The generic extensions are now `x-cli-name`, `x-cli-stream` and `x-cli-text`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/021-raw-text-output.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.605967000Z r1 agent:author — imported
