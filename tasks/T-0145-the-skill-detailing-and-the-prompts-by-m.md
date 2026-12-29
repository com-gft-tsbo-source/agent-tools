---
id: T-01MB139EWSAQVDAY5G14R8SFRJ
handle: T-0145
type: task
title: The skill detailing and the Prompts by mode
status: draft
revision: 2
created: 2026-12-29T14:29:25.533841243Z
updated: 2026-12-29T14:48:46.341472450Z
author: agent:meta
refs:
  - id: T-01MB139B4BEC8FFXQV2ZRNM0FV
    rel: depends-on
    handle: T-0144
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
  - name: grilling
    glob: roadmap/ticket/TICKET-0106-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
outputs:
  - path: plugins/core/skills/detailing/SKILL.md
  - path: prompts/preflight-task.md
  - path: prompts/work-on-task.md
rework: 0
attempts: 0
blockers: []
---
Write the skill `detailing` and make the Preflight and Task Prompts follow the mode. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `plugins/core/skills/detailing/SKILL.md`: a thin skill that takes its method from `grilling` (design tree, rounds, levels) and states only the differences (`modes` item 6): it answers each question with its own recommendation within the limits of `modes` item 5, records question, answer and a one-line reason with `at-task log --decided-by agent --session detailing`, and refuses a ticket or a Map as its subject. It is our own: outside the upstream manifest, without a patch or `ADAPTATIONS.md`; `CLAUDE.md`'s section on the adapted skills says so, and `scripts/skills/check.sh` stays green.
- `prompts/preflight-task.md`, one template with conditions on the mode. With the human: as today, plus one `log --decided-by … --session grilling` per decision and `--session` on the Detail ticket. Without the human: `agent-tools-core:detailing` instead of `grilling`; the limits of `modes` item 5 and when to open a ticket and a Blocker; `--decided-by agent` on its own decision ticket; `at-task approve` run by the Agent itself right after `finish`, as a formality that checks nothing again and involves no second Agent (`decision` item 6).
- `prompts/work-on-task.md`: without the human the Agent decides open points within the same limits (`decision` item 15); with the human nothing changes.
- `prompts/work-on-task.md` lists the decisions recorded so far (`decisions` of T-0141, from the Preflight and from earlier Execute Runs), each with its mark and session, in a section "Decisions so far", in every mode and left out when there are none. They hold for the rest of the Task, so that a `redo`, a rework or the reviewer in a new session starts from the same decisions instead of deciding the same point again; whoever wants them reconsidered uses `redo --to draft`. It stands beside the partial `human-answers`; the Task's Prompt inside `preflight-task` shows it too.
- A partial that `work-on-task` includes by `task-type` and mode, with the rules of `modes` item 9 for `group-detail`, `group-review` and `group-close`; a `roadmap` Task always gets the version with the human.
- The Prompts stay codebase-agnostic and never offer `workmode` to an Agent (`modes` item 3).

Builds on Tasks 1 to 4 of the Group and on the inputs `grilling`, `drafts` and `uninterrupted`. Outside its scope: the Prompts of a headless Run (P9). Tests: rendering tests for each mode and `task-type`, and for a Task with and without recorded decisions, also after a `redo`, beside `PreflightPromptCliTest`; every Agent Command the Prompts name exists; `at-template lint` is clean.

## History

- 2026-12-29T14:29:25.489845704Z r1 agent:meta create content — created
- 2026-12-29T14:48:46.340807466Z r2 agent:meta update content {description} — updated
