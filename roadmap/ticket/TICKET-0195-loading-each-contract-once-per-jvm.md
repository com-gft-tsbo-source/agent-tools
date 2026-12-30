---
id: TICKET-01MB2Z1EN9JW6219778GQ44MHY
handle: TICKET-0195
type: ticket
title: Loading each contract once per JVM
status: resolved
revision: 3
created: 2026-12-30T07:53:37.709017927Z
updated: 2026-12-30T08:13:10.807151537Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: T-01MB1SP4C8EF5EKT41PJ6ATB7S
    rel: derives-from
    handle: T-0152
kind: grilling
gist: each contract is loaded once per JVM, found by its text, in an object `Launcher.main`
  creates and `Cli.Services` hands on, shared by the tests of a JVM; the build settings
  are measured again in a Task of their own that the human releases in an evening.
  Built in P6b, before `review-task`.
resolved: 2026-12-30T08:13:10.799740906Z
---
# Loading each contract once per JVM

## Question

Proposed in T-0152, whose scope excluded it ([Building and testing while working on a Task](TICKET-0194-building-and-testing-while-working-on-a.md) item 5).

`LoadContract.load` parses, resolves and checks a Tool's `openapi.yaml` anew on every call: `Launcher.launch` calls it for the Tools up to the one that is started, `LocalCalls.executables()` for every Tool on the class path each time, and `LocalCalls.callee` for the Tools up to the one it looks for. The tests run many CLI calls in one JVM, so it took about 70 % of the CPU time of `PreflightPinCliTest`, the slowest test class of `tools/task`.

A throwaway trial, a static map in `LoadContract` from the contract's text to the loaded `Contract`, measured on the machine of the "Build times" in `tools/CLAUDE.md`, one run each, all 2263 tests green:

| `mvn verify` | without | with |
|---|---|---|
| one module, one test JVM | 622 s | 297 s |
| `-T 2`, `forkCount=2`, SerialGC | 544 s | 260 s |

Not measured: whether a single call of a Tool through its launcher gets faster too. It may, where one call loads the same contract more than once. Decide:

1. Is each contract loaded once per JVM, in the product and not only in the tests?
2. Where does the loaded contract live: in `LoadContract` as in the trial (a static cache in a use case), in an object the `Launcher` creates and passes on (clean, but the tests start a new `Launcher.launch` per call and would gain only what repeats within one), or behind the `ToolModule`?
3. Is it found by the contract's text, as in the trial, or by its Tool, which also saves reading the resource but holds only if a contract never changes within a JVM?
4. Is the loaded `Contract` immutable all the way down, so that callers and parallel tests can share it, and does a test ensure that?
5. Does an invalid contract stay uncached, so that every call reports its violations as now?
6. Which Task builds it, in which Group, and are the values of `-T` and `forkCount` measured again afterwards?

## Resolution

Settled with the human on 2026-12-30, after T-0152. No new term, no ADR.

Measured before the decision: one Tool call loads the same 10 contracts many times, `at-task show` 28 times, `at-prompt-runner next` 48, `at-task lint` 595. With the trial cache `at-task lint` took 3.3 s instead of 5.4 s, the other calls 9 to 20 % less.

1. **Where.** Loaded contracts live in one object that `Launcher.main` creates and hands on through `Cli.Services`. Every place that loads a contract while a Tool runs uses it: `Launcher.launch`, `LocalCalls`, and `at-template`'s look through the commands of all Tools. The test harness passes one such object shared by its whole test JVM.
2. **Found by its text.** A contract is loaded once per text and JVM. The file is still read each time.
3. **Invalid contracts are not kept.** Each call checks and reports them as before.
4. **Safe to share.** `Schema.defaultValue` becomes unmodifiable at every level; a test shows that no part of a loaded contract can be modified. The object can be used by several threads.
5. **Built in P6b**, in a Task of its own right before T-0146. At its end it runs exactly one full `mvn verify`, whose time goes into `tools/CLAUDE.md` as a first value.
6. **The build settings are measured again in a second Task**, apart from the first because of its duration: `forkCount=3` and `-T 3` against the current settings, changed only for a clear gain, then five green builds in a row. It is a draft without a Preflight, so `next` skips it until the human releases it with `approve`, late in an evening. Only the closing of P6b (T-0149) waits for it, neither the review nor any other Task.

Rejected: a static cache in `LoadContract` (hidden global state in a use case); a cache only in the test harness (the Tools stay slow); finding a contract by its Tool (wrong where two tests use different contracts under one Tool name).

## History

- 2026-12-30T07:53:37.649252979Z r1 agent:meta ticket create content — created
- 2026-12-30T07:56:01.083651444Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-30T08:06:59.115646628Z agent:meta log lifecycle — Round 1: Q1 where loaded contracts live [decision] — an object Launcher.main creates and hands on through Cli.Services, the test harness passing one shared object per test JVM; Q2 how one is found again [decision] — by its text; Q3 invalid contracts [decision] — not kept, reported on every call as now; Q4 safe sharing [decision] — Schema.defaultValue unmodifiable at every level, with a test that no part of a loaded contract can be modified; Q5 which Task and when [decision] — one new Task in P6b right before T-0146, with its own line in the phase file; Q6 measuring the build settings again [decision] — yes, forkCount=3 and -T 3 against the current ones, but (the human) apart from the building Task, late in an evening because of its duration, while the work on the other Tasks goes on
- 2026-12-30T08:12:42.567281490Z agent:meta log lifecycle — Round 2: Q7 holding the measuring Task back [Task] — a draft without a Preflight, which next skips until the human releases it with approve; Q8 what waits for it [detail] — only Close P6b (T-0149), not the review; Q9 a full mvn verify at the end of the building Task [detail] — yes, exactly one, its time a first value in tools/CLAUDE.md, all long measuring in the evening Task
- 2026-12-30T08:12:44.051177422Z agent:meta log lifecycle — Closed: shared understanding confirmed by the human; nothing parked
- 2026-12-30T08:13:10.800601667Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
