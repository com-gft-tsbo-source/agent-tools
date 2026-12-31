---
id: T-01MB6B2P468AD38AHPR1SF819P
handle: T-0173
type: task
title: Group defaults for a Loop's Instance Tasks
status: done
revision: 8
created: 2026-12-31T15:21:44.330464940Z
updated: 2026-12-31T19:39:42.640614185Z
author: agent:meta
refs:
  - id: T-01MB6B2K8QYNYRGWPFXFS8PNNG
    rel: depends-on
    handle: T-0172
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: input
    handle: TICKET-0214
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TE992CVQ2N3D3VGFKPKZET
    rel: input
    handle: TICKET-0159
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9CX01CJY17FYG0VX54VHBFC
    rel: input
    handle: TICKET-0147
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: input
    handle: TICKET-0012
    via:
      - glob
    pins:
      preflight:
        revision: 1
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
  - name: t0159
    glob: roadmap/ticket/TICKET-0159-*.md
  - name: t0147
    glob: roadmap/ticket/TICKET-0147-*.md
  - name: t0012
    glob: roadmap/ticket/TICKET-0012-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/loop.schema.json
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build [Instance Tasks and their Group's other defaults](roadmap/ticket/TICKET-0159-instance-tasks-and-their-group-s-other-d.md) (input `t0159`): the steps of a Loop take their Group's other defaults (role, template, review, inputs, labels and the rest) as a Task created in the Group does, the step's own fields winning, merged when the Loop is created. Existing Loops stay as they are.

- **Variables** (C1): a Loop's own `vars` reach its steps too, as `types/loop.schema.json` promises and expansion does not do today. The most specific place wins, variable by variable: the step, then the Loop (for nested Loops the inner before the outer), then the Group's default `vars`. They are merged into the steps when the Loop is created.
- **As for a Task**: a step field set to `null` declines the Group's default; a Set step takes no defaults; a Command step takes what a Command Task created in the Group takes.
- **The blocks**: `preflight`, `quality-check` and `consult` still come from the Loop, never from a step.
- `at-task show` on the Loop displays the merged steps. The help text of `create` describes the defaults and the variables.

Tests: an Instance Task has the Group's defaults for every field a Task takes them for, its step's own fields win, nested Loops included; a default a step type cannot have is handled as for a Task of that type (Command, Set); `null` in a step declines a default; a variable set in the Group's defaults, an outer Loop, an inner Loop and the step has the value of the most specific place, and the others stay visible; a later `group update` changes no existing Loop.

## Clarifications

### C1 — 2026-12-31T17:37:00.780768559Z preflight [agent, grilling]

**Question**: Does T-0173 also make a Loop's vars reach its steps, and which value wins when a variable is set in several places? [Task]

**Answer**: Yes. The most specific place wins, variable by variable: the step, then the Loop (for nested Loops the inner before the outer), then the Group's default vars. The values are merged when the Loop is created, like the other defaults, so existing Loops stay as they are.

## History

- 2026-12-31T15:21:44.276666869Z r1 agent:meta create content — created
- 2026-12-31T16:15:02.160254010Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T17:37:00.780768559Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-31T17:37:05.276462086Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-31T17:37:08.023662416Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled that a Loop's own vars reach its steps and which value wins (C1), wrote down how null, Set and Command steps behave, and added types/loop.schema.json as an output.; waiting for approval
- 2026-12-31T17:48:54.269945112Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T17:48:59.234441678Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T17:57:01.213829909Z agent:coder log lifecycle — Built test-first: LoopSteps merges the Group's defaults and the Loop's vars into the steps on create; at-task show displays a Loop's do, which it did not before. Full mvn verify green (4:48); checked end to end in a scratch Workspace, --format md included
- 2026-12-31T17:57:05.454193909Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: The steps of a Loop take their Group's other defaults and the Loop's vars when the Loop is created, and at-task show displays them; beyond the outputs look at domain/LoopSteps, above all the order of merged variables (an overriding plain value keeps its place, one with a template goes to the end), that a Set step gets the Loop's vars but no Group default, that the Loop's own vars field still replaces the Group's default vars as a whole, as for a Task, and that a merged variable renders with the delims and render of its step.; waiting for review
- 2026-12-31T19:39:42.640123702Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0174
