---
id: T-01MB30BCTECF4MJ6RF2030C1G6
handle: T-0154
type: task
title: Measure the build settings again
status: done
revision: 6
created: 2026-12-30T08:16:32.082562347Z
updated: 2026-12-30T11:27:32.761566906Z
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
- 2026-12-30T10:31:44.823355616Z r3 human:brunko [draft → open] approve lifecycle — approved
- 2026-12-30T10:31:47.927997800Z r4 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T10:32:26.041192557Z agent:coder log lifecycle — Started the comparison on a4a8d85 in a fresh clone outside the Workspace: the settings in force, forkCount=3, -T3 and TieredStopAtLevel=1, each twice, one build at a time
- 2026-12-30T11:07:26.879929424Z agent:coder log lifecycle — Compared, two builds each, 2300 tests green in all: settings in force 255/274 s, forkCount=3 278/307 s, -T3 266/280 s, TieredStopAtLevel=1 209/216 s; at least 5.4 GB stayed available. TieredStopAtLevel=1 goes into argLine; five builds in a row follow
- 2026-12-30T11:26:01.541045042Z agent:coder log lifecycle — Five builds in a row with TieredStopAtLevel=1 in pom.xml: 218, 217, 220, 221, 221 s, all green with 2300 tests, at least 5.6 GB available; Build times and Build and run in tools/CLAUDE.md updated
- 2026-12-30T11:26:04.391114946Z r5 agent:coder [in-progress → in-review] finish lifecycle — finished: The test JVMs run with -XX:TieredStopAtLevel=1, which cuts the full mvn verify by about a fifth (255/274 s to 209/216 s; five green builds in a row at 217 to 221 s, 2300 tests each); forkCount=3 and -T3 were slower and stay out. Beyond the output, look at argLine and its comment in pom.xml; waiting for review
- 2026-12-30T11:27:32.761229793Z r6 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0149
