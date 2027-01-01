---
id: TICKET-01MB9FNN289HZBFMDC2YBCMX4R
handle: TICKET-0225
type: ticket
title: Open tickets that amend a Task's inputs
status: resolved
revision: 3
created: 2027-01-01T20:39:43.436716177Z
updated: 2027-01-01T21:01:04.518478937Z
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
gist: 'an undecided ticket that directly amends an input of a not-done Task holds
  the Task until the human has triaged it (`at-task triage`: waits, or does not wait
  with a reason), `next` stopping with exit 10 at the Task''s turn; a resolved one
  makes the Preflight Pin stale; new grilling and prototype tickets name what they
  amend or `--amends-none`; built by two Tasks in P8 before T-0176.'
resolved: 2027-01-01T21:01:04.511494837Z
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

## Resolution

Grilled with the human on 2027-01-01 in three rounds (History). Amends [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) (items 4, 5, 8 and 9) and [The order and the stops of at-prompt-runner next](TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md) (items 2 and 3). New term: Ticket triage. Built in P8 by two Tasks before T-0176 (item 14).

**Before the decision**

1. **The gate**: an undecided ticket (open or claimed) that amends a ticket concerns every not-done Task that has the amended ticket as an input or names it, by Handle or link, in its own description. Until the human has triaged the pair, the Task is not ready and `at-task start` refuses it. Only a direct `amends` counts: no chains, which reach up to 56 tickets for one Task of P8 against at most 6 direct ones, no `details`, which works through `tasks` already, and no successors of ADRs and specs. A ticket named only in the Group's description does not count, since every Task of the Group would stop.
2. **When it stops**: at the turn of the first affected Task, not when the ticket is created. `next` then stops with exit 10 and skips to no other ready Task. `waiting-for-human` has one entry of the new kind `triage` per ticket, with its title, the amended inputs and all affected Tasks, so that one triage covers them. A claimed ticket stops the same way. An Agent's approval or review step still comes first. A ticket an Agent raises during its work still stops everything at once through its Blocker.
3. **Triage**: `at-task triage <ticket> --waits <Task> … --not-waiting <Task> … --reason "…"` answers for several Tasks in one call. "Waits" sets `awaits`; "does not wait" is kept in a new field of the Task with the ticket, its revision and the reason. Both are `lifecycle` entries and cause no Preflight.
4. **Asked again**: "does not wait" lapses when the ticket's question or its `amends` refs change afterwards, or when the Task gains another input the ticket amends; not through a claim, a log entry, a new title or new blockers. "Waits" is never asked again.
5. **Without the human**: the gate holds in every Interaction Mode and in `next --group` for the Group's Tasks. Only the human answers "does not wait". An Agent may set `awaits` in its own Preflight, as before: waiting is the safe side.
6. **Parallel Mode**: `at-task ready` returns the ready Tasks before the first untriaged one in Planned Order and none after it; when the untriaged one comes first, it stops like `next`.
7. **`at-prompt-runner next`**: a due triage comes before every ticket, an agent-driven one included; that is stricter than beside a Blocker, since a triage is quick and may change what is worth researching. The entry passes through to `loop` and its Stop Summary, with two ways on: triage, or decide the ticket.
8. **What no Tool can catch**: a ticket that amends nothing the Task names. The Preflight's search of the undecided tickets stays, and the Preflight now records which ones it checked.

**After the decision**

9. **A decided ticket is a precondition**: the Preflight Pin also covers the resolved tickets that directly amend an input in the sense of item 1. A new one makes the Pin stale and sends an `open` Task back to its Preflight, also when the ticket was created and resolved in one go, and also for a Task that did not wait. A ticket from the Task's own Runs does not, nor one that was withdrawn or ruled out. The Prompt lists the amending tickets beside the inputs.
10. **Running Tasks**: nothing is interrupted. `finish` names such a ticket in the History and the review shows it; the gate applies at the next `start`, the Execute Run after a Preflight or the rework.
11. **Done Tasks**: the session that resolves the ticket runs the new read-only command `at-task affected <ticket>`, which lists every Task item 1 covers, done ones included, proposes follow-up Tasks to the human and names them, or that there are none, in the Resolution. This is a rule of the wayfinder skill and the Preflight Prompt, not enforced, since `at-roadmap` does not depend on the Task List. Everything beyond one step stays with P8b ([Calculating what a change may reach](TICKET-0179-calculating-what-a-change-may-reach.md)).

**In the Roadmap**

12. **Declaring it**: `at-roadmap ticket create` refuses a `grilling` or `prototype` ticket that has neither an `amends` ref nor `--amends-none`, which is stored; `ticket update` takes it too, and `lint` warns about an undecided one without either. `research`, `errand` and `detail` are exempt. The wayfinder skill and the Prompts that create tickets say how to find the amended ones. The nine open tickets without a declaration get one, each confirmed by the human; resolved ones stay as they are.
13. **Two open tickets that amend the same one**: `at-roadmap next`, `frontier`, `claim` and `ticket show` list the other tickets that amend the same ones, undecided or decided since this one was created, e.g. [Tailoring as the first step of a Transformation](TICKET-0219-tailoring-as-the-first-step-of-a-transfo.md) and [Slots in the shipped Prompt Templates](TICKET-0223-slots-in-the-shipped-prompt-templates.md), which both amend [Prompt inventory](TICKET-0009-prompt-inventory.md). Nothing stops, since the human is in the session and nothing is built on the gap; the wayfinder skill raises each as its first question (decide that one first, set `blocked-by`, or independent) and logs the answer.

**Building it**

14. **Two Tasks in P8, before T-0176**, since [Facts from the Legacy Toolchain](TICKET-0221-facts-from-the-legacy-toolchain.md) affects T-0176 and T-0177 too: "Amending tickets in at-task" (items 1 to 11, without the wayfinder skill) after T-0189, then "Declaring what a ticket amends" (items 12 and 13 and the skill's part of item 11), on which T-0176 then depends. No done Task needs another follow-up.
15. **The ADR and the glossary**: [ADR 0013](../../docs/adr/ADR-0013-deciding-is-kept-apart-from-implementing.md) gets a successor: `at-task` also reads a ticket's `amends` refs and revision, and an untriaged amending ticket is a fourth way a ticket concerns a Task; it still never writes the roadmap store and draws no blocking edge. The first Task drafts it, the human approves it. ADR 0010 stays, since it governs Blockers. The same Task updates `CONTEXT.md`: Ticket wait, Preflight Pin and the new term Ticket triage.

## History

- 2027-01-01T20:39:43.381168952Z r1 agent:wayfinder ticket create content — created
- 2027-01-01T20:43:44.135712195Z r2 agent:wayfinder [open → claimed] claim lifecycle — claimed
- 2027-01-01T20:50:48.051702697Z agent:wayfinder log lifecycle — Round 1 (the human accepted every proposal): Q1 When it stops [decision] — at the turn of the first affected Task, next stops with exit 10 without skipping to another ready Task and lists all Tasks the ticket affects; Q2 Which relations count [decision] — only a direct amends on an input ticket; no chains, no details, successors of ADRs and specs are left to P8b; Q3 Tasks that do not name the ticket as an input [decision] — a ticket named by Handle or link in the description of the Task counts like an input, one named in the Group description does not; for one named nowhere the search of the Preflight stays and must record which undecided tickets it checked; Q4 The triage command [decision] — at-task triage <ticket> --waits <Tasks> --not-waiting <Tasks> --reason, one call for several Tasks; waits sets awaits, does not wait goes into a new Task field with ticket, reason and ticket revision; lifecycle entries; Q5 After the decision [decision] — the Preflight Pin also covers the decided tickets that amend an input, a new one makes it stale, also one created and resolved in one go and for Tasks that did not wait; not one of the Runs of the Task itself, not one withdrawn or ruled out; the Prompt lists them beside the inputs; Q6 Running Tasks [decision] — nothing is interrupted, finish names the ticket in the History and the review shows it, the gate applies at the next start; Q7 Without the human [decision] — the stop holds in every mode and in next --group for Tasks of that Group; only the human answers does not wait, an Agent may set awaits in its own Preflight; Q8 Declaring amends [decision] — at-roadmap ticket create refuses a grilling or prototype ticket with neither an amends ref nor --amends-none, which is stored; the wayfinder skill and the Prompts that create tickets say how to find the amended ones; research, errand and detail are exempt
- 2027-01-01T20:53:36.457079971Z agent:wayfinder log lifecycle — Round 2 (the human accepted every proposal): Q9 When does not wait is asked again [decision] — after a later change of the question or the amends refs of the ticket, or when the Task gains another input the ticket amends; not for claim, log, title or blockers; waits is never asked again; Q10 What the stop looks like [decision] — waiting-for-human gets one entry of kind triage per ticket with title, amended inputs and all affected Tasks; HumanSteps names at-task triage or deciding the ticket; a claimed ticket stops the same way with exit 10; an approval or review step of an Agent still comes first; Q11 Done Tasks and P8b [decision] — the session that resolves the ticket runs the new read-only at-task affected <ticket>, done Tasks included, proposes follow-up Tasks and names them or none in the Resolution; a rule in the wayfinder skill and the Preflight Prompt, not enforced; more than one step stays with P8b; Q12 Tickets that already exist [decision] — at-roadmap lint warns about open grilling or prototype tickets without a declaration, ticket update accepts --amends-none, the building Task proposes an answer for each of the nine, the human confirms; resolved ones stay; Q13 ADR and glossary [decision] — one successor of ADR-0013 (at-task also reads amends refs and revision, fourth way a ticket concerns a Task), ADR-0010 stays, drafted by the building Task, which also updates CONTEXT.md with Ticket wait, Preflight Pin and the new term Ticket triage; Q14 The Tasks in P8 [decision] — two Tasks before T-0176: Amending tickets in at-task (depends on T-0189), then Declaring what a ticket amends, on which T-0176 then depends
- 2027-01-01T21:00:33.327327092Z agent:wayfinder log lifecycle — Round 3 (raised by the human: does at-roadmap next have a similar problem, does at-prompt-runner next take this into account; every proposal accepted): Q15 Two open tickets that amend the same one [decision] — no stop; next, frontier, claim and ticket show list the other tickets that amend the same ones, undecided or decided since this one was created; the wayfinder skill raises each as its first question, the answer goes into the History; Q16 Triage in at-prompt-runner next [decision] — a due triage comes first, exit 10, no ticket is handed out beside it, not even an agent-driven one; the entry passes through to loop and the Stop Summary; Q17 Parallel Mode [decision] — at-task ready returns the ready Tasks before the first untriaged one in Planned Order, none after it, and stops like next when it comes first
- 2027-01-01T21:00:34.507240699Z agent:wayfinder log lifecycle — Closing: the human confirmed the shared understanding after round 3 and the two Tasks with their place before T-0176; no points parked
- 2027-01-01T21:01:04.512798697Z r3 agent:wayfinder [claimed → resolved] ticket resolve content — resolved
