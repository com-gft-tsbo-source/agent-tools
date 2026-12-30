---
id: T-01MB139JY7AA8FTA6EFP8XN7SZ
handle: T-0146
type: task
title: The Prompt of the reviewing Agent
status: draft
revision: 4
created: 2026-12-29T14:29:29.675514038Z
updated: 2026-12-30T08:13:30.189936113Z
author: agent:meta
refs:
  - id: T-01MB305A47PMZ1RC08P27K79W2
    rel: depends-on
    handle: T-0153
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
  - name: review
    glob: roadmap/ticket/TICKET-0053-*.md
  - name: prompts
    glob: roadmap/ticket/TICKET-0009-*.md
  - name: clarifications
    glob: roadmap/ticket/TICKET-0192-*.md
outputs:
  - path: prompts/review-task.md
  - path: tools/template/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Write the template `review-task` and let `at-template` pick it (`decision` item 14). The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `at-template render --task` picks `review-task` for an `in-review` Task whose review an Agent does under the mode that applies; a Task the human reviews renders as today. `at-template which` and `lint` know it.
- The Prompt carries the Task's own Prompt, the finish summary and the outputs. It has the reviewer check the outputs and the diff against the description and the inputs, run the tests, change nothing in the work, write a Review Report with `at-doc` (author `agent:reviewer`, a `reviews` ref with its Pin) and submit it with `at-doc submit` and `at-task review submit`.
- It says that the reviewer has a fresh context and is not the Agent that did the work, since `at-task` cannot check that. It is codebase-agnostic, and `reviewer/review-document` (P9) and `reviewer/review-code` (P10) may replace it.

Builds on Task 2 of the Group and on the inputs `review` and `prompts`. Tests: rendering tests for an `in-review` Task in each mode, and one `CliHarness` test that follows the commands the Prompt names from `in-review` to `done` and to rework. Help texts and README's `template` row follow.

## History

- 2026-12-29T14:29:29.630249675Z r1 agent:meta create content — created
- 2026-12-29T20:07:42.055967628Z r2 agent:meta update content {depends-on, inputs} — updated
- 2026-12-29T21:01:11.427726724Z r3 agent:meta update content {depends-on} — updated
- 2026-12-30T08:13:30.189181648Z r4 agent:meta update content {depends-on} — updated
