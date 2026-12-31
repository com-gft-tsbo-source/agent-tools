---
id: REVIEW-01MB4VFF9YFQ2JPBRVTRQ7QD4A
handle: REVIEW-0162
type: review-report
title: Review of T-0164
status: review
revision: 3
content-revision: 2
created: 2026-12-31T01:29:51.682851007Z
updated: 2026-12-31T01:30:08.437964783Z
author: agent:reviewer
refs:
  - id: T-01MB46V0AK2CRP335K0PAVQ8HZ
    rel: reviews
    handle: T-0164
    revision: 7
verdict: changes-requested
submitted:
  by: agent:reviewer
  at: 2026-12-31T01:30:08.437705765Z
  revision: 3
---
# Review of T-0164

## Summary

Checked the whole uncommitted change against the description, C1 to C6, items 2, 6 and 7 of TICKET-0197, TICKET-0202, TICKET-0203, TICKET-0205 and item 9 of the phase file's "Done when". Full `mvn verify`: green, 2503 tests, 0 failures, 0 errors, 1 skipped; `at-template lint --dir prompts`, `at-task lint` and `at-roadmap lint` report nothing.

By hand, in scratch Workspaces with the `stub` adapter, I read the Stop Summary of these stops and ran the commands of the steps: Blocker with and without a ticket, review, approval, Dialogue, human-driven and agent-driven ticket, Map, Plan that cannot be read, Group to create, a Task waiting for another Group, disabled Group, Task running elsewhere, aborted Run, usage limit, `max-runs`, refused step, error, done. The texts are clear and nearly all commands work as printed.

Verdict: changes requested, because the printed commands for a Group to create lead straight into the next stop (finding 1), and two smaller points mislead the human who copies the commands (findings 2 and 3).

## Findings

1. **Defect** (`domain/HumanSteps.java`, `ofItem`, case `group`): the printed `at-task create --group … --task-type group-detail --role meta --description …` names no `--template`. Run as printed, followed by "Then go on", the loop stops at once with `refused`: "The Task has no template for its Execute Prompt, which its Preflight Prompt includes". The new summary does not say how to repair it. With `--template work-on-task` the loop holds a Run of the Task. `at-workspace init` creates its Detail Task with the template `work-on-task` and `review: human` (`AtTaskTasks`). `StopSummaryTest` cannot see this, since `template` is no required flag of the contract.
2. **Misleading** (`HumanSteps.ofItem`, case `ticket`, and the steps `ticket` and `agent-ticket` of `prompts/stop-summary.md`): `at-prompt-runner run --ticket …`, with or without `--interactive`, exits 3 with "No template 'ticket/grilling'" (or `ticket/research`) unless the Workspace has that template or the ticket names one: no `ticket/<kind>` is built in before P9. For a human-driven ticket the way by `claim` and `resolve` beside it works; for `agent-ticket` the failing command is the only one offered. The command itself exists and is right once the Prompts are there, so it should stay.
3. **Misleading** (`HumanSteps.again`): "Then go on" prints `at-prompt-runner loop` without the limits given by flag. After `loop --max-cost-usd 5` or `loop --max-runs 1`, whatever the stop, the copied command runs without any limit unless the configuration has one, and the text says nothing of it.
4. **No objection**: approvals the loop gave itself are missing under "What is done". TICKET-0197 item 6 makes them an event and item 7 does not ask for them in the summary; the phase file does not either, and C5 records the choice.
5. **No objection**: `run-ended` and `stopped` still print JSON in `md` and `text` (REVIEW-0160, finding 1). C5 leaves it on purpose: the Stop Summary is the readable form, and `Renderer.event` belongs to every streaming Tool.
6. **Minor, optional** (`prompts/stop-summary.md`, step `error`; `openapi.yaml`, `next` and `loop`): the error's text appears as the lead sentence and again under "What is blocked", as it does for `refused` and `aborted-run`; and some rewrapped lines of the contract are much longer than the rest.

## Requested changes

1. The command that creates the Detail Task of a Group gets `--template work-on-task` and `--review human`, as `at-workspace init` does. Add an end-to-end test in `LoopTest`: after a stop at a Group to create, the Group and the Task are created as the summary's commands say, and the next `loop` holds a Run of that Task instead of being refused.
2. The steps `ticket` and `agent-ticket` say that `run --ticket` needs a Prompt Template for the ticket (`ticket/<kind>` along the Template Search Path, or the one the ticket names). `agent-ticket` also offers a way without it: `at-roadmap ticket show`, `claim` and `ticket resolve`, as for `ticket`. Adapt `StopSummaryTest`.
3. "Then go on" does not drop limits silently: either the command repeats the limits given by flag, or the text beside it says that limits given by flag have to be given again. Test it for one stop at a limit and one at another cause.

## History

- 2026-12-31T01:29:51.636399317Z r1 agent:reviewer create content — created
- 2026-12-31T01:30:07.014514883Z r2 agent:reviewer revise content — revised
- 2026-12-31T01:30:08.437964783Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
