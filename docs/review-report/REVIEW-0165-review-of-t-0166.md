---
id: REVIEW-01MB4ZSJARM8R763MJ9RVWEQGN
handle: REVIEW-0165
type: review-report
title: Review of T-0166
status: review
revision: 3
content-revision: 2
created: 2026-12-31T02:45:16.764291743Z
updated: 2026-12-31T02:45:33.707557327Z
author: agent:reviewer
refs:
  - id: T-01MB46V78C8D2A1Y169R9S0GEV
    rel: reviews
    handle: T-0166
    revision: 7
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-31T02:45:33.707263753Z
  revision: 3
---
# Review of T-0166

## Summary

Approved: `loop --parallel <n>` does what TICKET-0197 items 9, 10, 12 and 13, TICKET-0206 and the Clarifications C1 to C7 ask for, and the loop without the flag behaves as before.

Checked: the whole uncommitted change against HEAD. `RunLoop`, `Turn`, `ShutdownInterruption` and their callers were read line by line for races, deadlocks, lost wakeups and Runs left held; none was found in ordinary operation (finding 1 is an extreme case).

- **Without the flag**: compared branch by branch with the old `RunLoop`. The Run is held on the calling thread, `at-task next` is asked, `holds` never. `RunLoopTest` passes with only its construction adapted, and `LoopTest` lost helpers only, no assertion.
- **C7**: `holds` is looked at after `next` answered, so an Agent that ends its work in between is noticed, and one that ends it later was reckoned with. It agrees with items 10 and 13.
- **C4**: the first stop is kept, Ctrl-C comes before it, a limit counts only once no Run is active. It agrees with item 12 and TICKET-0204 item 1.
- **`glob` in common**: only `NoSuchFileException` is skipped; a missing root gave an empty list before too, and a refused access is still an error.

Tests: a full `mvn verify` is green (one test skipped), with `ParallelLoopTest` 18, `RunLoopTest` 25, `TurnTest` 1, `LoopParallelTest` 15 and `LoopTest` 39.

By hand, with the stub in scratch Workspaces: three Runs at once with overlapping and missing outputs, a Blocker, `max-runs` and `max-duration` with other Runs active, Ctrl-C with three active Runs, to the process group and to the JVM alone, then 22 more loops interrupted between 0.8 and 9.2 seconds after their start. No Task stayed in progress and no process was left.

## Findings

None of these is a reason to send the Task back.

1. Minor, `RunLoop.run`: only `RuntimeException` is caught on the calling thread. An `Error` there (no more memory or threads, in `next` or at `Thread.start`) leaves the loop while other Runs are active, so their Agents would go on and their Tasks stay held until the Lease ends. `ActiveRun.hold` handles an `Error` on a Run's own thread.
2. Minor, `RunLoop.blockers`: it is called outside the `try` of `run`, so a `RuntimeException` of `next` there, other than a `ToolException`, would lose `runs`, `totals` and the Stop Summary.
3. Minor, `HumanSteps.aborted`: at the usage limit only the first aborted Run gets a step. One aborted beside it for another reason stands only in the list of Runs.
4. Existing before this Task, `ShutdownInterruption.guard`: Ctrl-C before the loop has begun (0.8 seconds after the start) prints an internal error, "Shutdown in progress". Nothing had started.
5. Process: C1 to C6 were logged after the `finish` of the Preflight Run, though before its approval, and the History says so. They were settled before the Execute Run began, so the work is not affected.

## Requested changes

None.

## History

- 2026-12-31T02:45:16.710642316Z r1 agent:reviewer create content — created
- 2026-12-31T02:45:32.272546104Z r2 agent:reviewer revise content — revised
- 2026-12-31T02:45:33.707557327Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
