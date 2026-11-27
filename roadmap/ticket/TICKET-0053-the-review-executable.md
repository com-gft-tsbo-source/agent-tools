---
id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
handle: TICKET-0053
type: ticket
title: The review Executable
status: resolved
revision: 1
created: 2026-11-27T12:48:31.692735100Z
updated: 2026-11-27T12:48:31.692735100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPY7DDFZ27ATSZQRN9QW
    rel: depends-on
    handle: TICKET-0030
  - id: TICKET-01M8EGSPY9QF98G6EVNN0PNS07
    rel: depends-on
    handle: TICKET-0040
  - id: TICKET-01M8EGSPYB80XZ3Q00V1P4MNA8
    rel: depends-on
    handle: TICKET-0042
  - id: TICKET-01M8EGSPYCDXZEZ4DV1XFG14KA
    rel: depends-on
    handle: TICKET-0046
  - id: TICKET-01M8EGSPYCF1KSTWN9BE9F96DS
    rel: depends-on
    handle: TICKET-0048
  - id: TICKET-01M8EGSPYCA78SWKQ8HQY8DPT5
    rel: depends-on
    handle: TICKET-0049
  - id: TICKET-01M8EGSPYCATPG8AR32SW15YWV
    rel: depends-on
    handle: TICKET-0050
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: amends
    handle: TICKET-0023
  - id: TICKET-01M8EGSPY7DDFZ27ATSZQRN9QW
    rel: amends
    handle: TICKET-0030
  - id: TICKET-01M8EGSPYB80XZ3Q00V1P4MNA8
    rel: amends
    handle: TICKET-0042
kind: grilling
gist: '`at-review`, a third Executable of the `doc` Tool, writes `review-report` (`at-doc`
  refuses it): Agent Commands `create --task --verdict` (only for a Task `in-review`,
  one open report per Task), `revise`, `submit` (submits the report, then calls `at-task
  review submit` in-process; on `review`/`approved` only the call), `lint`, `show`,
  `reanchor`; human `list`, `approve`, `rework`, `supersede`; lint requires exactly
  one `reviews` ref to a Task; severity checks wait for P3 (T-0025). Resolves [A review
  Executable](../ticket/TICKET-0046-a-review-executable.md).'
resolved: 2026-11-27T12:48:31.612000100Z
---
# The review Executable

## Question

[A review Executable](TICKET-0046-a-review-executable.md) asks whether the `doc` Tool gets a third Executable `at-review` for the reviewer's task, and [Query, output and graph enhancements in P2](TICKET-0048-query-output-and-graph-enhancements-in-p.md) moves that decision to the detailing of T-0025. To settle: whether it pays off, which types it owns, whether its `submit` calls `at-task review submit` in-process ([ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)), its commands, and the checks it enforces.

Facts found while detailing: a reviewer today uses `at-doc create --type review-report --ref reviews=T-… --field verdict=…`, `at-doc submit` (or, as a human, `at-doc approve`), then `at-task review submit <task> --report <R>`. Nothing but `review submit` checks that a Review Report has a `reviews` ref. No Finding Kind has a severity yet. `task` has `doc` as a test dependency, so a test-scope dependency of `doc` on `task` would be a Maven reactor cycle.

## Resolution

> Amended by [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md): `create` stamps the Task's revision on the `reviews` ref (item 4); `submit` checks that pin before it moves the report out of `draft` and passes the report's revision to `at-task review submit` (item 5).

> Amended by [Fixing the P2 doc drift](TICKET-0072-fixing-the-p2-doc-drift.md): in item 3, `show` takes no `--filter`, as [Filter Expressions](TICKET-0049-filter-expressions.md) item 7 decides for every `show` and the contract does; only `list` takes it.

> Amended by [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md): `at-review` is a Frontend without Agent Commands and `at-doc` writes Review Reports too (items 2 and 3); "one open Review Report per Task" is also a lint error; the draft hint of `at-task review submit` names `at-doc submit` again (item 8).

Grilled with the human while detailing T-0025. Resolves [A review Executable](TICKET-0046-a-review-executable.md). Amends [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md) (items 2 and 3: three Executables, `review-report` moves to `at-review`), [Submitting a Review Report](TICKET-0030-submitting-a-review-report.md) and [Refusing an unsubmitted Review Report](TICKET-0042-refusing-an-unsubmitted-review-report.md) (the hint of the draft refusal). No new term in `CONTEXT.md`, no ADR: [ADR 0005](../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md) and [ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md) cover the mechanism.

1. **Built**: `at-review` is the third Executable of the `doc` Tool (tag `at-review` in its one contract), because its `submit` does the reviewer's whole job in one command (item 4). Reading stays store-wide in `at-doc`.
2. **Types**: `at-review` writes `review-report` only. `at-doc` no longer writes it and refuses it (exit 2, naming `at-review`), like the split between `at-doc` and `at-spec`. `finding` stays with `at-doc`: Findings come from every Run and from analysts, not only from reviewers.
3. **Commands**: Agent Commands `create`, `revise`, `submit`, `lint`, `show`, `reanchor`; human commands `list`, `approve`, `rework`, `supersede`. No `import` (Review Reports only come from reviews; the existing ones are already in the store), no `find`, `graph`, `validate`, `schema`, `reindex`. `show` is an Agent Command, unlike `at-spec show`, so the reviewer reads its report without changing Executable. `list` and `show` take `--filter` ([Filter Expressions](TICKET-0049-filter-expressions.md)) and are `x-cli-objects` ([Output fields and Print Templates](TICKET-0050-output-fields-and-print-templates.md)).
4. **`create --task <T> --verdict <approved|changes-requested> [--title] [--ref …]`**: no `--type`; writes the `reviews` ref to T itself; the title defaults to `Review of <T>`; the verdict is required (the schema requires it) and is changed later by editing the file and `revise`. Refused (exit 5) unless T is `in-review`, checked through `at-task show` in-process; refused (exit 4) when T already has a Review Report in `draft` or `review`, naming it. Reports of earlier review rounds (`approved`, `superseded`) do not count.
5. **`submit <R> --revision n`**: takes T from R's `reviews` ref and first checks through `at-task show` that T is `in-review` (exit 5 otherwise, nothing written). Then by R's status:
   - `draft`: submits R (draft → review, refused on lint errors as before), then calls `at-task review submit <T> --report <R>` in-process.
   - `review` or `approved`: only the call. This is the human path (`create`, `approve`, `submit`) and the retry after a failed call.
   - `superseded`: refused (exit 5), naming the successor to submit.

   The two writes are not atomic and nothing is rolled back; a failed call leaves R in `review`, and running `submit` again links it. A failure of the call keeps the callee's exit code ([In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md), item 5). `approve` never calls `at-task`.
6. **Lint**: a Review Report has exactly one `reviews` ref, and it points to a Task; anything else is a lint error in the store-wide `lint` (`at-doc lint` and `at-review lint`).
7. **Deferred**: a verdict consistent with the severities of the report's Findings waits for P3, when the Quality-check Finding Kind brings a `severity`.
8. **`at-task review submit`** stays an Agent Command and unchanged, as the target of the call and for linking by hand. Only its draft refusal now names `at-review submit <R> --revision n` instead of `at-doc submit`.
9. **Tests**: `doc`'s own tests cover `at-review` except the real call, with a stubbed `at-task` callee passed to `LocalCalls`. The end-to-end tests of the crossing (`create` and `submit` against a real `at-task`) live in `tools/task`'s tests, which already have `doc` on the test classpath; a module for cross-Tool tests can come later if more crossings appear.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/053-the-review-executable.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.612000100Z r1 agent:author — imported
