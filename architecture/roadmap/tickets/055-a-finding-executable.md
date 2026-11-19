---
id: 055
title: A Finding Executable
labels: [wayfinder:grilling]
status: open
assignee: Thomas Brunko
blocked_by: [19, 54]
---

## Question

Should the `doc` Tool get a Frontend `at-finding` for Findings, as `at-spec` is one for specs and ADRs and `at-review` for Review Reports ([Expressive Executables for humans](054-expressive-executables-for-humans.md))?

Today an `at-finding` would only repeat `at-doc`'s generic commands for one type, which the criterion of [Expressive Executables for humans](054-expressive-executables-for-humans.md) (item 1) does not count as more expressive. Decide when the first Finding-specific operation is designed, and build it then or at the end of the plan. Candidates for its own vocabulary:

- `create --kind <k>`, with a skeleton from the Finding Kind's item schema ([Structured Findings](019-structured-findings.md));
- commands on `items` (add, set, remove, with the kind's `x-key` checked), so nobody edits YAML lists by hand;
- `merge` of Findings by (kind, key) with `x-merge` and conflict reporting (P7, [Structured Findings](019-structured-findings.md) item 9);
- `kinds`: the Finding Kinds and their item schemas;
- the `severity` of the Quality-check kind (P3, [Preflight and Quality check](033-preflight-and-quality-check.md)).

Points to settle then: which of these it owns, whether `at-task finish` keeps linting and approving Findings through `at-doc` (Agents use `at-doc`), and whether the merge is an `at-doc` operation with `at-finding` as its readable form.
