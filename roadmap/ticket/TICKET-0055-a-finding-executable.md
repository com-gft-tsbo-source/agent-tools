---
id: TICKET-01M8EGSPYCZ1QRHAWD0MGK22GX
handle: TICKET-0055
type: ticket
title: A Finding Executable
status: resolved
revision: 3
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-12-31T15:21:34.880100442Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: depends-on
    handle: TICKET-0019
  - id: TICKET-01M8EGSPYCSMXNK9659EFV1JZS
    rel: depends-on
    handle: TICKET-0054
kind: grilling
gist: 'No `at-finding`: merging is `at-doc merge`, and one command alone does not
  justify a Frontend'
resolved: 2026-12-31T15:21:34.875134040Z
---
# A Finding Executable

## Question

Should the `doc` Tool get a Frontend `at-finding` for Findings, as `at-spec` is one for specs and ADRs and `at-review` for Review Reports ([Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md))?

Today an `at-finding` would only repeat `at-doc`'s generic commands for one type, which the criterion of [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md) (item 1) does not count as more expressive. Decide when the first Finding-specific operation is designed, and build it then or at the end of the plan. Candidates for its own vocabulary:

- `create --kind <k>`, with a skeleton from the Finding Kind's item schema ([Structured Findings](TICKET-0019-structured-findings.md));
- commands on `items` (add, set, remove, with the kind's `x-key` checked), so nobody edits YAML lists by hand;
- `merge` of Findings by (kind, key) with `x-merge` and conflict reporting (P7, [Structured Findings](TICKET-0019-structured-findings.md) item 9);
- `kinds`: the Finding Kinds and their item schemas;
- the `severity` of the Quality-check kind (P3, [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md)).

Points to settle then: which of these it owns, whether `at-task finish` keeps linting and approving Findings through `at-doc` (Agents use `at-doc`), and whether the merge is an `at-doc` operation with `at-finding` as its readable form.

## Resolution

Grilled with the human on 2026-12-31 in the Detailing of P8 (T-0171, its Clarifications hold the questions). No `at-finding`. The first Finding-specific operation is the merge, and it is an operation of `at-doc` ([Merging Findings](TICKET-0212-merging-findings.md)), whose result is again a Finding. One command alone does not justify a Frontend by the criterion of [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md) (item 1). `at-task finish` keeps linting and approving Findings through `at-doc`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/055-a-finding-executable.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.615025600Z r1 agent:author — imported
- 2026-12-31T15:21:33.744789686Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-31T15:21:34.875629134Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
