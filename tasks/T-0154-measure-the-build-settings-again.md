---
id: T-01MB30BCTECF4MJ6RF2030C1G6
handle: T-0154
type: task
title: Measure the build settings again
status: draft
revision: 2
created: 2026-12-30T08:16:32.082562347Z
updated: 2026-12-30T08:16:44.402016295Z
author: human:brunko
refs:
  - id: T-01MB305A47PMZ1RC08P27K79W2
    rel: depends-on
    handle: T-0153
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: rules
    glob: roadmap/ticket/TICKET-0195-*.md
outputs:
  - path: tools/CLAUDE.md
preflight: none
rework: 0
attempts: 0
blockers: []
order: 148.5
---
Measure whether other settings for the full `mvn verify` pay off now that each contract is loaded once per JVM ([Loading each contract once per JVM](roadmap/ticket/TICKET-0195-loading-each-contract-once-per-jvm.md), input `rules`, item 6). The human releases this Task late in an evening: it takes an hour or more, and nothing else may run on the machine meanwhile.

1. **Compare** the full `mvn verify` with the settings in force (`-T2`, `forkCount=2`), with `-DforkCount=3`, with `-T3`, and with `-XX:TieredStopAtLevel=1` added to the test JVMs' `argLine`, one build at a time. Note the time, the lowest available memory and the number of tests of each. Build in a clone outside the Workspace, so that `dist/` stays usable.
2. **Change the settings only for a clear gain**: at least 5 %, confirmed by a second build. They are in `.mvn/maven.config` and `pom.xml`. At least 4 GB of memory stay available on this 8 GB machine.
3. **Five builds in a row** with the final settings are green, with as many tests as before.
4. **"Build times" in `tools/CLAUDE.md`** gets the new times and, if the settings change, the text on them under "Build and run".

A test that fails only because of the parallel run is fixed at its cause, not excluded. Outside its scope: what the Tools do, their launchers, and the tests' own content beyond such fixes.

## History

- 2026-12-30T08:16:32.031148862Z r1 human:brunko create content — created
- 2026-12-30T08:16:44.400480253Z r2 agent:meta move lifecycle — moved before T-0149
