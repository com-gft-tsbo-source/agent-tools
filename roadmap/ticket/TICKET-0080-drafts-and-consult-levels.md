---
id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
handle: TICKET-0080
type: ticket
title: Drafts and Consult Levels
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: depends-on
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: depends-on
    handle: TICKET-0033
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: depends-on
    handle: TICKET-0057
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: amends
    handle: TICKET-0009
  - id: TICKET-01M8EGSPY16638QHX4D1S9DXSH
    rel: amends
    handle: TICKET-0011
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: amends
    handle: TICKET-0013
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: amends
    handle: TICKET-0033
  - id: TICKET-01M8EGSPYCA78SWKQ8HQY8DPT5
    rel: amends
    handle: TICKET-0049
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: amends
    handle: TICKET-0057
kind: grilling
gist: no single status; new status `draft` (Tasks with a Preflight start there and
  get a Preflight whenever in it, others with `create --draft`, released by `approve`),
  `at-task preflight`, `reopen --to` and `reopen-to` on a Review Report; Consult Levels
  `forbidden | tentative | allowed | required` per Stage, `tentative` by the grilling
  test, `when` or the Prompt; `consult` with questions, progress and condition (3
  per Stage entry), Decisions before `resume`, the session follows the grilling skill;
  `awaiting-approval` stays, `awaiting-human` never stops the line; `next` lists what
  waits for a human; the Blocker answer is optional.
resolved: 2026-11-27T12:48:31.622344600Z
---
# Drafts and Consult Levels

## Question

The human proposed replacing a Task's stored status and its derived state with one status: `draft → open → in-progress → check → review → done`, with `blocked → unblocked` and a human-in-the-loop status on the side. Compared with the [Task model](TICKET-0007-task-model.md), [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) and [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md), most of it renames what is decided. Three things are new: a Task that is not ready to be picked up yet, a dialogue with the human that a Task can allow at chosen points without stopping the line, and a Review that sends a Task back to be detailed again. How do they enter the current model, and how does an Agent choose between a Dialogue and a Blocker?

## Resolution

Grilled with the human on 2026-11-24. Amends [Task model](TICKET-0007-task-model.md) (status `draft`, the stop rule of `awaiting-human`, `reopen-to`, the optional Blocker answer), [Templated Task definitions](TICKET-0011-templated-task-definitions.md) (`reopen --to`), [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md) (Run outcome `consult`), [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) (`draft`, `always`, `approve`, `preflight`), [Filter Expressions](TICKET-0049-filter-expressions.md) (the order of `state`), [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md) (Consult Levels; items 2, 3, 5, 6 and 7) and [Prompt inventory](TICKET-0009-prompt-inventory.md) (what `dialogue/consult` contains). Terms added to `CONTEXT.md`: Draft, Consult Level; Dialogue, Blocker and Ready Task changed. No ADR: [ADR 0003](../../docs/adr/ADR-0003-a-single-open-blocker-stops-all-processi.md) speaks only of Blockers. Built in P3 with the Preflight and the Dialogue.

1. **No single status**: the stored status and the derived readiness stay. Readiness depends on other Tasks and cannot be stored without rewriting the dependants on every `finish`; "running" stays the `run` field with its Lease. The three new features below enter the current model.
2. **Status `draft`**, before `open`. A Task with a `preflight` block, its own or from its Group's `defaults`, is created as `draft`; any other Task with `create --draft`. There is no Group default for it. A draft is not done, so its dependants wait; it never stops the line.
   - **With a Preflight block**: the draft is Ready under the rules of an `open` Task (predecessors done, inputs present, no open Blocker), and `next` hands it out for a Preflight Run every time it is in `draft`. The Preflight ends in `open`, or in `awaiting-approval` when it changed the Task under `approve: human`.
   - **Without one**: `next` never hands it out; a human details it ("Detail T-NNNN") and releases it with `approve`.
   - **`approve`** also releases a draft that has a Preflight block, skipping the Preflight: the human may detail a Task themselves and run it to see the result.
3. **`always`** (033 item 2): a Preflight runs whenever the Task is in `draft`; `always: true` runs it before every Execute as well, rework from `open` included; `always: false` means only from `draft`. The Quality check's `always` is unchanged.
4. **`at-task preflight <task> --revision n [--reason]`** (human) moves the Task to `draft`, so its Preflight runs once it is Ready. Only for a Task with a Preflight block, and only on `open` and `done` (a `done` Task's dependants wait again, as after `reopen`); anything else exit 5.
5. **`redo` and `reopen --to draft|open`**, default `open`.
6. **A Review sends a Task back to `draft`**: a Review Report with verdict `changes-requested` may carry `reopen-to: draft|open`, default `open`. With `draft`, `review submit` raises `rework` by one as for `open`, and the Review Report becomes an input of the Preflight and the next Execute; without a Preflight block the human details the Task and releases it with `approve`. A Quality-check Finding does not carry `reopen-to`.
7. **Consult Levels**: a Task field `consult: {preflight: {level, when}, execute: {level, when}}`, set by a Group through `defaults`. Defaults: `tentative` for the Preflight, `forbidden` for Execute. The Quality check has none; Command, Update and callable Tasks refuse the block on create; Instance Tasks inherit their Loop's. `refine` cannot change it: how much a Task may hand back is the human's decision.
   - **`forbidden`**: no Dialogue. The Agent decides and records its assumption with `log`; it raises a Blocker only when it cannot continue at all, or only by producing output it knows is wrong.
   - **`tentative`**: a Dialogue when one condition applies, from three sources that add up: the grilling test (would a grilling session on this Task have questions: decisions the human must make, not facts the Agent can look up?), an entry of `when` (a list of sentences, rendered like other Task fields), or an explicit mention in the Prompt.
   - **`allowed`**: a Dialogue whenever the Agent sees a need.
   - **`required`**: the Stage cannot end successfully (`finish` for Execute, the end of a Preflight) without at least one Dialogue since the Task last entered the Stage, from `draft` for a Preflight and from `open` for Execute. Returning from `awaiting-human` is not a new entry; rework and reopening are.
   - **The self-check**: wherever a Dialogue is possible, the Prompt puts the scale in front of the Agent: do I need an answer to continue (Dialogue), or do I need a problem outside the Task fixed (Blocker)? An answer that could affect other Tasks is a Blocker. Under `forbidden` the Prompt does not mention `consult`; under `tentative` it lists the `when` entries word for word.
8. **`at-task consult <task> --run <r> --questions <file> --progress <file> [--condition <c>]`** (Agent Command) replaces 057 item 3's form.
   - `--condition` is `grilling`, `when:<n>` or `prompt:"<quote>"`: required under `tentative`, optional and recorded under `allowed`, not needed under `required` (History says "required").
   - `--questions` is written in the grilling format: for each question its context, the options and a recommendation, since the session starts with a fresh context. `--progress` is required: what is done, what is half-done, what the questions block.
   - It ends the Run with the new outcome `consult` (013 item 2), counting no attempt, and moves the Task to `awaiting-human` with `stage` kept.
   - Refused with exit 5: under `forbidden`; under `tentative` without a fitting condition; above the consult limit, 3 per entry into the Stage, configurable like the attempts and rework limits. The rounds within one session are not limited.
9. **Recording** stays in the Task (057 item 5): `consult` opens a new entry of `## Dialogue` with the questions and the progress; each round is appended with `at-task dialogue`; the session ends with a Decisions entry. The next Prompt carries the Decisions in full; the rounds are there to read. A broken-off session continues from the rounds so far.
10. **The session**: `at-template render --task` renders `dialogue/consult` for a Task in `awaiting-human`, so "Work on T-NNNN" stays the only request; `next` and the headless prompt-runner never hand such a Task out. The template carries the rendered Prompt of the Stage that consulted (description, inputs, the Group's rules), the History since the Task entered that Stage and the progress, and points to the work already in the Workspace. It tells the Agent to read and follow `plugins/core/skills/grilling/SKILL.md` of the framework's installation, which works with any AI CLI and has one source: the questions seed the design tree, facts are looked up rather than asked, and the session ends when the frontier is empty and the human confirms the shared understanding.
11. **`at-task resume <task> --revision n [--reason]`**, an Agent Command in the session and a human command: refused without a Decisions entry for the open Dialogue, unless a human gives `--reason`. The Task returns to the entry status of its Stage: `draft` for a Preflight, `open` for Execute (057 item 6 said `open`). The session is not a Run: no Lease, no attempts.
12. **`awaiting-approval` stays its own status** (reverses 057 item 2): it means only the approval after a Preflight, `awaiting-human` only a Dialogue. There is no `awaits` field.
13. **`awaiting-human` never stops the line** (reverses 057 item 7): only its dependants wait. A Dialogue is part of the normal flow and independent work goes on; a Blocker still stops the line.
14. **Waiting for a human**: when nothing is Ready, `next` exits 10 with a list `waiting-for-human`, one entry per Task with its kind (`draft` without a Preflight, `awaiting-human`, `awaiting-approval`, `in-review`, `blocked`) and its reason. Drafts whose predecessors are not done are not listed, since no human can act on them yet. Exit 11 only once no draft is left either.
15. **Leaving an open Dialogue**: `cancel` and `redo` are allowed on `awaiting-human`. The open Dialogue entry stays in the Task as a record, History says "Dialogue abandoned", and `resume` on that Task is then refused.
16. **The Blocker answer is optional**: `blocker resolve` takes `--answer` optionally. Without one History says "resolved" and nothing of the Blocker goes into the next Prompt: "fixed, try again" carries no information for the Task.
17. **Order of `state`** in Filter Expressions: `draft` ranks first, before `waiting`, `ready`, `blocked` and `open`; `awaiting-approval` and `awaiting-human` share the rank of `in-progress`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/080-drafts-and-consult-levels.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
