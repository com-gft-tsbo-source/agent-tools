---
id: T-01MB46V0AK2CRP335K0PAVQ8HZ
handle: T-0164
type: task
title: The Stop Summary
status: draft
revision: 1
created: 2026-12-30T19:29:09.463495604Z
updated: 2026-12-30T19:29:09.463495604Z
author: agent:meta
refs:
  - id: T-01MB46TWREKDF6SB01YZMJZHB4
    rel: depends-on
    handle: T-0163
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: t0009
    glob: roadmap/ticket/TICKET-0009-*.md
  - name: t0008
    glob: roadmap/ticket/TICKET-0008-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: prompts/stop-summary.md
rework: 0
attempts: 0
blockers: []
---
Build [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) item 7 (input `t0197`): at every stop of the loop a built-in template turns the stop event into Markdown, what is done, what is blocked and why, and what the human has to do with the commands to run, written to `runs/stop-summary.md`, which each stop replaces. It is no Document and needs no AI. The template can be overridden through the Template Search Path like any other. [TICKET-0009](roadmap/ticket/TICKET-0009-prompt-inventory.md) says what the Stop Summary is for.

Tests: the text for each kind of stop (Blocker, review, approval, Dialogue, human-driven ticket, Group to create, aborted Run, each limit, done), each command in it one that exists; a second stop replaces the first; a summary that cannot be written is a warning and does not change the exit code.

## History

- 2026-12-30T19:29:09.396628095Z r1 agent:meta create content — created
