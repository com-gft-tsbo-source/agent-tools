---
id: T-01M9TAKVNTF0GF9TGNGS2WB9RF
handle: T-0122
type: task
title: Answers of the human in the Task Prompts
status: draft
revision: 1
created: 2026-12-14T13:07:03.503099000Z
updated: 2026-12-14T13:07:03.503099000Z
author: agent:meta
refs:
  - id: T-01M9TAKP4DAT5BB4TJVC7HYCTC
    rel: depends-on
    handle: T-0121
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0146-*.md
  - name: consult-levels
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: dialogues
    glob: roadmap/ticket/TICKET-0057-*.md
  - name: task-model
    glob: roadmap/ticket/TICKET-0007-*.md
outputs:
  - path: prompts/_partials/human-answers.md
  - path: prompts/work-on-task.md
  - path: prompts/preflight-task.md
  - path: prompts/dialogue/consult.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 2 of the phase file (input `phase`): the answers of the human reach the Prompt, as [Answered Blockers and Dialogue Decisions in the Task Prompts](roadmap/ticket/TICKET-0146-answered-blockers-in-the-task-prompts.md) (input `decision`) decides, on the data of [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) and [Planned dialogues with the human](roadmap/ticket/TICKET-0057-planned-dialogues-with-the-human.md) (inputs `consult-levels`, `dialogues`); [Task model](roadmap/ticket/TICKET-0007-task-model.md) (input `task-model`) promises the answer is part of the next Prompt.

- A built-in, codebase-agnostic partial `prompts/_partials/human-answers.md` renders the Task's answered Blockers (question and answer) and the Decisions of each of its Dialogues; it renders nothing when there are none.
- `work-on-task`, `preflight-task` and `dialogue/consult` include it, so every later Prompt shows them as long as the Task's data keeps them.
- The optional answer is read with `index . "answer"`; an open Blocker is not shown.
- Test the rendered Prompts with `at-template render --task` on scratch Tasks with and without answered Blockers and Dialogue Decisions.

## History

- 2026-12-14T13:07:03.456088300Z r1 agent:meta create content — created
