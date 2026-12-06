---
id: T-01M96HAKMT1BC2DA8YQ3EB22E1
handle: T-0104
type: task
title: Add consult and dialogue
status: draft
revision: 1
created: 2026-12-06T20:39:31.741611316Z
updated: 2026-12-06T20:39:31.741611316Z
author: agent:meta
refs:
  - id: T-01M96HAGRTJH4KYG3TPCNZAY94
    rel: depends-on
    handle: T-0103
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
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 5 of the phase file (input `phase`): status `awaiting-human` and the Agent Commands `consult` and `dialogue` of [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) items 8 and 9 (input `drafts`) on [Planned dialogues with the human](roadmap/ticket/TICKET-0057-planned-dialogues-with-the-human.md) item 5 (input `dialogues`), as [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `decision`) items 3 and 5 decide.

- `at-task consult <task> --run <r> --questions <file> --progress <file> [--condition <c>]` during a Preflight or Execute Run: refused under `forbidden`, under `tentative` without a condition (`grilling`, `when:<n>` naming an existing entry, `prompt:"<quote>"`), and above the consult limit `task.consult-limit` of `.agent-tools/config.yaml` (default 3 per entry into the Stage); it ends the Run with the outcome `consult`, counting no attempt, opens a new entry of the Task's `## Dialogue` section with the questions and the progress, and moves the Task to `awaiting-human`, which stores its Stage. No Lease and no `recover` apply there. Which outcome the prompt-runner records is left to P6.
- `at-task dialogue <task> --entry <file> [--decisions]` appends a round to the open entry, or opens one without a preceding `consult` (an in-session grilling recording itself); `--decisions` writes the entry's Decisions. The section is append-only, like the History.
- `required`: the end of a Stage (`finish` for Execute and the Preflight) is refused (exit 5) without a Dialogue entry since the Task last entered the Stage; returning from `awaiting-human` is no new entry, rework and reopening are. `log` entries do not count.

Tests: each level with and without a condition, the limit and its reset on a new entry, `awaiting-human` with its Stage, the section's form, `dialogue` with and without `consult`, `required` refusing and passing. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:31.704267256Z r1 agent:meta create content — created
