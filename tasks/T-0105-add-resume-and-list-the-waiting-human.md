---
id: T-01M96HAPJX9SC09YR0VGY579GN
handle: T-0105
type: task
title: Add resume and list the waiting human
status: draft
revision: 1
created: 2026-12-06T20:39:34.753477264Z
updated: 2026-12-06T20:39:34.753477264Z
author: agent:meta
refs:
  - id: T-01M96HAKMT1BC2DA8YQ3EB22E1
    rel: depends-on
    handle: T-0104
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: dialogues
    glob: roadmap/ticket/TICKET-0057-*.md
  - name: one-value
    glob: roadmap/ticket/TICKET-0132-*.md
  - name: waits
    glob: roadmap/ticket/TICKET-0120-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: prompts/dialogue/consult.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 6 of the phase file (input `phase`), [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) items 10, 11, 13, 14, 15 and 17 (input `drafts`):

- `at-task resume <task> --revision n [--reason]`, an Agent Command and a human command: refused without a Decisions entry for the open Dialogue unless a human gives `--reason`; the Task returns to `draft` (Preflight) or `open` (Execute) through the one value ([Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `decision`) item 3). No Lease, no attempts.
- `cancel` and `redo` on `awaiting-human`: the open entry stays as a record, History says "Dialogue abandoned", and `resume` is then refused.
- `awaiting-human` never stops the line: only its dependants wait; `next` lists it in `waiting-for-human` (exit 10) with its reason ([Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md), input `waits`); in Filter Expressions it shares the rank of `in-progress`.
- `at-template render --task` renders the built-in `dialogue/consult` for a Task in `awaiting-human`: a minimal, codebase-agnostic template ([Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detailing`)) carrying the rendered Prompt of the Stage that consulted, the History since the Task entered that Stage, the open Dialogue entry with its progress, and telling the Agent to follow the grilling skill and end with `dialogue --decisions` and `resume`. P9 rewrites it.

Tests: `resume` with and without Decisions and `--reason`, from both Stages, `cancel` and `redo`, `next`'s list and exit codes with an `awaiting-human` Task beside ready ones, the `state` order, `render --task` on `awaiting-human`. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:34.716381853Z r1 agent:meta create content — created
