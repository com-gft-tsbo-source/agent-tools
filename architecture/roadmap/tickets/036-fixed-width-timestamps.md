---
id: 036
title: Fixed-width timestamps
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [5]
---

## Question

The Tools write timestamps with `Instant.toString()`, which prints the fraction of a second in groups of three digits and drops trailing zero groups: `2026-11-12T11:28:13.398698200Z` next to `2026-11-12T12:24:51.489936Z`, and no fraction at all at a whole second. Lines of a History do not align, and comparing timestamps as text can order two moments of the same second wrongly (`…51.489936Z` sorts after `…51.4899361Z`). [CLI conventions](005-cli-conventions.md) sets no timestamp format. Which format do the Tools write, where, and what happens to existing files?

## Resolution

> Amended by [Fixed-width timestamp details](044-fixed-width-timestamp-details.md): the function is `common.domain.Timestamps.format`; the index's `modified`, log-file lines and the `created` that `import` writes get the format too; the places comparing timestamps as text stay, and may misorder old and new widths; the schemas are unchanged.

Proposed by the agent, decided by the human. Amends [CLI conventions](005-cli-conventions.md). No new term, no ADR.

1. **Format**: every timestamp a Tool writes is UTC with exactly nine fractional digits, `yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSS'Z'` (e.g. `2026-11-12T12:24:51.489936000Z`). Equal-width timestamps sort as text in time order.
2. **Scope**: all written timestamps, in every Tool: frontmatter `created` and `updated`, the transition records' `at`, History lines, `started` and the other Task fields `at-task` sets, the event `ts` and the index log's `deleted`. One function in `tools/common` formats them; no Tool calls `Instant.toString()` for a written timestamp. Dates written by hand (`created: 2026-11-11` in hand-written ADRs) are not Tool output and stay as they are.
3. **Reading**: any ISO-8601 instant is still accepted, with any number of fractional digits.
4. **Existing files**: no migration. A timestamp gets the new format only when a Tool writes it anyway; the History stays append-only, so its old lines keep their format.
5. **Order**: built as its own Task in Group `p2` after T-0006, which changes `tools/common` and `tools/task` as well.
