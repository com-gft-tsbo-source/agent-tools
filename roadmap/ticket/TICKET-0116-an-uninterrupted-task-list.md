---
id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
handle: TICKET-0116
type: ticket
title: An uninterrupted Task List
status: resolved
revision: 3
created: 2026-12-01T09:44:40.287642900Z
updated: 2026-12-01T09:45:21.139384500Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY90PR6M1WQ8YJG82YP
    rel: amends
    handle: TICKET-0032
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: amends
    handle: TICKET-0076
  - id: TICKET-01M8EGSPYGVX95VFV2PJJF58TP
    rel: amends
    handle: TICKET-0084
  - id: TICKET-01M8EGSPYNGDDD83A8MTRZKF04
    rel: amends
    handle: TICKET-0113
kind: grilling
gist: 'The Task List is worked without going back to the Roadmap between Tasks: Detailing
  (today grilling, later the Preflight) records Task-level decisions in the Task,
  decisions for several Tasks in a non-blocking ticket of the new kind `detail` (field
  `tasks`, rel `details` instead of `amends`, its own "Details" section), and only
  a decision ticket that arises during the work stops it: everything until the human
  triages it, then only the affected Tasks; future ideas never block; built in P3,
  the Detailing tickets with implementation detail only migrate afterwards.'
resolved: 2026-12-01T09:45:21.131839000Z
---
# An uninterrupted Task List

## Question

The human wants to work the whole Task List in the order of its dependencies without going back to the Roadmap or to an existing ticket between two Tasks; only a ticket that arises while working the Tasks may stop the work. Today the "Detail T-NNNN" step runs between two Tasks and records its decisions as a `grilling` ticket that amends decision tickets and updates the phase file ([Complete Task Prompts](TICKET-0032-complete-task-prompts.md) items 4 and 7, [Detailing P2b](TICKET-0076-detailing-p2b.md) item 15, [Detailing the roadmap migration](TICKET-0113-detailing-the-roadmap-migration.md) item 5): of the 38 tickets TICKET-0077 to 0114 written so, 19 changed architecture decisions. How are Detailing and deciding told apart, what does a ticket that arises during the work stop, and how is Detailing recorded?

## Resolution

Grilled with the human on 2026-12-01 as a free-standing idea, without recording. This ticket amends [Task model](TICKET-0007-task-model.md) (one Blocker stops the line), [Complete Task Prompts](TICKET-0032-complete-task-prompts.md) items 4 and 7, [Detailing P2b](TICKET-0076-detailing-p2b.md) item 15, [Detailing the roadmap store](TICKET-0084-detailing-the-roadmap-store.md) (the rels of `ticket.schema.json`) and [Detailing the roadmap migration](TICKET-0113-detailing-the-roadmap-migration.md) item 5. New terms: Detailing, Detail ticket. [ADR 0003](../../docs/adr/ADR-0003-a-single-open-blocker-stops-all-processi.md) (item 8) and [ADR 0009](../../docs/adr/ADR-0009-deciding-is-kept-apart-from-implementing.md) (the list of kinds, item 4) get successors when P3 builds this.

1. **The rule**: the whole Task List, across Groups, can be worked in the order of its dependencies without going back to the Roadmap or to an existing ticket between two Tasks. Roadmap work that is a named Output of a Task, such as "Close P<N>" logging on the Map and giving open tickets to later phases, is allowed; it is never a precondition between two Tasks. Deriving the next Task List ("Detail P<N>") is a Task at the end of the list or comes after it.
2. **Detailing is not deciding**: Detailing completes a Task the Task List could not fill in yet, adapts Tasks to new tickets, findings and rules, and checks that a Task's wording and preconditions still hold. It belongs to working the Task List; today it is a grilling session and a PR, from P3 on the Preflight. The Roadmap and its tickets are the decision tree the Task Lists derive from: architecture, while the Task List is implementation.
3. **Three levels**: what concerns one Task only goes into the Task (description, inputs, outputs, later its Preflight dialogue); what concerns several Tasks of the current Task List goes into a Detail ticket, which those Tasks name as an input; what changes a decision, fills a gap in one or reaches beyond the current Task List (later phases, architecture) is a decision ticket.
4. **Kind `detail`**: a new ticket kind for the decisions of one Detailing. Detailing creates, claims and resolves it in one go; it never stops the work. It is driven by the human today and by the Preflight later. It has a required field `tasks` with the Handles of the Tasks it details, checked on create through the shared ref resolution of `common` and only recorded afterwards; filterable with `tasks ~ T-NNNN`. It stays `part-of` its Map, but `at-roadmap show` lists it in a section "Details" of its own, grouped by Task, and neither in Decisions so far nor in the frontier or `next`.
5. **No `amends` from a Detail ticket**: it references Tasks and decision tickets but never amends one. A new rel `details` (targets `ticket`), declared in `ticket.schema.json`, points from a Detail ticket to the decision ticket whose implementation it pins down; it is informational, and `ticket show` of the decision ticket prints "Detailed by" beside "Amended by".
6. **Phase files**: Detailing no longer changes the phase file; the Task names its Detail ticket. The phase file stays at the planning level (deliverables, "done when").
7. **A ticket that arises during the work**: the working Agent creates it itself, open and undecided, and classifies it: blocking when it concerns the current Task List (a decision missing or contradicted for a coming Task), non-blocking when it is a future feature or an independent idea; blocking when in doubt. A blocking ticket gets `at-task blocker add` naming it; a non-blocking one is only named in the finish summary, and the work goes on. The human may reverse the classification when triaging.
8. **Stopping in two phases**: phase 1 stops everything, as today, until the human has triaged the ticket and said which Tasks it affects; the ticket need not be resolved. The human, not the Agent, starts phase 2, e.g. with the Blocker's answer. In phase 2 only the affected Tasks wait on the ticket, each on its own, and their dependants through `depends-on`; `next` hands out the rest, so waiting on a ticket does not stop the line (like `awaiting-human`, [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) item 13). Once the ticket is decided, a Detailing adapts the affected Tasks before they are handed out again. The mechanism is left to P3, within ADR 0009: no blocking edge between the stores. A decision taken with the human in a session, such as a Detailing's grilling, is triaged and resolved in place and stops nothing; only a ticket left open stops.
9. **Grilling tells the levels apart**: it proposes a level per answered question (Task, detail or decision, by item 3) with the recommended answer, e.g. `➡️ … [detail]`, and the human confirms or corrects it. It still creates no ticket: it hands the decisions grouped by level to its caller (the Detail step, the Preflight, wayfinder), which creates at most one Detail ticket (all affected Tasks in `tasks`) and at most one decision ticket (`grilling`) per session, split only when the human asks.
10. **Now and in P3**: what needs no Tool change holds from this ticket on: the levels (item 3), classifying new tickets (item 7), no phase-file change (item 6), phase 1 through the existing `blocker add`; it is written into the Detail step of `CLAUDE.md` and into `prompts/work-on-task.md`. Until the kind exists, a Detailing records its decisions as a `grilling` ticket "Detailing …" naming its Task Handles in the text. P3 builds, derived when P3 is detailed and in this order: the kind `detail` with `tasks`, the rel `details` and the section "Details" in `at-roadmap`; the per-Task wait of item 8 in `at-task`; the grilling skill (item 9, recorded in its `ADAPTATIONS.md`); the Detail step in `CLAUDE.md` and the work-on-task template; last, the migration of item 11.
11. **Migration**: once Tools and skills handle `detail`, a Task moves the Detailing tickets that hold implementation detail only (15 of TICKET-0077 to 0114 by a first count, each checked again; TICKET-0088 is uncertain) to kind `detail`, adds their `tasks` and turns their `amends` into `details`; their Resolution stays verbatim, and this one migration may change resolved tickets. Tickets with any architecture content stay `grilling` whole (19 by the first count), as do the four without `amends` (0094, 0102, 0103, 0105), open questions that reach beyond their Task. The interim `grilling` tickets of item 10 are migrated the same way.

## History

- 2026-12-01T09:44:40.218284300Z r1 agent:meta — created
- 2026-12-01T09:45:20.232725500Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T09:45:21.131839000Z r3 agent:meta [claimed → resolved] — resolved
