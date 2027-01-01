---
id: TICKET-01MB9FNN289HZBFMDC2YBCMX4R
handle: TICKET-0225
type: ticket
title: Open tickets that amend a Task's inputs
status: open
revision: 1
created: 2027-01-01T20:39:43.436716177Z
updated: 2027-01-01T20:39:43.436716177Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
  - id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
    rel: amends
    handle: TICKET-0169
kind: grilling
---
# Open tickets that amend a Task's inputs

## Question

How do the Tools make sure that an open ticket which amends an input of a Task not yet done is noticed before that Task is worked on, and that its decision reaches the Task afterwards?

Raised by the human on 2027-01-01. [Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md) amends [Source inventory facts](TICKET-0018-source-inventory-facts.md), [Finding and ingesting Facts](TICKET-0174-finding-and-ingesting-facts.md) and [Extractors and chunks](TICKET-0210-extractors-and-chunks.md), which are inputs of T-0176, T-0177, T-0178 and T-0181. `at-prompt-runner next` handed out T-0176 without a word about it; it came up only because the human asked. Two gaps:

- **Before the decision**: a ticket concerns a Task only through a Blocker, an input glob that matches it or an `awaits` ([Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 8). Nobody has to set one when a ticket is charted. The Preflight asks the Agent to look through the open tickets (item 9), but nothing checks that it does, and it comes late.
- **After the decision**: nothing in `at-task` follows `amends`. A Task that names only the amended ticket is not sent back to its Preflight and is not told of the amending one.

Settled with the human, not to be asked again: a mere hint in `lint` or `next` is not strong enough.

Proposed by the Agent, to be grilled:

1. **Gate**: while an open or claimed ticket amends a ticket that is an input of a Task not yet done, the Task is not ready until the human has triaged the pair. `at-task start` refuses it, and `next` stops with exit 10 when it is that Task's turn, listing all Tasks the ticket affects.
2. **Triage**: the human answers per Task, several in one call, "waits" (sets `awaits`) or "does not wait" with a reason, recorded in the Task. Only the human may, in every Interaction Mode.
3. **After the decision**: the resolved ticket counts as a changed precondition of every Task not yet done that has an amended ticket as an input, also of those that did not wait. They go back to their Preflight, and the Prompt names the amending ticket.
4. **Declaring it**: a new ticket names the tickets it amends or says that there are none.

Open:

- **When it stops**: at the turn of the first affected Task, as proposed, or as soon as the ticket is created?
- **Reach**: only `amends` on direct inputs, or also chains of amendments, `details`, ADRs and specs that are superseded, and tickets a Task names only in its description or through its Group? How is a Task caught that names the ticket nowhere?
- **Triage**: which command, and where is "does not wait" kept? Does a changed Question or a new `amends` ref ask again?
- **Running Tasks**: what happens to a Task that is `in-progress` or `in-review` when such a ticket is created or resolved?
- **Done Tasks**: who checks whether the decision asks for a follow-up Task, and what is left to P8b ([Calculating what a change may reach](TICKET-0179-calculating-what-a-change-may-reach.md))?
- **Interaction Modes**: does the stop hold under `automatic` and inside a Group's loop ([Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md))?
- **Resolved in one go**: a decision ticket created and resolved within a Preflight stops nothing today. Does item 3 apply to it, and how are needless Preflights avoided?
- **Enforcing item 4**: by `at-roadmap ticket create`, by the wayfinder skill, or both? What about tickets that exist already?
- **Where it is built**: the Agent proposes an extra Task in P8 before T-0178, so that it covers the rest of P8. Which Task, and where in the order?

Amends [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) and [The order and the stops of at-prompt-runner next](TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md). Related: [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) items 7 and 8, which have tickets triaged only when they arise during a Task's work, and [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md). T-0178 already has an `awaits` to Facts from the Legacy Toolchain, set by hand on 2027-01-01.

## History

- 2027-01-01T20:39:43.381168952Z r1 agent:wayfinder ticket create content — created
