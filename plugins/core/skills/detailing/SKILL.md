---
name: detailing
description: Settle the open points of a Task in an agent-tools Workspace without the human, by answering the questions a grilling would ask with your own recommendations and recording each one. Use when a Prompt of a Task whose Interaction Mode is without the human calls for it; never for a ticket or a Map, and never in place of grilling while the human takes part.
---

Read the skill `grilling` (`../grilling/SKILL.md`) and take its method: the **design tree**, the **rounds** over the **frontier**, facts looked up rather than assumed, the **levels**, the handover. This skill states only what differs, because nobody answers but you.

## The subject

The caller passes what it passes to grilling: subject, purpose, Run, author and frame. The subject is a **Task**, and nothing else. Before the first round, refuse, say why and stop when it is:

- a ticket or a Map: deciding on the Roadmap is the human's, through `agent-tools-core:grilling`;
- a Group, a Set or an idea without a Handle: there is no Task to record the answers in;
- a Task the human takes part in: point to `agent-tools-core:grilling`. `at-task show <Task>` tells. While a Run is in progress, its `run-mode` decides: the human takes part under `co-work`, and under `supported` when the Task has a `task-type`. Without a Run, `interaction.human` says it.

Take the `decisions` that `at-task show` lists as settled, unless the caller says which of them are in question again. Decide such a point anew, with the earlier decision as one of the alternatives; where you depart from one marked `user`, the reason says why.

## Answering

Work each round as grilling does, but answer every question yourself with your recommendation, and do not wait for the human. Weigh the alternatives as you would for them; the answer has to follow from the frame, the Workspace and the least surprising choice, not from what is easiest to build.

You may decide:

- a point at the level **Task** or **detail**;
- a point at the level **decision**, when the existing decisions only leave it open and it concerns the Task's own Group alone.

Leave to the human a point that changes or contradicts an existing decision, touches an ADR or the Whitelist, or reaches into later phases, and any point where you doubt whether it does. Do not answer it and do not work around it; what hangs off it in the design tree stays open with it.

## Recording

Record each answer as soon as it is settled, one call per question, whatever its level:

`at-task log <Task> --decided-by agent --session detailing --question "<question> [<level>]" --message "<answer>" --reason "<reason>"`

It becomes an entry `C<n>` of the Task's section `## Clarifications`. Each part is one paragraph, and together they can be understood without this session: the next session reads only them. Name the `C<n>` of each decision when you hand over, since the caller cites it in the tickets. The author is the caller's, as in grilling. Never record a point you leave to the human as decided.

## Handing over

The session is done when the frontier holds nothing you may decide. No one confirms it. Hand over the summary grilling describes, the decisions grouped by level, and in place of the parked points two lists:

- **for the human**: each point you left open, with the decision, ADR or phase it touches and your recommendation;
- **outside the subject**: what you noticed beyond it.

Change no Task and create no ticket or Blocker yourself: the caller does.
