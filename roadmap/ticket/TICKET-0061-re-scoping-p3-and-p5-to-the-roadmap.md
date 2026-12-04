---
id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
handle: TICKET-0061
type: ticket
title: Re-scoping P3 and P5 to the Roadmap
status: resolved
revision: 4
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-12-04T08:48:30.188074100Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: depends-on
    handle: TICKET-0047
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: depends-on
    handle: TICKET-0057
  - id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
    rel: depends-on
    handle: TICKET-0117
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: amends
    handle: TICKET-0009
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: amends
    handle: TICKET-0047
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: amends
    handle: TICKET-0057
kind: grilling
gist: decision templates (`author/target-adr`, `meta/transformation-plan`) run on
  tickets via `render --ticket` (field `template`, defaults `ticket/<kind>`) and `run
  --ticket` (human-driven only on request, interactive); `meta/plan-tasks` becomes
  the Task template `meta/detail-group`; `_partials/blocker-protocol` = 0116 item
  7; analyst templates stay Task templates; `workspace init` seeds Brief, architecture
  Map and an `analysis` Group; all in P3b, P5 is Orchestration only.
resolved: 2026-12-04T08:48:30.165864700Z
---
# Re-scoping P3 and P5 to the Roadmap

## Question

P3 plans `author/target-adr` as a Task, and P5 has Meta-Agents that "develop the Transformation Plan with the human and derive Tasks from it". After [The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) deciding is the `roadmap` Tool's work and implementing is `at-task`'s. What moves, what stays, and how do the phase files change?

To settle: which Prompt Templates of the [Prompt inventory](TICKET-0009-prompt-inventory.md) become Roadmap templates (`author/target-adr`, `meta/transformation-plan`, a "Detail Group N" template) and which stay Task templates; what is left of the P5 Meta-Agents once Tasks are derived from a detailed Group; how prompt-runner (P3) drives tickets next to Tasks (Run records, HITL sessions per 047 item 10 and [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md)); how the Blocker protocol partial names a Roadmap ticket (047, item 15); and whether the analyst templates feed research tickets (047, item 14).

## Resolution

Grilled with the human on 2026-12-04, recorded in the History. Builds on [One next across Tasks and tickets](TICKET-0117-one-next-across-tasks-and-tickets.md) (which item comes next across both stores) and [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) (deriving a Task List is a Task). Amends [Prompt inventory](TICKET-0009-prompt-inventory.md) (the inventory's templates and the role of `meta`), [The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) items 13 to 15 and [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md) item 8 (the Blocker protocol), and the outlines of P3b and P5.

1. **Roadmap templates**: the templates that produce a decision run on a ticket: `author/target-adr` and `meta/transformation-plan`. With the Brief's `target-architecture: given`, `target-adr` is an agent-driven ticket that writes the ADR through `at-doc`; with `to-be-proposed` it is a `grilling` ticket that puts the 2 to 3 options to the human in the session, no longer a draft ADR plus a Blocker. Everything that produces Documents within the decided architecture (analyses, specs, reviews, code) stays a Task template.
2. **The Detail Task**: `meta/plan-tasks` is replaced by the Task template `meta/detail-group`, which derives one Group's Tasks with `at-task create` in a grilling session with the human and records the Detailing in a Detail ticket, as TICKET-0116 item 1 has it. There is no "Detail Group N" ticket (047 item 13).
3. **P5**: is Orchestration only: the Orchestrator loop with `orchestrator/loop-iteration` on top of `at-prompt-runner next`, whose "next Group vs plan revision" becomes the Map stop of 0117 item 4; retry vs Blocker on failed Runs; the Stop Summary; Parallel Mode. The role `meta` stays for Preflights and Detail Tasks; P5 has no Meta-Agent templates.
4. **Running a ticket**: `at-prompt-runner run` runs a ticket as it runs a Task: it claims with `at-roadmap claim --run <Run>` and writes the same Run record. An agent-driven ticket runs headless. A human-driven one (`grilling`, `prototype`, an `errand` with `driver human`) runs only on the human's explicit `run --ticket`, as an interactive AI-CLI session with the matching skill, which logs each round on the ticket; the loop never starts one and stops with exit 10. Resolving stays with the session's caller or the human.
5. **Blocker protocol** (047 item 15, 057 item 8): `_partials/blocker-protocol` is the text of 0116 item 7 (create an open decision ticket, classify it, `blocker add` naming it when it blocks), extracted from `work-on-task` so every Task template and `preflight-task` include the same wording. prompt-runner adds no bridge beyond what `next` reads.
6. **Analysis** (047 item 14): the analyst templates (`system-overview`, `module-analysis`, `behaviour-inventory`) stay Task templates and feed no research ticket directly. A research ticket is answered with the research skill as a Research Note; a ticket that needs a codebase analysis names the analysis Documents as refs once they exist, and until then is an `errand` waiting on the analysis Tasks without a `depends-on` edge (0117 item 2).
7. **A ticket's Prompt**: `at-template render --ticket <ticket>` renders it, reading the ticket through `at-roadmap`'s contract ([ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)). An optional ticket field `template` names the template (e.g. `author/target-adr`); without it a default per kind applies, `ticket/research`, `ticket/grilling`, `ticket/prototype` or `ticket/errand`, which hands the ticket to the matching skill and ends with the ticket Agent Commands (`claim`, `log`, `resolve`; a HITL ticket is resolved by the human). The templates live in `prompts/` beside the Task templates.
8. **Placement**: all of it is P3b: the two Roadmap templates, `render --ticket` and the `ticket/*` defaults, `run --ticket`, `meta/detail-group` and `_partials/blocker-protocol`. The flow of 0009 needs `transformation-plan` before `component-spec`.
9. **The start of a Transformation**: `workspace init` (P3b) seeds the Brief skeleton; an architecture Map whose Destination is the approved target ADR(s) and the Transformation Plan (047 item 13), with open `target-adr` and `transformation-plan` tickets using those templates, chosen by the Brief's `kinds` and `target-architecture`; and a first Group `analysis` with one `meta/detail-group` Task that derives the analysis Tasks from the Brief and the source inventory (none for `creation`). The order follows from 0117 without an edge across the stores: the analysis Tasks first, since tickets that concern no Task come after the Task List; then the Map's frontier (`target-adr`, then `transformation-plan`); then the Map stops and the human creates "Detail <first Group>".
10. **The Transformation Plan**: a Document of type `transformation-plan`, written through `at-doc` into `docs/` and approved through Review. The Roadmap never writes the Task List: each Group of the Plan becomes an `at-task` Group only through its Detail Task, the first created by the human at the Map stop, each later one the last Task of the previous Group's list (0116 item 1).
11. **Phase files**: the P3b outline's Prompt Templates line and the P5 outline's Goal and Scope are updated together with this resolution; T-0079 then details P3b from it.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/061-re-scoping-p3-and-p5-to-the-roadmap.md
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
- 2026-12-01T12:02:37.652193500Z r2 agent:meta — updated blocked-by
- 2026-12-04T08:45:00.032824900Z agent:griller log lifecycle — Round 1: Q1 Roadmap templates [decision] — author/target-adr and meta/transformation-plan become Roadmap templates run on a ticket; target-adr agent-driven for given, grilling for to-be-proposed (options settled in the session, no Blocker); analyses, specs, reviews, code stay Task templates; Q2 plan-tasks [decision] — replaced by Task template meta/detail-group (derives a Group's Tasks in a grilling session, records a Detail ticket), no Detail Group N ticket; Q3 P5 [decision] — Orchestration only: loop on at-prompt-runner next, retry vs Blocker, Stop Summary, Parallel Mode; role meta stays, no Meta-Agent templates; Q4 run on tickets [decision] — at-prompt-runner run runs a ticket too (claim --run, same Run record); agent-driven headless, human-driven only on explicit run --ticket as an interactive session with the matching skill, never from the loop; resolving stays with caller/human; Q5 blocker partial [decision] — _partials/blocker-protocol is TICKET-0116 item 7 extracted from work-on-task, no extra bridge in prompt-runner; Q6 analyst templates [decision] — stay Task templates; tickets reference their output, a ticket needing analysis is an errand waiting without depends-on
- 2026-12-04T08:47:29.717329600Z agent:griller log lifecycle — Round 2: Q7 ticket Prompts [decision] — at-template render --ticket through at-roadmap's contract; optional ticket field template, else a default per kind (ticket/research, ticket/grilling, ticket/prototype, ticket/errand) handing over to the matching skill with the ticket Agent Commands; in prompts/; Q8 placement [decision] — Roadmap templates, render --ticket and ticket defaults, run --ticket, meta/detail-group and _partials/blocker-protocol all in P3b; Q9 start of a Transformation [decision] — workspace init seeds the Brief skeleton, an architecture Map (Destination: approved target ADRs + Transformation Plan) with open target-adr and transformation-plan tickets per kinds and target-architecture, and a Group analysis with one meta/detail-group Task; order follows from TICKET-0117; Q10 Transformation Plan [decision] — a transformation-plan Document via at-doc in docs/, approved through Review; its Groups become at-task Groups only through Detail Tasks (first one created by the human at the Map stop, later ones the last Task of the previous Group); Q11 phase files [decision] — the P3b Prompt Templates line and the P5 Goal and Scope are updated when this ticket is resolved, in its PR; T-0079 unchanged
- 2026-12-04T08:48:21.765499400Z agent:griller log lifecycle — Closing: shared understanding confirmed by the human; Parked: none
- 2026-12-04T08:48:29.023197800Z r3 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T08:48:30.182482100Z r4 agent:meta [claimed → resolved] ticket resolve content — resolved
