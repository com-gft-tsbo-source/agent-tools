---
id: T-01MB305A47PMZ1RC08P27K79W2
handle: T-0153
type: task
title: Load each contract once per JVM
status: done
revision: 9
created: 2026-12-30T08:13:12.716805639Z
updated: 2026-12-30T09:04:44.247503119Z
author: agent:meta
refs:
  - id: T-01MB1SP4C8EF5EKT41PJ6ATB7S
    rel: depends-on
    handle: T-0152
  - id: TICKET-01MB2Z1EN9JW6219778GQ44MHY
    rel: input
    handle: TICKET-0195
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
    glob: roadmap/ticket/TICKET-0195-*.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Cli.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/contract/Schema.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/operation/InvocationContext.java
  - path: tools/template/src/main/java/com/gft/tsbo/agenttools/template/adapter/cli/TemplateModule.java
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
order: 145.875
preflight-validation:
  revision: 5
  policy: v2
---
Load each Tool's `openapi.yaml` once per JVM instead of on every use, as [Loading each contract once per JVM](roadmap/ticket/TICKET-0195-loading-each-contract-once-per-jvm.md) decides (input `rules`, items 1 to 5).

1. **The object that holds loaded contracts**, created by `Launcher.main`, handed on through `Cli.Services`, found by the contract's text, usable by several threads. It loads through `LoadContract`, which keeps no state itself. An invalid contract is not kept.
2. **Every use while a Tool runs** goes through it: `Launcher.launch`, `LocalCalls` (`executables` and `callee`) and `TemplateModule.commands`. A Tool's handler sees only its `InvocationContext`, so that gets `contracts()`, next to `executables()`: the loaded contracts of all installed Tools, read-only. `TemplateModule.commands` uses it instead of `LoadContract` and its own search for the modules; an invalid contract fails there with the same message and exit code as now. The object itself stays hidden from the Tools. Tests that call `LoadContract` on their own may stay as they are.
3. **The tests share one** per test JVM: `CliHarness` passes it, and so does `PreflightPinCliTest`, which builds its own `Cli.Services`.
4. **`Schema.defaultValue`** is unmodifiable at every level.

Tests: the same text is loaded once and gives the same contract; two texts under the same Tool name give two contracts; an invalid contract is reported again on the second call; no part of a loaded contract can be modified, a default that is a list or map included; several threads can load at once. The behaviour and the output of the Tools do not change.

At the end exactly one full `mvn verify`, with at least as many tests as before (2263). Its time goes into "Build times" in `tools/CLAUDE.md` as a new row, and the bullet there on contract parsing is brought up to date. Compare one `at-task lint` before and after through the launcher and name both times in the finish summary.

Outside its scope: other values for `-T`, `forkCount` and the JVM flags, which a Task of its own measures (item 6).

## Clarifications

### C1 — 2026-12-30T08:29:51.753066846Z preflight [agent, grilling]

**Question**: How does at-template reach the loaded contracts, since a handler sees only its InvocationContext and not Cli.Services? [Task]

**Answer**: InvocationContext.contracts() gives the loaded contracts of all installed Tools, read-only, next to executables(); the object that holds them stays hidden from the Tools, and an invalid contract fails in at-template with the same message and exit code as now

**Why**: it follows executables() and graphClasses() and gives the Tools the least to know

## History

- 2026-12-30T08:13:12.662005359Z r1 agent:meta create content — created
- 2026-12-30T08:13:28.079053041Z r2 agent:meta move lifecycle — moved before T-0146
- 2026-12-30T08:25:54.670273831Z r3 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T08:29:51.753066846Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-30T08:29:54.882447778Z r4 agent:coder refine content {description, outputs} — refined
- 2026-12-30T08:29:58.049757986Z r5 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight found one open point, how at-template reaches the loaded contracts, and settled it: InvocationContext.contracts(), added to the description and the outputs.; waiting for approval
- 2026-12-30T08:30:42.759483906Z r6 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T08:30:58.351713352Z r7 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T08:34:18.789493692Z agent:coder log lifecycle — Contracts holds the loaded contracts, used by Launcher, LocalCalls and InvocationContext.contracts(); Schema unmodifiable at every level; tests of common and template and PreflightPinCliTest green; full mvn verify next
- 2026-12-30T08:38:40.516010781Z r8 agent:coder [in-progress → in-review] finish lifecycle — finished: Each contract is loaded once per JVM through the new usecase.Contracts, handed on by Cli.Services and offered to handlers as InvocationContext.contracts(); full mvn verify green with 2270 tests in 237 s (539 s before), at-task lint through the launcher 3.4 s (5.4 s before). A reviewer should also look at Contracts.java and ContractsTest, LocalCalls, Launcher, CliHarness.CONTRACTS, and that enum values of a Schema became unmodifiable at every level too.; waiting for review
- 2026-12-30T09:04:44.246971950Z r9 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0146
