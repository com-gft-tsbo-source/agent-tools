---
id: T-01M8S4EEVSG33T193ATJ565EV8
handle: T-0074
type: task
title: Let the grilling skill propose a level per question
status: done
revision: 10
created: 2026-12-01T15:44:18.826464300Z
updated: 2026-12-09T13:30:20.092083600Z
author: agent:meta
refs:
  - id: T-01M8S4B9QFQ1GC0YPSYYN1EGG0
    rel: depends-on
    handle: T-0068
  - id: T-01M8S4EC68G3V6A631ZHPH4V18
    rel: depends-on
    handle: T-0073
  - id: TICKET-01M8S45RKQ6PNEH39H1F1JJQRH
    rel: input
    handle: TICKET-0122
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYF70MR71NS0GKYFP4Q
    rel: input
    handle: TICKET-0062
    via:
      - glob
    pins:
      preflight:
        revision: 1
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
preflight-validation:
  revision: 5
  policy: v1
---
Adapt `plugins/core/skills/grilling/SKILL.md` as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 9 decides: the skill proposes a level per question (Task, detail or decision, by 0116 item 3) with the recommended answer, e.g. `➡️ … [detail]`, and the human confirms or corrects it. It still creates no ticket: at the end it hands the decisions grouped by level to its caller (the Detail step, the Preflight, wayfinder), which creates at most one Detail ticket (all affected Tasks in `tasks`) and at most one decision ticket (`grilling`) per session, split only when the human asks.

Settled in the Preflight:

- **Placement**: upstream's text, its format block included, stays unchanged; a new section after it says to add the proposed level in brackets after each `➡️` line: `[Task]`, `[detail]` or `[decision]`.
- **When**: every session with a subject (Task, Group, Set, ticket or Map) proposes levels; a free-standing session without a Handle proposes none.
- **Recording**: on a ticket or Map, the round's `at-roadmap log` entry carries the confirmed level after the question's title, e.g. `Q1 <title> [detail] — <answer>`.
- **Hand-off**: the final summary groups the decisions as Task, detail (with the Handles of the Tasks each affects) and decision (with the tickets each amends or fills a gap in), then the parked points; the skill states the caller's rule of at most one Detail ticket and at most one decision ticket per session, split only on the human's word.
- **wayfinder** stays unchanged; the rule stated in grilling suffices.

Record why in `ADAPTATIONS.md` and run `scripts/skills/refresh.sh` to regenerate the patch, as [Adapted upstream skills](roadmap/ticket/TICKET-0062-adapted-upstream-skills.md) and `CLAUDE.md` describe; never edit `upstream/` or `patches/` by hand. Commit through the Bash tool so the pre-commit hook runs (see "Environment gotchas (Windows)" in `CLAUDE.md`).

## History

- 2026-12-01T15:44:18.775436400Z r1 agent:meta — created
- 2026-12-03T10:04:00.445849000Z r2 agent:meta [open → draft] stale lifecycle — preconditions changed since the Preflight: no Pin
- 2026-12-03T10:04:07.751215500Z r3 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-03T10:08:53.037631100Z r4 agent:meta refine content {description} — refined
- 2026-12-03T10:08:55.245942800Z agent:meta log lifecycle — Preflight Q1: the level goes into a new section after upstream's text; the format block stays unchanged
- 2026-12-03T10:08:57.709947600Z agent:meta log lifecycle — Preflight Q2: levels are proposed in every session with a subject, none without a Handle
- 2026-12-03T10:09:00.229735800Z agent:meta log lifecycle — Preflight Q3: a recorded round carries the confirmed level after the question's title
- 2026-12-03T10:09:02.885019300Z agent:meta log lifecycle — Preflight Q4: the final summary groups decisions by level (Tasks / amended tickets named), then parked points, and states the caller's one-Detail-one-decision-ticket rule
- 2026-12-03T10:09:05.401549100Z agent:meta log lifecycle — Preflight Q5: wayfinder stays unchanged
- 2026-12-03T10:09:09.387058100Z r5 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled five open points (level placement, when levels apply, recording, hand-off, wayfinder untouched) and refined the description; waiting for approval
- 2026-12-03T10:22:15.896182300Z r6 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-03T10:22:31.515754300Z r7 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-03T10:23:22.636935400Z agent:meta log lifecycle — Added sections Levels and Handing over to grilling, the level in Recording's log entry, the ADAPTATIONS entry; regenerated patches/grilling.patch, check.sh consistent
- 2026-12-03T10:23:25.715509200Z r8 agent:meta [in-progress → in-review] finish lifecycle — finished: grilling proposes a level per question in a new section Levels, records it in each round's log entry and hands the decisions over grouped by level with the caller's one-Detail-one-decision-ticket rule; beyond the outputs, review patches/grilling.patch; waiting for review
- 2026-12-03T10:25:10.729163200Z r9 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0074
- 2026-12-09T13:30:20.092083600Z r10 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
