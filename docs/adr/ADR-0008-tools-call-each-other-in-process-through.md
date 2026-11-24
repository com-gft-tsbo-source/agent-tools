---
id: ADR-01M86SNBT4XJ4ANC7AAGX6F0YT
handle: ADR-0008
type: adr
title: Tools call each other in-process through their contract
status: approved
revision: 4
created: 2026-11-24T12:49:30.964041300Z
updated: 2026-11-24T12:54:03.417674500Z
author: human:tsbo
refs:
  - id: ADR-01M7MR02CRYDMWBS7G4JAJT3ZY
    rel: depends-on
    handle: ADR-0002
  - id: ADR-01M7MR02CTZT2258X22REBMZYJ
    rel: depends-on
    handle: ADR-0005
  - id: ADR-01M7MR02CTYGYD04HCNCK2QAZX
    rel: supersedes
    handle: ADR-0006
  - id: T-01M841PEEBKY3TWK0J8TB8SQZK
    rel: derives-from
    handle: T-0037
submitted:
  by: agent:coder
  at: 2026-11-24T12:51:07.383869200Z
  revision: 3
approved:
  by: human:tsbo
  at: 2026-11-24T12:54:03.417674500Z
  revision: 4
---

# Tools call each other in-process through their contract

A Tool that needs another Tool's data or behaviour calls one of that Tool's operations in the same JVM, through `InvocationContext.call(executable, operationId, parameters, body)`. The call names an executable and one of the operations it exposes ([ADR 0005](ADR-0005-a-tool-may-expose-several-executables-ea.md)). The parameters are checked against the callee's contract like a request of any adapter, the handler runs with a context for the callee, and the caller gets the response body back as a plain JSON tree. A failure keeps the callee's exit code. No Tool imports another Tool's code; the calling Tool maps the tree into the records of its own port, so its use cases stay typed.

We chose this because the OpenAPI contract is already the one interface of every Tool ([ADR 0002](ADR-0002-tool-clis-are-derived-at-runtime-from-th.md)): the CLI is derived from it, and the HTTP API and MCP adapters will be. A call between Tools that goes through the same `port.operation` path keeps each Tool replaceable behind its contract and checks every request the same way, without the cost of starting a JVM per call.

A call into an executable already in the current chain of calls is refused, so a chain cannot loop, with one exception: a leaf operation, marked `x-leaf: true` in its contract, calls no Tool, and may be called even when its executable is already in the chain. Its context refuses `call`, from the CLI and in-process, so a leaf cannot lengthen the chain. Every owner's `resolve` is a leaf (ADR 0007): `at-task finish` lints a Finding through `at-doc lint`, which resolves the Finding's ref to its Task through `at-task resolve`.

We added the exception because refs across stores are checked in the middle of such chains; without it, a Tool that calls another could never have its own Documents resolved by that Tool. A leaf keeps the guarantee the refusal was for: no chain of calls loops.

## Considered Options

- **A child process per call** (the running JVM starts `Launcher <executable>`): fully isolated and through the contract, but every call costs a JVM start (about 0.7 s), and the environment, JVM arguments and exit codes of the child need rules of their own.
- **Direct use of the other Tool's code** (a compile dependency, e.g. `task` on `doc`): typed and fast, but the boundary becomes the callee's internals, and the Tools need a dependency order and published API packages.
- **A typed port in `common` per need** (implemented by the owning Tool, found with the `ServiceLoader`, like `TaskPrompts`): typed and fast without a compile dependency, but a second interface next to the contract, which can drift from it and is not what HTTP and MCP see.
- **No exception for re-entry; skip the check when the owner is in the chain** (instead of leaf operations): no change to the call rules, but refs would go unchecked on exactly the path that matters, `finish`.
- **A narrowing in a later ADR only, leaving this one as it was**: one ADR less to approve, but this ADR would still state the unqualified refusal.

## Consequences

- Checking a request against the contract (types, enums, defaults, required parameters, the body) is adapter-neutral in `common.domain.contract`; the CLI, the in-process call and later HTTP and MCP use the same check.
- The callee gets the caller's Workspace, environment, files, clock and `--config`, its own configuration and logger; its log lines go to the caller's log.
- Only operations that return one response can be called. A call into an executable already in the current chain of calls is refused, unless the operation is a leaf (`x-leaf`); a leaf that calls anyway fails with exit 1.
- A remote Tool, if ever needed, is another implementation of `call`, not a change to the callers.
- `TaskPrompts` predates this ADR and stays until a Task replaces it with a call.
