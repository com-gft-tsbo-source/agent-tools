---
id: TICKET-01M8EGSPYGR6NG1Q7G2J5FK5XP
handle: TICKET-0092
type: ticket
title: Detailing reports in the requested format
status: resolved
revision: 2
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-12-03T13:20:52.259905300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGRS2ZVCDREM4AHPBP
    rel: depends-on
    handle: TICKET-0087
  - id: TICKET-01M8EGSPY92CXVXM25RH1WJZ7X
    rel: details
    handle: TICKET-0039
  - id: TICKET-01M8EGSPY9QF98G6EVNN0PNS07
    rel: details
    handle: TICKET-0040
kind: detail
gist: 'T-0055: `Result.Report(body, exit)` in `common`, chosen by the adapter from
  the errors; the shapes stay, the task and template issue rows in a fixed order;
  `LocalCalls` hands the body on; refusals stay problems; the contracts change in
  their descriptions only.'
resolved: 2026-11-27T12:48:31.622344600Z
tasks:
  - T-0055
---
# Detailing reports in the requested format

## Question

Detailing T-0055, which builds [Errors as JSON, reports in the requested format](TICKET-0087-errors-as-json-reports-in-the-requested.md): `lint` and `validate` print their issues as the response in the requested format, also with exit 5. Today `common`'s `Result` knows only `Ok` (always exit 0) and `Stopped` (exits 10–14); `Checks.report` in `doc`, `ReadModel.lint` in `task` and `TemplateModule` throw a `ToolException` with the issues in the problem when there are errors; `Cli.fail` prints that problem as JSON on stderr; `AtDocDocuments.lint` catches the exception and reads the nested `problem.issues` that `LocalCalls` passes on. The three reports differ: `at-doc` returns `{documents, errors, warnings, infos, issues}` with `document` as the issue key, `at-task` and `at-template` a bare list keyed by `handle` and `template`, built with `Map.of` in no fixed order. Open: the result type, who decides the exit, the shapes, stderr, in-process calls, refusals, the contracts, the tests and the outputs.

## Resolution

Grilled with the human on 2026-11-25. Details 087 item 3; amends [at-doc handover refinements](TICKET-0039-refinements-to-handing-document-reads-to.md) (item 6) and [In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md) (item 7): `at-doc lint` with errors reaches `AtDocDocuments` as its report, no longer as exit 5 with a nested problem. No new term, no ADR.

1. **`Result.Report(Object body, ExitCode exit)`** in `common` beside `Ok` and `Stopped`, allowing only `REJECTED` for now. `Cli` renders it like `Ok` in the requested format (`json`, `jsonl`, `text`, `md`) and returns its exit; stderr stays empty. `Ok` keeps meaning exit 0. A body on `ToolException` or an `exit` on `Ok` were rejected.
2. **The adapter decides exit 5**: `Checks` (`lint`, `validate`), `ReadModel.lint` and the template lint stop throwing and return their report, as they do today without errors. A shared helper in `common` turns the report into `Report(body, REJECTED)` when it has errors and into `Ok` otherwise; `DocModule`, `TaskModule` and `TemplateModule` use it. Exit codes stay with the dispatcher side.
3. **The shapes stay**: `at-doc` keeps its object with counts, `at-task` and `at-template` their bare list and issue keys; unifying them would be a contract change 087 did not decide. Only the issue rows of `at-task` and `at-template` are built in a fixed order (`severity`, `handle` or `template`, `message`), so the `--format md` table is stable. The problem's `detail` (e.g. "9 errors and 1 warning …", "T-… have errors.") goes; the exit tells the outcome.
4. **In-process calls**: `LocalCalls.call` hands its caller the body of a `Report` as it does an `Ok`, without throwing; its Javadoc says a report's exit does not reach the caller. `AtDocDocuments.lint` drops its catch branch and reads `issues` from the body; it already judges them by severity.
5. **Refusals stay problems**: `submit` and `approve` of `at-doc`, `at-spec` and `at-review` (`Lifecycle.requireClean`, `issues` as messages) and `at-task finish` (`violations`) are unchanged (087 item 1).
6. **The contracts change in their descriptions only**: the summaries and descriptions of `lint`, `validate`, `spec.lint` and `review.lint` in `doc`, and of `lint` in `task` and `template`, say that errors exit 5 with the report; "With errors, the issues come in the problem details" and "warnings only" go. The `submit` and `approve` descriptions stay. No vendor extension, no `422` response: the exit comes from the `Result`.
7. **Tests**, through CliHarness in a scratch Workspace:
   - `common`: `CliTest`, an operation returning `Report(body, REJECTED)` exits 5 with the body on stdout in `json` and `md` and an empty stderr; `LocalCallsTest`, a callee's `Report` reaches the caller as its body without an exception.
   - `doc`: `DocCliTest.Lint.errorsExit5WithTheIssuesInTheProblem` becomes `…WithTheReport`; the other problem-based tests in `Lint` and `Validate` and `ReferencesCliTest.aMissingTaskIsAnError…` read the report from stdout; new, `--format md` with errors shows the counts table and `## issues`. The fallback helpers (`lintIssues` in `DocCliTest`, `lint(...)` in `LifecycleCliTest` and `ReviewCliTest`) read only `run.jsonObject()`.
   - `task`: `lintReportsAGlobOutputOfAnOpenTask` and `Documents.lintChecksOnlyTheNamedEntries` read stdout; new, `--format md` with errors shows the columns `severity | handle | message`. `aFindingBreakingItsKindIsAFailedRun…` stays and now covers `finish` reading the report.
   - `template`: the three tests reading `problem().get("issues")` read stdout; new, `--format md` with errors shows `severity | template | message`.
8. **Docs**: `tools/CLAUDE.md` names `Report` in its `Result` list, and the example of an exit code as a result ("`at-doc lint`'s exit 5 with `problem.issues`") becomes: a requested report comes back as `Result.Report` with its exit; in-process callers receive its body. The OpenAPI descriptions as in item 6.
9. **Outputs** of T-0055, by `path`: `Result.java`, `Cli.java`, `LocalCalls.java` (common); `Checks.java`, `DocModule.java`, `doc/.../openapi.yaml`; `ReadModel.java`, `TaskModule.java`, `AtDocDocuments.java`, `task/.../openapi.yaml`; `TemplateModule.java`, `template/.../openapi.yaml`; the tests `CliTest`, `LocalCallsTest`, `DocCliTest`, `TaskCliTest`, `TemplateCliTest`; `tools/CLAUDE.md`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/092-detailing-reports-in-the-requested-format.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
- 2026-12-03T13:20:52.259905300Z r2 agent:meta ticket update content {kind, ref, tasks} — updated
