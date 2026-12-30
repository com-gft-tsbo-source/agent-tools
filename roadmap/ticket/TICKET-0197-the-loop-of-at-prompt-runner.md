---
id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
handle: TICKET-0197
type: ticket
title: The loop of at-prompt-runner
status: resolved
revision: 3
created: 2026-12-30T19:27:28.564050328Z
updated: 2026-12-30T19:27:30.880364132Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: amends
    handle: TICKET-0013
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: amends
    handle: TICKET-0155
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: amends
    handle: TICKET-0184
kind: grilling
gist: '`at-prompt-runner loop` repeats `next` and one step (Task, approval, review
  Run, ticket) until a stop, an aborted Run or a limit, with events and a Stop Summary
  without AI; Parallel Mode is granted per call with `--parallel <n>`'
resolved: 2026-12-30T19:27:30.871507569Z
---
# The loop of at-prompt-runner

## Question

How does `at-prompt-runner` work through a Transformation on its own: what starts the loop, what it does with each item `next` hands out, how it reviews, when and how it stops, and how several Agents run at once in Parallel Mode?

## Resolution

Grilled with the human on 2026-12-30 in the Detailing of P7 (T-0136, its Clarifications hold the questions). Settles the Map's fog on the Orchestrator and on Parallel Mode. Amends [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md) (items 2 and 8), [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (items 1 and 4) and [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) (items 11 and 16). New term: review Run. Built in P7, tested with the `stub` adapter.

**The loop**

1. **The command** is `at-prompt-runner loop`: it repeats "ask `next`, do one step" in one process until something stops it, on the code behind `run`. The Tool drives the loop; in P11 the Orchestrator Agent is called only for judgement calls.
2. **One step**, by what `next` hands out:
   - a Ready Task: a Run as `run --task` holds it; when the Task changed in between, `next` is asked again;
   - `action: approve`: the loop calls `at-task approve` itself, without an Agent, since this approval is a formality;
   - `action: review`: a review Run (item 3);
   - an agent-driven ticket: a Run as `run --ticket` holds it;
   - a Group to create: stop with exit 10, since the description of its Detail Task needs a Prompt, which P9 brings.
3. **The review Run**: `run --task` accepts an `in-review` Task whose review an Agent may do and starts a fresh session with the Prompt `review-task`. `at-task` records the Run and a Lease while the status stays `in-review`, so two reviewers never take the same Task. `review submit` or `blocker add` ends the Run; an end without either is a Failed Run and counts an attempt, above the limit a Blocker. The Run record has the stage `review`.
4. **Failed and aborted Runs**: after a failed Run the loop goes on, since `at-task` counts the attempts and raises the Blocker. An aborted Run costs no attempt and would repeat forever, so it stops the loop: exit 13 at the usage or credit limit, 130 on Ctrl-C, otherwise exit 10 with the reason. The loop does not wait for a limit to reset. The diagnosis of a Blocker stays with P11.
5. **Limits**: `max-runs` (exit 12), `max-duration` and `max-cost-usd` (exit 13), in the config under `prompt-runner.loop` or by flag, off by default, checked only between Runs. A Run that reports no cost counts as 0; the stop event says how many there were.
6. **The events**: one per line, `run-started`, `run-ended`, `approved` and last `stopped`. `stopped` holds the reason, what `next` reported (such as `waiting-for-human`), each Run with its item and outcome, and the totals for time, tokens and cost.
7. **The Stop Summary** needs no AI: a built-in template turns the stop event into Markdown (what is done, what is blocked and why, what the human has to do, with the commands), written to `runs/stop-summary.md`, replaced at each stop, no Document. P11 may put an Agent's text in its place.
8. **One Group**: `loop --group <key>` uses `at-task next --group`. The Group keywords stay in the session for now: the headless Prompts come in P9, and a commit per Task is a rule of the framework's own repository, not of the product.

**Parallel Mode**

9. **The grant** is `loop --parallel <n>`, for that one call, with `--group` for that Group only. An Agent as author is refused. There is no config key, so it is never on by accident.
10. **What runs at once**: up to `n` Runs of Tasks, Preflight, Execute, Quality check and review. Whenever one ends, the loop asks again and fills the free place. A ticket runs alone, once no Task is running.
11. **`at-task ready`** returns the approvals and reviews an Agent may do with `action`, before the Ready Tasks, as `next` does, and gets `--group <key>`.
12. **A stop while Runs are active** (a Blocker, an aborted Run, a limit): nothing new starts, the active Runs finish, then the loop stops and reports them all. Only Ctrl-C ends the active Runs.
13. **One working tree**: the overlap check sees declared outputs only. So an Execute Run of a Task without declared outputs runs alone, and a Task under review counts as running, so that nobody changes its outputs meanwhile. The remaining risk, such as two builds disturbing each other, is the human's with the grant, and the help text says so. Separate copies per Agent were not chosen: they need git, which the product never uses.

## History

- 2026-12-30T19:27:28.504719027Z r1 agent:meta ticket create content — created
- 2026-12-30T19:27:29.723381085Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-30T19:27:30.872328516Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
