---
id: 044
title: Fixed-width timestamp details
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [36]
---

## Question

[Fixed-width timestamps](036-fixed-width-timestamps.md) lists the written timestamps it covers, but the code writes more: the file modification time in the index (`modified`), the log-file lines, and the `created` that `import` writes from a hand-written date. Three places also compare timestamps as text (the open Blockers by `raised` and the latest History lines in `progress`, the newest approved Brief by `created`), and old files keep their width for good. Which of these get the new format, do the text comparisons change, where does the function live, and do the type schemas change?

## Resolution

Proposed by the agent, decided by the human while detailing T-0016. Amends [Fixed-width timestamps](036-fixed-width-timestamps.md) (items 1 and 2). No new term, no ADR.

1. **The function**: `common.domain.Timestamps.format(Instant)`, a pure function in `tools/common`, writes UTC with exactly nine fractional digits, also at a whole second.
2. **Index `modified`**: the file modification time in the index is a written timestamp too. It is written with the function and compared with the same function; an index written before only triggers one refresh of the entries concerned.
3. **Log-file lines**: their time is written with the function (`…51.489000000Z`), still taken from the log record, not from the injected clock.
4. **Import**: `import` writes every `created` it can parse, a bare date or an instant, through the function (`2026-11-11` → `2026-11-11T00:00:00.000000000Z`). A value it cannot parse passes through unchanged, as before. The hand-written source keeps its date.
5. **Text comparisons stay**: the three places that compare timestamps as text keep doing so. Old and new widths stay mixed in existing files, so they may order two values of the same second wrongly across the formats; this is accepted, not a bug. Item 1 of Fixed-width timestamps ("equal-width timestamps sort as text") holds for timestamps written from now on.
6. **Schemas unchanged**: the type schemas keep describing timestamps as strings without a pattern, since reading accepts any ISO-8601 instant.
