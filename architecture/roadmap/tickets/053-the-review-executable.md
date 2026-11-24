---
id: 053
title: The review Executable
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [23, 30, 40, 42, 46, 48, 49, 50]
---

## Question

[A review Executable](046-a-review-executable.md) asks whether the `doc` Tool gets a third Executable `at-review` for the reviewer's task, and [Query, output and graph enhancements in P2](048-query-output-and-graph-enhancements.md) moves that decision to the detailing of T-0025. To settle: whether it pays off, which types it owns, whether its `submit` calls `at-task review submit` in-process ([ADR 0006](../../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)), its commands, and the checks it enforces.

Facts found while detailing: a reviewer today uses `at-doc create --type review-report --ref reviews=T-… --field verdict=…`, `at-doc submit` (or, as a human, `at-doc approve`), then `at-task review submit <task> --report <R>`. Nothing but `review submit` checks that a Review Report has a `reviews` ref. No Finding Kind has a severity yet. `task` has `doc` as a test dependency, so a test-scope dependency of `doc` on `task` would be a Maven reactor cycle.

## Resolution

> Amended by [Pinning what a ref was read at](083-pinning-what-a-ref-was-read-at.md): `create` stamps the Task's revision on the `reviews` ref (item 4); `submit` checks that pin before it moves the report out of `draft` and passes the report's revision to `at-task review submit` (item 5).

> Amended by [Fixing the P2 doc drift](072-fixing-the-p2-doc-drift.md): in item 3, `show` takes no `--filter`, as [Filter Expressions](049-filter-expressions.md) item 7 decides for every `show` and the contract does; only `list` takes it.

> Amended by [Expressive Executables for humans](054-expressive-executables-for-humans.md): `at-review` is a Frontend without Agent Commands and `at-doc` writes Review Reports too (items 2 and 3); "one open Review Report per Task" is also a lint error; the draft hint of `at-task review submit` names `at-doc submit` again (item 8).

Grilled with the human while detailing T-0025. Resolves [A review Executable](046-a-review-executable.md). Amends [Spec/ADR tool and document store](023-spec-adr-tool-and-document-store.md) (items 2 and 3: three Executables, `review-report` moves to `at-review`), [Submitting a Review Report](030-submitting-a-review-report.md) and [Refusing an unsubmitted Review Report](042-refusing-an-unsubmitted-review-report.md) (the hint of the draft refusal). No new term in `CONTEXT.md`, no ADR: [ADR 0005](../../../docs/adr/ADR-0005-a-tool-may-expose-several-executables-ea.md) and [ADR 0006](../../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md) cover the mechanism.

1. **Built**: `at-review` is the third Executable of the `doc` Tool (tag `at-review` in its one contract), because its `submit` does the reviewer's whole job in one command (item 4). Reading stays store-wide in `at-doc`.
2. **Types**: `at-review` writes `review-report` only. `at-doc` no longer writes it and refuses it (exit 2, naming `at-review`), like the split between `at-doc` and `at-spec`. `finding` stays with `at-doc`: Findings come from every Run and from analysts, not only from reviewers.
3. **Commands**: Agent Commands `create`, `revise`, `submit`, `lint`, `show`, `reanchor`; human commands `list`, `approve`, `rework`, `supersede`. No `import` (Review Reports only come from reviews; the existing ones are already in the store), no `find`, `graph`, `validate`, `schema`, `reindex`. `show` is an Agent Command, unlike `at-spec show`, so the reviewer reads its report without changing Executable. `list` and `show` take `--filter` ([Filter Expressions](049-filter-expressions.md)) and are `x-cli-objects` ([Output fields and Print Templates](050-output-fields-and-print-templates.md)).
4. **`create --task <T> --verdict <approved|changes-requested> [--title] [--ref …]`**: no `--type`; writes the `reviews` ref to T itself; the title defaults to `Review of <T>`; the verdict is required (the schema requires it) and is changed later by editing the file and `revise`. Refused (exit 5) unless T is `in-review`, checked through `at-task show` in-process; refused (exit 4) when T already has a Review Report in `draft` or `review`, naming it. Reports of earlier review rounds (`approved`, `superseded`) do not count.
5. **`submit <R> --revision n`**: takes T from R's `reviews` ref and first checks through `at-task show` that T is `in-review` (exit 5 otherwise, nothing written). Then by R's status:
   - `draft`: submits R (draft → review, refused on lint errors as before), then calls `at-task review submit <T> --report <R>` in-process.
   - `review` or `approved`: only the call. This is the human path (`create`, `approve`, `submit`) and the retry after a failed call.
   - `superseded`: refused (exit 5), naming the successor to submit.

   The two writes are not atomic and nothing is rolled back; a failed call leaves R in `review`, and running `submit` again links it. A failure of the call keeps the callee's exit code ([In-process calls between Tools](040-in-process-calls-between-tools.md), item 5). `approve` never calls `at-task`.
6. **Lint**: a Review Report has exactly one `reviews` ref, and it points to a Task; anything else is a lint error in the store-wide `lint` (`at-doc lint` and `at-review lint`).
7. **Deferred**: a verdict consistent with the severities of the report's Findings waits for P3, when the Quality-check Finding Kind brings a `severity`.
8. **`at-task review submit`** stays an Agent Command and unchanged, as the target of the call and for linking by hand. Only its draft refusal now names `at-review submit <R> --revision n` instead of `at-doc submit`.
9. **Tests**: `doc`'s own tests cover `at-review` except the real call, with a stubbed `at-task` callee passed to `LocalCalls`. The end-to-end tests of the crossing (`create` and `submit` against a real `at-task`) live in `tools/task`'s tests, which already have `doc` on the test classpath; a module for cross-Tool tests can come later if more crossings appear.
