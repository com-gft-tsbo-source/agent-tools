---
id: TICKET-01M8EGSPY7FJ1C7VRJSTBTTE15
handle: TICKET-0027
type: ticket
title: Limiting list output
status: resolved
revision: 1
created: 2026-11-27T12:48:31.687099000Z
updated: 2026-11-27T12:48:31.687099000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY49VVH9Q5KEFKVMPXJ
    rel: amends
    handle: TICKET-0017
  - id: TICKET-01M8EGSPY6XP6032AV7AVC3RTJ
    rel: amends
    handle: TICKET-0024
kind: grilling
gist: every list command returns everything unless `--limit n`; `--offset m` only
  with `--limit` and skips `m`; grouped lists count their leaf elements.
resolved: 2026-11-27T12:48:31.605967000Z
---
# Limiting list output

## Question

[Document queries](TICKET-0017-document-queries.md) gives `find` a `--limit` and `list` paged browsing, and the first build of `at-doc list` added `--offset` with a default page size of 50. How should commands that return lists limit their output, and should every Tool do it the same way?

## Resolution

> Amended by [Filter Expressions](TICKET-0049-filter-expressions.md): `--group` is gone from `at-task list`; a Group heading is shown only if at least one of its entries matches.

Decided by the human while reviewing P2 Task T-0002. Amends [Document queries](TICKET-0017-document-queries.md) (items 1 and 7) and [Managing Groups](TICKET-0024-managing-groups.md) (items 2 and 7). Recorded in VISION.md as a design principle. No new term, no ADR.

1. **Principle (all Tools)**: a command that returns a list returns all its elements unless `--limit <n>` is given. With it, the output holds at most `n` elements.
2. **`--offset <m>`** is accepted only together with `--limit`. It skips the first `m` elements of the full list (default 0): `--limit 10 --offset 10` gives elements 11–20. `--offset` without `--limit` is a usage error (exit 2), and so is a negative value.
3. **No default page size**: `list` and `find` of the doc Tool both return everything without `--limit`. They differ only in that `find` is an Agent Command. `total` still reports the full count.
4. **Grouped lists** count their leaf elements: `at-task list --limit n` gives the first `n` matching Tasks in Planned Order. Their Groups stay as headings, a Group's `total` still counts all its matching Tasks, and a Group with none of its Tasks on the page is left out unless `--group` names it. `at-task group list` counts Groups.
5. Applies now to `at-doc find`/`list`, `at-spec list`, `at-task list` and `at-task group list`. Every later command that returns a list follows it.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/027-limiting-list-output.md, assignee: agent:coder
- 2026-11-27T12:48:31.607972500Z r1 agent:author — imported
