---
id: T-01MB9GWXT0K22KZG31ZWMK74Z6
handle: T-0191
type: task
title: Declaring what a ticket amends
status: done
revision: 8
created: 2027-01-01T21:01:10.339838532Z
updated: 2027-01-01T22:54:36.286103742Z
author: agent:wayfinder
refs:
  - id: T-01MB9GWT84SSWS6SZHDSNPQ7QR
    rel: depends-on
    handle: T-0190
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: input
    handle: TICKET-0214
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB9FNN289HZBFMDC2YBCMX4R
    rel: input
    handle: TICKET-0225
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYNGVQQPBSPRJ2N3S2T
    rel: amended-by
    handle: TICKET-0109
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB1QWQ7QQKEBFS8843S67F7E
    rel: amended-by
    handle: TICKET-0193
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB9HF02VVR4Z6AGD9WDJJKYS
    rel: amended-by
    handle: TICKET-0226
    pins:
      preflight:
        revision: 3
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0225
    glob: roadmap/ticket/TICKET-0225-*.md
  - name: tracker
    glob: docs/agents/issue-tracker.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: types/ticket.schema.json
  - path: plugins/core/skills/wayfinder/SKILL.md
  - path: plugins/core/skills/wayfinder/ADAPTATIONS.md
  - path: docs/agents/issue-tracker.md
  - path: architecture/README.md
  - path: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
  - path: plugins/core/skills/setup-matt-pocock-skills/ADAPTATIONS.md
  - path: prompts/work-on-task.md
  - path: prompts/review-task.md
  - path: prompts/preflight-task.md
  - path: prompts/_partials/agent-decides.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v3
---
Build items 12 and 13 of [Open tickets that amend a Task's inputs](roadmap/ticket/TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md) (input `t0225`) and the part of item 11 that is the wayfinder skill's.

- **Declaring** (item 12): `at-roadmap ticket create` refuses a `grilling` or `prototype` ticket that has neither an `amends` ref nor `--amends-none`; the answer is stored, `ticket update` sets it too, and `lint` warns about an undecided ticket without either. `research`, `errand` and `detail` are exempt.
  - Stored as `amends-none: true`, only when it applies; no Tool-only field, `false` is refused. Refused (exit 5) on the exempt kinds; an `amends` ref on `research` and `errand` stays allowed.
  - A new answer replaces the old one, while the ticket is open or claimed: `--ref amends=…` removes `amends-none`, also on `ticket resolve`; `--amends-none` removes the `amends` refs and keeps the others. `ticket update` refuses a change that takes the declaration away or makes a ticket `grilling` or `prototype` without one; a change to an exempt kind drops `amends-none`. A ticket that never had a declaration can still be updated otherwise.
  - `import-batch` accepts a ticket without a declaration; `lint` warns about it afterwards.
- **Two open tickets that amend the same one** (item 13): `next`, `frontier`, `claim` and `ticket show` list the other tickets that amend the same ones, undecided or decided since this one was created. Nothing stops. The field is `also-amending` (handle, title, status, the shared amended tickets), only when there are any and only for a ticket that is itself undecided; withdrawn and ruled-out tickets are not listed, one wired with `blocked-by` is.
- **The wayfinder skill** (items 11 to 13): how to find what a new ticket amends; each ticket listed by item 13 as the first question of the session, its answer logged, unless `blocked-by` or an answer in the History settles it already; after a resolution, the done Tasks from `at-task affected`, with follow-up Tasks proposed to the human and named in the Resolution. Record why in `ADAPTATIONS.md` and run `scripts/skills/refresh.sh`.
- **The Prompts and the tracker doc**: every Prompt that has an Agent run `ticket create`, `docs/agents/issue-tracker.md` (input `tracker`) and its template in the skill `setup-matt-pocock-skills` name the declaration; so do the command `at-prompt-runner` suggests to the human for a Map (`HumanSteps`) and the `amends` rule in `architecture/CLAUDE.md`. Record the change of the template in that skill's `ADAPTATIONS.md`.
- **The open tickets**: write the declarations the human confirmed in the Preflight: TICKET-0105 amends TICKET-0104, TICKET-0163 amends TICKET-0106, TICKET-0166 amends TICKET-0143, TICKET-0207 amends TICKET-0196; TICKET-0177, 0178, 0179, 0180 and 0224 amend none. TICKET-0166 and 0207 keep their `derives-from` refs. Ask the human about any other undecided one without a declaration.

The row of `at-roadmap` in `architecture/README.md` describes the new flag and the warning.

Tests: `ticket create` without a declaration refused for `grilling` and `prototype`, accepted with either form and for the exempt kinds; both forms together refused; `--amends-none` refused for the exempt kinds; `ticket update` sets it, replaces it either way and refuses to lose it; `ticket resolve --ref amends=…` removes `amends-none`; an import without a declaration accepted and then warned about; the `lint` warning on an open ticket, not on a resolved one; two open tickets that amend the same one listed by all four commands, one decided since too, one decided before not, nor a withdrawn one. `at-roadmap lint` on this repository's own Workspace shows no such warning at the end.

## Clarifications

### C1 — 2027-01-01T22:21:34.575097853Z preflight [agent, grilling]

**Question**: How is the answer that a ticket amends nothing stored? [Task]

**Answer**: A field amends-none: true in the ticket, only when it applies; not a Tool-only field, so an import may carry it; false is refused, leaving the flag out means not declared

**Why**: Item 12 says it is stored but not how

### C2 — 2027-01-01T22:21:37.216894978Z preflight [agent, grilling]

**Question**: Do the exempt kinds take --amends-none? [Task]

**Answer**: No: refused with exit 5 on research, errand and detail, as --driver is on kinds that do not take it; an amends ref on research and errand stays allowed

**Why**: Nothing reads it there

### C3 — 2027-01-01T22:21:39.968007409Z preflight [agent, grilling]

**Question**: What happens to an earlier declaration when it changes? [Task]

**Answer**: The new answer replaces the old one: --ref amends=… removes amends-none, also on ticket resolve, and --amends-none removes the amends refs and keeps the others; both while the ticket is open or claimed; an update that takes the declaration away or makes a ticket grilling or prototype without one is refused; a change to an exempt kind drops amends-none; a ticket that never had a declaration can still be updated otherwise

**Why**: --ref cannot be cleared, so a ticket whose only other ref is amends could not be changed to none

### C4 — 2027-01-01T22:21:42.758917295Z preflight [agent, grilling]

**Question**: Does import-batch refuse a ticket without a declaration? [Task]

**Answer**: No: it accepts one, and lint warns about it afterwards

**Why**: Another format cannot know the declaration, and import-batch treats the lint rules of the policy as errors

### C5 — 2027-01-01T22:21:45.389529583Z preflight [agent, grilling]

**Question**: How are the tickets that amend the same one listed? [Task]

**Answer**: A field also-amending with handle, title, status and the shared amended tickets, only when there are any; it lists open and claimed tickets and those resolved after this one was created, not withdrawn or ruled-out ones; only for a ticket that is itself undecided; one wired with blocked-by is still listed, but the wayfinder skill asks only about those neither blocked-by nor an answer in the History settles

**Why**: Item 13 names the commands but neither the shape nor the limits

### C6 — 2027-01-01T22:21:47.968687393Z preflight [agent, grilling]

**Question**: Which files are missing in the Task? [Task]

**Answer**: Outputs: the tracker template of setup-matt-pocock-skills with its ADAPTATIONS.md and the Prompts work-on-task, review-task, preflight-task and _partials/agent-decides; scope: the command HumanSteps of at-prompt-runner suggests for a Map, and the amends rule in architecture/CLAUDE.md

**Why**: The description covers more files than outputs names, and the suggested command would be refused for a grilling ticket

### C7 — 2027-01-01T22:21:50.741898485Z preflight [agent, grilling]

**Question**: What do the nine open tickets declare? [Task]

**Answer**: TICKET-0105 amends TICKET-0104, TICKET-0163 amends TICKET-0106, TICKET-0166 amends TICKET-0143, TICKET-0207 amends TICKET-0196; TICKET-0177, TICKET-0178, TICKET-0179, TICKET-0180 and TICKET-0224 amend none; 0166 and 0207 keep their derives-from refs

**Why**: Confirmed by the human one by one; no Task that is not done names an amended one

## History

- 2027-01-01T21:01:10.296662092Z r1 agent:wayfinder create content — created
- 2027-01-01T22:08:14.315371285Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2027-01-01T22:09:53.313407420Z agent:coder log lifecycle — Preflight: undecided tickets checked: TICKET-0056, TICKET-0105, TICKET-0163, TICKET-0166, TICKET-0177, TICKET-0178, TICKET-0179, TICKET-0180, TICKET-0207, TICKET-0219, TICKET-0221, TICKET-0223, TICKET-0224; none provides input to this Task
- 2027-01-01T22:21:34.575097853Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2027-01-01T22:21:37.216894978Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2027-01-01T22:21:39.968007409Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2027-01-01T22:21:42.758917295Z agent:coder log lifecycle — decision C4 [agent, grilling]
- 2027-01-01T22:21:45.389529583Z agent:coder log lifecycle — decision C5 [agent, grilling]
- 2027-01-01T22:21:47.968687393Z agent:coder log lifecycle — decision C6 [agent, grilling]
- 2027-01-01T22:21:50.741898485Z agent:coder log lifecycle — decision C7 [agent, grilling]
- 2027-01-01T22:21:57.842446905Z r3 agent:coder refine content {description, outputs} — refined
- 2027-01-01T22:22:00.621480623Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled how the declaration is stored, changed, imported and listed, added the missing files and confirmed the declarations of the nine open tickets; waiting for approval
- 2027-01-01T22:25:03.033698675Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2027-01-01T22:25:19.235031129Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2027-01-01T22:41:51.317063140Z agent:coder log lifecycle — Built amends-none and also-amending in at-roadmap, the Prompts, skills and docs; wrote the declarations of the nine open tickets; at-roadmap lint shows no warning; full build next
- 2027-01-01T22:49:49.690981622Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Grilling and prototype tickets declare what they amend (amends ref or amends-none), and next, frontier, claim and ticket show list the other tickets that amend the same one; beyond the outputs a reviewer should look at the seeded tickets of at-workspace init (now amends-none), the two suggested commands for a Map in HumanSteps, the new partial _partials/declaring-amends, that the wayfinder skill runs at-task affected before the Resolution is written since it freezes the ticket, and that this Task's own description names four tickets now amended by open ones, so a rework needs a triage first; inputs changed since the start: amending ticket TICKET-0105 (open), amending ticket TICKET-0163 (open), amending ticket TICKET-0166 (open), amending ticket TICKET-0207 (open); waiting for review
- 2027-01-01T22:54:36.285746760Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0179
