---
id: T-01MB6B2K8QYNYRGWPFXFS8PNNG
handle: T-0172
type: task
title: The review and the closing of a Group in at-task
status: done
revision: 8
created: 2026-12-31T15:21:41.404008814Z
updated: 2026-12-31T16:14:45.399138911Z
author: agent:meta
refs:
  - id: T-01MB6A807AVRKX4Y4894HMPBQ4
    rel: depends-on
    handle: T-0171
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: input
    handle: TICKET-0214
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB66JMK5897CKFS1KSHFK83Q
    rel: input
    handle: TICKET-0208
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: input
    handle: TICKET-0184
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: detailed-by
    handle: TICKET-0214
    pins:
      preflight:
        revision: 4
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0208
    glob: roadmap/ticket/TICKET-0208-*.md
  - name: t0184
    glob: roadmap/ticket/TICKET-0184-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/group.schema.json
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build items 7, 9 and 10 of [The review and the closing of a Group as special Tasks](roadmap/ticket/TICKET-0208-the-review-and-the-closing-of-a-group-as.md) (input `t0208`): the Group field `review-and-close: none`, absent by default and set with `group create` and `group update`; the warnings of `at-task lint` on a missing review or closing and on their order; `create`, `update` and `lint` as Agent Commands, `update` still refusing an Agent what is the human's. The templates of that ticket are P9's.

- **Where the warnings appear** (C1): a missing review or closing on the Group; a wrong order on the review or closing Task whose dependency is wrong, one warning naming all Tasks concerned.
- **What the order check counts** (C2): Sets and Loops like Tasks, Instance Tasks through their Loop; not callable Command Tasks, nor a Task that details another Group.
- **The opt-out** (C3): `--review-and-close none` on `group create` and `group update`, `--unset review-and-close` on `group update`; `group show` displays it. Setting it raises no Task's revision and triggers no Preflight.

The help texts and the row of `at-task` in `architecture/README.md` describe the new field, the warnings and the Agent Commands.

Tests: a Group whose own `group-detail` Task is `done` without a review or closing gets the warning, one that opts out or has no such Task does not; a Task neither before nor after the review, and a closing that misses a Task, get the order warning, indirect dependencies counting and cancelled Tasks not; the warnings never make `lint` fail. `at-task lint` on this repository's own Workspace shows no new warning that is wrong. A Group with a Set, a Loop with Instance Tasks and a callable Command Task gets no wrong order warning; setting and removing the opt-out leaves every Task's revision as it was.

## Clarifications

### C1 — 2026-12-31T15:35:37.454283054Z preflight [agent, grilling]

**Question**: Which entry gets which warning of lint? [Task]

**Answer**: A missing review or closing is reported on the Group; a wrong order on the review or closing Task whose dependency is wrong, one warning naming all Tasks concerned.

### C2 — 2026-12-31T15:35:39.808839558Z preflight [agent, grilling]

**Question**: What counts as every other Task in the order check? [Task]

**Answer**: Sets and Loops count like Tasks; Instance Tasks are covered by their Loop; callable Command Tasks do not count, since only a Set runs them; neither does a Task that details another Group.

### C3 — 2026-12-31T15:35:42.210123936Z preflight [agent, grilling]

**Question**: How is the opt-out set and removed? [Task]

**Answer**: --review-and-close none on group create and group update, --unset review-and-close on group update; group show displays it; setting it raises no Task's revision and triggers no Preflight.

## History

- 2026-12-31T15:21:41.353055288Z r1 agent:meta create content — created
- 2026-12-31T15:33:23.236286632Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T15:35:37.454283054Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-31T15:35:39.808839558Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2026-12-31T15:35:42.210123936Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2026-12-31T15:35:46.605377086Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-31T15:35:49.309787626Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled where lint reports, what the order check counts and how the opt-out is set (C1 to C3), and added architecture/README.md as an output.; waiting for approval
- 2026-12-31T15:43:38.219697208Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T15:43:48.766100160Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T15:46:46.903294999Z agent:coder log lifecycle — Built test-first: ReviewAndClose (missing and wrong order), the Group field review-and-close, create, update and lint as Agent Commands; the order check also counts what a Loop and a Set wait for without a depends-on (for-each, outputs-of)
- 2026-12-31T15:52:40.039904600Z agent:coder log lifecycle — Full mvn verify green (4:49); checked in a scratch Workspace: both missing warnings on the Group, the order warning on the review, the opt-out, --format md of lint and group; at-task lint on this Workspace: 0 warnings
- 2026-12-31T15:52:43.873792688Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-task lint warns about a detailed Group without its review or closing and about a wrong order, the Group field review-and-close: none opts out, and create, update and lint are Agent Commands; beyond the outputs look at domain/ReviewAndClose, above all that a Loop counts as waiting for its Set and a Set for the Loop whose outputs it reads, that a dependency through a cancelled Task does not count, and that only the closing being done ends the order check.; waiting for review
- 2026-12-31T15:53:36.969937719Z agent:coder log lifecycle — Correction: the first scratch check of the missing warnings failed and its commands ran in this Workspace, creating G-0012 and T-0188 (author human:x); both removed with group delete, their Handles retired in .agent-tools/retired/tasks.jsonl; the check was then repeated in a scratch Workspace and shows both missing warnings and none after the opt-out
- 2026-12-31T16:14:45.398605093Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0173
