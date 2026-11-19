---
id: T-01M7AB6T1N7QVQ8BWNKK10AXM5
handle: T-0016
type: task
title: Write fixed-width timestamps
status: done
revision: 7
created: 2026-11-13T11:38:09.863904Z
updated: 2026-11-17T11:19:00.578440000Z
author: agent:meta
refs:
  - id: T-01M75EDCE4NE9V01FH8R9DRF5S
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/036-fixed-width-timestamps.md
  - name: details
    glob: architecture/roadmap/tickets/044-fixed-width-timestamp-details.md
  - name: cli-conventions
    glob: architecture/roadmap/tickets/005-cli-conventions.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/Timestamps.java
rework: 0
attempts: 0
blockers: []
order: 6.75
---
Every timestamp a Tool writes is UTC with exactly nine fractional digits, yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSS'Z' (e.g. 2026-11-12T12:24:51.489936000Z), instead of Instant.toString(), which drops trailing zero groups. The rules are in 'Fixed-width timestamps' (input decision) and 'Fixed-width timestamp details' (input details).

## Scope

1. The function `common.domain.Timestamps.format(Instant)` in tools/common (output) formats an Instant this way: UTC, nine digits always, also at a whole second. It is pure; no Tool calls Instant.toString() for a written timestamp any more.
2. Use it for every written timestamp:
   - DocumentStore: created, updated, the index log's deleted, and the index entry's modified (the file modification time). modified is compared with the same function (DocumentStore's refresh check), so an index written before only refreshes the entries concerned once.
   - Lifecycle in tools/doc: the transition records' at.
   - Cli: the event ts (and so the event line Renderer prints in --format md).
   - Logging: the time of each log-file line, still taken from the log record's millis, not from the injected clock (e.g. 2026-11-12T12:24:51.489000000Z).
   - Imports in tools/doc: every created it can parse, a bare date or an instant, goes through the function (2026-11-11 becomes 2026-11-11T00:00:00.000000000Z); a value it cannot parse passes through unchanged, as before.
   - TaskListContext.now in tools/task and so every History line (Planning, Iteration, Transitions, edited), started, a Blocker's raised and resolved; and lease-until in Transitions (written from clock.instant().plus(...)).
   Search all modules for further toString() calls on an Instant that write a timestamp, and change them too.
3. Reading stays as it is: any ISO-8601 instant with any number of fractional digits is accepted. Check that the code that parses timestamps (Recovery's lease-until, Transitions with History.firstStart) still reads old values.
4. Not in scope: the three places that compare timestamps as text (ReadModel's open Blockers by raised and latest History lines, AtDocDocuments' newest Brief by created) stay as they are; mixed widths may misorder there, which is accepted. The type schemas in types/ stay unchanged. The template function lt is not touched.
5. No migration of existing files in tasks/ or docs/; old History lines keep their format.

## Tests

Test-first. Unit-test the function: a fraction with trailing zeros (489936000 ns), one without (398698200 ns), a whole second, and an instant with millisecond precision. Unit-test that a log line carries nine digits, and that import turns a bare-date created into T00:00:00.000000000Z and an instant created into nine digits. Adjust the tests whose expected written timestamps change: CliHarness's fixed clock NOW=2026-11-10T09:00:00Z now writes 2026-11-10T09:00:00.000000000Z (CliTest's event ts, DocCliTest), and DocumentStoreTest's own clock likewise; fixture inputs with old-format timestamps stay as they are. Add one CLI test per Tool (at-task, at-doc) showing a written timestamp with nine digits, and one showing that a Task or Document with an old-format timestamp is still read. Check the --format md output of at-task show with a History and of a streaming event.

## History

- 2026-11-13T11:38:09.843658400Z agent:meta — created
- 2026-11-13T11:38:19.589035700Z agent:meta — moved after T-0015
- 2026-11-17T09:25:34.421968600Z agent:meta — updated outputs
- 2026-11-17T11:04:24.174341200Z agent:meta — updated description, inputs, outputs
- 2026-11-17T11:09:10.503854Z agent:coder [open → in-progress] — started
- 2026-11-17T11:10:02.299406300Z agent:coder — Added common.domain.Timestamps.format with unit tests (trailing zeros, full fraction, whole second, millis)
- 2026-11-17T11:15:42.692174400Z agent:coder — Routed every written timestamp through Timestamps.format (DocumentStore incl. index modified and deleted, Lifecycle at, Cli ts, log lines, import created, TaskListContext.now, lease-until); adjusted tests and added CLI tests for writing and reading old formats; mvn verify green
- 2026-11-17T11:16:09.508371500Z agent:coder [in-progress → in-review] — finished: Timestamps.format writes every Tool timestamp with nine fractional digits; beyond the output, review the call sites in DocumentStore (index modified compared with the same function), Logging, Cli, Lifecycle, Imports.created (dates and instants reformatted, anything else passed through), TaskListContext.now and lease-until in Transitions, and the tests: TaskCliTest's first-start test now rewrites the History line into the old format, DocCliTest.TimestampsWrittenBefore and RecoveryCliTest show old values are still read; waiting for review
- 2026-11-17T11:19:00.577435200Z human:tsbo [in-review → done] — approved in REVIEW-0015
