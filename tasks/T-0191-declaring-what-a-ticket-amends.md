---
id: T-01MB9GWXT0K22KZG31ZWMK74Z6
handle: T-0191
type: task
title: Declaring what a ticket amends
status: draft
revision: 1
created: 2027-01-01T21:01:10.339838532Z
updated: 2027-01-01T21:01:10.339838532Z
author: agent:wayfinder
refs:
  - id: T-01MB9GWT84SSWS6SZHDSNPQ7QR
    rel: depends-on
    handle: T-0190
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
rework: 0
attempts: 0
blockers: []
---
Build items 12 and 13 of [Open tickets that amend a Task's inputs](roadmap/ticket/TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md) (input `t0225`) and the part of item 11 that is the wayfinder skill's.

- **Declaring** (item 12): `at-roadmap ticket create` refuses a `grilling` or `prototype` ticket that has neither an `amends` ref nor `--amends-none`; the answer is stored, `ticket update` sets it too, and `lint` warns about an undecided ticket without either. `research`, `errand` and `detail` are exempt.
- **Two open tickets that amend the same one** (item 13): `next`, `frontier`, `claim` and `ticket show` list the other tickets that amend the same ones, undecided or decided since this one was created. Nothing stops.
- **The wayfinder skill** (items 11 to 13): how to find what a new ticket amends; each ticket listed by item 13 as the first question of the session, its answer logged; after a resolution, the done Tasks from `at-task affected`, with follow-up Tasks proposed to the human and named in the Resolution. Record why in `ADAPTATIONS.md` and run `scripts/skills/refresh.sh`.
- **The Prompts and the tracker doc**: every Prompt that has an Agent run `ticket create`, `docs/agents/issue-tracker.md` (input `tracker`) and its template in the skill `setup-matt-pocock-skills` name the declaration.
- **The open tickets**: propose a declaration for each undecided `grilling` and `prototype` ticket without one (TICKET-0105, 0163, 0166, 0177, 0178, 0179, 0180, 0207 and 0224 on 2027-01-01) and write it once the human has confirmed it.

The row of `at-roadmap` in `architecture/README.md` describes the new flag and the warning.

Tests: `ticket create` without a declaration refused for `grilling` and `prototype`, accepted with either form and for the exempt kinds; both forms together refused; `ticket update` sets it; the `lint` warning on an open ticket, not on a resolved one; two open tickets that amend the same one listed by all four commands, one decided since too, one decided before not. `at-roadmap lint` on this repository's own Workspace shows no such warning at the end.

## History

- 2027-01-01T21:01:10.296662092Z r1 agent:wayfinder create content — created
