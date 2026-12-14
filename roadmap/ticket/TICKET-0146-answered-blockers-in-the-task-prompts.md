---
id: TICKET-01M9AE6KYED6Z8X9Y1J22QWMYQ
handle: TICKET-0146
type: ticket
title: Answered Blockers and Dialogue Decisions in the Task Prompts
status: resolved
revision: 4
created: 2026-12-08T09:01:53.000782800Z
updated: 2026-12-14T13:03:36.416261300Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'Answered Blockers and Dialogue Decisions: a partial human-answers, included
  by work-on-task, preflight-task and dialogue/consult, shows them in every later
  Prompt; the optional answer read with index; built in P6.'
resolved: 2026-12-14T13:03:36.404117300Z
---
# Answered Blockers and Dialogue Decisions in the Task Prompts

## Question

Two answers of the human reach only the Prompt data, not the Prompt. Since [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) item 16, built in T-0106, a Blocker answer reaches only task.blockers; no built-in Prompt Template renders it, so [Task model](TICKET-0007-task-model.md)'s promise that the answer is part of the next Prompt holds only for the data, and [Prompt inventory](TICKET-0009-prompt-inventory.md) plans how a Blocker is raised (the partial blocker-protocol), not how its answer is shown. Likewise the Decisions of a Dialogue (0080 items 8 to 10, built in T-0104 and T-0105) reach only task.dialogue: a Run resumed after a Dialogue renders work-on-task or preflight-task without them, although dialogue/consult and the resume contract say the next Run reads them ([P5 review](../../architecture/roadmap/reviews/phase-5-review.md) findings 2 and 13). Which templates render answered Blockers and the Dialogue's Decisions (work-on-task, preflight-task, dialogue/consult)? Do they show them in the next Prompt only or in every later one, as the data keeps them today? And how does a template read the optional answer, which an open Blocker lacks (index . "answer", since the engine refuses a missing key)? Expected in P6, whose prompt-runner is the first to run a consulting Run headless ([Detailing P5](TICKET-0143-detailing-p5.md) item 6), so that no Decision is lost once a Run consults without a human present; the rework of the Task templates in P9 builds on it.

## Resolution

Decided with the human on 2026-12-14 in the Detailing of P6 (T-0110, its History holds the rounds); built in P6, before the prompt-runner runs a consulting Run headless.

1. **A partial `human-answers`**, built in and codebase-agnostic, renders the Task's answered Blockers (each question with its answer) and the Decisions of each of its Dialogues. `work-on-task`, `preflight-task` and `dialogue/consult` include it.
2. **Every later Prompt** shows them, as long as the Task's data keeps them, not only the next one: an answer of the human stays valid for the rest of the Task.
3. **The optional answer** is read with `index . "answer"`, since the engine refuses a missing key; an open Blocker is not shown by the partial.
4. The rework of the Task templates in P9 builds on the partial; [Prompt inventory](TICKET-0009-prompt-inventory.md)'s `blocker-protocol` keeps raising a Blocker.

## History

- 2026-12-08T09:01:52.926723500Z r1 agent:meta ticket create content — created
- 2026-12-09T07:58:53.689976600Z r2 agent:meta ticket update content {title, question} — updated
- 2026-12-14T13:03:35.372120000Z r3 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-14T13:03:36.407626000Z r4 agent:meta [claimed → resolved] ticket resolve content — resolved
