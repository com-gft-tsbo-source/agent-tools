---
id: T-01M7MWR38D51HJ8HJSTTEJ3Q77
handle: T-0025
type: task
title: Build at-review
status: done
revision: 5
created: 2026-11-17T13:57:06.464811000Z
updated: 2026-11-19T08:42:00.792501500Z
author: agent:meta
refs:
  - id: T-01M7MWQPEEKFPXQWQF9ABTQ3SR
    rel: depends-on
  - id: T-01M7MWR0BWYXGEFSW6KXAKXCJA
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
rework: 0
attempts: 0
blockers: []
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/053-the-review-executable.md
  - name: question
    glob: architecture/roadmap/tickets/046-a-review-executable.md
  - name: store
    glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
  - name: submitting
    glob: architecture/roadmap/tickets/030-submitting-a-review-report.md
  - name: refusing
    glob: architecture/roadmap/tickets/042-refusing-an-unsubmitted-review-report.md
  - name: calls
    glob: architecture/roadmap/tickets/040-in-process-calls-between-tools.md
  - name: filters
    glob: architecture/roadmap/tickets/049-filter-expressions.md
  - name: output-fields
    glob: architecture/roadmap/tickets/050-output-fields-and-print-templates.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
  - name: doc-contract
    glob: tools/doc/src/main/resources/openapi.yaml
  - name: doc-module
    glob: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/adapter/cli/DocModule.java
  - name: scope
    glob: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/domain/Scope.java
  - name: task-contract
    glob: tools/task/src/main/resources/openapi.yaml
  - name: transitions
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - name: at-doc-calls
    glob: tools/task/src/main/java/com/gft/tsbo/agenttools/task/adapter/doc/AtDocDocuments.java
  - name: review-report-type
    glob: types/review-report.schema.json
  - name: adr-executables
    id: ADR-0005
    min-status: approved
  - name: adr-calls
    id: ADR-0006
    min-status: approved
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/domain/Scope.java
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Reviews.java
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/ReviewCliTest.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/ReviewExecutableCliTest.java
  - path: tools/CLAUDE.md
---
Build `at-review`, the third Executable of the `doc` Tool, for the reviewer's task: it writes Review Reports, and its `submit` links the report to the reviewed Task through `at-task review submit` in-process. Every rule is in 'The review Executable' (input decision); where an older ticket differs, it wins. Read it first, together with 'A review Executable' (input question), phase-2 deliverables 1 and 10 (input phase) and the "One Tool calling another" and "Adding a Tool" sections of tools/CLAUDE.md (input tools-guide). `at-spec` is the pattern for an Executable of the `doc` Tool (tag, `spec.` operations, `Scope`); `at-task`'s port `Documents` (`AtDocDocuments`, input at-doc-calls) is the pattern for an in-process call.

## Scope

1. **Contract** (decision items 1 and 3, input doc-contract): a tag `at-review` with operations prefixed `review.` on their own paths, as `at-spec` has `/specs/...`. Agent Commands (`x-agent: true`): `create`, `revise`, `submit`, `lint`, `show`, `reanchor`; human commands: `list`, `approve`, `rework`, `supersede`. No `import`, `find`, `graph`, `validate`, `schema`, `reindex`. `list` and `show` take `--filter` (a new `x-cli-values` name served by `DocModule.values()`, like `spec-filter`) and the paging parameters, and are `x-cli-objects`, as `at-spec list`/`show` are. Each description says what the command does across Tools.
2. **Type ownership** (decision item 2, input scope): `Scope` gets an `at-review` scope that reads and writes `review-report` only; `review-report` is owned by `at-review`, so `at-doc create`, `revise`, the lifecycle commands and `import` refuse it (exit 2, naming `at-review` and the command), and `at-review` refuses every other type. The descriptions in at-doc's contract that list its types lose `review-report`. `at-doc` still reads and lints Review Reports store-wide.
3. **`create --task <T> --verdict <approved|changes-requested> [--title] [--ref ...]`** (decision item 4): no `--type`; writes the `reviews` ref to T (as given) and the `verdict` field; the title defaults to `Review of <T>`. Before writing, it calls `at-task show <T>` in-process: T not found keeps the callee's exit code; T not `in-review` is exit 5; T with a Review Report in `draft` or `review` that has a `reviews` ref to it is exit 4, naming that report. Returns the `path` like any `create`.
4. **`submit <R> --revision n`** (decision item 5): R must be a `review-report` (exit 2 otherwise, as for any foreign type). T comes from R's `reviews` ref; it calls `at-task show <T>` first and refuses (exit 5, nothing written) unless T is `in-review`. Then by R's status: `draft` submits R as `submit` does today (refused on lint errors) and then calls `at-task review submit <T> --report <R>`; `review` or `approved` only makes the call; `superseded` is exit 5 naming the successor to submit. A failure of the call keeps its exit code and leaves R as it is. The response carries the submitted Document and the Task as `at-task review submit` returned it. `approve` never calls `at-task`.
5. **Lint** (decision item 6): a Review Report with no `reviews` ref, more than one, or one whose target is not a Task Handle or ID (checked by form, as lint checks refs to Tasks today) is a lint error, in the store-wide lint that `at-doc lint` and `at-review lint` both run. The 20 existing reports in the repo's own `docs/review-report/` must pass it.
6. **`at-task review submit`** (decision item 8, inputs transitions and task-contract): unchanged apart from the hint of the draft refusal, which becomes `at-review submit <R> --revision n`, and the description of `review.submit`, which names `at-review submit`.
7. **Docs**: tools/CLAUDE.md names `at-review` among the `doc` Tool's Executables and, under "One Tool calling another", says where the tests of a crossing live (decision item 9). architecture/README.md and VISION.md already list `at-review`; check that the README row matches what you built.

## Tests

Test-first. In the doc Tool, end to end through CliHarness in a scratch Workspace (new `ReviewCliTest`), with a stub `at-task` module passed to the calls in place of the real one: `create` with and without `--title`, the `reviews` ref and `verdict` written; `create` refused for a Task not `in-review` (exit 5), for a Task with an open report (exit 4, named), for an unknown Task (the callee's exit code); a second `create` allowed once the first report is `approved` or `superseded`; no `--type` in `create --help`; `submit` on a `draft` (submits, then calls `review.submit` with T and R), on `review` and `approved` (only the call), on `superseded` (exit 5, successor named), for a Task not `in-review` (exit 5, R still a draft), with a failing call (its exit code kept, R in `review`, a second `submit` succeeds); `approve` makes no call; `at-doc create --type review-report` and `at-doc submit` of a Review Report refused (exit 2 naming `at-review`); `at-review create`/`show` of another type refused; `list` and `show` with `--filter` and `--format fields:`/`print:`; the lint rule in `at-doc lint` and `at-review lint` (no `reviews` ref, two, a target that is not a Task). Existing `LifecycleCliTest`/`DocCliTest` cases that write Review Reports through `at-doc` move to `at-review` or to another `at-doc` type. In the task Tool (new `ReviewExecutableCliTest`; `doc` is on its test classpath): `at-review create` and `submit` against a real `at-task` for both verdicts, `review: human` with a `human:` author, and the new draft hint of `at-task review submit`. Check the `--format md` output of every new command by eye, and run `at-doc lint` on the repo's own docs.

## History

- 2026-11-17T13:57:06.443774000Z agent:meta — created
- 2026-11-18T16:11:03.361287400Z agent:meta — updated description, inputs, outputs
- 2026-11-19T08:19:16.674715900Z agent:coder [open → in-progress] — started
- 2026-11-19T08:20:32.386761300Z agent:coder — Read ticket 053 and the doc Tool; plan: Scope.REVIEW, port Tasks (at-task show, review.submit) with adapter AtTaskTasks, use case Reviews, review.* operations, lint rule in Checks, stub at-task module in doc tests via test ServiceLoader file.
- 2026-11-19T08:27:40.762483300Z agent:coder — at-review in the doc Tool: Scope.REVIEW, port Tasks + AtTaskTasks, use case Reviews (create, submit), review.* contract, reviews lint rule in Checks; ReviewCliTest with FakeTaskModule; at-doc tests moved off review-report; doc tests green.
- 2026-11-19T08:33:59.035278600Z agent:coder — task side: draft hint and review.submit description name at-review submit; TaskCliTest review cases write their reports as files; ReviewExecutableCliTest runs at-review against the real at-task (both verdicts, human review, human path, hint, unknown Task); tools/CLAUDE.md; at-doc lint on the repo: 26 Documents, 0 issues; mvn verify green.
- 2026-11-19T08:34:03.079811600Z agent:coder [in-progress → in-review] — finished: at-review is the doc Tool's third Executable: it writes review-report only (at-doc and at-spec refuse it), create binds a draft to a Task in review (one open report per Task), submit submits and links it through at-task review submit in-process, and lint requires one reviews ref to a Task; reviewer: FakeTaskModule in doc's test ServiceLoader file stands in for at-task (the real crossing is tested in task's ReviewExecutableCliTest), review.submit is registered by lifecycle() and then replaced in DocModule, TaskCliTest's ReviewSubmit cases now write reports as files, and the branch p2/review sits on p2/plan-review (PR 50 not yet merged).; waiting for review
- 2026-11-19T08:42:00.792501500Z human:tsbo [in-review → done] — approved in REVIEW-0021
