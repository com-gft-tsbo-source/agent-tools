---
id: T-01M8S4EEVSG33T193ATJ565EV8
handle: T-0074
type: task
title: Let the grilling skill propose a level per question
status: open
revision: 1
created: 2026-12-01T15:44:18.826464300Z
updated: 2026-12-01T15:44:18.826464300Z
author: agent:meta
refs:
  - id: T-01M8S4B9QFQ1GC0YPSYYN1EGG0
    rel: depends-on
    handle: T-0068
  - id: T-01M8S4EC68G3V6A631ZHPH4V18
    rel: depends-on
    handle: T-0073
group: p3
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: adapted-skills
    glob: roadmap/ticket/TICKET-0062-*.md
outputs:
  - path: plugins/core/skills/grilling/SKILL.md
  - path: plugins/core/skills/grilling/ADAPTATIONS.md
rework: 0
attempts: 0
blockers: []
---
Adapt `plugins/core/skills/grilling/SKILL.md` as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 9 decides: the skill proposes a level per question (Task, detail or decision, by 0116 item 3) with the recommended answer, e.g. `➡️ … [detail]`, and the human confirms or corrects it. It still creates no ticket: at the end it hands the decisions grouped by level to its caller (the Detail step, the Preflight, wayfinder), which creates at most one Detail ticket (all affected Tasks in `tasks`) and at most one decision ticket (`grilling`) per session, split only when the human asks.

Record why in `ADAPTATIONS.md` and run `scripts/skills/refresh.sh` to regenerate the patch, as [Adapted upstream skills](roadmap/ticket/TICKET-0062-adapted-upstream-skills.md) and `CLAUDE.md` describe; never edit `upstream/` or `patches/` by hand. Commit through the Bash tool so the pre-commit hook runs (see "Environment gotchas (Windows)" in `CLAUDE.md`).

## History

- 2026-12-01T15:44:18.775436400Z r1 agent:meta — created
