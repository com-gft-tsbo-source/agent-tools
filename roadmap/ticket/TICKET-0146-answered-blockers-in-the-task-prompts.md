---
id: TICKET-01M9AE6KYED6Z8X9Y1J22QWMYQ
handle: TICKET-0146
type: ticket
title: Answered Blockers and Dialogue Decisions in the Task Prompts
status: open
revision: 2
created: 2026-12-08T09:01:53.000782800Z
updated: 2026-12-09T07:58:53.697205500Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# Answered Blockers and Dialogue Decisions in the Task Prompts

## Question

Two answers of the human reach only the Prompt data, not the Prompt. Since [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) item 16, built in T-0106, a Blocker answer reaches only task.blockers; no built-in Prompt Template renders it, so [Task model](TICKET-0007-task-model.md)'s promise that the answer is part of the next Prompt holds only for the data, and [Prompt inventory](TICKET-0009-prompt-inventory.md) plans how a Blocker is raised (the partial blocker-protocol), not how its answer is shown. Likewise the Decisions of a Dialogue (0080 items 8 to 10, built in T-0104 and T-0105) reach only task.dialogue: a Run resumed after a Dialogue renders work-on-task or preflight-task without them, although dialogue/consult and the resume contract say the next Run reads them ([P5 review](../../architecture/roadmap/reviews/phase-5-review.md) findings 2 and 13). Which templates render answered Blockers and the Dialogue's Decisions (work-on-task, preflight-task, dialogue/consult)? Do they show them in the next Prompt only or in every later one, as the data keeps them today? And how does a template read the optional answer, which an open Blocker lacks (index . "answer", since the engine refuses a missing key)? Expected in P6, whose prompt-runner is the first to run a consulting Run headless ([Detailing P5](TICKET-0143-detailing-p5.md) item 6), so that no Decision is lost once a Run consults without a human present; the rework of the Task templates in P9 builds on it.

## History

- 2026-12-08T09:01:52.926723500Z r1 agent:meta ticket create content — created
- 2026-12-09T07:58:53.689976600Z r2 agent:meta ticket update content {title, question} — updated
