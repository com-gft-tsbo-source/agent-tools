---
id: T-01MB1PMQDNV3HF9HXTXHEN3A7B
handle: T-0150
type: task
title: Clarifications in the Task file
status: draft
revision: 1
created: 2026-12-29T20:07:37.656972798Z
updated: 2026-12-29T20:07:37.656972798Z
author: agent:meta
refs:
  - id: T-01MB139EWSAQVDAY5G14R8SFRJ
    rel: depends-on
    handle: T-0145
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: clarifications
    glob: roadmap/ticket/TICKET-0192-*.md
  - name: dialogues
    glob: roadmap/ticket/TICKET-0142-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: prompts/preflight-task.md
  - path: prompts/work-on-task.md
  - path: prompts/_partials/decisions.md
  - path: prompts/_partials/at-task-commands.md
  - path: plugins/core/skills/detailing/SKILL.md
  - path: plugins/core/skills/grilling/SKILL.md
rework: 0
attempts: 0
blockers: []
---
Keep a Task's decisions as question, answer and reason in a section `## Clarifications`. The rules are [Clarifications in the Task file](roadmap/ticket/TICKET-0192-clarifications-in-the-task-file.md) (input `clarifications`), which amends [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`).

- **`at-task`**: `log` with `--question`, `--reason` and `--proposed` writes the entry and the History pointer in one write. The section is separated from the description wherever the Dialogue section is today: rendering, `show`, `refine`, `update` and the comparison of descriptions. `decisions` and `progress` read the section and the old History lines.
- **Prompts**: `preflight-task` records each decision as soon as it is settled, with the human too, and names tickets afterwards by C number. `work-on-task` uses the new form without the human. "Decisions so far" shows question, answer, reason and mark, not the rejected proposal.
- **Skills**: `detailing` records in the new form. `grilling` no longer says that Tasks are grilled without recording, but that the caller records them; its `ADAPTATIONS.md` and patch follow, and `scripts/skills/check.sh` stays green.

Builds on T-0141 (the marks) and T-0145 (the Prompts by mode). Outside its scope: marks on tickets, `consult` and `dialogue`, and migrating older Tasks.

Tests: an entry in each session and with each mark; every refused combination of flags; the section beside a Dialogue, alone and without a description; `refine` and `update` keep it; no new revision and no stale Preflight; old decision lines still listed and counted; `required` not satisfied by it; a description that itself contains the heading; rendering tests for both Prompts with and without the human. `at-template lint` is clean and the help texts follow.

## History

- 2026-12-29T20:07:37.609014032Z r1 agent:meta create content — created
