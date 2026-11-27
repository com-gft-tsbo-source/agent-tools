---
id: TICKET-01M8EGSPY9QF98G6EVNN0PNS07
handle: TICKET-0040
type: ticket
title: In-process calls between Tools
status: resolved
revision: 1
created: 2026-11-27T12:48:31.691721800Z
updated: 2026-11-27T12:48:31.691721800Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9V490FY6H9QRJN2NN
    rel: depends-on
    handle: TICKET-0035
  - id: TICKET-01M8EGSPY9DJ5T1HBEJ1P72W3C
    rel: depends-on
    handle: TICKET-0038
  - id: TICKET-01M8EGSPY92CXVXM25RH1WJZ7X
    rel: depends-on
    handle: TICKET-0039
  - id: TICKET-01M8EGSPY9V490FY6H9QRJN2NN
    rel: amends
    handle: TICKET-0035
  - id: TICKET-01M8EGSPY9DJ5T1HBEJ1P72W3C
    rel: amends
    handle: TICKET-0038
kind: grilling
gist: a Tool calls another by executable and operationId through `InvocationContext.call`,
  checked against the callee's contract, in the same JVM, and gets the response as
  a JSON tree; failures keep their exit code; no Tool uses another's code ([ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)).
resolved: 2026-11-27T12:48:31.609978200Z
---
# In-process calls between Tools

## Question

T-0006 runs `at-doc` as a child process, as [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md) (item 3) decided. Every call starts a JVM (about 0.7 s), so nearly every `at-task` command that prints a Task, and the test suite, became markedly slower. Can `at-task` use `at-doc` without a new process, keep the OpenAPI contract as the only interface (for the HTTP API and MCP later), and still give its use cases typed results? And how, for every Tool?

## Resolution

> Amended by [Detailing reports in the requested format](TICKET-0092-detailing-reports-in-the-requested-forma.md): a requested report (`lint`, `validate`) comes back as `Result.Report` with its exit, and `LocalCalls` hands its body to the caller without throwing; `AtDocDocuments` reads the issues of `lint` from that body (item 7).

Proposed by the agent, decided by the human before T-0006 was committed. The general rule is [ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md). Amends [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md) (items 2, 3 and 6) and [Gaps in handing Document reads to at-doc](TICKET-0038-gaps-in-handing-document-reads-to-at-doc.md) (items 5, 6 and 7). No new term.

1. **The call**: `InvocationContext.call(executable, operationId, parameters, body)` returns the response body as a plain tree (`Map`, `List`, `String`, `Long`, `Double`, `Boolean`, `null`), obtained by a round trip through the `JsonCodec`. The executable must expose the operation. `parameters` is keyed by the contract's parameter names, with typed values (`List` for arrays, `Long` for integers).
2. **Checking the request**: a new adapter-neutral check in `common.domain.contract` rejects unknown parameters, checks each parameter's type and enum with `SchemaValidation`, fills in defaults, checks required parameters and the body, and builds the `OperationRequest`. The CLI's `OperationArguments` turns tokens into typed values and then uses the same check. A violation is exit 2 in the callee.
3. **Finding the callee**: the CLI's context implements `call` through `common.adapter.local.LocalCalls`, which finds the Tool modules with the `ServiceLoader` (its tests pass modules in) and loads and checks each callee's contract once per invocation. A contract with violations is exit 1.
4. **The callee's context**: the caller's Workspace, environment, files, clock and `configFile()`; its own configuration (`LoadConfig` with its name and defaults, the caller's `--config`, no flag layer); its own logger, writing through the caller's log handlers into the caller's log file. `emit` is refused.
5. **Failures**: a `ToolException` of the callee keeps its exit code; its detail is prefixed with the call (`at-doc approve FINDING-0002: …`) and the callee's problem is kept under `problem`. Any other exception is exit 1.
6. **Guards**: a call into an executable already in the current chain of calls is refused (exit 1, naming the chain). Streaming operations cannot be called, and a handler returning `Result.Stopped` is exit 1.
7. **at-task**: `AtDocDocuments` calls `at-doc` through `context.call` and maps the trees into the records of the port `Documents`; for `lint` it reads exit 5 with the nested problem's `issues` as a result. The port, its use cases and every other decision of the amended tickets stay.
8. **Removed**: the child-process mechanism (`Executables`, `JavaExecutables`, `CallExecutable`) and its rules on environment, JVM arguments and exit codes. `tools/CLAUDE.md` describes the call.
9. **T-0006**: reopened by a human Review Report (changes requested) and extended, so the child process never reaches `main`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/040-in-process-calls-between-tools.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.609978200Z r1 agent:author — imported
