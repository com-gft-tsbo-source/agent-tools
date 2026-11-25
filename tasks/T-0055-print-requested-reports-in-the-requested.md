---
id: T-01M875YS7ES9ES2A2RFQC99EZN
handle: T-0055
type: task
title: Print requested reports in the requested format
status: done
revision: 7
created: 2026-11-24T16:24:22.542140900Z
updated: 2026-11-25T15:37:31.438205900Z
author: agent:meta
refs: []
group: p2b
role: coder
template: work-on-task
review: human
vars:
  kind: creation
  phase: P2b
  project: agent-tools
rework: 0
attempts: 0
blockers: []
order: 37.96875
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md
  - name: detail
    glob: architecture/roadmap/tickets/092-detailing-reports-in-the-requested-format.md
  - name: checking
    glob: architecture/roadmap/tickets/029-checking-documents.md
  - name: cli
    glob: architecture/roadmap/tickets/005-cli-conventions.md
  - name: calls
    glob: architecture/roadmap/tickets/040-in-process-calls-between-tools.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: tools
    glob: tools/CLAUDE.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/operation/Result.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Cli.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/local/LocalCalls.java
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Checks.java
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/adapter/cli/DocModule.java
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/ReadModel.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/adapter/cli/TaskModule.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/adapter/doc/AtDocDocuments.java
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/template/src/main/java/com/gft/tsbo/agenttools/template/adapter/cli/TemplateModule.java
  - path: tools/template/src/main/resources/openapi.yaml
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/adapter/cli/CliTest.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/adapter/local/LocalCallsTest.java
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/DocCliTest.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/TaskCliTest.java
  - path: tools/template/src/test/java/com/gft/tsbo/agenttools/template/TemplateCliTest.java
  - path: tools/CLAUDE.md
---
Build [Errors as JSON, reports in the requested format](architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md) (input `decision`) as [Detailing reports in the requested format](architecture/roadmap/tickets/092-detailing-reports-in-the-requested-format.md) details it (input `detail`; its items are the rules, also where they amend [CLI conventions](architecture/roadmap/tickets/005-cli-conventions.md), [Checking Documents](architecture/roadmap/tickets/029-checking-documents.md), [at-doc handover refinements](architecture/roadmap/tickets/039-at-doc-handover-refinements.md) and [In-process calls between Tools](architecture/roadmap/tickets/040-in-process-calls-between-tools.md)): every `lint` and `validate` prints its report on stdout in the requested format, also when its errors set exit 5; errors and refusals stay problem details, JSON on stderr.

Scope:

- `common`: a third `Result` record, `Report(Object body, ExitCode exit)`, beside `Ok` and `Stopped`, allowing only `REJECTED` for now. `Cli` renders it exactly like `Ok` (`json`, `jsonl`, `text`, `md`, `x-cli-text` where declared) and returns its exit; nothing goes to stderr (092 item 1). A shared helper in `common` turns a report into `Report(body, REJECTED)` when it has errors and into `Ok` otherwise (item 2).
- `common`: `LocalCalls.call` hands its caller the body of a `Report` as it does an `Ok`, without throwing; its Javadoc says that a report's exit does not reach the caller (item 4).
- `doc`: `Checks.report` stops throwing; `lint` and `validate` return the report `{documents, errors, warnings, infos, issues}` in every case, and `DocModule` (`lint`, `validate`, `spec.lint`, `review.lint`) builds the `Result` with the helper. The class Javadoc of `Checks` follows.
- `task`: `ReadModel.lint` stops throwing and returns its list; `TaskModule` builds the `Result` with the helper. The issue rows are built in a fixed order: `severity`, `handle`, `message` (item 3). `AtDocDocuments.lint` drops its catch branch and reads `issues` from the body.
- `template`: the lint in `TemplateModule` returns its list through the helper instead of throwing; rows in the order `severity`, `template`, `message`.
- The report shapes stay as they are (item 3). Refusals stay problems: `submit` and `approve` of `at-doc`, `at-spec` and `at-review` (`Lifecycle.requireClean`) and `at-task finish` (`violations`) do not change (item 5).
- Contracts, descriptions only (item 6): in `tools/doc/src/main/resources/openapi.yaml` the summaries and descriptions of `lint`, `validate`, `spec.lint` and `review.lint` (and the `Issues` response) say that errors exit 5 with the report, and "With errors, the issues come in the problem details" goes; in the task and template contracts `lint`'s 200 is no longer "warnings only". The `submit` and `approve` descriptions stay. No vendor extension, no `422`.

What to build on: `Result` (`common/port/operation`) is a sealed interface with `Ok(Object body, FieldObjects objects)` and `Stopped`; `Cli.run` renders `Ok` in its `Result.Ok` branch and `fail` prints a `ToolException`'s problem to stderr. `LocalCalls.call` accepts only `Result.Ok` and rethrows a callee's problem nested as the extension `problem`. `Checks.report` throws `Problem.rejected(...)` with `errors`, `warnings`, `infos` and `issues` when there are errors; `ReadModel.lint` and `TemplateModule`'s lint throw with `issues` and build their rows with `Map.of`. `DocModule.checked` wraps the checks in `Result.ok`.

Tests, test-first, through CliHarness in a scratch Workspace (item 7):

- `CliTest`: an operation returning `Report(body, REJECTED)` exits 5 with the body on stdout in `json` and `md` and an empty stderr. `LocalCallsTest`: a callee's `Report` reaches the caller as its body without an exception.
- `DocCliTest`: `Lint.errorsExit5WithTheIssuesInTheProblem` becomes `errorsExit5WithTheReport`, asserting the report on stdout and an empty stderr; the other problem-based tests in `Lint` and `Validate` read the report from stdout; new, `--format md` with errors shows the counts table and `## issues`. `ReferencesCliTest.aMissingTaskIsAnError...` reads stdout. The fallback helpers (`lintIssues` in `DocCliTest`, `lint(...)` in `LifecycleCliTest` and `ReviewCliTest`) read only `run.jsonObject()`.
- `TaskCliTest`: `lintReportsAGlobOutputOfAnOpenTask` and `Documents.lintChecksOnlyTheNamedEntries` read stdout; new, `--format md` with errors shows the columns `severity | handle | message`. `aFindingBreakingItsKindIsAFailedRun...` stays green and now covers `finish` reading the report.
- `TemplateCliTest`: the three tests reading `problem().get("issues")` read stdout; new, `--format md` with errors shows `severity | template | message`.

Docs (item 8): `tools/CLAUDE.md` names `Report` in its list of `Result`s, and its example of an exit code as a result (`at-doc lint`'s exit 5 with `problem.issues`) becomes: a requested report comes back as `Result.Report` with its exit; in-process callers receive its body.

## History

- 2026-11-24T16:24:22.509879800Z agent:meta — created
- 2026-11-24T16:24:43.776113100Z agent:meta — moved after T-0054
- 2026-11-24T16:24:46.155645000Z agent:meta — updated inputs
- 2026-11-25T14:08:51.565490700Z r4 agent:meta — updated description, inputs, outputs
- 2026-11-25T15:24:38.275701900Z r5 agent:coder [open → in-progress] — started
- 2026-11-25T15:26:41.448889800Z agent:coder — common: Result.Report and Result.report, Cli renders a report with its exit, LocalCalls hands its body to the caller; CliTest and LocalCallsTest green
- 2026-11-25T15:29:09.235655600Z agent:coder — doc: Checks returns its report, DocModule maps errors to exit 5 for lint, validate, spec.lint, review.lint; tests read the report from stdout
- 2026-11-25T15:32:33.589605700Z agent:coder — task and template: lint returns its issue list in a fixed column order, the module maps errors to exit 5; AtDocDocuments reads at-doc lint's report without a catch; tests green
- 2026-11-25T15:34:51.020563000Z agent:coder — Contracts of doc, task and template describe the report with exit 5; tools/CLAUDE.md names Result.report; mvn verify green; md and text output checked in a scratch Workspace
- 2026-11-25T15:34:54.368889900Z r6 agent:coder [in-progress → in-review] — finished: lint and validate of at-doc, at-spec, at-review, at-task and at-template now print their report on stdout in the requested format also with exit 5 (Result.Report in common, LocalCalls hands its body on, AtDocDocuments reads it without a catch); beyond the outputs, review SampleModule's verify (now a report), the simplified lint helpers in LifecycleCliTest, ReviewCliTest and ReferencesCliTest, and the stale duplicate Javadoc removed from TaskList.lint; waiting for review
- 2026-11-25T15:37:31.438205900Z r7 human:tsbo [in-review → done] — approved in REVIEW-0046
