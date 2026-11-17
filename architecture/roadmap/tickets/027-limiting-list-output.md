---
id: 027
title: Limiting list output
labels: [wayfinder:grilling]
status: closed
assignee: agent:coder
blocked_by: []
---

## Question

[Document queries](017-document-queries.md) gives `find` a `--limit` and `list` paged browsing, and the first build of `at-doc list` added `--offset` with a default page size of 50. How should commands that return lists limit their output, and should every Tool do it the same way?

## Resolution

> Amended by [Filter Expressions](049-filter-expressions.md): `--group` is gone from `at-task list`; a Group heading is shown only if at least one of its entries matches.

Decided by the human while reviewing P2 Task T-0002. Amends [Document queries](017-document-queries.md) (items 1 and 7) and [Managing Groups](024-managing-groups.md) (items 2 and 7). Recorded in VISION.md as a design principle. No new term, no ADR.

1. **Principle (all Tools)**: a command that returns a list returns all its elements unless `--limit <n>` is given. With it, the output holds at most `n` elements.
2. **`--offset <m>`** is accepted only together with `--limit`. It skips the first `m` elements of the full list (default 0): `--limit 10 --offset 10` gives elements 11–20. `--offset` without `--limit` is a usage error (exit 2), and so is a negative value.
3. **No default page size**: `list` and `find` of the doc Tool both return everything without `--limit`. They differ only in that `find` is an Agent Command. `total` still reports the full count.
4. **Grouped lists** count their leaf elements: `at-task list --limit n` gives the first `n` matching Tasks in Planned Order. Their Groups stay as headings, a Group's `total` still counts all its matching Tasks, and a Group with none of its Tasks on the page is left out unless `--group` names it. `at-task group list` counts Groups.
5. Applies now to `at-doc find`/`list`, `at-spec list`, `at-task list` and `at-task group list`. Every later command that returns a list follows it.
