---
id: TICKET-01MB1PM05SMBXJKXAE5MCE2H9W
handle: TICKET-0192
type: ticket
title: Clarifications in the Task file
status: resolved
revision: 3
created: 2026-12-29T20:07:13.853175103Z
updated: 2026-12-29T20:07:16.565986438Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: amends
    handle: TICKET-0184
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: amends
    handle: TICKET-0185
kind: grilling
gist: decisions with a Decision Mark are kept as question, answer and reason in the
  Task's section `## Clarifications`, written by `at-task log`, in every Interaction
  Mode; the History keeps a pointer. Built in P6b, before `review-task`.
resolved: 2026-12-29T20:07:16.559328929Z
---
# Clarifications in the Task file

## Question

A Preflight's decisions are only lines in the History, and with the human the question is lost: the Task says what was accepted, but not what was asked. How does a Task keep the questions with their answers, whether the human or an Agent settled them?

## Resolution

Settled with the human on 2026-12-29, in a session of its own beside T-0145. New term: Clarification; Decision Mark changed. No ADR. Built in P6b.

Amends [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) items 8 ("No new section in the Task file") and 15, and [Detailing P6b](TICKET-0185-detailing-p6b.md) items 1 to 3 and 9.

1. **The section**: `## Clarifications` in the Task body, below the description and above `## Dialogue` and `## History`. Append-only, written only by `at-task`, not part of the description: `refine` and `update` keep it, and it is not rendered as a template.
2. **An entry** is one decision: `### C<n> — <instant> <stage> [<who>, <session>]`, then **Question**, **Answer**, **Why** and, if the human chose something else, **Proposed** with the rejected recommendation. Each is one paragraph. Without a Stage it is left out.
3. **The command** stays `at-task log --decided-by … --session …`, one call per decision. `--message` is the answer. `--question` becomes required and `--reason` is new: required under `detailing`, optional under `grilling`. `--proposed` is required with `--decided-by user` and refused with `agent`. All three are refused on a plain entry.
4. **The History** gets only a pointer, `decision C<n> [<who>, <session>]`. As before there is no new revision, so no new Preflight.
5. **Reading**: `decisions` in `show` and the Prompt data, and the counts of `progress`, come from the section. Decisions recorded in the old form still count; none is migrated.
6. **When**: each decision is recorded as soon as it is settled, in the Preflight in every mode and in an Execute Run without the human. If it also goes into a ticket, a plain `log` entry names the ticket and the C numbers.
7. **Authority**: the description says what to build and the section why. A later Clarification on the same point replaces the earlier one.
8. **Not a Dialogue**: a Clarification does not count for the Consult Level `required`. `consult` and `dialogue` stay as they are.
9. **The order in P6b**: a new Task between T-0145 and T-0146 builds this. The phase file gets it as a further "done when" item.

Rejected: using `## Dialogue` (an exchange with the human, which counts for `required`); keeping it in the description (`refine` can rewrite it); the name "Preflight clarifications" (an Execute Run without the human decides points too).

## History

- 2026-12-29T20:07:13.800769824Z r1 agent:meta ticket create content — created
- 2026-12-29T20:07:15.194878347Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-29T20:07:16.560041965Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
