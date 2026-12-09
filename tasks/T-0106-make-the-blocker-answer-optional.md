---
id: T-01M96HASCEGN9S7Z4WCW8V7HPB
handle: T-0106
type: task
title: Make the Blocker answer optional
status: done
revision: 9
created: 2026-12-06T20:39:37.617625514Z
updated: 2026-12-09T13:30:20.727575200Z
author: agent:meta
refs:
  - id: T-01M96HAPJX9SC09YR0VGY579GN
    rel: depends-on
    handle: T-0105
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
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 7 of the phase file (input `phase`), [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) item 16 (input `drafts`): `at-task blocker resolve` takes `--answer` optionally. Without one, History says "resolved" and nothing of the Blocker goes into the next Prompt; with one, as today.

The Prompt data (`task.blockers`, built in `ReadModel`) leaves out every resolved Blocker without an answer; open Blockers and answered ones stay as today, and `show` still lists every Blocker. An empty or blank `--answer` is refused (exit 2): leaving the flag out is how a Blocker is resolved without an answer.

Tests: both forms, the refused blank answer, the History lines, the next Prompt with and without the answer (through `at-template render --task` with a scratch template that ranges over `.task.blockers`, since the built-in templates render no Blockers and stay unchanged), `show` keeping the answer-less Blocker, the help text. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:37.582650709Z r1 agent:meta create content — created
- 2026-12-08T08:31:13.730920100Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-08T08:33:42.262639800Z r3 agent:coder refine content {description} — refined
- 2026-12-08T08:33:44.826509300Z agent:coder log lifecycle — Preflight decision: the Prompt data's task.blockers leaves out resolved Blockers without an answer; show keeps them; tests via at-template render with a scratch template
- 2026-12-08T08:33:47.505312100Z agent:coder log lifecycle — Preflight decision: an empty or blank --answer is refused (exit 2); omit the flag to resolve without an answer
- 2026-12-08T08:33:52.050380000Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled that answer-less resolved Blockers leave the Prompt data and a blank --answer is refused, and refined the description and tests accordingly.; waiting for approval
- 2026-12-08T08:38:11.172327700Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-08T08:38:22.889334000Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-08T08:40:21.920371100Z agent:coder log lifecycle — Tests written (BlockerAnswerCliTest, BlockerPromptCliTest); blocker resolve takes --answer optionally, blank refused, answer-less resolved Blockers left out of task.blockers in the Prompt data; contract, CONTEXT.md and README updated
- 2026-12-08T08:53:38.436266400Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: blocker resolve takes --answer optionally (History 'resolved', no answer field), a blank answer is exit 2, and ReadModel.stagePrompt leaves answer-less resolved Blockers out of task.blockers; reviewers should also look at Transitions.resolveBlocker, BlockerAnswerCliTest, BlockerPromptCliTest (a scratch template needs index . "answer", since an open Blocker has no answer key and the engine refuses missing keys), CONTEXT.md's Blocker and README's Tools table.; waiting for review
- 2026-12-08T09:11:10.109033300Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0104
- 2026-12-09T13:30:20.727575200Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
