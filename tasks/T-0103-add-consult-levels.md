---
id: T-01M96HAGRTJH4KYG3TPCNZAY94
handle: T-0103
type: task
title: Add Consult Levels
status: done
revision: 9
created: 2026-12-06T20:39:28.797842818Z
updated: 2026-12-09T13:30:20.668227000Z
author: agent:meta
refs:
  - id: T-01M96HADV336YMR3CB0XZDKDS0
    rel: depends-on
    handle: T-0102
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: input
    handle: TICKET-0142
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: input
    handle: TICKET-0080
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: input
    handle: TICKET-0057
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: detailed-by
    handle: TICKET-0143
    pins:
      preflight:
        revision: 3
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
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 4 of the phase file (input `phase`): the Task field `consult: {preflight: {level, when}, execute: {level, when}}` of [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) item 7 (input `drafts`), levels `forbidden | tentative | allowed | required`, defaults `tentative` for the Preflight and `forbidden` for Execute; `when` a list of sentences. `preflight-task` and `work-on-task` stay unchanged ([Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detailing`)). No `consult` command yet. Settled in this Task's Preflight:

1. **Create**: a Task's own `consult` is merged over a copy of its Group's `defaults.consult` per Stage, then per field (`level`, `when`); `when` is replaced as a whole list, never appended. The file stores the merged block, as for `preflight` and `quality-check`. A Loop takes a block; its Instance Tasks with a prompt take the Loop's, and a Loop step with a `consult` of its own is refused (exit 5). A Set, Command, Update or callable Task refuses a block on create (exit 5), and a Command or Update Task takes none from its Group.
2. **Refusals (exit 5)**: a `level` outside the four; a Stage other than `preflight` and `execute` (the Quality check has none); a `consult` that is not a block, as a Group default too.
3. **`update`** changes `consult` like `quality-check`: merged per Stage and field over the Task's own, `null` removes the Task's own so the built-in values apply; only while the Task is `open` or `draft` and only on a Task with a prompt (exit 5 otherwise); an `open` Task stays `open` (no new Preflight). **`refine`** cannot change it (exit 5).
4. **Shown**: `show`, JSON and the Prompt data's `task.consult` carry, for every Task with a prompt, the resolved block with both Stages filled from the built-in values (`level`, and `when` as `[]` when unset), with or without a Preflight block; a Loop shows its block as set; a Command, Update or callable Task shows none. These are the levels in effect, for P9's templates.
5. **Rendered**: only the `when` sentences are rendered in the Task's scope (vars, delims, `render: false` respected), in `show`'s rendered view and in `task.consult`; `level` stays plain and is checked on write; the file keeps the template text.

Tests (end to end through CliHarness): the built-in values; Group defaults and Task overrides with the per-Stage merge and `when` replaced; Instance Tasks taking their Loop's; `when` rendered; each refusal of items 1 and 2; `update` changing and removing it and refused outside `open`/`draft`; `refine` refused; `task.consult` in `render --task --format json`; `show --format md`. Update `CONTEXT.md` (Consult Level), README's Tools table and the contract (`openapi.yaml`, `types/task.schema.json`, `types/defs.schema.json`, `types/loop.schema.json`) for what it builds.

## History

- 2026-12-06T20:39:28.762300860Z r1 agent:meta create content — created
- 2026-12-06T22:04:32.809701592Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-06T22:07:51.849630167Z r3 agent:coder refine content {description} — refined
- 2026-12-06T22:07:53.966658690Z agent:coder log lifecycle — Preflight: update changes consult like quality-check (merged per Stage and field, null removes, open or draft only, an open Task stays open); refine cannot
- 2026-12-06T22:07:56.527878744Z agent:coder log lifecycle — Preflight: own consult merged over the Group's defaults.consult per Stage then per field; when replaced as a whole list; the merged block is stored
- 2026-12-06T22:07:59.062629201Z agent:coder log lifecycle — Preflight: show, JSON and task.consult carry the resolved block with both Stages for every Task with a prompt; a Loop shows its block as set
- 2026-12-06T22:08:01.622649743Z agent:coder log lifecycle — Preflight: only the when sentences are rendered in the Task's scope; level stays plain, checked on write
- 2026-12-06T22:08:04.117946437Z agent:coder log lifecycle — Preflight: exit 5 for an unknown level, a Stage other than preflight/execute, a non-block consult (Group default too), a Loop step's own consult, and consult on Set/Command/Update/callable Tasks; Command and Update Tasks take none from their Group
- 2026-12-06T22:08:11.277976132Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled the open points of consult: merge per Stage and field over Group defaults, update allowed on open/draft, the resolved block shown for every Task with a prompt, only when rendered, and the exit-5 refusals; recorded in the description.; waiting for approval
- 2026-12-06T22:08:35.728338615Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-06T22:08:43.603578391Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-06T22:13:06.216130640Z agent:coder log lifecycle — Built domain.Consult, consult in create/update/refine/Group defaults/Loops, when rendered, show and task.consult; contract, type schemas, CONTEXT and README updated; tests ConsultLevelsCliTest and ConsultPromptCliTest written
- 2026-12-06T22:22:47.131403143Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Consult Levels built (domain.Consult; create, update, refine, Group defaults, Loops, when rendered, show and task.consult; contract, type schemas, CONTEXT, README; ConsultLevelsCliTest, ConsultPromptCliTest); beyond the outputs a reviewer should look at: a consult that is not an object on create or update is exit 2 from the request check (as for quality-check), only a Group default gets exit 5; refine's contract lists consult only to refuse it with exit 5; a group update whose vars change a rendered when re-renders the Task like any rendered field.; waiting for review
- 2026-12-06T23:28:23.446986556Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0101
- 2026-12-09T13:30:20.668227000Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
