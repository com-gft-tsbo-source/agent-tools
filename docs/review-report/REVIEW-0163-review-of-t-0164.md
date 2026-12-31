---
id: REVIEW-01MB4WHJW5THYD3A5DBJK5BAY2
handle: REVIEW-0163
type: review-report
title: Review of T-0164
status: review
revision: 4
content-revision: 3
created: 2026-12-31T01:48:29.449554982Z
updated: 2026-12-31T01:48:48.518310706Z
author: agent:reviewer
refs:
  - id: T-01MB46V0AK2CRP335K0PAVQ8HZ
    rel: reviews
    handle: T-0164
    revision: 10
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-31T01:48:48.518017725Z
  revision: 4
---
# Review of T-0164

## Summary

Checked the whole uncommitted change, not only the rework, against the description, C1 to C7, TICKET-0197 (items 2, 5, 6, 7), TICKET-0205, item 9 of the phase file's "Done when" and REVIEW-0162. Full `mvn verify`: green, 2504 tests, 0 failures, 0 errors, 1 skipped (`StopSummaryTest` 27, `LoopTest` 39, `NextTest` 12). `at-template lint --dir prompts`, `at-task lint` and `at-roadmap lint` report nothing.

By hand, with the `stub` adapter in scratch Workspaces, the summary read and the commands run:

- **Group to create**: the printed commands, run as printed, create the Group and its Detail Task, and the printed loop command then holds its Preflight, Execute and review Runs.
- **Limits**: `max-cost-usd` and `max-duration` stop with exit 13 after the running Run has ended. "Then go on" repeats the flags after a limit, a Group to create, a Blocker, Ctrl-C and a ticket in one Group; the commands run after four of these stops are accepted and go on.
- **Tickets**: for a human-driven one `show`, `claim` and `resolve` work as printed; for an agent-driven one in a Group `run --ticket` works once `ticket/research` exists.
- **Others**: Ctrl-C to the process group during a Run (exit 130, `stopped` last, Task open again, no attempt counted), a repeated ticket, a claimed ticket (exit 14), a refused step, a Blocker after failed Runs, done, a summary file that cannot be written (warning in the event, exit code unchanged), an override in `prompts/`.

Verdict: approved, since the Task's description is met and every finding of REVIEW-0162 that asked for a change is settled.

## Findings

1. **REVIEW-0162, finding 1, settled**: `HumanSteps.ofItem` prints `--template work-on-task --review human`; `LoopTest` runs the printed commands and the next loop holds a Run.
2. **REVIEW-0162, finding 2, settled**: both ticket steps say that the Run needs a Prompt Template, and `agent-ticket` offers `show`, `claim` and `resolve` too.
3. **REVIEW-0162, finding 3, settled**: `HumanSteps.again` repeats the limits given by flag in a form the flags take (`5400` becomes `90m`), and `openapi.yaml` says so (C7).
4. **REVIEW-0162, findings 4 and 5**: were no objections; unchanged. **Finding 6, settled**: the detail is said once, and the contract is rewrapped.
5. **Minor, optional** (`prompts/stop-summary.md`, steps `repeated` and `refused`): the command shown is `at-prompt-runner next`, which has no `--group`, so after a loop over one Group it can show another item than the one that stopped it. The Handle stands under "What is blocked", so nobody is misled for long.

## Requested changes

None.

## History

- 2026-12-31T01:48:29.396285457Z r1 agent:reviewer create content — created
- 2026-12-31T01:48:41.745311331Z r2 agent:reviewer revise content — revised
- 2026-12-31T01:48:46.960739571Z r3 agent:reviewer revise content — revised
- 2026-12-31T01:48:48.518310706Z r4 agent:reviewer [draft → review] submit lifecycle — submitted
