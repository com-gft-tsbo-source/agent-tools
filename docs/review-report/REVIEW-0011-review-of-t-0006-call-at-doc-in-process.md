---
id: REVIEW-01M7M9QQ4AKJA1BQ153NXY27Y4
handle: REVIEW-0011
type: review-report
title: 'Review of T-0006: call at-doc in-process'
status: approved
revision: 2
created: 2026-11-17T08:24:51.113464600Z
updated: 2026-11-17T10:02:38.844406600Z
author: human:Thomas Brunko
refs:
  - id: T-0006
    rel: reviews
verdict: changes-requested
approved:
  by: human:tsbo
  at: 2026-11-17T10:02:38.844406600Z
  revision: 2
---
# Review of T-0006: call at-doc in-process

## Summary

The handover works and is tested, but every `at-doc` call starts a JVM (about 0.7 s). Nearly every `at-task` command that prints a Task, and the test suite, became markedly slower. Instead of a child process, `at-task` calls `at-doc` in the same JVM through its contract ([ADR 0006](../../architecture/adr/0006-tools-call-each-other-through-their-contract.md), [In-process calls between Tools](../../architecture/roadmap/tickets/040-in-process-calls-between-tools.md)).

## Findings

- The port `Documents`, the layered `vars`, the checks in `finish`, the `enriched` revisions and the removal of `DocumentStore`'s mode without an index stay as they are.
- The child-process mechanism in `tools/common` (`Executables`, `JavaExecutables`, `CallExecutable`) is replaced, not extended.

## Requested changes

1. Check requests against the contract adapter-neutrally in `common.domain.contract` and use that check from the CLI's `OperationArguments`.
2. Add `InvocationContext.call(executable, operationId, parameters, body)`, implemented by `common.adapter.local.LocalCalls`, as ticket 040 describes (modules via the `ServiceLoader`, contracts once per invocation, the callee's own config and logger, wrapped failures, the recursion and streaming guards).
3. Let `AtDocDocuments` use `context.call`; remove the child-process code and its tests.
4. Rewrite "One Tool calling another" in `tools/CLAUDE.md`.
