---
id: T-01MB305A47PMZ1RC08P27K79W2
handle: T-0153
type: task
title: Load each contract once per JVM
status: draft
revision: 2
created: 2026-12-30T08:13:12.716805639Z
updated: 2026-12-30T08:13:28.080462638Z
author: agent:meta
refs:
  - id: T-01MB1SP4C8EF5EKT41PJ6ATB7S
    rel: depends-on
    handle: T-0152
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
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Cli.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/Schema.java
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
order: 145.875
---
Load each Tool's `openapi.yaml` once per JVM instead of on every use, as [Loading each contract once per JVM](roadmap/ticket/TICKET-0195-loading-each-contract-once-per-jvm.md) decides (input `rules`, items 1 to 5).

1. **The object that holds loaded contracts**, created by `Launcher.main`, handed on through `Cli.Services`, found by the contract's text, usable by several threads. It loads through `LoadContract`, which keeps no state itself. An invalid contract is not kept.
2. **Every use while a Tool runs** goes through it: `Launcher.launch`, `LocalCalls` (`executables` and `callee`) and `TemplateModule.commands`. Tests that call `LoadContract` on their own may stay as they are.
3. **The tests share one** per test JVM: `CliHarness` passes it, and so does `PreflightPinCliTest`, which builds its own `Cli.Services`.
4. **`Schema.defaultValue`** is unmodifiable at every level.

Tests: the same text is loaded once and gives the same contract; two texts under the same Tool name give two contracts; an invalid contract is reported again on the second call; no part of a loaded contract can be modified, a default that is a list or map included; several threads can load at once. The behaviour and the output of the Tools do not change.

At the end exactly one full `mvn verify`, with at least as many tests as before (2263). Its time goes into "Build times" in `tools/CLAUDE.md` as a new row, and the bullet there on contract parsing is brought up to date. Compare one `at-task lint` before and after through the launcher and name both times in the finish summary.

Outside its scope: other values for `-T`, `forkCount` and the JVM flags, which a Task of its own measures (item 6).

## History

- 2026-12-30T08:13:12.662005359Z r1 agent:meta create content — created
- 2026-12-30T08:13:28.079053041Z r2 agent:meta move lifecycle — moved before T-0146
