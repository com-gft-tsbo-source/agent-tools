---
id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
handle: TICKET-0033
type: ticket
title: Preflight and Quality check
status: resolved
revision: 1
created: 2026-11-27T12:48:31.689113000Z
updated: 2026-11-27T12:48:31.689113000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: depends-on
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: depends-on
    handle: TICKET-0009
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: depends-on
    handle: TICKET-0013
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: depends-on
    handle: TICKET-0019
  - id: TICKET-01M8EGSPY90PR6M1WQ8YJG82YP
    rel: depends-on
    handle: TICKET-0032
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: amends
    handle: TICKET-0009
kind: grilling
gist: 'a Task is worked on in up to three Stages, each its own Run: an optional Preflight
  refines the Task (approved by an Agent or the human), Execute, an optional Quality
  check in the context of the Task (errors raise `rework`); a successful Stage resets
  `attempts`; both can be triggered by hand; built in P3.'
resolved: 2026-11-27T12:48:31.607972500Z
---
# Preflight and Quality check

## Question

A Task List starts as an outline: the details of each Task depend on what its predecessors actually delivered. [Complete Task Prompts](TICKET-0032-complete-task-prompts.md) leaves detailing to the human, one Task at a time ("Detail T-NNNN" before "Work on T-NNNN"). How can the Task List detail a Task just before it is worked on, and check the result in the context of the Task itself, separately from the [Review](TICKET-0007-task-model.md) that judges it in the context of the project?

The human's idea: a Task consists of three Prompts, an optional check before (are the details sufficient? plan them if not; questions through Blockers), the execution, and an optional independent check after.

## Resolution

> Amended by [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md): a Task with a Preflight block starts as `draft`, and a Preflight runs whenever the Task is in `draft` (`always: false` means only from there); `approve` also releases a draft, skipping its Preflight; `at-task preflight` moves an `open` or `done` Task to `draft`; `refine` cannot change the Consult Levels.

> Amended by [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md): the Preflight asks the human through a Dialogue (`consult`), not through Blockers (items 1 and 4); `awaiting-approval` becomes `awaiting-human` with `awaits: approval` (item 3), which [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) reverses.

Grilled with the human. Amends [Task model](TICKET-0007-task-model.md) (stages, `awaiting-approval`, `rework` from Quality checks, `attempts` reset per stage) and [Prompt inventory](TICKET-0009-prompt-inventory.md) (three templates). Terms added to `CONTEXT.md`: Preflight, Quality check, Stage. No ADR. Built in P3 with the prompt-runner; until then the human details and runs Tasks by hand.

1. **Stages**: a Task is worked on in up to three Stages, each its own Run with its own Prompt, role and fresh context:
   - **Preflight** (optional): checks whether the Task is described well enough and refines it if not; asks the human through Blockers.
   - **Execute**: the Task's own Prompt, as today; `finish` checks the outputs.
   - **Quality check** (optional): checks the result in the context of the Task (clean code in its language, readable comments, the spec's form), independently of the Agent that executed it.

   **Review** stays as it is: it judges the result in the context of the project's state and direction, with a Review Report and a verdict. Order: Preflight → Execute → `finish` output checks → Quality check → `in-review` or `done`.
2. **Definition**: two optional blocks on a Task; a Group sets them for its Tasks through `defaults`. A missing block skips the Stage.
   ```yaml
   preflight:      {template, role, always, approve: agent | human}
   quality-check:  {template, role, always}
   ```
   `always: false` runs the Stage once (Preflight before the first Execute, Quality check after it); `true` before or after every Execute, rework included. Command Tasks, Update Tasks and callable Tasks have no Stages (a block on them is refused on create); Instance Tasks inherit the blocks of their Loop.
3. **State**: the statuses stay; a field `stage` (`preflight | execute | quality-check`) says which Stage runs next, and a Run belongs to exactly one Stage and records it (Run record, History). New status **`awaiting-approval`**: a Preflight with `approve: human` that changed the Task waits there until the human runs `at-task approve <task> --revision n` (a human command). A Preflight that changed nothing, or one with `approve: agent`, goes straight on to Execute.
4. **Preflight** runs when an Agent takes the Task up (`next --claim`, `start`), so the Task is ready and its predecessors are done. It changes the Task only through the new Agent Command **`at-task refine <task> --revision n`** (description, inputs, outputs, vars of its own Task, only during a Preflight Run) and records decisions with `log`, larger ones as Documents (e.g. an ADR through `at-spec`). A Blocker keeps `stage: preflight`; once it is resolved the Preflight runs again.
5. **Quality check** writes a Finding of the new Finding Kind `quality-check`, one item per issue with a `severity`. Errors send the Task back to `open` with `stage: execute`, raise `rework` (bounded by the rework limit like changes requested in a Review, a Blocker above it) and make the Finding an input of the next Execute. Notes only: the Task goes on, and the Finding is there for the Review.
6. **Counters**: all Stages share the Task's `attempts`, which counts Runs that failed technically (output checks, Failed Runs; Aborted Runs do not count, as before). A successful Stage resets `attempts` to 0, so each Stage gets its own attempts. Quality-check errors count `rework`, never `attempts`, so Execute and Quality check cannot loop forever.
7. **Manual triggers**: human commands `at-task preflight <task>` and `at-task quality-check <task>`, each with `--revision n [--reason]`, set `stage` and put the Task back in line, e.g. to check a manual improvement. Quality check on `open` (after Execute), `in-review` and `done`; Preflight on `open` and `done`. Errors from a manual Quality check reopen a `done` Task (`rework` + 1); notes leave it `done`, documented by the Finding.
8. **Prompts**: `at-template render --task <task>` renders the template of the current Stage (the block's `template`, or the Task's `template` for Execute); `--stage <name>` shows another Stage. "Work on T-NNNN" stays the only request. New built-in templates `preflight-task`, `quality-check-code`, `quality-check-document`, codebase-agnostic; language- and project-specific criteria come from checklist partials (`_partials/checklists/…`) that a Workspace overrides through the Template Search Path.
9. **Display**: `list` and `find --format md` append the current Stage to `state` when it is not Execute (`ready · preflight`, `in-progress · quality-check`, `awaiting-approval`) and show a column `stages` with `P`, `Q` or `PQ` (empty without both); `list --help` explains the letters. JSON carries the full blocks.
10. **"Stage", not "Step"**: a Loop's inline Task definitions are already called its steps.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/033-preflight-and-quality-check.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.607972500Z r1 agent:author — imported
