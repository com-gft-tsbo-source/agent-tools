---
id: T-01M7AB6T1N7QVQ8BWNKK10AXM5
handle: T-0016
type: task
title: Write fixed-width timestamps
status: open
revision: 2
created: 2026-11-13T11:38:09.863904Z
updated: 2026-11-13T11:38:19.589035700Z
author: agent:meta
refs:
  - rel: depends-on
    id: T-01M75EDCE4NE9V01FH8R9DRF5S
group: p2
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/036-fixed-width-timestamps.md
  - name: cli-conventions
    glob: architecture/roadmap/tickets/005-cli-conventions.md
  - name: tools-guide
    glob: tools/CLAUDE.md
outputs:
  - glob: tools/common/**
  - glob: tools/task/**
  - glob: tools/doc/**
rework: 0
attempts: 0
blockers: []
order: 6.75
---
Every timestamp a Tool writes is UTC with exactly nine fractional digits, yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSS'Z' (e.g. 2026-11-12T12:24:51.489936000Z), instead of Instant.toString(), which drops trailing zero groups. The rules are in 'Fixed-width timestamps' (input decision).

## Scope

1. One function in tools/common formats an Instant this way (UTC, nine digits always, also at a whole second).
2. Use it for every written timestamp. Known places: DocumentStore (created, updated, the index log's deleted), Lifecycle in tools/doc (the transition records' at), Cli (the event ts), TaskListContext.now in tools/task (History lines, started and the other Task fields). Search all modules for further clock.instant().toString() or Instant.toString() calls that write a timestamp, and change them too.
3. Reading stays as it is: any ISO-8601 instant with any number of fractional digits is accepted. Check that the code that parses timestamps (e.g. started, transition at) still reads old values.
4. No migration of existing files in tasks/ or docs/; old History lines keep their format.

## Tests

Test-first. Unit-test the function: a fraction with trailing zeros (489936000 ns), one without (398698200 ns), a whole second, and an instant with millisecond precision. Adjust the CLI tests whose expected timestamps change: CliHarness's fixed clock NOW=2026-11-10T09:00:00Z now writes 2026-11-10T09:00:00.000000000Z. Add one CLI test per Tool (at-task, at-doc) showing a written timestamp with nine digits, and one showing that a Task or Document with an old-format timestamp is still read. Check the --format md output of at-task show with a History.

## History

- 2026-11-13T11:38:09.843658400Z agent:meta — created
- 2026-11-13T11:38:19.589035700Z agent:meta — moved after T-0015
