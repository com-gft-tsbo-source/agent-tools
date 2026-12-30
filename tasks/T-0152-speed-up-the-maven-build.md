---
id: T-01MB1SP4C8EF5EKT41PJ6ATB7S
handle: T-0152
type: task
title: Speed up the Maven build
status: done
revision: 7
created: 2026-12-29T21:00:49.420916427Z
updated: 2026-12-30T07:38:50.759972577Z
author: agent:meta
refs:
  - id: T-01MB1SP1F40846T2ETN6YKYZDT
    rel: depends-on
    handle: T-0151
  - id: TICKET-01MB1SNWSJZB8N0S5SEVV2EE6Q
    rel: input
    handle: TICKET-0194
    via:
      - glob
    pins:
      preflight:
        revision: 3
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
preflight-validation:
  revision: 4
  policy: v2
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
- 2026-12-29T21:52:40.638615941Z r3 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T21:52:42.908441330Z agent:coder log lifecycle — Preflight: nothing found; checked the description against TICKET-0194, the phase file, the POMs, the launchers, CI and the tests that start processes or use dist/ (assembly works on a ScratchDist in a temporary directory), and the undecided tickets
- 2026-12-29T21:52:48.675960377Z r4 agent:coder [in-progress → open] finish lifecycle — finished the Preflight: Nothing found: the Task can be worked on as described
- 2026-12-29T21:53:16.166057999Z r5 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T22:48:07.821746008Z agent:coder log lifecycle — Measured, each step alone, 2263 tests, all green: baseline 622 s, TieredStopAtLevel=1 with SerialGC 1204 s (rejected: the tests' contract parsing needs C2), forkCount=3 596 s, -T 3 647 s. The machine throttles its clock when hot, and about 70 % of the CPU time of PreflightPinCliTest is LoadContract.load. Combinations with SerialGC and -Xmx512m follow
- 2026-12-30T00:11:36.173467332Z agent:coder log lifecycle — Settings chosen: -T2, forkCount=2, -Xmx512m, launcher JVMs of the assembly tests with TieredStopAtLevel=1 and SerialGC through AGENT_TOOLS_JAVA_OPTS: 540 s against 622 s. SerialGC in argLine not kept (520 s in one run, but slower alone). A throwaway cache of loaded contracts, not part of this Task, brought the old settings to 297 s. Five runs in a row follow
- 2026-12-30T00:56:44.475538852Z r6 agent:coder [in-progress → in-review] finish lifecycle — finished: Full mvn verify takes 539 s instead of 622 s (13 % faster), green five times in a row with the same 2263 tests, by -T2 in .mvn/maven.config, forkCount=2 with -Xmx512m, and faster start-up of the launchers' JVMs in assembly/pom.xml; reviewers should also look at those two files. Not checked: CI (needs the PR) and Windows. Still slow, so proposed as a Task of its own: load each contract once per JVM (LoadContract took about 70 % of the CPU time of the slowest test class); a throwaway cache brought the build to 297 s with the old settings and 260 s with -T 2, forkCount=2; waiting for review
- 2026-12-30T07:38:50.759499019Z r7 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0145
- 2026-12-30T07:39:34.168098194Z agent:coder log lifecycle — Correction of the first log entry on the measurements: the machine does not throttle its clock (2.4 GHz in every build); its memory bandwidth limits what parallel test JVMs gain
