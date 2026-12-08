---
id: TICKET-01M9AE6KYED6Z8X9Y1J22QWMYQ
handle: TICKET-0146
type: ticket
title: Answered Blockers in the Task Prompts
status: open
revision: 1
created: 2026-12-08T09:01:53.000782800Z
updated: 2026-12-08T09:01:53.000782800Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# Answered Blockers in the Task Prompts

## Question

Since [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) item 16, built in T-0106, a Blocker answer reaches only the Prompt data (task.blockers); no built-in Prompt Template renders it, so [Task model](TICKET-0007-task-model.md)'s promise that the answer is part of the next Prompt holds only for the data, and [Prompt inventory](TICKET-0009-prompt-inventory.md) plans how a Blocker is raised (the partial blocker-protocol), not how its answer is shown. Which templates render answered Blockers (work-on-task, preflight-task, dialogue/consult)? Do they show them in the next Prompt only or in every later one, as the data keeps them today? And how does a template read the optional answer, which an open Blocker lacks (index . "answer", since the engine refuses a missing key)? Expected in P9 with the rework of the Task templates.

## History

- 2026-12-08T09:01:52.926723500Z r1 agent:meta ticket create content — created
