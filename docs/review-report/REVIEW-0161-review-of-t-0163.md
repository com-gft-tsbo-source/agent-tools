---
id: REVIEW-01MB4SRVF9CSYNP6EG221CHWZK
handle: REVIEW-0161
type: review-report
title: Review of T-0163
status: review
revision: 3
content-revision: 2
created: 2026-12-31T01:00:01.900700264Z
updated: 2026-12-31T01:00:17.470616564Z
author: agent:reviewer
refs:
  - id: T-01MB46TWREKDF6SB01YZMJZHB4
    rel: reviews
    handle: T-0163
    revision: 7
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-31T01:00:17.470249416Z
  revision: 3
---
# Review of T-0163

## Summary

Checked the whole uncommitted change against the description, C1 to C5, TICKET-0197 items 5, 6 and 8, TICKET-0184 item 10, TICKET-0202 to TICKET-0204 and item 8 of the phase file's "Done when". Full `mvn verify`: green, 2472 tests, 0 failures, 0 errors, 1 skipped. By hand in a scratch Workspace with the `stub` adapter: `--group` on a finished Group and on one with work left, `--max-runs` over the configuration, a limit reached by the last Run (exit 11), wrong flags and a wrong configuration key (exit 2, for `run` too), an unknown Group (exit 3), `--format md` and `--help`. `at-task lint` and `at-roadmap lint` report nothing. Verdict: approved; the work does what the Task asks for, and what is left are the smaller points below.

**TICKET-0203 is within the Agent's limits.** Item 2 of TICKET-0197 says what the loop does with a ticket that `next` hands out. Item 8 gives `--group` another source, `at-task next --group`, which hands out no tickets and reports an awaited one under `waiting-for-human` with exit 10; it does not say what the loop does with it. TICKET-0203 fills that gap in the direction of "`loop --group` starts nothing outside its Group" (phase file, "Done when" 8). It leaves the loop without `--group` as it was and concerns only what this Group builds.

## Findings

None of these needs rework.

1. **For the human to know** (`usecase/NextUp.java`, `waiting`): because of TICKET-0203, `loop --group` stops with exit 10 at an agent-driven ticket that a Task of the Group awaits, although no human decision is needed. The human runs it with `run --ticket` or a loop without `--group`. If they would rather have the loop run such tickets, a ticket amending TICKET-0203 changes it.
2. **Minor** (`adapter/task/AtTaskQueue.java`, `entry`): `at-task next --group` gives `waits-for` with the Handles of the other Group's Tasks, but `entry` drops it, so `stopped` names them only in the text of `reason`. TICKET-0184 item 10 asks only that the Task is named, and the help text says where, so this is correct. The Stop Summary (T-0164) could use the field if it is to print a command for that Task.
3. **Minor** (`LoopTest`, `NextUpTest`): TICKET-0203 item 2, only claimed tickets left (exit 14), has no test with `--group`. By reading, it takes the same path as without a Group.
4. **No objection** (`tools/common/src/test/.../testing/CliHarness.java`): the new `clock(Clock)` is needed for `max-duration`, which a fixed clock never reaches. `at(Instant)` and the default instant behave as before, and all modules' tests pass.

## Requested changes

None.

## History

- 2026-12-31T01:00:01.856977316Z r1 agent:reviewer create content — created
- 2026-12-31T01:00:16.046954965Z r2 agent:reviewer revise content — revised
- 2026-12-31T01:00:17.470616564Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
