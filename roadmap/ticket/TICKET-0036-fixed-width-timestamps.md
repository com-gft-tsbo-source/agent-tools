---
id: TICKET-01M8EGSPY9Q9GRPRDJJCASEA7X
handle: TICKET-0036
type: ticket
title: Fixed-width timestamps
status: resolved
revision: 1
created: 2026-11-27T12:48:31.689113000Z
updated: 2026-11-27T12:48:31.689113000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: depends-on
    handle: TICKET-0005
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: amends
    handle: TICKET-0005
kind: grilling
gist: every timestamp a Tool writes is UTC with exactly nine fractional digits, formatted
  by one function in `common`; reading accepts any ISO-8601 instant; existing files
  are not migrated.
resolved: 2026-11-27T12:48:31.607972500Z
---
# Fixed-width timestamps

## Question

The Tools write timestamps with `Instant.toString()`, which prints the fraction of a second in groups of three digits and drops trailing zero groups: `2026-11-12T11:28:13.398698200Z` next to `2026-11-12T12:24:51.489936Z`, and no fraction at all at a whole second. Lines of a History do not align, and comparing timestamps as text can order two moments of the same second wrongly (`…51.489936Z` sorts after `…51.4899361Z`). [CLI conventions](TICKET-0005-cli-conventions.md) sets no timestamp format. Which format do the Tools write, where, and what happens to existing files?

## Resolution

> Amended by [Fixed-width timestamp details](TICKET-0044-fixed-width-timestamp-details.md): the function is `common.domain.Timestamps.format`; the index's `modified`, log-file lines and the `created` that `import` writes get the format too; the places comparing timestamps as text stay, and may misorder old and new widths; the schemas are unchanged.

Proposed by the agent, decided by the human. Amends [CLI conventions](TICKET-0005-cli-conventions.md). No new term, no ADR.

1. **Format**: every timestamp a Tool writes is UTC with exactly nine fractional digits, `yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSS'Z'` (e.g. `2026-11-12T12:24:51.489936000Z`). Equal-width timestamps sort as text in time order.
2. **Scope**: all written timestamps, in every Tool: frontmatter `created` and `updated`, the transition records' `at`, History lines, `started` and the other Task fields `at-task` sets, the event `ts` and the index log's `deleted`. One function in `tools/common` formats them; no Tool calls `Instant.toString()` for a written timestamp. Dates written by hand (`created: 2026-11-11` in hand-written ADRs) are not Tool output and stay as they are.
3. **Reading**: any ISO-8601 instant is still accepted, with any number of fractional digits.
4. **Existing files**: no migration. A timestamp gets the new format only when a Tool writes it anyway; the History stays append-only, so its old lines keep their format.
5. **Order**: built as its own Task in Group `p2` after T-0006, which changes `tools/common` and `tools/task` as well.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/036-fixed-width-timestamps.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.607972500Z r1 agent:author — imported
