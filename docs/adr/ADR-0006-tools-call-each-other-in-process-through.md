---
id: ADR-01M7MR02CTYGYD04HCNCK2QAZX
handle: ADR-0006
type: adr
title: Tools call each other in-process through their contract
status: superseded
revision: 2
created: 2026-11-17T00:00:00.000000000Z
updated: 2026-11-24T12:54:03.501602200Z
author: human:Thomas Brunko
refs:
  - id: ADR-01M7MR02CRYDMWBS7G4JAJT3ZY
    rel: depends-on
    handle: ADR-0002
  - id: ADR-01M7MR02CTZT2258X22REBMZYJ
    rel: depends-on
    handle: ADR-0005
superseded:
  by: human:tsbo
  at: 2026-11-24T12:54:03.501602200Z
  revision: 2
  successor: ADR-01M86SNBT4XJ4ANC7AAGX6F0YT
---

# Tools call each other in-process through their contract

A Tool that needs another Tool's data or behaviour calls one of that Tool's operations in the same JVM, through `InvocationContext.call(executable, operationId, parameters, body)`. The call names an executable and one of the operations it exposes ([ADR 0005](ADR-0005-a-tool-may-expose-several-executables-ea.md)). The parameters are checked against the callee's contract like a request of any adapter, the handler runs with a context for the callee, and the caller gets the response body back as a plain JSON tree. A failure keeps the callee's exit code. No Tool imports another Tool's code; the calling Tool maps the tree into the records of its own port, so its use cases stay typed.

We chose this because the OpenAPI contract is already the one interface of every Tool ([ADR 0002](ADR-0002-tool-clis-are-derived-at-runtime-from-th.md)): the CLI is derived from it, and the HTTP API and MCP adapters will be. A call between Tools that goes through the same `port.operation` path keeps each Tool replaceable behind its contract and checks every request the same way, without the cost of starting a JVM per call.

## Considered Options

- **A child process per call** (the running JVM starts `Launcher <executable>`): fully isolated and through the contract, but every call costs a JVM start (about 0.7 s), and the environment, JVM arguments and exit codes of the child need rules of their own.
- **Direct use of the other Tool's code** (a compile dependency, e.g. `task` on `doc`): typed and fast, but the boundary becomes the callee's internals, and the Tools need a dependency order and published API packages.
- **A typed port in `common` per need** (implemented by the owning Tool, found with the `ServiceLoader`, like `TaskPrompts`): typed and fast without a compile dependency, but a second interface next to the contract, which can drift from it and is not what HTTP and MCP see.

## Consequences

- Checking a request against the contract (types, enums, defaults, required parameters, the body) is adapter-neutral in `common.domain.contract`; the CLI, the in-process call and later HTTP and MCP use the same check.
- The callee gets the caller's Workspace, environment, files, clock and `--config`, its own configuration and logger; its log lines go to the caller's log.
- Only operations that return one response can be called. A call into an executable already in the current chain of calls is refused.
- A remote Tool, if ever needed, is another implementation of `call`, not a change to the callers.
- `TaskPrompts` predates this ADR and stays until a Task replaces it with a call.
