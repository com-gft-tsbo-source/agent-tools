---
id: TICKET-01M8EGSPYCNZAVDVDTZE9TY0WZ
handle: TICKET-0044
type: ticket
title: Fixed-width timestamp details
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9Q9GRPRDJJCASEA7X
    rel: depends-on
    handle: TICKET-0036
  - id: TICKET-01M8EGSPY9Q9GRPRDJJCASEA7X
    rel: amends
    handle: TICKET-0036
kind: grilling
gist: '`common.domain.Timestamps.format` writes every timestamp, also the index''s
  `modified`, log-file lines and the `created` that `import` writes; text comparisons
  of timestamps stay and may misorder old and new widths; the type schemas are unchanged.'
resolved: 2026-11-27T12:48:31.609978200Z
---
# Fixed-width timestamp details

## Question

[Fixed-width timestamps](TICKET-0036-fixed-width-timestamps.md) lists the written timestamps it covers, but the code writes more: the file modification time in the index (`modified`), the log-file lines, and the `created` that `import` writes from a hand-written date. Three places also compare timestamps as text (the open Blockers by `raised` and the latest History lines in `progress`, the newest approved Brief by `created`), and old files keep their width for good. Which of these get the new format, do the text comparisons change, where does the function live, and do the type schemas change?

## Resolution

Proposed by the agent, decided by the human while detailing T-0016. Amends [Fixed-width timestamps](TICKET-0036-fixed-width-timestamps.md) (items 1 and 2). No new term, no ADR.

1. **The function**: `common.domain.Timestamps.format(Instant)`, a pure function in `tools/common`, writes UTC with exactly nine fractional digits, also at a whole second.
2. **Index `modified`**: the file modification time in the index is a written timestamp too. It is written with the function and compared with the same function; an index written before only triggers one refresh of the entries concerned.
3. **Log-file lines**: their time is written with the function (`…51.489000000Z`), still taken from the log record, not from the injected clock.
4. **Import**: `import` writes every `created` it can parse, a bare date or an instant, through the function (`2026-11-11` → `2026-11-11T00:00:00.000000000Z`). A value it cannot parse passes through unchanged, as before. The hand-written source keeps its date.
5. **Text comparisons stay**: the three places that compare timestamps as text keep doing so. Old and new widths stay mixed in existing files, so they may order two values of the same second wrongly across the formats; this is accepted, not a bug. Item 1 of Fixed-width timestamps ("equal-width timestamps sort as text") holds for timestamps written from now on.
6. **Schemas unchanged**: the type schemas keep describing timestamps as strings without a pattern, since reading accepts any ISO-8601 instant.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/044-fixed-width-timestamp-details.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.609978200Z r1 agent:author — imported
