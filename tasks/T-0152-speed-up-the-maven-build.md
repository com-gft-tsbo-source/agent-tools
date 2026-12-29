---
id: T-01MB1SP4C8EF5EKT41PJ6ATB7S
handle: T-0152
type: task
title: Speed up the Maven build
status: draft
revision: 2
created: 2026-12-29T21:00:49.420916427Z
updated: 2026-12-29T21:01:08.973446412Z
author: agent:meta
refs:
  - id: T-01MB1SP1F40846T2ETN6YKYZDT
    rel: depends-on
    handle: T-0151
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: rules
    glob: roadmap/ticket/TICKET-0194-*.md
outputs:
  - path: pom.xml
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
order: 145.75
---
Make the full `mvn verify` clearly faster without dropping or skipping a test ([Building and testing while working on a Task](roadmap/ticket/TICKET-0194-building-and-testing-while-working-on-a.md), input `rules`, item 5). On 2026-12-29 it took up to 12 minutes on a machine with 4 cores and 7.9 GB of memory; one green run with `-T 3` took about 11. The slowest modules in the surefire reports were `tools/task`, `assembly`, `tools/migrate` and `tools/template`; the times count nested classes twice in part.

1. **Measure first**: the wall-clock time of a full `mvn verify` and of each module, and the slowest modules and test classes from the surefire reports, nested classes counted once.
2. **Test classes in parallel**: surefire `forkCount` 2 or 3 with `reuseForks=true`. Check first that no tests share files, ports or other state, above all `dist/` in `assembly` and the tests that start processes.
3. **Modules in parallel**: `-T` in `.mvn/maven.config`. The test JVMs are `-T` times `forkCount`; set `-Xmx` for them, watch the memory and find the best combination. The values must suit other machines too, the human's Windows machine among them.
4. **Faster JVM start-up**: `-XX:TieredStopAtLevel=1` and `-XX:+UseSerialGC` in surefire's `argLine`. It does not reach the JVMs the `assembly` tests start through the launchers; measure those on their own.
5. **Keep only what clearly helps**: time each step alone. The final build is green five times in a row, with as many tests as before.
6. **If it is still too slow**, propose in the finish summary how to speed up the slowest end-to-end tests; change none of them here.

A test that fails only because of the parallel run is fixed at its cause, not excluded. The times before and after go into `tools/CLAUDE.md`, with how to run the build on a machine with less memory.

Builds on CI (T-0151): the new settings are green there as well. Outside its scope: what the Tools do, their launchers, and the tests' own content beyond such fixes.

## History

- 2026-12-29T21:00:49.361015867Z r1 agent:meta create content — created
- 2026-12-29T21:01:08.971912780Z r2 agent:meta move lifecycle — moved before T-0146
